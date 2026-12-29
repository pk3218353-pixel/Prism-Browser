package com.prade.prismbrowser.model

import java.util.UUID

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light Glass"),
    DARK("Dark Glass"),
}

enum class ThemePalette(val label: String, val previewHex: Long, val secondaryHex: Long) {
    AURORA_OCEAN("Aurora Ocean", 0xFF38BDF8, 0xFFA855F7),
    SUNSET_EMBER("Sunset Ember", 0xFFFB7185, 0xFFF59E0B),
    EMERALD_TIDE("Emerald Tide", 0xFF34D399, 0xFF0EA5E9),
    ROYAL_VIOLET("Royal Violet", 0xFFC084FC, 0xFFF472B6),
    CRIMSON_DUSK("Crimson Dusk", 0xFFF43F5E, 0xFF6366F1),
    MONOCHROME("Obsidian Mono", 0xFFCBD5E1, 0xFF64748B),
}

enum class GlassIntensity(val label: String, val alphaMultiplier: Float, val blurRadiusDp: Float) {
    SUBTLE("Subtle", 0.72f, 12f),
    BALANCED("Balanced", 1.0f, 20f),
    FROSTED("Frosted", 1.25f, 28f),
}

enum class TrackerCategory(val label: String) {
    ADVERTISING("Advertising"),
    ANALYTICS("Analytics & Telemetry"),
    SOCIAL("Social Tracking"),
    FINGERPRINTING("Session Replay / Fingerprinting"),
}

data class BlockedTracker(
    val host: String,
    val category: TrackerCategory,
    val count: Int = 1,
)

enum class MediaKind(val label: String) {
    VIDEO("Video"),
    AUDIO("Audio"),
    HLS("HLS Stream"),
    DASH("DASH Stream"),
}

enum class TrackRole(val label: String) {
    MUXED("Video + Audio"),
    VIDEO_ONLY("Video Only"),
    AUDIO("Audio Only"),
    MANIFEST("Adaptive Manifest"),
}

data class MediaVariant(
    val id: String,
    val label: String,
    val url: String,
    val bandwidthBps: Long = 0L,
    val estimatedSizeBytes: Long? = null,
    val codecHint: String = "",
)

data class DetectedMedia(
    val id: String = UUID.randomUUID().toString(),
    val dedupKey: String,
    val url: String,
    val downloadUrl: String,
    val kind: MediaKind,
    val formatLabel: String,
    val extension: String,
    val sizeBytes: Long? = null,
    val contentType: String = "",
    val source: String = "network",
    val title: String = "",
    val quality: String = "",
    val durationSec: Int = 0,
    val trackRole: TrackRole = TrackRole.MUXED,
    val isChunkedRange: Boolean = false,
    val pageUrl: String = "",
    val variants: List<MediaVariant> = emptyList(),
    val foundAt: Long = System.currentTimeMillis(),
)

data class ExtractedFormatOption(
    val id: String,
    val formatSelector: String,
    val label: String,
    val extension: String,
    val isAudioOnly: Boolean,
    val fileSizeBytes: Long? = null,
    val isApproximateSize: Boolean = false,
    val detail: String = "",
    val directUrl: String? = null,
)

data class ExtractedPageMedia(
    val pageUrl: String,
    val title: String,
    val uploader: String = "",
    val durationSec: Int = 0,
    val options: List<ExtractedFormatOption> = emptyList(),
)

enum class SuggestionSource {
    INSTANT_ANSWER,
    BOOKMARK,
    HISTORY,
    SPEED_DIAL,
    SEARCH_ENGINE,
    DIRECT_URL,
}

data class PublicIpInfo(
    val ip: String,
    val city: String = "",
    val country: String = "",
    val isp: String = "",
    val checkedAt: Long = System.currentTimeMillis(),
)

data class OmniboxSuggestion(
    val text: String,
    val subtitle: String = "",
    val url: String,
    val source: SuggestionSource,
)

data class WeatherInfo(
    val locationName: String,
    val temperatureC: Int,
    val feelsLikeC: Int,
    val condition: String,
    val highC: Int,
    val lowC: Int,
    val humidityPercent: Int,
    val windKmh: Int,
    val updatedAt: Long = System.currentTimeMillis(),
)

enum class NewsCategory(val label: String) {
    TOP("Top Stories"),
    TECH("Technology"),
    SCIENCE("Science"),
}

