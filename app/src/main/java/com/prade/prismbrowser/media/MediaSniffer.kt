package com.prade.prismbrowser.media

import com.prade.prismbrowser.model.DetectedMedia
import com.prade.prismbrowser.model.MediaKind
import com.prade.prismbrowser.model.MediaVariant
import com.prade.prismbrowser.model.TrackRole
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Native Kotlin port of the video-sniffer-extension detection & deduplication engine.
 * Classifies direct video/audio streams, HLS (.m3u8), DASH (.mpd), and deduplicates
 * chunked adaptive CDN requests (e.g. /videoplayback?range=...).
 */
object MediaSniffer {

    private data class ItagMeta(val quality: String, val role: TrackRole)
    private data class MimeEntry(
        val prefix: String,
        val kind: MediaKind,
        val label: String,
        val ext: String,
    )

    private val VIDEO_EXTENSIONS = mapOf(
        "mp4" to "MP4",
        "m4v" to "M4V",
        "webm" to "WEBM",
        "mov" to "MOV",
        "mkv" to "MKV",
        "avi" to "AVI",
        "flv" to "FLV",
        "ogv" to "OGV",
        "3gp" to "3GP",
    )

    private val AUDIO_EXTENSIONS = mapOf(
        "mp3" to "MP3",
        "m4a" to "M4A",
        "aac" to "AAC",
        "ogg" to "OGG",
        "opus" to "OPUS",
        "wav" to "WAV",
        "flac" to "FLAC",
    )

    private val MIME_ENTRIES = listOf(
        MimeEntry("application/vnd.apple.mpegurl", MediaKind.HLS, "HLS", "m3u8"),
        MimeEntry("application/x-mpegurl", MediaKind.HLS, "HLS", "m3u8"),
        MimeEntry("audio/mpegurl", MediaKind.HLS, "HLS", "m3u8"),
        MimeEntry("application/dash+xml", MediaKind.DASH, "DASH", "mpd"),
        MimeEntry("video/mp4", MediaKind.VIDEO, "MP4", "mp4"),
        MimeEntry("video/webm", MediaKind.VIDEO, "WEBM", "webm"),
        MimeEntry("video/quicktime", MediaKind.VIDEO, "MOV", "mov"),
        MimeEntry("video/x-matroska", MediaKind.VIDEO, "MKV", "mkv"),
        MimeEntry("video/ogg", MediaKind.VIDEO, "OGV", "ogv"),
        MimeEntry("video/x-flv", MediaKind.VIDEO, "FLV", "flv"),
        MimeEntry("video/x-msvideo", MediaKind.VIDEO, "AVI", "avi"),
        MimeEntry("video/3gpp", MediaKind.VIDEO, "3GP", "3gp"),
        MimeEntry("audio/mpeg", MediaKind.AUDIO, "MP3", "mp3"),
        MimeEntry("audio/mp4", MediaKind.AUDIO, "M4A", "m4a"),
        MimeEntry("audio/aac", MediaKind.AUDIO, "AAC", "aac"),
        MimeEntry("audio/webm", MediaKind.AUDIO, "WEBM", "webm"),
        MimeEntry("audio/ogg", MediaKind.AUDIO, "OGG", "ogg"),
        MimeEntry("audio/wav", MediaKind.AUDIO, "WAV", "wav"),
        MimeEntry("audio/flac", MediaKind.AUDIO, "FLAC", "flac"),
    )

