package com.prade.prismbrowser.media

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.prade.prismbrowser.MainActivity
import com.prade.prismbrowser.R
import com.prade.prismbrowser.model.DetectedMedia
import com.prade.prismbrowser.model.DownloadItem
import com.prade.prismbrowser.model.ExtractedFormatOption
import com.prade.prismbrowser.model.MediaKind
import com.yausername.youtubedl_android.YoutubeDL
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Foreground Service keeping large HD/4K yt-dlp muxed and direct/HLS media downloads
 * running reliably in the background with live notification progress and cancellation.
 */
class PrismDownloadService : Service() {

    data class RuntimeProgressState(
        val extractorProgress: Float? = null,
        val mediaProgress: Map<String, Float> = emptyMap(),
    )

    sealed interface DownloadEvent {
        data class ExtractorSucceeded(val item: DownloadItem) : DownloadEvent
        data class ExtractorFailed(val error: String, val cancelled: Boolean = false) : DownloadEvent
        data class MediaSucceeded(val mediaId: String, val item: DownloadItem) : DownloadEvent
        data class MediaFailed(val mediaId: String, val error: String, val cancelled: Boolean = false) : DownloadEvent
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastNotificationUpdateMs = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL_ALL -> {
                cancelAllDownloads()
                stopSelfCleanly()
                return START_NOT_STICKY
            }

            ACTION_KEEP_ALIVE -> {
                promoteForeground(
                    title = currentNotificationTitle(),
                    progressPct = currentAggregateProgressPct(),
                )
            }

