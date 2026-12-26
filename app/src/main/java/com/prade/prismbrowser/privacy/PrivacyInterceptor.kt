package com.prade.prismbrowser.privacy

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import com.prade.prismbrowser.model.BlockedTracker
import java.io.ByteArrayInputStream

/**
 * Evaluates sub-resource requests inside WebView and blocks known third-party trackers
 * and EasyList-style URL patterns unless the current page host is allowlisted by the user.
 */
class PrivacyInterceptor(
    private val isBlockingEnabled: () -> Boolean,
    private val isHostAllowlisted: (String) -> Boolean,
    private val getCustomRules: () -> List<String> = { emptyList() },
    private val onTrackerBlocked: (tabId: String, tracker: BlockedTracker) -> Unit,
) {

    fun shouldIntercept(
        tabId: String,
        request: WebResourceRequest,
        pageUrl: String?,
    ): WebResourceResponse? {
        if (!isBlockingEnabled()) return null
        if (request.isForMainFrame) return null

        val fullUrl = request.url?.toString() ?: return null
        val requestHost = request.url?.host?.lowercase() ?: return null
        val pageHost = pageUrl?.let { UrlResolver.extractHost(it) }

        if (pageHost != null && isHostAllowlisted(pageHost)) {
            return null
        }

        val match = TrackerBlocklist.matchTracker(requestHost, pageHost)
            ?: FilterListEngine.matchCustomOrBuiltinRule(
                fullUrl = fullUrl,
                requestHost = requestHost,
                pageHost = pageHost,
                customRules = getCustomRules(),
            )
            ?: return null

        onTrackerBlocked(
            tabId,
            BlockedTracker(
                host = match.matchedDomain,
                category = match.category,
                count = 1,
            ),
        )

        return WebResourceResponse(
            "text/plain",
            "utf-8",
            ByteArrayInputStream(ByteArray(0)),
        )
    }
}