    private val YT_ITAG_INFO = mapOf(
        "18" to ItagMeta("360p", TrackRole.MUXED),
        "22" to ItagMeta("720p", TrackRole.MUXED),
        "37" to ItagMeta("1080p", TrackRole.MUXED),
        "133" to ItagMeta("240p", TrackRole.VIDEO_ONLY),
        "134" to ItagMeta("360p", TrackRole.VIDEO_ONLY),
        "135" to ItagMeta("480p", TrackRole.VIDEO_ONLY),
        "136" to ItagMeta("720p", TrackRole.VIDEO_ONLY),
        "137" to ItagMeta("1080p", TrackRole.VIDEO_ONLY),
        "298" to ItagMeta("720p60", TrackRole.VIDEO_ONLY),
        "299" to ItagMeta("1080p60", TrackRole.VIDEO_ONLY),
        "264" to ItagMeta("1440p", TrackRole.VIDEO_ONLY),
        "266" to ItagMeta("2160p", TrackRole.VIDEO_ONLY),
        "160" to ItagMeta("144p", TrackRole.VIDEO_ONLY),
        "278" to ItagMeta("144p", TrackRole.VIDEO_ONLY),
        "242" to ItagMeta("240p", TrackRole.VIDEO_ONLY),
        "243" to ItagMeta("360p", TrackRole.VIDEO_ONLY),
        "244" to ItagMeta("480p", TrackRole.VIDEO_ONLY),
        "247" to ItagMeta("720p", TrackRole.VIDEO_ONLY),
        "248" to ItagMeta("1080p", TrackRole.VIDEO_ONLY),
        "271" to ItagMeta("1440p", TrackRole.VIDEO_ONLY),
        "313" to ItagMeta("2160p", TrackRole.VIDEO_ONLY),
        "302" to ItagMeta("720p60", TrackRole.VIDEO_ONLY),
        "303" to ItagMeta("1080p60", TrackRole.VIDEO_ONLY),
        "308" to ItagMeta("1440p60", TrackRole.VIDEO_ONLY),
        "315" to ItagMeta("2160p60", TrackRole.VIDEO_ONLY),
        "394" to ItagMeta("144p AV1", TrackRole.VIDEO_ONLY),
        "395" to ItagMeta("240p AV1", TrackRole.VIDEO_ONLY),
        "396" to ItagMeta("360p AV1", TrackRole.VIDEO_ONLY),
        "397" to ItagMeta("480p AV1", TrackRole.VIDEO_ONLY),
        "398" to ItagMeta("720p AV1", TrackRole.VIDEO_ONLY),
        "399" to ItagMeta("1080p AV1", TrackRole.VIDEO_ONLY),
        "400" to ItagMeta("1440p AV1", TrackRole.VIDEO_ONLY),
        "401" to ItagMeta("2160p AV1", TrackRole.VIDEO_ONLY),
        "139" to ItagMeta("48k AAC", TrackRole.AUDIO),
        "140" to ItagMeta("128k AAC", TrackRole.AUDIO),
        "141" to ItagMeta("256k AAC", TrackRole.AUDIO),
        "249" to ItagMeta("50k Opus", TrackRole.AUDIO),
        "250" to ItagMeta("70k Opus", TrackRole.AUDIO),
        "251" to ItagMeta("160k Opus", TrackRole.AUDIO),
    )

    private val SEGMENT_PATH_REGEX = Regex("/(seg|chunk|frag|segment|part)[-_]?\\d+", RegexOption.IGNORE_CASE)
    private val AUDIO_FILENAME_REGEX = Regex("^(?:dash[_-])?audio(?:[_-]?\\d+k?)?\\.(?:mp4|m4a|webm)$", RegexOption.IGNORE_CASE)
    private val CHUNK_STRIP_PARAMS = setOf("range", "rn", "rbuf", "bytestart", "byteend", "sq")
    private val DL_STRIP_PARAMS = setOf("rn", "rbuf", "bytestart", "byteend", "sq")

    data class StreamAnalysis(
        val dedupKey: String,
        val downloadUrl: String,
        val isChunkedRange: Boolean,
        val isVideoPlayback: Boolean,
        val clen: Long?,
        val quality: String,
        val trackRoleHint: TrackRole?,
        val mimeHint: String,
    )

