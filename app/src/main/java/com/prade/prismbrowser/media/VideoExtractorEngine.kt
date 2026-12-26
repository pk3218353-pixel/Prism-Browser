package com.prade.prismbrowser.media

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import com.prade.prismbrowser.PrismApplication
import com.prade.prismbrowser.model.DownloadItem
import com.prade.prismbrowser.model.ExtractedFormatOption
import com.prade.prismbrowser.model.ExtractedPageMedia
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Wraps youtubedl-android (yt-dlp + FFmpeg) to reliably extract and mux video/audio streams,
 * and saves output files cleanly to Downloads/PrismBrowser (or a user-granted SAF folder).
 */
object VideoExtractorEngine {

    const val DOWNLOADS_SUBFOLDER = "PrismBrowser"

    private suspend fun ensureInitialized(context: Context): String? {
        val app = context.applicationContext as? PrismApplication
        if (app?.isExtractorReady == true) return null
        repeat(15) {
            if (app?.isExtractorReady == true) return null
            if (app?.extractorInitError != null) return app.extractorInitError
            delay(150)
        }
        return runCatching {
            YoutubeDL.getInstance().init(context.applicationContext)
            FFmpeg.getInstance().init(context.applicationContext)
            null
        }.getOrElse { err ->
            err.message ?: err.javaClass.simpleName
        }
    }

    fun getExtractorVersion(context: Context): String {
        return runCatching {
            YoutubeDL.getInstance().version(context.applicationContext).orEmpty()
        }.getOrDefault("")
    }

    suspend fun extractPageMedia(
        context: Context,
        pageUrl: String,
        userAgent: String = "",
    ): Result<ExtractedPageMedia> = withContext(Dispatchers.IO) {
        runCatching {
            require(pageUrl.startsWith("http")) { "Open a webpage first." }
            val initErr = ensureInitialized(context)
            if (initErr != null) {
                error("Extractor init failed: $initErr")
            }

            val cacheDir = File(context.cacheDir, "ytdl_cache").apply { mkdirs() }
            val request = YoutubeDLRequest(pageUrl).apply {
                addOption("--no-playlist")
                addOption("--no-warnings")
                addOption("--no-check-certificates")
                addOption("--cache-dir", cacheDir.absolutePath)
                addOption("--extractor-args", "youtube:player_client=android,web")
                if (userAgent.isNotBlank()) {
                    addOption("--user-agent", userAgent)
                }
            }

            val info = YoutubeDL.getInstance().getInfo(request)
            val title = info.title?.takeIf { it.isNotBlank() } ?: "Extracted Video"
            val uploader = info.uploader.orEmpty()
            val duration = info.duration

            val options = mutableListOf<ExtractedFormatOption>()

            // Progressive single-file option first for maximum reliability without FFmpeg edge cases
            options += ExtractedFormatOption(
                id = "progressive_mp4",
                formatSelector = "best[ext=mp4]/best",
                label = "Fast MP4 (Single Stream)",
                extension = "mp4",
                isAudioOnly = false,
            )
            options += ExtractedFormatOption(
                id = "best_1080_mp4",
                formatSelector = "bestvideo[height<=1080][ext=mp4]+bestaudio[ext=m4a]/bestvideo[height<=1080]+bestaudio/best[height<=1080]/best",
                label = "Best HD (Up to 1080p MP4)",
                extension = "mp4",
                isAudioOnly = false,
            )
            options += ExtractedFormatOption(
                id = "best_720_mp4",
                formatSelector = "bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]/bestvideo[height<=720]+bestaudio/best[height<=720]/best",
                label = "Balanced (Up to 720p MP4)",
                extension = "mp4",
                isAudioOnly = false,
            )
            options += ExtractedFormatOption(
                id = "best_audio_m4a",
                formatSelector = "bestaudio[ext=m4a]/bestaudio/best",
                label = "Audio Only (M4A)",
                extension = "m4a",
                isAudioOnly = true,
            )

            val seenHeights = mutableSetOf<Int>()
            info.formats
                ?.filterNotNull()
                ?.filter { (it.height ?: 0) > 0 && !it.vcodec.equals("none", true) }
                ?.sortedByDescending { it.height ?: 0 }
                ?.forEach { fmt ->
                    val h = fmt.height ?: return@forEach
                    if (seenHeights.add(h) && seenHeights.size <= 4) {
                        val fpsLabel = if ((fmt.fps ?: 0) > 35) "${fmt.fps}fps" else ""
                        val size = fmt.fileSize.takeIf { it > 0L }
                        val fid = fmt.formatId.orEmpty()
                        val hasAudio = !fmt.acodec.isNullOrBlank() && !fmt.acodec.equals("none", true)
                        val selector = if (hasAudio) fid else "$fid+bestaudio/best"
                        options += ExtractedFormatOption(
                            id = "fmt_${fid}_$h",
                            formatSelector = selector,
                            label = "${h}p${if (fpsLabel.isNotEmpty()) " $fpsLabel" else ""} (MP4)",
                            extension = "mp4",
                            isAudioOnly = false,
                            fileSizeBytes = size,
                            directUrl = if (hasAudio) fmt.url else null,
                        )
                    }
                }

            ExtractedPageMedia(
                pageUrl = pageUrl,
                title = title,
                uploader = uploader,
                durationSec = duration,
                options = options,
            )
        }
    }

