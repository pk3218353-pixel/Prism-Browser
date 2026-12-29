package com.prade.prismbrowser.media

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.webkit.CookieManager
import com.prade.prismbrowser.PrismApplication
import com.prade.prismbrowser.model.DownloadItem
import com.prade.prismbrowser.model.ExtractedFormatOption
import com.prade.prismbrowser.model.ExtractedPageMedia
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.mapper.VideoFormat
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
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
            android.util.Log.e("VideoExtractorEngine", "Extractor init failed", err)
            val causeMsg = err.cause?.let { "${it.javaClass.simpleName}: ${it.message}" }
            causeMsg ?: err.message ?: err.javaClass.simpleName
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
                if (userAgent.isNotBlank() && !isYouTubeUrl(pageUrl)) {
                    addOption("--user-agent", userAgent)
                }
            }

            val info = YoutubeDL.getInstance().getInfo(request)
            val title = info.title?.takeIf { it.isNotBlank() } ?: "Extracted Video"
            val uploader = info.uploader.orEmpty()
            val duration = info.duration.coerceAtLeast(0)

            val allFormats = info.formats?.filterNotNull().orEmpty()
            val bestAudio = allFormats
                .filter { !it.acodec.isNullOrBlank() && !it.acodec.equals("none", true) && (it.vcodec.isNullOrBlank() || it.vcodec.equals("none", true)) }
                .maxWithOrNull(
                    compareBy<VideoFormat> { it.ext.equals("m4a", true) }
                        .thenBy { it.abr }
                        .thenBy { it.tbr },
                )
            val (bestAudioBytes, bestAudioApprox) = bestAudio?.let {
                estimateFormatSize(it, duration)
            } ?: (null to true)

            val videoFormats = allFormats.filter {
                it.height > 0 && !it.vcodec.isNullOrBlank() && !it.vcodec.equals("none", true)
            }

            // Pick the best format per (height, highFps) tier so every resolution (2160p..144p) shows once with accurate size
            val bestByTier = linkedMapOf<Pair<Int, Boolean>, VideoFormat>()
            videoFormats
                .sortedWith(
                    compareByDescending<VideoFormat> { it.height }
                        .thenByDescending { it.fps > 35 }
                        .thenByDescending { it.ext.equals("mp4", true) }
                        .thenByDescending { !it.acodec.isNullOrBlank() && !it.acodec.equals("none", true) }
                        .thenByDescending { it.fileSize > 0L || it.fileSizeApproximate > 0L }
                        .thenByDescending { it.tbr },
                )
                .forEach { fmt ->
                    val tierKey = fmt.height to (fmt.fps > 35)
                    bestByTier.putIfAbsent(tierKey, fmt)
                }

            val options = mutableListOf<ExtractedFormatOption>()

            bestByTier.values.forEach { fmt ->
                val h = fmt.height
                val highFps = fmt.fps > 35
                val fpsLabel = if (highFps) "${fmt.fps}fps" else ""
                val fid = fmt.formatId.orEmpty().ifBlank { "${h}p" }
                val hasAudio = !fmt.acodec.isNullOrBlank() && !fmt.acodec.equals("none", true)
                val selector = if (hasAudio) fid else "$fid+bestaudio[ext=m4a]/$fid+bestaudio/best"
                val (vBytes, vApprox) = estimateFormatSize(fmt, duration)
                val totalBytes = when {
                    vBytes != null && hasAudio -> vBytes
                    vBytes != null && bestAudioBytes != null -> vBytes + bestAudioBytes
                    vBytes != null -> vBytes
                    else -> null
                }
                val isApprox = vApprox || (!hasAudio && bestAudioApprox)
                val extLabel = fmt.ext?.uppercase()?.ifBlank { "MP4" } ?: "MP4"
                val detail = if (hasAudio) "$extLabel • Video + Audio" else "MP4 • Merged (Video+Audio)"
                options += ExtractedFormatOption(
                    id = "fmt_${fid}_$h",
                    formatSelector = selector,
                    label = "${h}p${if (fpsLabel.isNotEmpty()) " $fpsLabel" else ""}",
                    extension = "mp4",
                    isAudioOnly = false,
                    fileSizeBytes = totalBytes,
                    isApproximateSize = isApprox,
                    detail = detail,
                    directUrl = if (hasAudio) fmt.url else null,
                )
            }

            if (options.isEmpty() && !info.url.isNullOrBlank()) {
                val singleSize = info.fileSize.takeIf { it > 0L }
                    ?: info.fileSizeApproximate.takeIf { it > 0L }
                val singleApprox = info.fileSize <= 0L && info.fileSizeApproximate > 0L
                val hLabel = if (info.height > 0) "${info.height}p" else "Default"
                val extLabel = info.ext?.uppercase()?.ifBlank { "MP4" } ?: "MP4"
                options += ExtractedFormatOption(
                    id = "single_${info.formatId ?: "best"}",
                    formatSelector = info.formatId?.takeIf { it.isNotBlank() } ?: "best[ext=mp4]/best",
                    label = hLabel,
                    extension = info.ext?.takeIf { it.isNotBlank() } ?: "mp4",
                    isAudioOnly = false,
                    fileSizeBytes = singleSize,
                    isApproximateSize = singleApprox,
                    detail = "$extLabel • Direct Stream",
                    directUrl = info.url,
                )
            }

            // Ensure convenient presets exist with calculated expected sizes if not already listed
            val best1080 = bestByTier.values.firstOrNull { it.height <= 1080 }
            if (options.none { it.label.startsWith("1080p") } && best1080 == null && options.isEmpty()) {
                options += ExtractedFormatOption(
                    id = "best_1080_mp4",
                    formatSelector = "bestvideo[height<=1080][ext=mp4]+bestaudio[ext=m4a]/bestvideo[height<=1080]+bestaudio/best[height<=1080]/best",
                    label = "Best HD (<=1080p)",
                    extension = "mp4",
                    isAudioOnly = false,
                    detail = "MP4 • Auto-select",
                )
            }
            val bestProgressive = allFormats
                .filter { !it.vcodec.isNullOrBlank() && !it.vcodec.equals("none", true) && !it.acodec.isNullOrBlank() && !it.acodec.equals("none", true) }
                .maxByOrNull { it.height }
            if (bestProgressive != null) {
                val (pBytes, pApprox) = estimateFormatSize(bestProgressive, duration)
                val pLabel = if (bestProgressive.height > 0) "Fast ${bestProgressive.height}p" else "Fast MP4"
                val fid = bestProgressive.formatId?.takeIf { it.isNotBlank() } ?: "best[ext=mp4]/best"
                if (options.none { it.formatSelector == fid }) {
                    options += ExtractedFormatOption(
                        id = "progressive_mp4",
                        formatSelector = fid,
                        label = pLabel,
                        extension = "mp4",
                        isAudioOnly = false,
                        fileSizeBytes = pBytes,
                        isApproximateSize = pApprox,
                        detail = "MP4 • Single Stream (No Mux)",
                        directUrl = bestProgressive.url,
                    )
                }
            }

            // Always include Audio Only (M4A) with expected size when audio stream exists
            val audioBitrateLabel = bestAudio?.abr?.takeIf { it > 0 }?.let { " • ${it}kbps" }.orEmpty()
            options += ExtractedFormatOption(
                id = "best_audio_m4a",
                formatSelector = bestAudio?.formatId?.takeIf { it.isNotBlank() } ?: "bestaudio[ext=m4a]/bestaudio/best",
                label = "Audio Only",
                extension = "m4a",
                isAudioOnly = true,
                fileSizeBytes = bestAudioBytes,
                isApproximateSize = bestAudioApprox,
                detail = "M4A Audio$audioBitrateLabel",
                directUrl = bestAudio?.url,
            )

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
        processId: String? = null,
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

                val qualityTag = option.label.replace(Regex("[^a-zA-Z0-9]+"), "_").trim('_')
                val outputBase = if (qualityTag.isNotBlank()) "${safeTitle}_$qualityTag" else safeTitle

                val pid = processId ?: "prism_ytdl_${System.currentTimeMillis()}"
                val primaryResult = runCatching {
                    val request = buildDownloadRequest(
                        pageUrl = pageUrl,
                        formatSelector = option.formatSelector,
                        isAudioOnly = option.isAudioOnly,
                        allowMerge = true,
                        userAgent = userAgent,
                        cacheDir = cacheDir,
                        outputTemplate = "${tmpDir.absolutePath}/$outputBase.%(ext)s",
                    )
                    YoutubeDL.getInstance().execute(request, pid) { progress, _, _ ->
                        if (progress >= 0f) {
                            onProgress((progress / 100f).coerceIn(0f, 1f))
                        }
                    }
                }

                if (primaryResult.isFailure) {
                    val primaryErr = primaryResult.exceptionOrNull()
                    if (primaryErr is YoutubeDL.CanceledException ||
                        primaryErr is kotlinx.coroutines.CancellationException ||
                        primaryErr?.message?.contains("canceled", ignoreCase = true) == true
                    ) {
                        throw kotlinx.coroutines.CancellationException("Download cancelled")
                    }
                    // Fallback: retry without custom UA / relaxed container before dropping to progressive best
                    val fallbackResult = runCatching {
                        tmpDir.listFiles()?.forEach { it.delete() }
                        val fallbackSelector = if (option.isAudioOnly) {
                            "bestaudio/best"
                        } else {
                            "${option.formatSelector}/best[ext=mp4]/best"
                        }
                        val fallbackReq = buildDownloadRequest(
                            pageUrl = pageUrl,
                            formatSelector = fallbackSelector,
                            isAudioOnly = option.isAudioOnly,
                            allowMerge = !option.isAudioOnly,
                            userAgent = "",
                            cacheDir = cacheDir,
                            outputTemplate = "${tmpDir.absolutePath}/$outputBase.%(ext)s",
                        )
                        YoutubeDL.getInstance().execute(fallbackReq, pid) { progress, _, _ ->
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
                val fileSizeBytes = producedFile.length()
                val mimeType = if (option.isAudioOnly || finalFileName.endsWith(".m4a")) {
                    "audio/mp4"
                } else {
                    "video/mp4"
                }

                val published = publishFileToDestinationWithUri(
                    context = context,
                    sourceFile = producedFile,
                    fileName = finalFileName,
                    mimeType = mimeType,
                    customTreeUri = customTreeUri,
                )

                DownloadItem(
                    fileName = finalFileName,
                    url = pageUrl,
                    systemDownloadId = -1L,
                    localUri = published.contentUri,
                    mimeType = mimeType,
                    sizeBytes = fileSizeBytes,
                )
            } finally {
                tmpDir.deleteRecursively()
            }
        }
    }

    private fun isYouTubeUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("://youtube.com/") ||
            lower.contains(".youtube.com/") ||
            lower.contains("://youtu.be/") ||
            lower.contains("://music.youtube.com/")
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
            addOption("-f", formatSelector)
            if (allowMerge) {
                if (!isAudioOnly) {
                    addOption("--merge-output-format", "mp4")
                } else {
                    addOption("-x")
                    addOption("--audio-format", "m4a")
                }
            }
            if (userAgent.isNotBlank() && !isYouTubeUrl(pageUrl)) {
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

    private fun estimateFormatSize(fmt: VideoFormat, durationSec: Int): Pair<Long?, Boolean> {
        if (fmt.fileSize > 0L) return fmt.fileSize to false
        if (fmt.fileSizeApproximate > 0L) return fmt.fileSizeApproximate to true
        val kbps = fmt.tbr.takeIf { it > 0 } ?: fmt.abr.takeIf { it > 0 } ?: 0
        if (kbps > 0 && durationSec > 0) {
            return ((kbps.toLong() * durationSec.toLong() * 1000L) / 8L) to true
        }
        return null to true
    }

    fun probeUrlHeaders(
        url: String,
        pageUrl: String,
        userAgent: String,
        socksProxyPort: Int? = null,
    ): Pair<String?, Long?>? {
        if (!url.startsWith("http", true)) return null
        val cookies = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
        val headResult = runCatching {
            val conn = openProbeConnection(url, "HEAD", pageUrl, userAgent, cookies, socksProxyPort)
            try {
                if (conn.responseCode !in 200..399) return@runCatching null
                val ct = conn.contentType
                val len = conn.contentLengthLong.takeIf { it > 0L }
                ct to len
            } finally {
                conn.disconnect()
            }
        }.getOrNull()

        if (headResult?.second != null) return headResult

        // Fallback: byte-range GET 0-0 to extract exact Content-Range total size on CDNs where HEAD omits it
        return runCatching {
            val conn = openProbeConnection(url, "GET", pageUrl, userAgent, cookies, socksProxyPort).apply {
                setRequestProperty("Range", "bytes=0-0")
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching headResult
                val ct = conn.contentType ?: headResult?.first
                val contentRange = conn.getHeaderField("Content-Range")
                val totalFromRange = contentRange?.substringAfter('/')?.trim()?.toLongOrNull()
                    ?.takeIf { it > 0L }
                val len = totalFromRange ?: conn.contentLengthLong.takeIf { it > 0L } ?: headResult?.second
                ct to len
            } finally {
                conn.disconnect()
            }
        }.getOrNull() ?: headResult
    }

    private fun openProbeConnection(
        url: String,
        method: String,
        pageUrl: String,
        userAgent: String,
        cookies: String?,
        socksProxyPort: Int?,
    ): HttpURLConnection {
        val parsed = URL(url)
        val conn = if (socksProxyPort != null && socksProxyPort > 0) {
            val proxy = Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", socksProxyPort))
            parsed.openConnection(proxy) as HttpURLConnection
        } else {
            parsed.openConnection() as HttpURLConnection
        }
        return conn.apply {
            requestMethod = method
            instanceFollowRedirects = true
            connectTimeout = 2500
            readTimeout = 2500
            if (userAgent.isNotBlank()) setRequestProperty("User-Agent", userAgent)
            if (pageUrl.startsWith("http")) setRequestProperty("Referer", pageUrl)
            if (!cookies.isNullOrBlank()) setRequestProperty("Cookie", cookies)
        }
    }

    data class PublishedDestination(
        val locationLabel: String,
        val contentUri: String,
    )

    fun publishFileToDestination(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String,
        customTreeUri: Uri? = null,
    ): String = publishFileToDestinationWithUri(context, sourceFile, fileName, mimeType, customTreeUri).locationLabel

    fun publishFileToDestinationWithUri(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String,
        customTreeUri: Uri? = null,
    ): PublishedDestination {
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
            return PublishedDestination("Selected Folder", createdUri.toString())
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
            return PublishedDestination("Downloads/$DOWNLOADS_SUBFOLDER", uri.toString())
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
            return PublishedDestination("Downloads/$DOWNLOADS_SUBFOLDER", Uri.fromFile(dest).toString())
        }
    }
}
