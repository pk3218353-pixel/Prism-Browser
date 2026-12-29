package com.prade.prismbrowser.media

import android.content.Context
import android.net.Uri
import android.webkit.CookieManager
import com.prade.prismbrowser.model.DetectedMedia
import com.prade.prismbrowser.model.DownloadItem
import com.prade.prismbrowser.model.MediaKind
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URI
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * In-app streaming downloader for sniffed video/audio and HLS (.m3u8) streams.
 * Saves into Downloads/PrismBrowser (or a user-granted SAF folder URI).
 */
object MediaDownloader {

    fun buildSafeFileName(
        item: DetectedMedia,
        fallbackExt: String = item.extension,
        variantLabel: String = "",
    ): String {
        val rawTitle = item.title
            .ifBlank { "prism_media_${System.currentTimeMillis()}" }
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .take(48)
        val ext = fallbackExt.ifBlank { "mp4" }.lowercase()
        val rawQuality = variantLabel.ifBlank { item.quality }
        val qualitySuffix = if (rawQuality.isNotBlank()) "_${rawQuality.replace(" ", "_")}" else ""
        return "${rawTitle}${qualitySuffix}.$ext"
    }

    suspend fun downloadDirectStream(
        context: Context,
        item: DetectedMedia,
        userAgent: String,
        socksProxyPort: Int? = null,
        destinationUri: Uri? = null,
        customTreeUri: Uri? = null,
        onProgress: (Float) -> Unit = {},
    ): Result<DownloadItem> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = buildSafeFileName(item)
            val tmpFile = File(context.cacheDir, "dl_${System.currentTimeMillis()}.${item.extension.ifBlank { "mp4" }}")
            try {
                val primaryConn = openWithRedirects(
                    targetUrl = item.downloadUrl,
                    referer = item.pageUrl,
                    userAgent = userAgent,
                    socksProxyPort = socksProxyPort,
                )
                val conn = if (primaryConn.responseCode in listOf(403, 416) && item.url != item.downloadUrl) {
                    primaryConn.disconnect()
                    openWithRedirects(
                        targetUrl = item.url,
                        referer = item.pageUrl,
                        userAgent = userAgent,
                        socksProxyPort = socksProxyPort,
                    )
                } else {
                    primaryConn
                }

                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        error("Server returned HTTP $code")
                    }
                    val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: item.sizeBytes ?: -1L
                    var downloaded = 0L
                    val buf = ByteArray(16 * 1024)