    fun analyzeStreamUrl(rawUrl: String): StreamAnalysis {
        val uri = runCatching { URI(rawUrl) }.getOrNull()
            ?: return StreamAnalysis(rawUrl, rawUrl, false, false, null, "", null, "")

        val queryPairs = parseQueryPairs(uri.rawQuery)
        val paramsMap = queryPairs.associate { it.first to it.second }
        val isVideoPlayback = (uri.path ?: "").contains("/videoplayback")
        val hasRangeParam = paramsMap.containsKey("range") ||
            paramsMap.containsKey("bytestart") ||
            paramsMap.containsKey("byteend")

        val clen = paramsMap["clen"]?.toLongOrNull()?.takeIf { it > 0 }
        val itag = paramsMap["itag"].orEmpty()
        val ytMeta = YT_ITAG_INFO[itag]
        val mimeHint = paramsMap["mime"]?.let {
            runCatching { URLDecoder.decode(it, StandardCharsets.UTF_8.name()) }.getOrDefault(it)
        }?.lowercase().orEmpty()

        var dedupUrl = rawUrl
        var downloadUrl = rawUrl
        var isChunkedRange = false

        if (isVideoPlayback || hasRangeParam) {
            isChunkedRange = hasRangeParam
            dedupUrl = rebuildUrlWithQuery(uri, queryPairs.filterNot { it.first in CHUNK_STRIP_PARAMS })

            val filteredForDownload = queryPairs.filterNot {
                it.first in DL_STRIP_PARAMS || it.first == "range" || it.first == "ratebypass"
            }.toMutableList()
            if (isVideoPlayback) {
                val rangeVal = if (clen != null) "0-${clen - 1}" else "0-"
                filteredForDownload += ("range" to rangeVal)
                filteredForDownload += ("ratebypass" to "yes")
            }
            downloadUrl = rebuildUrlWithQuery(uri, filteredForDownload)
        }

        val roleHint = ytMeta?.role ?: if (isVideoPlayback && mimeHint.startsWith("video/")) {
            TrackRole.VIDEO_ONLY
        } else {
            null
        }

        return StreamAnalysis(
            dedupKey = dedupUrl,
            downloadUrl = downloadUrl,
            isChunkedRange = isChunkedRange,
            isVideoPlayback = isVideoPlayback,
            clen = clen,
            quality = ytMeta?.quality.orEmpty(),
            trackRoleHint = roleHint,
            mimeHint = mimeHint,
        )
    }

