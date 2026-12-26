package com.prade.prismbrowser.privacy

import com.prade.prismbrowser.model.TrackerCategory

/**
 * Curated third-party tracker & ad domain matcher inspired by TrackerRadar.
 * Uses domain-suffix walking and skips first-party requests so sites remain functional.
 */
object TrackerBlocklist {

    private val TRACKER_DOMAINS: Map<String, TrackerCategory> = mapOf(
        // Advertising
        "doubleclick.net" to TrackerCategory.ADVERTISING,
        "googlesyndication.com" to TrackerCategory.ADVERTISING,
        "googleadservices.com" to TrackerCategory.ADVERTISING,
        "adservice.google.com" to TrackerCategory.ADVERTISING,
        "ads.yahoo.com" to TrackerCategory.ADVERTISING,
        "advertising.com" to TrackerCategory.ADVERTISING,
        "adnxs.com" to TrackerCategory.ADVERTISING,
        "criteo.com" to TrackerCategory.ADVERTISING,
        "criteo.net" to TrackerCategory.ADVERTISING,
        "pubmatic.com" to TrackerCategory.ADVERTISING,
        "rubiconproject.com" to TrackerCategory.ADVERTISING,
        "openx.net" to TrackerCategory.ADVERTISING,
        "casalemedia.com" to TrackerCategory.ADVERTISING,
        "taboola.com" to TrackerCategory.ADVERTISING,
        "outbrain.com" to TrackerCategory.ADVERTISING,
        "amazon-adsystem.com" to TrackerCategory.ADVERTISING,
        "ads-twitter.com" to TrackerCategory.ADVERTISING,
        "moatads.com" to TrackerCategory.ADVERTISING,
        "media.net" to TrackerCategory.ADVERTISING,
        "adroll.com" to TrackerCategory.ADVERTISING,
        "smartadserver.com" to TrackerCategory.ADVERTISING,
        "bidswitch.net" to TrackerCategory.ADVERTISING,
        "sharethrough.com" to TrackerCategory.ADVERTISING,
        "triplelift.com" to TrackerCategory.ADVERTISING,
        "3lift.com" to TrackerCategory.ADVERTISING,

        // Analytics & Telemetry
        "google-analytics.com" to TrackerCategory.ANALYTICS,
        "analytics.google.com" to TrackerCategory.ANALYTICS,
        "googletagmanager.com" to TrackerCategory.ANALYTICS,
        "scorecardresearch.com" to TrackerCategory.ANALYTICS,
        "quantserve.com" to TrackerCategory.ANALYTICS,
        "chartbeat.com" to TrackerCategory.ANALYTICS,
        "chartbeat.net" to TrackerCategory.ANALYTICS,
        "segment.io" to TrackerCategory.ANALYTICS,
        "segment.com" to TrackerCategory.ANALYTICS,
        "mixpanel.com" to TrackerCategory.ANALYTICS,
        "amplitude.com" to TrackerCategory.ANALYTICS,
        "omtrdc.net" to TrackerCategory.ANALYTICS,
        "demdex.net" to TrackerCategory.ANALYTICS,
        "newrelic.com" to TrackerCategory.ANALYTICS,
        "nr-data.net" to TrackerCategory.ANALYTICS,
        "branch.io" to TrackerCategory.ANALYTICS,
        "app.link" to TrackerCategory.ANALYTICS,
        "appsflyer.com" to TrackerCategory.ANALYTICS,
        "adjust.com" to TrackerCategory.ANALYTICS,
        "heapanalytics.com" to TrackerCategory.ANALYTICS,
        "stats.wp.com" to TrackerCategory.ANALYTICS,
        "pendo.io" to TrackerCategory.ANALYTICS,

        // Social Tracking
        "connect.facebook.net" to TrackerCategory.SOCIAL,
        "facebook.net" to TrackerCategory.SOCIAL,
        "pixel.facebook.com" to TrackerCategory.SOCIAL,
        "analytics.tiktok.com" to TrackerCategory.SOCIAL,
        "ads.linkedin.com" to TrackerCategory.SOCIAL,
        "snap.licdn.com" to TrackerCategory.SOCIAL,
        "px.ads.linkedin.com" to TrackerCategory.SOCIAL,
        "ct.pinterest.com" to TrackerCategory.SOCIAL,
        "sc-static.net" to TrackerCategory.SOCIAL,
        "tr.snapchat.com" to TrackerCategory.SOCIAL,

        // Session Replay & Fingerprinting
        "hotjar.com" to TrackerCategory.FINGERPRINTING,
        "hotjar.io" to TrackerCategory.FINGERPRINTING,
        "fullstory.com" to TrackerCategory.FINGERPRINTING,
        "clarity.ms" to TrackerCategory.FINGERPRINTING,
        "mouseflow.com" to TrackerCategory.FINGERPRINTING,
        "crazyegg.com" to TrackerCategory.FINGERPRINTING,
        "luckyorange.com" to TrackerCategory.FINGERPRINTING,
        "fpjs.io" to TrackerCategory.FINGERPRINTING,
        "fingerprintjs.com" to TrackerCategory.FINGERPRINTING,
        "perimeterx.net" to TrackerCategory.FINGERPRINTING,
    )

    data class MatchResult(
        val matchedDomain: String,
        val category: TrackerCategory,
    )

    fun matchTracker(requestHost: String?, pageHost: String?): MatchResult? {
        if (requestHost.isNullOrBlank()) return null
        val normalizedRequest = requestHost.lowercase().trimEnd('.')
        val normalizedPage = pageHost?.lowercase()?.trimEnd('.')

        // Do not block first-party resources on the exact same root domain.
        if (normalizedPage != null && isSameSite(normalizedRequest, normalizedPage)) {
            return null
        }

        var candidate = normalizedRequest
        while (candidate.contains('.')) {
            val category = TRACKER_DOMAINS[candidate]
            if (category != null) {
                return MatchResult(candidate, category)
            }
            candidate = candidate.substringAfter('.')
        }
        return null
    }

    fun isSameSite(hostA: String, hostB: String): Boolean {
        if (hostA == hostB) return true
        return hostA.endsWith(".$hostB") || hostB.endsWith(".$hostA")
    }
}