data class NewsArticle(
    val id: String,
    val title: String,
    val source: String,
    val url: String,
    val category: NewsCategory,
    val publishedLabel: String = "",
    val imageUrl: String = "",
)

enum class TabWorkspace(val id: String, val label: String) {
    PERSONAL("personal", "Personal"),
    WORK("work", "Work"),
    MEDIA("media", "Media"),
}

data class SiteRule(
    val host: String,
    val jsEnabled: Boolean = true,
    val cookiesEnabled: Boolean = true,
    val antiFingerprint: Boolean = true,
)

data class UserscriptItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val urlContains: String = "*",
    val script: String,
    val enabled: Boolean = true,
)

enum class DohProvider(val id: String, val label: String, val endpoint: String, val dnsIp: String) {
    ADGUARD("adguard", "AdGuard DNS (Adblock)", "https://94.140.14.14/dns-query", "94.140.14.14"),
    CLOUDFLARE("cloudflare", "Cloudflare (1.1.1.1)", "https://1.1.1.1/dns-query", "1.1.1.1"),
    QUAD9("quad9", "Quad9 (Security)", "https://9.9.9.9/dns-query", "9.9.9.9"),
}

enum class VpnMode(val label: String) {
    OFF("Off"),
    TOR_ONION("Tor Onion VPN"),
    LOCAL_DOH("Local DoH Shield"),
    WIREGUARD("Own WireGuard VPN"),
}

enum class VpnConnectionState(val label: String) {
    DISCONNECTED("Disconnected"),
    CONNECTING("Connecting…"),
    CONNECTED("Protected"),
    ERROR("Error"),
}

data class VpnProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val wireguardConfig: String,
    val endpointHost: String = "",
)

data class VpnStatusUi(
    val mode: VpnMode = VpnMode.OFF,
    val connectionState: VpnConnectionState = VpnConnectionState.DISCONNECTED,
    val activeProfileName: String = "",
    val rxBytes: Long = 0L,
    val txBytes: Long = 0L,
    val blockedDnsQueries: Long = 0L,
    val torSocksPort: Int = 0,
    val torBootstrapStatus: String = "",
    val browserOnlySplitTunnel: Boolean = true,
    val dohProvider: DohProvider = DohProvider.CLOUDFLARE,
    val errorMessage: String? = null,
)

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Tab",
    val url: String = "",
    val workspaceId: String = TabWorkspace.PERSONAL.id,
    val isIncognito: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isHttps: Boolean = false,
    val httpsUpgradedCount: Int = 0,
    val strippedParamsCount: Int = 0,
    val blockedTrackers: List<BlockedTracker> = emptyList(),
    val detectedMedia: List<DetectedMedia> = emptyList(),
    val thumbnailPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val isHome: Boolean get() = url.isBlank()
    val totalBlockedCount: Int get() = blockedTrackers.sumOf { it.count }
    val mediaCount: Int get() = detectedMedia.size
}

data class BookmarkItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val thumbnailPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

data class HistoryItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val thumbnailPath: String? = null,
    val visitedAt: Long = System.currentTimeMillis(),
)

data class DownloadItem(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val url: String,
    val timestamp: Long = System.currentTimeMillis(),
    val systemDownloadId: Long = -1L,
    val localUri: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
)

data class SpeedDialItem(
    val id: String,
    val title: String,
    val url: String,
    val subtitle: String,
    val accentHex: Long,
)

data class BrowserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: ThemePalette = ThemePalette.AURORA_OCEAN,
    val customWallpaperPath: String = "",
    val glassIntensity: GlassIntensity = GlassIntensity.BALANCED,
    val searchEngineId: String = "duckduckgo",
    val adTrackerBlocking: Boolean = true,
    val httpsUpgrade: Boolean = true,
    val stripTrackingParams: Boolean = true,
    val sendGpcHeader: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val desktopModeDefault: Boolean = false,
    val liveSearchSuggestions: Boolean = true,
    val videoSnifferEnabled: Boolean = true,
    val antiFingerprintEnabled: Boolean = true,
    val showHomeWeatherAndNews: Boolean = true,
    val weatherCityOverride: String = "",
    val customFilterRules: List<String> = emptyList(),
    val totalLifetimeTrackersBlocked: Long = 0L,
    val totalLifetimeHttpsUpgrades: Long = 0L,
    val totalLifetimeParamsStripped: Long = 0L,
)