    fun classify(
        rawUrl: String,
        contentTypeHeader: String? = null,
        contentLengthBytes: Long? = null,
        source: String = "network",
        pageUrl: String = "",
        title: String = "",
        durationSec: Int = 0,
        qualityHint: String = "",
    ): DetectedMedia? {
        if (!rawUrl.startsWith("http://", true) && !rawUrl.startsWith("https://", true)) {
            return null
        }

        val contentType = contentTypeHeader?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        val ext = extractExtension(rawUrl)

        if (isLikelyStreamSegment(rawUrl, ext, contentType)) {
            return null
        }

        val analyzed = analyzeStreamUrl(rawUrl)
        val fullSize = analyzed.clen ?: contentLengthBytes?.takeIf { it > 0 }
        val effectiveMime = contentType.ifEmpty { analyzed.mimeHint }
        val audioUrlHint = isLikelyAudioOnlyUrl(rawUrl)
        val resolvedQuality = analyzed.quality.ifBlank { qualityHint }
        val safeDuration = durationSec.coerceAtLeast(0)

        if (ext == "m3u8") {
            return DetectedMedia(
                dedupKey = analyzed.dedupKey,
                url = analyzed.downloadUrl,
                downloadUrl = analyzed.downloadUrl,
                kind = MediaKind.HLS,
                formatLabel = "HLS",
                extension = "m3u8",
                sizeBytes = fullSize,
                contentType = effectiveMime,
                source = source,
                title = title,
                quality = resolvedQuality,
                durationSec = safeDuration,
                trackRole = TrackRole.MANIFEST,
                isChunkedRange = analyzed.isChunkedRange,
                pageUrl = pageUrl,
            )
        }

        if (ext == "mpd") {
            return DetectedMedia(
                dedupKey = analyzed.dedupKey,
                url = analyzed.downloadUrl,
                downloadUrl = analyzed.downloadUrl,
                kind = MediaKind.DASH,
                formatLabel = "DASH",
                extension = "mpd",
                sizeBytes = fullSize,
                contentType = effectiveMime,
                source = source,
                title = title,
                quality = resolvedQuality,
                durationSec = safeDuration,
                trackRole = TrackRole.MANIFEST,
                isChunkedRange = analyzed.isChunkedRange,
                pageUrl = pageUrl,
            )
        }

        for (entry in MIME_ENTRIES) {
            if (effectiveMime == entry.prefix || effectiveMime.startsWith(entry.prefix)) {
                val resolvedKind = if (entry.kind == MediaKind.VIDEO && audioUrlHint) {
                    MediaKind.AUDIO
                } else {
                    entry.kind
                }
                val minSize = if (resolvedKind == MediaKind.AUDIO) 4096L else 15360L
                if ((resolvedKind == MediaKind.VIDEO || resolvedKind == MediaKind.AUDIO) &&
                    fullSize != null && fullSize < minSize
                ) {
                    return null
                }
                val trackRole = if (resolvedKind == MediaKind.AUDIO) {
                    TrackRole.AUDIO
                } else if (resolvedKind == MediaKind.HLS || resolvedKind == MediaKind.DASH) {
                    TrackRole.MANIFEST
                } else {
                    analyzed.trackRoleHint ?: TrackRole.MUXED
                }
                val label = if (resolvedKind == MediaKind.AUDIO && entry.kind == MediaKind.VIDEO) {
                    if (ext == "webm") "WEBM" else "M4A"
                } else {
                    entry.label
                }
                val finalExt = ext.ifEmpty {
                    if (resolvedKind == MediaKind.AUDIO && entry.kind == MediaKind.VIDEO) "m4a" else entry.ext
                }
                return DetectedMedia(
                    dedupKey = analyzed.dedupKey,
                    url = analyzed.downloadUrl,
                    downloadUrl = analyzed.downloadUrl,
                    kind = resolvedKind,
                    formatLabel = label,
                    extension = finalExt,
                    sizeBytes = fullSize,
                    contentType = effectiveMime,
                    source = source,
                    title = title,
                    quality = resolvedQuality,
                    durationSec = safeDuration,
                    trackRole = trackRole,
                    isChunkedRange = analyzed.isChunkedRange,
                    pageUrl = pageUrl,
                )
            }
        }

        if (effectiveMime.startsWith("video/") && !audioUrlHint) {
            if (fullSize != null && fullSize < 15360L) return null
            val sub = effectiveMime.removePrefix("video/").removePrefix("x-").uppercase()
            return DetectedMedia(
                dedupKey = analyzed.dedupKey,
                url = analyzed.downloadUrl,
                downloadUrl = analyzed.downloadUrl,
                kind = MediaKind.VIDEO,
                formatLabel = sub.ifEmpty { "VIDEO" },
                extension = ext.ifEmpty { "mp4" },
                sizeBytes = fullSize,
                contentType = effectiveMime,
                source = source,
                title = title,
                quality = resolvedQuality,
                durationSec = safeDuration,
                trackRole = analyzed.trackRoleHint ?: TrackRole.MUXED,
                isChunkedRange = analyzed.isChunkedRange,
                pageUrl = pageUrl,
            )
        }

        if (effectiveMime.startsWith("audio/") || (effectiveMime.startsWith("video/") && audioUrlHint)) {
            if (fullSize != null && fullSize < 4096L) return null
            val sub = effectiveMime.removePrefix("audio/").removePrefix("video/").removePrefix("x-").uppercase()
            return DetectedMedia(
                dedupKey = analyzed.dedupKey,
                url = analyzed.downloadUrl,
                downloadUrl = analyzed.downloadUrl,
                kind = MediaKind.AUDIO,
                formatLabel = sub.ifEmpty { "AUDIO" },
                extension = ext.ifEmpty { "m4a" },
                sizeBytes = fullSize,
                contentType = effectiveMime,
                source = source,
                title = title,
                quality = resolvedQuality,
                durationSec = safeDuration,
                trackRole = TrackRole.AUDIO,
                isChunkedRange = analyzed.isChunkedRange,
                pageUrl = pageUrl,
            )
        }

        if (effectiveMime.isEmpty() ||
            effectiveMime == "application/octet-stream" ||
            effectiveMime == "binary/octet-stream"
        ) {
            if (VIDEO_EXTENSIONS.containsKey(ext) && !audioUrlHint) {
                return DetectedMedia(
                    dedupKey = analyzed.dedupKey,
                    url = analyzed.downloadUrl,
                    downloadUrl = analyzed.downloadUrl,
                    kind = MediaKind.VIDEO,
                    formatLabel = VIDEO_EXTENSIONS.getValue(ext),
                    extension = ext,
                    sizeBytes = fullSize,
                    contentType = effectiveMime,
                    source = source,
                    title = title,
                    quality = resolvedQuality,
                    durationSec = safeDuration,
                    trackRole = analyzed.trackRoleHint ?: TrackRole.MUXED,
                    isChunkedRange = analyzed.isChunkedRange,
                    pageUrl = pageUrl,
                )
            }
            if (AUDIO_EXTENSIONS.containsKey(ext) || audioUrlHint) {
                return DetectedMedia(
                    dedupKey = analyzed.dedupKey,
                    url = analyzed.downloadUrl,
                    downloadUrl = analyzed.downloadUrl,
                    kind = MediaKind.AUDIO,
                    formatLabel = AUDIO_EXTENSIONS[ext] ?: VIDEO_EXTENSIONS[ext] ?: "AUDIO",
                    extension = ext.ifEmpty { "m4a" },
                    sizeBytes = fullSize,
                    contentType = effectiveMime,
                    source = source,
                    title = title,
                    quality = resolvedQuality,
                    durationSec = safeDuration,
                    trackRole = TrackRole.AUDIO,
                    isChunkedRange = analyzed.isChunkedRange,
                    pageUrl = pageUrl,
                )
            }
        }

        return null
    }