    suspend fun downloadAndMux(
        context: Context,
        pageUrl: String,
        title: String,
        option: ExtractedFormatOption,
        userAgent: String = "",
        customTreeUri: Uri? = null,
        onProgress: (Float) -> Unit,
    ): Result<DownloadItem> = withContext(Dispatchers.IO) {
        runCatching {
            val initErr = ensureInitialized(context)
            if (initErr != null) {
                error("Extractor init failed: $initErr")
            }

            val tmpDir = File(context.cacheDir, "ytdl_tmp_${System.currentTimeMillis()}").apply {
                mkdirs()
            }
            val cacheDir = File(context.cacheDir, "ytdl_cache").apply { mkdirs() }

            try {
                val safeTitle = title
                    .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                    .trim()
                    .ifBlank { "prism_video_${System.currentTimeMillis()}" }
                    .take(52)

                val primaryResult = runCatching {
                    val request = buildDownloadRequest(
                        pageUrl = pageUrl,
                        formatSelector = option.formatSelector,
                        isAudioOnly = option.isAudioOnly,
                        allowMerge = true,
                        userAgent = userAgent,
                        cacheDir = cacheDir,
                        outputTemplate = "${tmpDir.absolutePath}/$safeTitle.%(ext)s",
                    )
                    YoutubeDL.getInstance().execute(request) { progress, _, _ ->
                        if (progress >= 0f) {
                            onProgress((progress / 100f).coerceIn(0f, 1f))
                        }
                    }
                }

                if (primaryResult.isFailure) {
                    // Fallback 1: retry progressive single-file stream without FFmpeg post-processing
                    val fallbackResult = runCatching {
                        tmpDir.listFiles()?.forEach { it.delete() }
                        val fallbackSelector = if (option.isAudioOnly) "bestaudio/best" else "best[ext=mp4]/best"
                        val fallbackReq = buildDownloadRequest(
                            pageUrl = pageUrl,
                            formatSelector = fallbackSelector,
                            isAudioOnly = false,
                            allowMerge = false,
                            userAgent = userAgent,
                            cacheDir = cacheDir,
                            outputTemplate = "${tmpDir.absolutePath}/$safeTitle.%(ext)s",
                        )
                        YoutubeDL.getInstance().execute(fallbackReq) { progress, _, _ ->
                            if (progress >= 0f) {
                                onProgress((progress / 100f).coerceIn(0f, 1f))
                            }
                        }
                    }

                    if (fallbackResult.isFailure) {
                        val primaryMsg = primaryResult.exceptionOrNull()?.message.orEmpty()
                        val fallbackMsg = fallbackResult.exceptionOrNull()?.message.orEmpty()
                        error(primaryMsg.ifBlank { fallbackMsg }.ifBlank { "yt-dlp execution failed" })
                    }
                }

                val producedFile = tmpDir.listFiles()
                    ?.filter { it.isFile && it.length() > 0L && !it.name.endsWith(".part") }
                    ?.maxByOrNull { it.length() }
                    ?: error("yt-dlp finished without producing a media file.")

                val finalFileName = producedFile.name
                val mimeType = if (option.isAudioOnly || finalFileName.endsWith(".m4a")) {
                    "audio/mp4"
                } else {
                    "video/mp4"
                }

                val savedLocation = publishFileToDestination(
                    context = context,
                    sourceFile = producedFile,
                    fileName = finalFileName,
                    mimeType = mimeType,
                    customTreeUri = customTreeUri,
                )

                DownloadItem(
                    fileName = "$finalFileName ($savedLocation)",
                    url = pageUrl,
                    systemDownloadId = -1L,
                )
            } finally {
                tmpDir.deleteRecursively()
            }
        }
    }