                    conn.inputStream.use { input ->
                        FileOutputStream(tmpFile).use { out ->
                            while (true) {
                                coroutineContext.ensureActive()
                                val read = input.read(buf)
                                if (read <= 0) break
                                out.write(buf, 0, read)
                                downloaded += read
                                if (totalBytes > 0L) {
                                    onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                                }
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }

                if (!tmpFile.exists() || tmpFile.length() == 0L) {
                    error("Downloaded file was empty")
                }

                val fileSizeBytes = tmpFile.length()
                val mime = item.contentType.ifBlank {
                    if (item.kind == MediaKind.AUDIO) "audio/mp4" else "video/mp4"
                }
                val savedUri = if (destinationUri != null) {
                    context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                        tmpFile.inputStream().use { input -> input.copyTo(out) }
                    } ?: error("Could not write to chosen file")
                    destinationUri.toString()
                } else {
                    VideoExtractorEngine.publishFileToDestinationWithUri(
                        context = context,
                        sourceFile = tmpFile,
                        fileName = fileName,
                        mimeType = mime,
                        customTreeUri = customTreeUri,
                    ).contentUri
                }

                DownloadItem(
                    fileName = fileName,
                    url = item.downloadUrl,
                    systemDownloadId = -1L,
                    localUri = savedUri,
                    mimeType = mime,
                    sizeBytes = fileSizeBytes,
                )
            } finally {
                tmpFile.delete()
            }
        }
    }

    suspend fun fetchPlaylistText(
        url: String,
        referer: String,
        userAgent: String,
        socksProxyPort: Int? = null,
    ): String? = withContext(Dispatchers.IO) {
        runCatching { fetchText(url, referer, userAgent, socksProxyPort) }.getOrNull()
    }

    suspend fun downloadHlsStream(
        context: Context,
        item: DetectedMedia,
        userAgent: String,
        socksProxyPort: Int? = null,
        customTreeUri: Uri? = null,
        overridePlaylistUrl: String? = null,
        variantLabel: String = "",
        onProgress: (Float) -> Unit = {},
    ): Result<DownloadItem> = withContext(Dispatchers.IO) {
        runCatching {
            val mediaPlaylistUrl: String
            val mediaText: String
            if (!overridePlaylistUrl.isNullOrBlank()) {
                mediaPlaylistUrl = overridePlaylistUrl
                mediaText = fetchText(mediaPlaylistUrl, item.pageUrl, userAgent, socksProxyPort)
            } else {
                val playlistText = fetchText(item.downloadUrl, item.pageUrl, userAgent, socksProxyPort)
                mediaPlaylistUrl = resolveHighestVariantPlaylist(playlistText, item.downloadUrl)
                mediaText = if (mediaPlaylistUrl == item.downloadUrl) {
                    playlistText
                } else {
                    fetchText(mediaPlaylistUrl, item.pageUrl, userAgent, socksProxyPort)
                }
            }

            if (mediaText.contains("#EXT-X-KEY", ignoreCase = true) &&
                !mediaText.contains("METHOD=NONE", ignoreCase = true)
            ) {
                error("Encrypted HLS streams cannot be saved directly.")
            }

            val segmentUrls = parseSegmentUrls(mediaText, mediaPlaylistUrl)
            if (segmentUrls.isEmpty()) {
                error("No downloadable segments found in HLS playlist.")
            }

            val fileName = buildSafeFileName(item, fallbackExt = "ts", variantLabel = variantLabel)
            val tmpFile = File(context.cacheDir, "hls_${System.currentTimeMillis()}.ts")
            try {
                FileOutputStream(tmpFile).use { out ->
                    val buffer = ByteArray(16 * 1024)
                    segmentUrls.forEachIndexed { idx, segUrl ->
                        coroutineContext.ensureActive()
                        val conn = openWithRedirects(segUrl, item.pageUrl, userAgent, socksProxyPort)
                        try {
                            if (conn.responseCode in 200..299) {
                                conn.inputStream.use { input ->
                                    while (true) {
                                        coroutineContext.ensureActive()
                                        val read = input.read(buffer)
                                        if (read <= 0) break
                                        out.write(buffer, 0, read)
                                    }
                                }
                            }
                        } finally {
                            conn.disconnect()
                        }
                        onProgress(((idx + 1).toFloat() / segmentUrls.size.toFloat()).coerceIn(0f, 1f))
                    }
                }
                if (!tmpFile.exists() || tmpFile.length() == 0L) {
                    error("HLS download produced empty file")
                }
                val fileSizeBytes = tmpFile.length()
                val published = VideoExtractorEngine.publishFileToDestinationWithUri(
                    context = context,
                    sourceFile = tmpFile,
                    fileName = fileName,
                    mimeType = "video/mp2t",
                    customTreeUri = customTreeUri,
                )
                DownloadItem(
                    fileName = fileName,
                    url = item.downloadUrl,
                    systemDownloadId = -1L,
                    localUri = published.contentUri,
                    mimeType = "video/mp2t",
                    sizeBytes = fileSizeBytes,
                )
            } finally {
                tmpFile.delete()
            }
        }
    }

    private fun openWithRedirects(
        targetUrl: String,
        referer: String,
        userAgent: String,
        socksProxyPort: Int?,
        maxRedirects: Int = 5,
    ): HttpURLConnection {
        var current = targetUrl
        repeat(maxRedirects) {
            val conn = openConfiguredConnection(current, referer, userAgent, socksProxyPort)
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) error("Redirect without Location")
                current = resolveRelativeUrl(current, loc)
            } else {
                return conn
            }
        }
        return openConfiguredConnection(current, referer, userAgent, socksProxyPort)
    }

    private fun resolveHighestVariantPlaylist(
        playlistText: String,
        baseUrl: String,
    ): String {
        if (!playlistText.contains("#EXT-X-STREAM-INF", ignoreCase = true)) {
            return baseUrl
        }
        val lines = playlistText.lines().map { it.trim() }
        var bestBandwidth = -1L
        var bestUrl = baseUrl
        for (i in lines.indices) {
            val line = lines[i]
            if (line.startsWith("#EXT-X-STREAM-INF", ignoreCase = true)) {
                val bw = Regex("BANDWIDTH=(\\d+)").find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                val nextLine = lines.drop(i + 1).firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
                if (nextLine != null && bw >= bestBandwidth) {
                    bestBandwidth = bw
                    bestUrl = resolveRelativeUrl(baseUrl, nextLine)
                }
            }
        }
        return bestUrl
    }

    private fun parseSegmentUrls(playlistText: String, baseUrl: String): List<String> {
        return playlistText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { resolveRelativeUrl(baseUrl, it) }
    }

    private fun resolveRelativeUrl(base: String, target: String): String {
        return runCatching { URI(base).resolve(target).toString() }.getOrDefault(target)
    }

    private fun fetchText(
        url: String,
        referer: String,
        userAgent: String,
        socksProxyPort: Int?,
    ): String {
        val conn = openWithRedirects(url, referer, userAgent, socksProxyPort)
        return try {
            if (conn.responseCode !in 200..299) {
                error("HTTP ${conn.responseCode}")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun openConfiguredConnection(
        url: String,
        referer: String,
        userAgent: String,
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
            instanceFollowRedirects = false
            connectTimeout = 8000
            readTimeout = 15000
            setRequestProperty("Accept", "*/*")
            if (userAgent.isNotBlank()) setRequestProperty("User-Agent", userAgent)
            if (referer.startsWith("http")) {
                setRequestProperty("Referer", referer)
                runCatching {
                    val u = URI(referer)
                    setRequestProperty("Origin", "${u.scheme}://${u.authority}")
                }
            }
            val cookies = CookieManager.getInstance().getCookie(url)
            if (!cookies.isNullOrBlank()) setRequestProperty("Cookie", cookies)
        }
    }

    fun isDownloadableDirectly(item: DetectedMedia): Boolean =
        item.kind == MediaKind.VIDEO || item.kind == MediaKind.AUDIO || item.kind == MediaKind.HLS
}