            else -> {
                if (activeJobs.isEmpty() && pendingQueue.isEmpty()) {
                    stopSelfCleanly()
                    return START_NOT_STICKY
                }
                promoteForeground(
                    title = currentNotificationTitle(),
                    progressPct = currentAggregateProgressPct(),
                )
                drainPendingTasks()
            }
        }
        return START_NOT_STICKY
    }

    private fun drainPendingTasks() {
        while (true) {
            val task = pendingQueue.poll() ?: break
            when (task) {
                is PendingTask.Extractor -> launchExtractorTask(task)
                is PendingTask.Media -> launchMediaTask(task)
            }
        }
    }

    private fun launchExtractorTask(task: PendingTask.Extractor) {
        activeJobs[EXTRACTOR_JOB_ID]?.cancel()
        runCatching { YoutubeDL.getInstance().destroyProcessById(EXTRACTOR_PROCESS_ID) }
        activeLabels[EXTRACTOR_JOB_ID] = "${task.title} (${task.option.label})"
        _runtimeState.update { it.copy(extractorProgress = 0.02f) }
        updateNotificationThrottled(force = true)

        val job = serviceScope.launch {
            try {
                var result = VideoExtractorEngine.downloadAndMux(
                    context = applicationContext,
                    pageUrl = task.pageUrl,
                    title = task.title,
                    option = task.option,
                    userAgent = task.userAgent,
                    customTreeUri = task.customTreeUri,
                    processId = EXTRACTOR_PROCESS_ID,
                    onProgress = { pct ->
                        _runtimeState.update { it.copy(extractorProgress = pct) }
                        updateNotificationThrottled()
                    },
                )

                val err = result.exceptionOrNull()
                val isCancelled = err is CancellationException ||
                    err is YoutubeDL.CanceledException ||
                    err?.message?.contains("cancelled", ignoreCase = true) == true

                if (!isCancelled && result.isFailure && !task.option.directUrl.isNullOrBlank()) {
                    val fallbackItem = DetectedMedia(
                        dedupKey = task.option.directUrl,
                        url = task.option.directUrl,
                        downloadUrl = task.option.directUrl,
                        kind = if (task.option.isAudioOnly) MediaKind.AUDIO else MediaKind.VIDEO,
                        formatLabel = task.option.extension.uppercase(),
                        extension = task.option.extension,
                        sizeBytes = task.option.fileSizeBytes,
                        title = task.title,
                        pageUrl = task.pageUrl,
                    )
                    val directTry = MediaDownloader.downloadDirectStream(
                        context = applicationContext,
                        item = fallbackItem,
                        userAgent = task.userAgent,
                        socksProxyPort = task.socksPort,
                        customTreeUri = task.customTreeUri,
                        onProgress = { pct ->
                            _runtimeState.update { it.copy(extractorProgress = pct) }
                            updateNotificationThrottled()
                        },
                    )
                    if (directTry.isSuccess) {
                        result = directTry
                    }
                }

                result.fold(
                    onSuccess = { dl ->
                        postCompletedNotification("Downloaded ${dl.fileName}")
                        _events.emit(DownloadEvent.ExtractorSucceeded(dl))
                    },
                    onFailure = { fail ->
                        val cancelled = fail is CancellationException ||
                            fail is YoutubeDL.CanceledException ||
                            fail.message?.contains("cancel", ignoreCase = true) == true
                        _events.emit(
                            DownloadEvent.ExtractorFailed(
                                error = if (cancelled) "Download cancelled" else (fail.message ?: "yt-dlp execution failed"),
                                cancelled = cancelled,
                            ),
                        )
                    },
                )
            } catch (_: CancellationException) {
                _events.emit(DownloadEvent.ExtractorFailed("Download cancelled", cancelled = true))
            } finally {
                activeJobs.remove(EXTRACTOR_JOB_ID)
                activeLabels.remove(EXTRACTOR_JOB_ID)
                _runtimeState.update { it.copy(extractorProgress = null) }
                finishIfIdle()
            }
        }
        activeJobs[EXTRACTOR_JOB_ID] = job
    }

    private fun launchMediaTask(task: PendingTask.Media) {
        val media = task.media
        activeJobs[media.id]?.cancel()
        activeLabels[media.id] = media.title.ifBlank { media.formatLabel }
        _runtimeState.update {
            it.copy(mediaProgress = it.mediaProgress + (media.id to 0.02f))
        }
        updateNotificationThrottled(force = true)

        val job = serviceScope.launch {
            try {
                val result = if (media.kind == MediaKind.HLS) {
                    MediaDownloader.downloadHlsStream(
                        context = applicationContext,
                        item = media,
                        userAgent = task.userAgent,
                        socksProxyPort = task.socksPort,
                        customTreeUri = task.customTreeUri,
                        overridePlaylistUrl = task.overridePlaylistUrl,
                        variantLabel = task.variantLabel,
                        onProgress = { pct ->
                            _runtimeState.update {
                                it.copy(mediaProgress = it.mediaProgress + (media.id to pct))
                            }
                            updateNotificationThrottled()
                        },
                    )
                } else {
                    MediaDownloader.downloadDirectStream(
                        context = applicationContext,
                        item = media,
                        userAgent = task.userAgent,
                        socksProxyPort = task.socksPort,
                        destinationUri = task.destinationUri,
                        customTreeUri = task.customTreeUri,
                        onProgress = { pct ->
                            _runtimeState.update {
                                it.copy(mediaProgress = it.mediaProgress + (media.id to pct))
                            }
                            updateNotificationThrottled()
                        },
                    )
                }

                result.fold(
                    onSuccess = { dl ->
                        postCompletedNotification("Downloaded ${dl.fileName}")
                        _events.emit(DownloadEvent.MediaSucceeded(media.id, dl))
                    },
                    onFailure = { fail ->
                        val cancelled = fail is CancellationException ||
                            fail.message?.contains("cancel", ignoreCase = true) == true
                        _events.emit(
                            DownloadEvent.MediaFailed(
                                mediaId = media.id,
                                error = if (cancelled) "Download cancelled" else (fail.message ?: "Download failed"),
                                cancelled = cancelled,
                            ),
                        )
                    },
                )
            } catch (_: CancellationException) {
                _events.emit(DownloadEvent.MediaFailed(media.id, "Download cancelled", cancelled = true))
            } finally {
                activeJobs.remove(media.id)
                activeLabels.remove(media.id)
                _runtimeState.update {
                    it.copy(mediaProgress = it.mediaProgress - media.id)
                }
                finishIfIdle()
            }
        }
        activeJobs[media.id] = job
    }

    private fun finishIfIdle() {
        if (activeJobs.isEmpty() && pendingQueue.isEmpty()) {
            stopSelfCleanly()
        } else {
            updateNotificationThrottled(force = true)
        }
    }

    private fun stopSelfCleanly() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun promoteForeground(title: String, progressPct: Int) {
        val notification = buildProgressNotification(title, progressPct)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotificationThrottled(force: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastNotificationUpdateMs < 380L) return
        lastNotificationUpdateMs = now
        if (activeJobs.isEmpty()) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(
            NOTIFICATION_ID,
            buildProgressNotification(currentNotificationTitle(), currentAggregateProgressPct()),
        )
    }

    private fun currentNotificationTitle(): String {
        val count = activeLabels.size
        val first = activeLabels.values.firstOrNull().orEmpty().ifBlank { "Downloading media" }
        return if (count > 1) "$first (+${count - 1} more)" else first
    }

    private fun currentAggregateProgressPct(): Int {
        val s = _runtimeState.value
        val all = buildList {
            s.extractorProgress?.let { add(it) }
            addAll(s.mediaProgress.values)
        }
        if (all.isEmpty()) return 0
        return ((all.average().toFloat()) * 100f).toInt().coerceIn(0, 100)
    }

    private fun buildProgressNotification(title: String, progressPct: Int): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val cancelIntent = PendingIntent.getService(
            this,
            11,
            Intent(this, PrismDownloadService::class.java).apply { action = ACTION_CANCEL_ALL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(if (progressPct > 0) "Downloading $progressPct%" else "Preparing stream…")
            .setProgress(100, progressPct, progressPct <= 1)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelIntent)
            .build()
    }

    private fun postCompletedNotification(message: String) {
        val openAppIntent = PendingIntent.getActivity(
            this,
            12,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val doneNotif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Prism Browser Download")
            .setContentText(message)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()
        nm.notify(COMPLETED_NOTIFICATION_ID, doneNotif)
    }

    private fun ensureChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Media & File Downloads",
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private sealed interface PendingTask {
        data class Extractor(
            val pageUrl: String,
            val title: String,
            val option: ExtractedFormatOption,
            val userAgent: String,
            val socksPort: Int?,
            val customTreeUri: Uri?,
        ) : PendingTask

        data class Media(
            val media: DetectedMedia,
            val userAgent: String,
            val socksPort: Int?,
            val destinationUri: Uri?,
            val customTreeUri: Uri?,
            val overridePlaylistUrl: String?,
            val variantLabel: String,
        ) : PendingTask
    }

    companion object {
        private const val CHANNEL_ID = "prism_downloads"
        private const val NOTIFICATION_ID = 4102
        private const val COMPLETED_NOTIFICATION_ID = 4103
        private const val EXTRACTOR_JOB_ID = "__extractor__"
        private const val EXTRACTOR_PROCESS_ID = "prism_ytdl_process"
        private const val ACTION_START = "com.prade.prismbrowser.action.START_DOWNLOAD"
        private const val ACTION_CANCEL_ALL = "com.prade.prismbrowser.action.CANCEL_DOWNLOADS"
        private const val ACTION_KEEP_ALIVE = "com.prade.prismbrowser.action.KEEP_ALIVE"

        private val pendingQueue = java.util.concurrent.ConcurrentLinkedQueue<PendingTask>()
        private val activeJobs = ConcurrentHashMap<String, Job>()
        private val activeLabels = ConcurrentHashMap<String, String>()

        private val _runtimeState = MutableStateFlow(RuntimeProgressState())
        val runtimeState: StateFlow<RuntimeProgressState> = _runtimeState.asStateFlow()

        private val _events = MutableSharedFlow<DownloadEvent>(extraBufferCapacity = 16)
        val events: SharedFlow<DownloadEvent> = _events.asSharedFlow()

        fun startExtractorDownload(
            context: Context,
            pageUrl: String,
            title: String,
            option: ExtractedFormatOption,
            userAgent: String,
            socksPort: Int?,
            customTreeUri: Uri?,
        ) {
            pendingQueue.add(
                PendingTask.Extractor(
                    pageUrl = pageUrl,
                    title = title,
                    option = option,
                    userAgent = userAgent,
                    socksPort = socksPort,
                    customTreeUri = customTreeUri,
                ),
            )
            ContextCompat.startForegroundService(
                context,
                Intent(context, PrismDownloadService::class.java).apply { action = ACTION_START },
            )
        }

        fun startMediaDownload(
            context: Context,
            media: DetectedMedia,
            userAgent: String,
            socksPort: Int?,
            destinationUri: Uri?,
            customTreeUri: Uri?,
            overridePlaylistUrl: String?,
            variantLabel: String,
        ) {
            pendingQueue.add(
                PendingTask.Media(
                    media = media,
                    userAgent = userAgent,
                    socksPort = socksPort,
                    destinationUri = destinationUri,
                    customTreeUri = customTreeUri,
                    overridePlaylistUrl = overridePlaylistUrl,
                    variantLabel = variantLabel,
                ),
            )
            ContextCompat.startForegroundService(
                context,
                Intent(context, PrismDownloadService::class.java).apply { action = ACTION_START },
            )
        }

        fun cancelExtractorDownload() {
            activeJobs[EXTRACTOR_JOB_ID]?.cancel()
            runCatching { YoutubeDL.getInstance().destroyProcessById(EXTRACTOR_PROCESS_ID) }
        }

        fun cancelMediaDownload(mediaId: String) {
            activeJobs[mediaId]?.cancel()
        }

        fun cancelAllDownloads() {
            pendingQueue.clear()
            activeJobs.keys.toList().forEach { key ->
                activeJobs[key]?.cancel()
            }
            runCatching { YoutubeDL.getInstance().destroyProcessById(EXTRACTOR_PROCESS_ID) }
        }
    }
}