    private fun buildDownloadRequest(
        pageUrl: String,
        formatSelector: String,
        isAudioOnly: Boolean,
        allowMerge: Boolean,
        userAgent: String,
        cacheDir: File,
        outputTemplate: String,
    ): YoutubeDLRequest {
        return YoutubeDLRequest(pageUrl).apply {
            addOption("--no-playlist")
            addOption("--no-mtime")
            addOption("--no-check-certificates")
            addOption("--no-warnings")
            addOption("--cache-dir", cacheDir.absolutePath)
            addOption("--extractor-args", "youtube:player_client=android,web")
            addOption("-f", formatSelector)
            if (allowMerge) {
                if (!isAudioOnly) {
                    addOption("--merge-output-format", "mp4")
                } else {
                    addOption("-x")
                    addOption("--audio-format", "m4a")
                }
            }
            if (userAgent.isNotBlank()) {
                addOption("--user-agent", userAgent)
            }
            addOption("-o", outputTemplate)
        }
    }

    suspend fun updateExtractor(context: Context): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val initErr = ensureInitialized(context)
            if (initErr != null) error("Extractor init failed: $initErr")
            val status = YoutubeDL.getInstance().updateYoutubeDL(
                context.applicationContext,
                YoutubeDL.UpdateChannel._STABLE,
            )
            status?.name ?: "UP_TO_DATE"
        }
    }

    fun probeUrlHeaders(
        url: String,
        pageUrl: String,
        userAgent: String,
    ): Pair<String?, Long?>? {
        if (!url.startsWith("http", true)) return null
        return runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                instanceFollowRedirects = true
                connectTimeout = 1500
                readTimeout = 1500
                if (userAgent.isNotBlank()) setRequestProperty("User-Agent", userAgent)
                if (pageUrl.startsWith("http")) setRequestProperty("Referer", pageUrl)
            }
            try {
                if (conn.responseCode !in 200..399) return null
                val contentType = conn.contentType
                val contentLength = conn.contentLengthLong.takeIf { it > 0L }
                contentType to contentLength
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    fun publishFileToDestination(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String,
        customTreeUri: Uri? = null,
    ): String {
        if (customTreeUri != null) {
            val docId = DocumentsContract.getTreeDocumentId(customTreeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(customTreeUri, docId)
            val createdUri = DocumentsContract.createDocument(
                context.contentResolver,
                parentDocUri,
                mimeType,
                fileName,
            ) ?: error("Could not create file in chosen folder (grant folder permission again)")

            context.contentResolver.openOutputStream(createdUri)?.use { out ->
                FileInputStream(sourceFile).use { input -> input.copyTo(out) }
            } ?: error("Could not write to chosen folder")
            return "Selected Folder"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relPath = "${Environment.DIRECTORY_DOWNLOADS}/$DOWNLOADS_SUBFOLDER"
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, relPath)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create MediaStore Downloads entry")
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input -> input.copyTo(out) }
            } ?: error("Could not open Downloads output stream")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return "Downloads/$DOWNLOADS_SUBFOLDER"
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                DOWNLOADS_SUBFOLDER,
            )
            if (!dir.exists()) dir.mkdirs()
            val dest = File(dir, fileName)
            FileInputStream(sourceFile).use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
            }
            return "Downloads/$DOWNLOADS_SUBFOLDER"
        }
    }
}
