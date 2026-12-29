package com.prade.prismbrowser.privacy

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class SearchEngine(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val badgeColorHex: Long,
    val domain: String,
    private val queryTemplate: String,
    private val suggestTemplate: String,
) {
    DUCKDUCKGO(
        id = "duckduckgo",
        displayName = "DuckDuckGo",
        shortLabel = "DDG",
        badgeColorHex = 0xFFDE5833,
        domain = "duckduckgo.com",
        queryTemplate = "https://duckduckgo.com/?q=%s",
        suggestTemplate = "https://duckduckgo.com/ac/?q=%s&type=list",
    ),
    GOOGLE(
        id = "google",
        displayName = "Google",
        shortLabel = "G",
        badgeColorHex = 0xFF4285F4,
        domain = "google.com",
        queryTemplate = "https://www.google.com/search?q=%s",
        suggestTemplate = "https://suggestqueries.google.com/complete/search?client=firefox&q=%s",
    ),
    BING(
        id = "bing",
        displayName = "Bing",
        shortLabel = "B",
        badgeColorHex = 0xFF008373,
        domain = "bing.com",
        queryTemplate = "https://www.bing.com/search?q=%s",
        suggestTemplate = "https://api.bing.com/osjson.aspx?query=%s",
    ),
    BRAVE(
        id = "brave",
        displayName = "Brave",
        shortLabel = "Br",
        badgeColorHex = 0xFFFB542B,
        domain = "search.brave.com",
        queryTemplate = "https://search.brave.com/search?q=%s",
        suggestTemplate = "https://search.brave.com/api/suggest?q=%s",
    ),
    STARTPAGE(
        id = "startpage",
        displayName = "Startpage",
        shortLabel = "SP",
        badgeColorHex = 0xFF6573FF,
        domain = "startpage.com",
        queryTemplate = "https://www.startpage.com/sp/search?query=%s",
        suggestTemplate = "https://duckduckgo.com/ac/?q=%s&type=list",
    ),
    ECOSIA(
        id = "ecosia",
        displayName = "Ecosia",
        shortLabel = "Ec",
        badgeColorHex = 0xFF369B4D,
        domain = "ecosia.org",
        queryTemplate = "https://www.ecosia.org/search?q=%s",
        suggestTemplate = "https://ac.ecosia.org/autocomplete?q=%s&type=list",
    ),
    YAHOO(
        id = "yahoo",
        displayName = "Yahoo",
        shortLabel = "Y!",
        badgeColorHex = 0xFF6001D2,
        domain = "yahoo.com",
        queryTemplate = "https://search.yahoo.com/search?p=%s",
        suggestTemplate = "https://suggestqueries.google.com/complete/search?client=firefox&q=%s",
    ),
    WIKIPEDIA(
        id = "wikipedia",
        displayName = "Wikipedia",
        shortLabel = "W",
        badgeColorHex = 0xFF64748B,
        domain = "wikipedia.org",
        queryTemplate = "https://en.wikipedia.org/wiki/Special:Search?search=%s",
        suggestTemplate = "https://en.wikipedia.org/w/api.php?action=opensearch&search=%s&limit=6&format=json",
    ),
    ;

    val faviconUrl: String
        get() = "https://www.google.com/s2/favicons?domain=$domain&sz=128"

    fun buildSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.toString())
        return queryTemplate.replace("%s", encoded)
    }

    fun buildSuggestUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.toString())
        return suggestTemplate.replace("%s", encoded)
    }

    companion object {
        fun fromId(id: String): SearchEngine = entries.firstOrNull { it.id == id } ?: DUCKDUCKGO
    }
}

/**
 * Resolves omnibox text into either a navigable URL or a search engine query URL.
 * Mirrors the smart URL vs search classification used in DuckDuckGo Android.
 */
object UrlResolver {
    private val SCHEME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://.*")
    private val IP_OR_LOCALHOST_REGEX =
        Regex("^(localhost|(\\d{1,3}\\.){3}\\d{1,3})(:\\d+)?(/.*)?$", RegexOption.IGNORE_CASE)
    private val DOMAIN_LIKE_REGEX =
        Regex("^([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(:\\d+)?(/.*)?$")

    fun isLikelyUrl(rawInput: String): Boolean {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty() || trimmed.contains(' ')) return false
        return SCHEME_REGEX.matches(trimmed) ||
            IP_OR_LOCALHOST_REGEX.matches(trimmed) ||
            DOMAIN_LIKE_REGEX.matches(trimmed)
    }

    fun resolveInput(
        rawInput: String,
        searchEngine: SearchEngine,
        upgradeHttpToHttps: Boolean = false,
    ): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""

        val candidate = when {
            trimmed.startsWith("about:", ignoreCase = true) -> return trimmed
            SCHEME_REGEX.matches(trimmed) -> trimmed
            !trimmed.contains(' ') &&
                (IP_OR_LOCALHOST_REGEX.matches(trimmed) || DOMAIN_LIKE_REGEX.matches(trimmed)) -> {
                val scheme = if (IP_OR_LOCALHOST_REGEX.matches(trimmed)) "http://" else "https://"
                "$scheme$trimmed"
            }
            else -> return searchEngine.buildSearchUrl(trimmed)
        }

        return if (upgradeHttpToHttps && candidate.startsWith("http://", ignoreCase = true)) {
            val host = extractHost(candidate)
            if (host != null && !isLocalHost(host)) {
                "https://" + candidate.substring("http://".length)
            } else {
                candidate
            }
        } else {
            candidate
        }
    }

    fun extractHost(url: String): String? {
        val withoutScheme = url.substringAfter("://", "")
        if (withoutScheme.isEmpty()) return null
        val authority = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        val hostWithPort = authority.substringAfterLast('@')
        return hostWithPort.substringBefore(':').lowercase().takeIf { it.isNotBlank() }
    }

    fun isLocalHost(host: String): Boolean {
        val lower = host.lowercase()
        return lower == "localhost" ||
            lower == "127.0.0.1" ||
            lower.startsWith("192.168.") ||
            lower.startsWith("10.") ||
            lower.endsWith(".local")
    }
}
