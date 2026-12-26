package com.prade.prismbrowser.privacy

import android.content.Intent
import android.net.Uri
import java.net.URISyntaxException

/**
 * Classifies navigated URLs so external schemes (tel:, mailto:, intent://) are handled safely
 * without letting arbitrary schemes execute or crash the WebView.
 */
object SpecialUrlHandler {

    sealed interface Action {
        data class LoadInWebView(val url: String) : Action
        data class LaunchExternalIntent(val intent: Intent, val fallbackUrl: String? = null) : Action
        data object Ignore : Action
    }

    fun classify(url: String): Action {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return Action.Ignore

        val scheme = trimmed.substringBefore(':', "").lowercase()
        return when (scheme) {
            "http", "https", "about" -> Action.LoadInWebView(trimmed)
            "tel", "mailto", "sms" -> {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                Action.LaunchExternalIntent(intent)
            }
            "intent" -> parseIntentUri(trimmed)
            "market" -> {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                Action.LaunchExternalIntent(intent)
            }
            "javascript", "data", "file", "content" -> Action.Ignore
            else -> Action.Ignore
        }
    }

    private fun parseIntentUri(uriString: String): Action {
        return try {
            val intent = Intent.parseUri(uriString, Intent.URI_INTENT_SCHEME).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                component = null
                selector = null
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val fallback = intent.getStringExtra("browser_fallback_url")
                ?.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
            Action.LaunchExternalIntent(intent, fallbackUrl = fallback)
        } catch (_: URISyntaxException) {
            Action.Ignore
        }
    }
}
