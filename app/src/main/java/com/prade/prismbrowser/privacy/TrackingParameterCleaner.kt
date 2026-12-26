package com.prade.prismbrowser.privacy

import java.net.URI

/**
 * Removes known tracking query parameters (UTM tags, click IDs, etc.) from URLs
 * without disturbing functional parameters.
 */
object TrackingParameterCleaner {

    private val TRACKING_PARAM_EXACT = setOf(
        "fbclid",
        "gclid",
        "dclid",
        "gbraid",
        "wbraid",
        "yclid",
        "ysclid",
        "msclkid",
        "mc_cid",
        "mc_eid",
        "igshid",
        "igsh",
        "si",
        "_hsenc",
        "_hsmi",
        "hsctatracking",
        "mkt_tok",
        "oly_anon_id",
        "oly_enc_id",
        "vero_conv",
        "vero_id",
        "wickedid",
        "rb_clickid",
        "s_kwcid",
        "spm",
        "__s",
    )

    private val TRACKING_PARAM_PREFIXES = listOf(
        "utm_",
        "mtm_",
        "pk_",
        "hsa_",
    )

    data class CleanResult(
        val cleanedUrl: String,
        val strippedCount: Int,
    )

    fun clean(url: String): CleanResult {
        if (!url.contains('?')) return CleanResult(url, 0)
        val uri = try {
            URI(url)
        } catch (_: Exception) {
            return CleanResult(url, 0)
        }

        val rawQuery = uri.rawQuery ?: return CleanResult(url, 0)
        if (rawQuery.isEmpty()) return CleanResult(url, 0)

        val keptPairs = mutableListOf<String>()
        var stripped = 0

        for (pair in rawQuery.split('&')) {
            if (pair.isEmpty()) continue
            val key = pair.substringBefore('=').lowercase()
            if (isTrackingParam(key)) {
                stripped++
            } else {
                keptPairs.add(pair)
            }
        }

        if (stripped == 0) return CleanResult(url, 0)

        val base = url.substringBefore('?')
        val fragment = url.substringAfter('#', "")
        val rebuilt = buildString {
            append(base)
            if (keptPairs.isNotEmpty()) {
                append('?')
                append(keptPairs.joinToString("&"))
            }
            if (fragment.isNotEmpty() && url.contains('#')) {
                append('#')
                append(fragment)
            }
        }
        return CleanResult(rebuilt, stripped)
    }

    private fun isTrackingParam(key: String): Boolean {
        if (key in TRACKING_PARAM_EXACT) return true
        return TRACKING_PARAM_PREFIXES.any { key.startsWith(it) }
    }
}