    fun isLikelyStreamSegment(url: String, ext: String, contentType: String): Boolean {
        if (ext == "m4s" || ext == "cmfv" || ext == "cmfa") return true
        if (ext == "ts" || contentType.contains("video/mp2t")) return true
        return SEGMENT_PATH_REGEX.containsMatchIn(url)
    }

    private fun isLikelyAudioOnlyUrl(rawUrl: String): Boolean {
        val path = runCatching { URI(rawUrl).path }.getOrNull().orEmpty()
        val lastSeg = path.substringAfterLast('/')
        return AUDIO_FILENAME_REGEX.matches(lastSeg)
    }

    fun extractExtension(rawUrl: String): String {
        val path = runCatching { URI(rawUrl).path }.getOrNull()
            ?: rawUrl.substringBefore('?').substringBefore('#')
        val lastSeg = path.substringAfterLast('/')
        val dot = lastSeg.lastIndexOf('.')
        return if (dot >= 0 && dot < lastSeg.lastIndex) {
            lastSeg.substring(dot + 1).lowercase()
        } else {
            ""
        }
    }

    private fun parseQueryPairs(rawQuery: String?): List<Pair<String, String>> {
        if (rawQuery.isNullOrEmpty()) return emptyList()
        return rawQuery.split('&')
            .filter { it.isNotEmpty() }
            .map { part ->
                val idx = part.indexOf('=')
                if (idx >= 0) {
                    part.substring(0, idx) to part.substring(idx + 1)
                } else {
                    part to ""
                }
            }
    }

    private fun rebuildUrlWithQuery(uri: URI, pairs: List<Pair<String, String>>): String {
        val query = if (pairs.isEmpty()) {
            null
        } else {
            pairs.joinToString("&") { (k, v) -> if (v.isEmpty()) k else "$k=$v" }
        }
        return URI(uri.scheme, uri.rawAuthority, uri.rawPath, query, uri.rawFragment).toASCIIString()
    }

