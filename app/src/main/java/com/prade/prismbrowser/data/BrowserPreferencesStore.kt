package com.prade.prismbrowser.data

import android.content.Context
import com.prade.prismbrowser.model.BookmarkItem
import com.prade.prismbrowser.model.BrowserSettings
import com.prade.prismbrowser.model.DohProvider
import com.prade.prismbrowser.model.DownloadItem
import com.prade.prismbrowser.model.GlassIntensity
import com.prade.prismbrowser.model.HistoryItem
import com.prade.prismbrowser.model.SiteRule
import com.prade.prismbrowser.model.SpeedDialItem
import com.prade.prismbrowser.model.ThemeMode
import com.prade.prismbrowser.model.ThemePalette
import com.prade.prismbrowser.model.UserscriptItem
import com.prade.prismbrowser.model.VpnProfile
import org.json.JSONArray
import org.json.JSONObject

class BrowserPreferencesStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): BrowserSettings {
        val customRulesRaw = prefs.getString(KEY_CUSTOM_FILTERS, "") ?: ""
        val customRules = customRulesRaw.lines().map { it.trim() }.filter { it.isNotEmpty() }

        return BrowserSettings(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)!!)
            }.getOrDefault(ThemeMode.SYSTEM),
            themePalette = runCatching {
                ThemePalette.valueOf(prefs.getString(KEY_THEME_PALETTE, ThemePalette.AURORA_OCEAN.name)!!)
            }.getOrDefault(ThemePalette.AURORA_OCEAN),
            customWallpaperPath = prefs.getString(KEY_WALLPAPER_PATH, "") ?: "",
            glassIntensity = runCatching {
                GlassIntensity.valueOf(
                    prefs.getString(KEY_GLASS_INTENSITY, GlassIntensity.BALANCED.name)!!,
                )
            }.getOrDefault(GlassIntensity.BALANCED),
            searchEngineId = prefs.getString(KEY_SEARCH_ENGINE, "duckduckgo") ?: "duckduckgo",
            adTrackerBlocking = prefs.getBoolean(KEY_TRACKER_BLOCKING, true),
            httpsUpgrade = prefs.getBoolean(KEY_HTTPS_UPGRADE, true),
            stripTrackingParams = prefs.getBoolean(KEY_STRIP_PARAMS, true),
            sendGpcHeader = prefs.getBoolean(KEY_GPC_HEADER, true),
            blockThirdPartyCookies = prefs.getBoolean(KEY_BLOCK_3P_COOKIES, true),
            desktopModeDefault = prefs.getBoolean(KEY_DESKTOP_DEFAULT, false),
            liveSearchSuggestions = prefs.getBoolean(KEY_LIVE_SUGGESTIONS, true),
            videoSnifferEnabled = prefs.getBoolean(KEY_VIDEO_SNIFFER, true),
            antiFingerprintEnabled = prefs.getBoolean(KEY_ANTI_FINGERPRINT, true),
            showHomeWeatherAndNews = prefs.getBoolean(KEY_HOME_FEED, true),
            weatherCityOverride = prefs.getString(KEY_WEATHER_CITY, "") ?: "",
            customFilterRules = customRules,
            totalLifetimeTrackersBlocked = prefs.getLong(KEY_TOTAL_TRACKERS, 0L),
            totalLifetimeHttpsUpgrades = prefs.getLong(KEY_TOTAL_HTTPS, 0L),
            totalLifetimeParamsStripped = prefs.getLong(KEY_TOTAL_PARAMS, 0L),
        )
    }

    fun saveSettings(settings: BrowserSettings) {
        prefs.edit()
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putString(KEY_THEME_PALETTE, settings.themePalette.name)
            .putString(KEY_WALLPAPER_PATH, settings.customWallpaperPath)
            .putString(KEY_GLASS_INTENSITY, settings.glassIntensity.name)
            .putString(KEY_SEARCH_ENGINE, settings.searchEngineId)
            .putBoolean(KEY_TRACKER_BLOCKING, settings.adTrackerBlocking)
            .putBoolean(KEY_HTTPS_UPGRADE, settings.httpsUpgrade)
            .putBoolean(KEY_STRIP_PARAMS, settings.stripTrackingParams)
            .putBoolean(KEY_GPC_HEADER, settings.sendGpcHeader)
            .putBoolean(KEY_BLOCK_3P_COOKIES, settings.blockThirdPartyCookies)
            .putBoolean(KEY_DESKTOP_DEFAULT, settings.desktopModeDefault)
            .putBoolean(KEY_LIVE_SUGGESTIONS, settings.liveSearchSuggestions)
            .putBoolean(KEY_VIDEO_SNIFFER, settings.videoSnifferEnabled)
            .putBoolean(KEY_ANTI_FINGERPRINT, settings.antiFingerprintEnabled)
            .putBoolean(KEY_HOME_FEED, settings.showHomeWeatherAndNews)
            .putString(KEY_WEATHER_CITY, settings.weatherCityOverride)
            .putString(KEY_CUSTOM_FILTERS, settings.customFilterRules.joinToString("\n"))
            .putLong(KEY_TOTAL_TRACKERS, settings.totalLifetimeTrackersBlocked)
            .putLong(KEY_TOTAL_HTTPS, settings.totalLifetimeHttpsUpgrades)
            .putLong(KEY_TOTAL_PARAMS, settings.totalLifetimeParamsStripped)
            .apply()
    }

    fun loadSiteRules(): Map<String, SiteRule> {
        val raw = prefs.getString(KEY_SITE_RULES, null) ?: return emptyMap()
        return runCatching {
            val array = JSONArray(raw)
            buildMap {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val host = obj.getString("host")
                    put(
                        host,
                        SiteRule(
                            host = host,
                            jsEnabled = obj.optBoolean("jsEnabled", true),
                            cookiesEnabled = obj.optBoolean("cookiesEnabled", true),
                            antiFingerprint = obj.optBoolean("antiFingerprint", true),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveSiteRules(rules: Map<String, SiteRule>) {
        val array = JSONArray()
        rules.values.forEach { rule ->
            array.put(
                JSONObject().apply {
                    put("host", rule.host)
                    put("jsEnabled", rule.jsEnabled)
                    put("cookiesEnabled", rule.cookiesEnabled)
                    put("antiFingerprint", rule.antiFingerprint)
                },
            )
        }
        prefs.edit().putString(KEY_SITE_RULES, array.toString()).apply()
    }

    fun loadUserscripts(): List<UserscriptItem> {
        val raw = prefs.getString(KEY_USERSCRIPTS, null) ?: return defaultUserscripts()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        UserscriptItem(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            urlContains = obj.optString("urlContains", "*"),
                            script = obj.getString("script"),
                            enabled = obj.optBoolean("enabled", true),
                        ),
                    )
                }
            }
        }.getOrDefault(defaultUserscripts())
    }

    fun saveUserscripts(scripts: List<UserscriptItem>) {
        val array = JSONArray()
        scripts.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("urlContains", item.urlContains)
                    put("script", item.script)
                    put("enabled", item.enabled)
                },
            )
        }
        prefs.edit().putString(KEY_USERSCRIPTS, array.toString()).apply()
    }

    fun loadVpnProfiles(): List<VpnProfile> {
        val raw = prefs.getString(KEY_VPN_PROFILES, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        VpnProfile(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            wireguardConfig = obj.getString("wireguardConfig"),
                            endpointHost = obj.optString("endpointHost", ""),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveVpnProfiles(profiles: List<VpnProfile>) {
        val array = JSONArray()
        profiles.forEach { p ->
            array.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("wireguardConfig", p.wireguardConfig)
                    put("endpointHost", p.endpointHost)
                },
            )
        }
        prefs.edit().putString(KEY_VPN_PROFILES, array.toString()).apply()
    }

    fun loadActiveVpnProfileId(): String = prefs.getString(KEY_ACTIVE_VPN_PROFILE, "") ?: ""
    fun saveActiveVpnProfileId(id: String) {
        prefs.edit().putString(KEY_ACTIVE_VPN_PROFILE, id).apply()
    }

    fun loadVpnSplitTunnel(): Boolean = prefs.getBoolean(KEY_VPN_SPLIT_TUNNEL, true)
    fun saveVpnSplitTunnel(browserOnly: Boolean) {
        prefs.edit().putBoolean(KEY_VPN_SPLIT_TUNNEL, browserOnly).apply()
    }

    fun loadDohProvider(): DohProvider = runCatching {
        DohProvider.valueOf(prefs.getString(KEY_DOH_PROVIDER, DohProvider.CLOUDFLARE.name)!!)
    }.getOrDefault(DohProvider.CLOUDFLARE)

    fun saveDohProvider(provider: DohProvider) {
        prefs.edit().putString(KEY_DOH_PROVIDER, provider.name).apply()
    }

    fun loadDownloadFolderUri(): String = prefs.getString(KEY_DOWNLOAD_TREE_URI, "") ?: ""
    fun loadDownloadFolderLabel(): String =
        prefs.getString(KEY_DOWNLOAD_FOLDER_LABEL, "Downloads/PrismBrowser") ?: "Downloads/PrismBrowser"

    fun saveDownloadFolder(uriString: String, label: String) {
        prefs.edit()
            .putString(KEY_DOWNLOAD_TREE_URI, uriString)
            .putString(KEY_DOWNLOAD_FOLDER_LABEL, label)
            .apply()
    }

    fun loadBookmarks(): List<BookmarkItem> {
        val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return defaultBookmarks()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        BookmarkItem(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            url = obj.getString("url"),
                            thumbnailPath = obj.optString("thumbnailPath").takeIf { it.isNotBlank() },
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(defaultBookmarks())
    }

    fun saveBookmarks(bookmarks: List<BookmarkItem>) {
        val array = JSONArray()
        bookmarks.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("url", item.url)
                    put("thumbnailPath", item.thumbnailPath ?: "")
                    put("createdAt", item.createdAt)
                },
            )
        }
        prefs.edit().putString(KEY_BOOKMARKS, array.toString()).apply()
    }

    fun loadHistory(): List<HistoryItem> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        HistoryItem(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            url = obj.getString("url"),
                            thumbnailPath = obj.optString("thumbnailPath").takeIf { it.isNotBlank() },
                            visitedAt = obj.optLong("visitedAt", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHistory(history: List<HistoryItem>) {
        val array = JSONArray()
        history.take(MAX_HISTORY_ITEMS).forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("url", item.url)
                    put("thumbnailPath", item.thumbnailPath ?: "")
                    put("visitedAt", item.visitedAt)
                },
            )
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    fun loadDownloads(): List<DownloadItem> {
        val raw = prefs.getString(KEY_DOWNLOADS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        DownloadItem(
                            id = obj.getString("id"),
                            fileName = obj.getString("fileName"),
                            url = obj.getString("url"),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                            systemDownloadId = obj.optLong("systemDownloadId", -1L),
                            localUri = obj.optString("localUri", ""),
                            mimeType = obj.optString("mimeType", ""),
                            sizeBytes = obj.optLong("sizeBytes", 0L),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveDownloads(downloads: List<DownloadItem>) {
        val array = JSONArray()
        downloads.take(MAX_DOWNLOAD_ITEMS).forEach { dl ->
            array.put(
                JSONObject().apply {
                    put("id", dl.id)
                    put("fileName", dl.fileName)
                    put("url", dl.url)
                    put("timestamp", dl.timestamp)
                    put("systemDownloadId", dl.systemDownloadId)
                    put("localUri", dl.localUri)
                    put("mimeType", dl.mimeType)
                    put("sizeBytes", dl.sizeBytes)
                },
            )
        }
        prefs.edit().putString(KEY_DOWNLOADS, array.toString()).apply()
    }

    fun loadAllowlistedHosts(): Set<String> =
        prefs.getStringSet(KEY_ALLOWLISTED_HOSTS, emptySet())?.toSet() ?: emptySet()

    fun saveAllowlistedHosts(hosts: Set<String>) {
        prefs.edit().putStringSet(KEY_ALLOWLISTED_HOSTS, hosts).apply()
    }

    fun loadSpeedDials(): List<SpeedDialItem> {
        val raw = prefs.getString(KEY_SPEED_DIALS, null) ?: return defaultSpeedDials()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        SpeedDialItem(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            url = obj.getString("url"),
                            subtitle = obj.optString("subtitle", ""),
                            accentHex = obj.optLong("accentHex", 0xFF38BDF8),
                        ),
                    )
                }
            }
        }.getOrElse { defaultSpeedDials() }
    }

    fun saveSpeedDials(items: List<SpeedDialItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("url", item.url)
                    put("subtitle", item.subtitle)
                    put("accentHex", item.accentHex)
                },
            )
        }
        prefs.edit().putString(KEY_SPEED_DIALS, array.toString()).apply()
    }

    fun defaultSpeedDials(): List<SpeedDialItem> = listOf(
        SpeedDialItem("ddg", "DuckDuckGo", "https://duckduckgo.com", "Private Search", 0xFFDE5833),
        SpeedDialItem("wiki", "Wikipedia", "https://en.wikipedia.org", "Encyclopedia", 0xFF38BDF8),
        SpeedDialItem("yt", "YouTube", "https://www.youtube.com", "Watch & Stream", 0xFFEF4444),
        SpeedDialItem("gh", "GitHub", "https://github.com", "Code & Repos", 0xFF818CF8),
        SpeedDialItem("hn", "Hacker News", "https://news.ycombinator.com", "Tech Feed", 0xFFF59E0B),
        SpeedDialItem("mdn", "MDN Web Docs", "https://developer.mozilla.org", "Web Reference", 0xFF2DD4BF),
        SpeedDialItem("archive", "Internet Archive", "https://archive.org", "Digital Library", 0xFFA855F7),
        SpeedDialItem("weather", "wttr.in", "https://wttr.in", "Live Weather", 0xFF22C55E),
    )

    private fun defaultBookmarks(): List<BookmarkItem> = listOf(
        BookmarkItem("bm-1", "DuckDuckGo", "https://duckduckgo.com"),
        BookmarkItem("bm-2", "Wikipedia", "https://en.wikipedia.org"),
        BookmarkItem("bm-3", "MDN Web Docs", "https://developer.mozilla.org"),
    )

    private fun defaultUserscripts(): List<UserscriptItem> = listOf(
        UserscriptItem(
            id = "us-pip",
            name = "Enable Copy & Context Menu",
            urlContains = "*",
            script = "document.oncontextmenu=null;document.onselectstart=null;document.body&&(document.body.style.userSelect='text');",
            enabled = false,
        ),
        UserscriptItem(
            id = "us-scroll",
            name = "Smooth TV / Reading Scrollbar",
            urlContains = "*",
            script = "document.documentElement.style.scrollBehavior='smooth';",
            enabled = true,
        ),
    )

    companion object {
        private const val PREFS_NAME = "prism_browser_prefs"
        private const val MAX_HISTORY_ITEMS = 250
        private const val MAX_DOWNLOAD_ITEMS = 150
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_THEME_PALETTE = "theme_palette"
        private const val KEY_WALLPAPER_PATH = "custom_wallpaper_path"
        private const val KEY_GLASS_INTENSITY = "glass_intensity"
        private const val KEY_SEARCH_ENGINE = "search_engine"
        private const val KEY_TRACKER_BLOCKING = "tracker_blocking"
        private const val KEY_HTTPS_UPGRADE = "https_upgrade"
        private const val KEY_STRIP_PARAMS = "strip_params"
        private const val KEY_GPC_HEADER = "gpc_header"
        private const val KEY_BLOCK_3P_COOKIES = "block_3p_cookies"
        private const val KEY_DESKTOP_DEFAULT = "desktop_default"
        private const val KEY_LIVE_SUGGESTIONS = "live_suggestions"
        private const val KEY_VIDEO_SNIFFER = "video_sniffer"
        private const val KEY_ANTI_FINGERPRINT = "anti_fingerprint"
        private const val KEY_HOME_FEED = "home_feed"
        private const val KEY_WEATHER_CITY = "weather_city"
        private const val KEY_CUSTOM_FILTERS = "custom_filters"
        private const val KEY_SITE_RULES = "site_rules"
        private const val KEY_USERSCRIPTS = "userscripts"
        private const val KEY_VPN_PROFILES = "vpn_profiles"
        private const val KEY_ACTIVE_VPN_PROFILE = "active_vpn_profile"
        private const val KEY_VPN_SPLIT_TUNNEL = "vpn_split_tunnel"
        private const val KEY_DOH_PROVIDER = "doh_provider"
        private const val KEY_DOWNLOAD_TREE_URI = "download_tree_uri"
        private const val KEY_DOWNLOAD_FOLDER_LABEL = "download_folder_label"
        private const val KEY_TOTAL_TRACKERS = "total_trackers"
        private const val KEY_TOTAL_HTTPS = "total_https"
        private const val KEY_TOTAL_PARAMS = "total_params"
        private const val KEY_BOOKMARKS = "bookmarks"
        private const val KEY_HISTORY = "history"
        private const val KEY_DOWNLOADS = "downloads_list"
        private const val KEY_SPEED_DIALS = "speed_dials_list"
        private const val KEY_ALLOWLISTED_HOSTS = "allowlisted_hosts"
    }
}
