package com.prade.prismbrowser.privacy

import com.prade.prismbrowser.model.TrackerCategory

/**
 * Cromite / EasyList-inspired filter rule matcher combining domain blocking
 * with URL path/query pattern rules and user-defined custom ABP rules.
 */
object FilterListEngine {

    private val BUILTIN_URL_PATTERNS = listOf(
        "/pagead/",
        "/ads/ga-audiences",
        "/gtag/js",
        "/gtm.js",
        "/fbevents.js",
        "/analytics.js",
        "/pixel?",
        "/beacon?",
        "/telemetry/",
        "/adsystem/",
        "/adserver/",
        "/doubleclick/",
        "/prebid",
        "amazon-adsystem.com",
    )

    fun matchCustomOrBuiltinRule(
        fullUrl: String,
        requestHost: String,
        pageHost: String?,
        customRules: List<String>,
    ): TrackerBlocklist.MatchResult? {
        if (pageHost != null && TrackerBlocklist.isSameSite(requestHost, pageHost)) {
            // Only evaluate explicit path rules on third-party requests unless custom rule matches
            for (rule in customRules) {
                if (matchesAbpRule(rule, fullUrl, requestHost)) {
                    return TrackerBlocklist.MatchResult(requestHost, TrackerCategory.ADVERTISING)
                }
            }
            return null
        }

        val lowerUrl = fullUrl.lowercase()
        for (pattern in BUILTIN_URL_PATTERNS) {
            if (lowerUrl.contains(pattern)) {
                return TrackerBlocklist.MatchResult(requestHost, TrackerCategory.ADVERTISING)
            }
        }

        for (rule in customRules) {
            if (matchesAbpRule(rule, fullUrl, requestHost)) {
                return TrackerBlocklist.MatchResult(requestHost, TrackerCategory.ADVERTISING)
            }
        }

        return null
    }

    fun matchesAbpRule(ruleRaw: String, fullUrl: String, requestHost: String): Boolean {
        val rule = ruleRaw.trim().lowercase()
        if (rule.isEmpty() || rule.startsWith("!") || rule.startsWith("[")) return false

        // Domain anchor rule: ||example.com^
        if (rule.startsWith("||")) {
            val domain = rule.removePrefix("||").substringBefore("^").substringBefore("/")
            if (domain.isNotEmpty() &&
                (requestHost == domain || requestHost.endsWith(".$domain"))
            ) {
                return true
            }
            return false
        }

        // Substring / wildcard rule
        val clean = rule.trim('*')
        return clean.isNotEmpty() && fullUrl.lowercase().contains(clean)
    }
}