    fun formatBytes(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return ""
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatExpectedSize(bytes: Long?, approximate: Boolean = false): String {
        val base = formatBytes(bytes)
        if (base.isEmpty()) return ""
        return if (approximate) "~$base" else base
    }

    fun computeHlsPlaylistDurationSec(playlistText: String): Int {
        var total = 0.0
        val regex = Regex("#EXTINF:(\\d+(?:\\.\\d+)?)")
        for (match in regex.findAll(playlistText)) {
            total += match.groupValues[1].toDoubleOrNull() ?: 0.0
        }
        return total.roundToInt().coerceAtLeast(0)
    }

    fun parseHlsMasterVariants(
        playlistText: String,
        baseUrl: String,
        durationSec: Int = 0,
    ): List<MediaVariant> {
        if (!playlistText.contains("#EXT-X-STREAM-INF", ignoreCase = true)) {
            return emptyList()
        }
        val lines = playlistText.lines().map { it.trim() }
        val bwRegex = Regex("(?:AVERAGE-)?BANDWIDTH=(\\d+)", RegexOption.IGNORE_CASE)
        val resRegex = Regex("RESOLUTION=(\\d+)x(\\d+)", RegexOption.IGNORE_CASE)
        val fpsRegex = Regex("FRAME-RATE=([\\d.]+)", RegexOption.IGNORE_CASE)
        val codecsRegex = Regex("CODECS=\"([^\"]+)\"", RegexOption.IGNORE_CASE)

        val collected = mutableListOf<Triple<Int, Long, MediaVariant>>()
        for (i in lines.indices) {
            val line = lines[i]
            if (!line.startsWith("#EXT-X-STREAM-INF", ignoreCase = true)) continue
            val nextUrlLine = lines.drop(i + 1).firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
                ?: continue
            val resolvedUrl = runCatching { URI(baseUrl).resolve(nextUrlLine).toString() }.getOrDefault(nextUrlLine)
            val bw = bwRegex.find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            val resMatch = resRegex.find(line)
            val height = resMatch?.groupValues?.get(2)?.toIntOrNull() ?: 0
            val fps = fpsRegex.find(line)?.groupValues?.get(1)?.toDoubleOrNull()?.roundToInt() ?: 0
            val codecs = codecsRegex.find(line)?.groupValues?.get(1).orEmpty()

            val label = when {
                height > 0 && fps >= 50 -> "${height}p${fps}"
                height > 0 -> "${height}p"
                bw > 0 -> "${(bw / 1000L)} kbps"
                else -> "Stream"
            }
            val estBytes = if (durationSec > 0 && bw > 0L) (bw * durationSec) / 8L else null
            collected += Triple(
                height,
                bw,
                MediaVariant(
                    id = "${label}_${bw}",
                    label = label,
                    url = resolvedUrl,
                    bandwidthBps = bw,
                    estimatedSizeBytes = estBytes,
                    codecHint = codecs,
                ),
            )
        }

        // Deduplicate by resolution label keeping highest bandwidth variant, sorted highest quality first
        return collected
            .sortedWith(compareByDescending<Triple<Int, Long, MediaVariant>> { it.first }.thenByDescending { it.second })
            .distinctBy { it.third.label }
            .map { it.third }
    }

    fun isProbeCandidate(url: String): Boolean {
        val lower = url.lowercase()
        if (!lower.startsWith("http")) return false
        val ext = extractExtension(lower)
        if (ext in NON_MEDIA_EXTENSIONS) return false
        return PROBE_HINTS.any { lower.contains(it) }
    }

    private val NON_MEDIA_EXTENSIONS = setOf(
        "js", "css", "png", "jpg", "jpeg", "gif", "webp", "svg", "ico",
        "woff", "woff2", "ttf", "otf", "json", "xml", "html", "htm",
    )

    private val PROBE_HINTS = listOf(
        "video", "stream", "media", "mp4", "m3u8", "mpd", "hls", "dash",
        "fbcdn", "twimg", "redd.it", "tiktok", "vimeo", "cdninstagram", "play",
    )

    /**
     * Injected into WebView pages to scan DOM <video>/<audio>/<source> elements (plus same-origin iframes),
     * watch dynamic SPA updates with MutationObserver + play events, and hook fetch/XHR/createObjectURL.
     */
    val PAGE_SNIFFER_JS: String = """
        (function() {
          if (typeof PrismMediaBridge === 'undefined') return;

          function report(url, mime, size, source, durationSec, qualityHint) {
            if (!url || typeof url !== 'string') return;
            if (!url.startsWith('http://') && !url.startsWith('https://')) return;
            try {
              PrismMediaBridge.onMediaCandidate(
                url,
                mime || '',
                Number.isFinite(size) ? size : -1,
                source || 'dom',
                document.title || '',
                Number.isFinite(durationSec) && durationSec > 0 ? Math.round(durationSec) : 0,
                qualityHint || ''
              );
            } catch (e) {}
          }

          function scanDoc(doc) {
            if (!doc) return;
            var els = doc.querySelectorAll('video, audio');
            for (var i = 0; i < els.length; i++) {
              var el = els[i];
              var dur = (typeof el.duration === 'number' && isFinite(el.duration) && el.duration > 0) ? el.duration : 0;
              var qHint = (el.videoHeight && el.videoHeight > 0) ? (el.videoHeight + 'p') : '';
              var candidates = [el.currentSrc, el.src];
              var sources = el.querySelectorAll('source');
              for (var j = 0; j < sources.length; j++) {
                candidates.push(sources[j].src);
              }
              for (var k = 0; k < candidates.length; k++) {
                if (candidates[k]) {
                  try {
                    var abs = new URL(candidates[k], doc.location ? doc.location.href : location.href).href;
                    report(abs, '', -1, 'dom', dur, qHint);
                  } catch (e) {}
                }
              }
            }
          }

          function scanAll() {
            scanDoc(document);
            var frames = document.querySelectorAll('iframe');
            for (var f = 0; f < frames.length; f++) {
              try {
                if (frames[f].contentDocument) {
                  scanDoc(frames[f].contentDocument);
                }
              } catch (e) {}
            }
          }

          if (!window.__prismSnifferInstalled) {
            window.__prismSnifferInstalled = true;

            document.addEventListener('play', function() { setTimeout(scanAll, 200); }, true);

            var origFetch = window.fetch;
            if (origFetch) {
              window.fetch = function() {
                var args = arguments;
                return origFetch.apply(this, args).then(function(res) {
                  try {
                    var ct = res.headers && res.headers.get('content-type') || '';
                    var cl = parseInt(res.headers && res.headers.get('content-length') || '-1', 10);
                    report(res.url, ct, isNaN(cl) ? -1 : cl, 'fetch');
                  } catch (e) {}
                  return res;
                });
              };
            }

            var origOpen = XMLHttpRequest.prototype.open;
            var origSend = XMLHttpRequest.prototype.send;
            XMLHttpRequest.prototype.open = function(method, url) {
              this.__prismUrl = url;
              return origOpen.apply(this, arguments);
            };
            XMLHttpRequest.prototype.send = function() {
              this.addEventListener('load', function() {
                try {
                  var absUrl = this.responseURL || new URL(this.__prismUrl, location.href).href;
                  var ct = this.getResponseHeader('content-type') || '';
                  var cl = parseInt(this.getResponseHeader('content-length') || '-1', 10);
                  report(absUrl, ct, isNaN(cl) ? -1 : cl, 'xhr');
                } catch (e) {}
              });
              return origSend.apply(this, arguments);
            };

            var timer = null;
            var observer = new MutationObserver(function() {
              clearTimeout(timer);
              timer = setTimeout(scanAll, 500);
            });
            if (document.documentElement) {
              observer.observe(document.documentElement, {
                childList: true, subtree: true, attributes: true, attributeFilter: ['src']
              });
            }
          }

          scanAll();
        })();
    """.trimIndent()
}
