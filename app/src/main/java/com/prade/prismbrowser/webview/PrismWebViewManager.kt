package com.prade.prismbrowser.webview

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.os.SystemClock
import android.print.PrintAttributes
import android.print.PrintManager
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.prade.prismbrowser.media.MediaSniffer
import com.prade.prismbrowser.media.VideoExtractorEngine
import com.prade.prismbrowser.model.DetectedMedia
import com.prade.prismbrowser.model.DownloadItem
import com.prade.prismbrowser.model.SiteRule
import com.prade.prismbrowser.model.UserscriptItem
import com.prade.prismbrowser.privacy.AntiFingerprintShield
import com.prade.prismbrowser.privacy.PrivacyInterceptor
import com.prade.prismbrowser.privacy.SpecialUrlHandler
import com.prade.prismbrowser.privacy.TrackingParameterCleaner
import com.prade.prismbrowser.privacy.UrlResolver
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class PrismWebViewManager(
    private val context: Context,
    private val privacyInterceptor: PrivacyInterceptor,
    private val callbacks: Callbacks,
) {
    interface Callbacks {
        fun onPageStarted(tabId: String, url: String)
        fun onUrlUpdated(tabId: String, url: String)
        fun onPageFinished(
            tabId: String,
            url: String,
            title: String,
            canGoBack: Boolean,
            canGoForward: Boolean,
            webView: WebView?,
        )
        fun onProgressChanged(tabId: String, progress: Int)
        fun onTitleChanged(tabId: String, title: String)
        fun onHttpsUpgraded(tabId: String)
        fun onParamsStripped(tabId: String, count: Int)
        fun onMediaDetected(tabId: String, media: DetectedMedia)
        fun onSpecialUrl(action: SpecialUrlHandler.Action.LaunchExternalIntent)
        fun onDownloadStarted(item: DownloadItem)
        fun onEnterFullscreen(view: View, callback: WebChromeClient.CustomViewCallback)
        fun onExitFullscreen()
        fun getPrivacyConfig(): PrivacyFlags
        fun getSiteRule(host: String?): SiteRule?
        fun getMatchingUserscripts(url: String): List<UserscriptItem>
        fun getTorSocksPort(): Int? = null
    }

    data class PrivacyFlags(
        val httpsUpgrade: Boolean,
        val stripTrackingParams: Boolean,
        val sendGpcHeader: Boolean,
        val blockThirdPartyCookies: Boolean,
        val darkWebContent: Boolean,
        val videoSnifferEnabled: Boolean,
        val antiFingerprintEnabled: Boolean,
    )

    data class WebScrollEvent(
        val tabId: String,
        val scrollY: Int,
        val deltaY: Int,
    )

    private val _scrollEvents = MutableSharedFlow<WebScrollEvent>(extraBufferCapacity = 32)
    val scrollEvents: SharedFlow<WebScrollEvent> = _scrollEvents.asSharedFlow()

    private val _findMatchState = MutableStateFlow(0 to 0)
    val findMatchState: StateFlow<Pair<Int, Int>> = _findMatchState.asStateFlow()

    private val webViews = ConcurrentHashMap<String, WebView>()
    private val currentPageUrlByTab = ConcurrentHashMap<String, String>()
    private val currentTitleByTab = ConcurrentHashMap<String, String>()
    private val tabIncognitoByTab = ConcurrentHashMap<String, Boolean>()
    private val upgradedHttpsUrlsByTab = ConcurrentHashMap<String, String>()
    private val failedHttpsHosts = ConcurrentHashMap.newKeySet<String>()
    private val probedUrls = ConcurrentHashMap.newKeySet<String>()
    private val probeExecutor = Executors.newFixedThreadPool(2)

    fun getOrCreateWebView(
        tabId: String,
        isDesktopMode: Boolean,
        isIncognito: Boolean,
    ): WebView {
        tabIncognitoByTab[tabId] = isIncognito
        val existing = webViews[tabId]
        if (existing != null) {
            applyDynamicSettings(existing, isDesktopMode, isIncognito)
            return existing
        }

        val created = createConfiguredWebView(tabId, isDesktopMode, isIncognito)
        webViews[tabId] = created
        return created
    }

    fun getExistingWebView(tabId: String): WebView? = webViews[tabId]

    fun getAllWebViews(): Collection<WebView> = webViews.values

    fun getUserAgent(tabId: String, isDesktopMode: Boolean): String {
        return webViews[tabId]?.settings?.userAgentString
            ?: if (isDesktopMode) DESKTOP_USER_AGENT else MOBILE_USER_AGENT
    }

    fun loadUrl(tabId: String, rawUrl: String) {
        val webView = webViews[tabId] ?: return
        val flags = callbacks.getPrivacyConfig()

        var targetUrl = rawUrl
        if (flags.stripTrackingParams) {
            val cleaned = TrackingParameterCleaner.clean(targetUrl)
            if (cleaned.strippedCount > 0) {
                targetUrl = cleaned.cleanedUrl
                callbacks.onParamsStripped(tabId, cleaned.strippedCount)
            }
        }

        if (flags.httpsUpgrade && targetUrl.startsWith("http://", ignoreCase = true)) {
            val host = UrlResolver.extractHost(targetUrl)
            if (host != null && !UrlResolver.isLocalHost(host) && host !in failedHttpsHosts) {
                val upgraded = "https://" + targetUrl.substring("http://".length)
                upgradedHttpsUrlsByTab[tabId] = targetUrl
                targetUrl = upgraded
                callbacks.onHttpsUpgraded(tabId)
            }
        }

        currentPageUrlByTab[tabId] = targetUrl
        val headers = if (flags.sendGpcHeader) GPC_HEADERS else emptyMap()
        webView.loadUrl(targetUrl, headers)
    }

    fun rescanMedia(tabId: String) {
        val webView = webViews[tabId] ?: return
        webView.evaluateJavascript(MediaSniffer.PAGE_SNIFFER_JS, null)
    }

    fun printPageToPdf(activity: Activity, tabId: String, pageTitle: String): Boolean {
        val webView = webViews[tabId] ?: return false
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: return false
        return runCatching {
            val safeName = pageTitle.ifBlank { "Prism Page" }
                .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                .take(40)
            val jobName = "Prism - $safeName"
            val adapter = webView.createPrintDocumentAdapter(jobName)
            printManager.print(jobName, adapter, PrintAttributes.Builder().build())
            true
        }.getOrDefault(false)
    }

    fun applyThemeToAll(darkWebContent: Boolean) {
        webViews.values.forEach { applyDarkMode(it, darkWebContent) }
    }

    fun applyDesktopMode(tabId: String, isDesktopMode: Boolean, reload: Boolean = true) {
        val webView = webViews[tabId] ?: return
        configureUserAgent(webView.settings, isDesktopMode)
        webView.settings.useWideViewPort = true
        webView.settings.loadWithOverviewMode = true
        if (reload && !webView.url.isNullOrBlank()) {
            webView.reload()
        }
    }

    fun destroyWebView(tabId: String) {
        currentPageUrlByTab.remove(tabId)
        currentTitleByTab.remove(tabId)
        tabIncognitoByTab.remove(tabId)
        upgradedHttpsUrlsByTab.remove(tabId)
        webViews.remove(tabId)?.let { webView ->
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.stopLoading()
            webView.destroy()
        }
    }

    fun destroyAll() {
        probedUrls.clear()
        failedHttpsHosts.clear()
        webViews.keys.toList().forEach { destroyWebView(it) }
    }

    fun dispatchTapAt(tabId: String, xPx: Float, yPx: Float) {
        val webView = webViews[tabId] ?: return
        val downTime = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, xPx, yPx, 0)
        val up = MotionEvent.obtain(downTime, downTime + 45L, MotionEvent.ACTION_UP, xPx, yPx, 0)
        webView.dispatchTouchEvent(down)
        webView.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }

    fun scrollBy(tabId: String, dx: Int, dy: Int) {
        val webView = webViews[tabId] ?: return
        webView.scrollBy(dx, dy)
    }

    fun findInPage(tabId: String, query: String) {
        val webView = webViews[tabId] ?: return
        if (query.isBlank()) {
            webView.clearMatches()
            _findMatchState.value = 0 to 0
        } else {
            webView.findAllAsync(query)
        }
    }

    fun findNextInPage(tabId: String, forward: Boolean) {
        val webView = webViews[tabId] ?: return
        webView.findNext(forward)
    }

    fun clearFindInPage(tabId: String) {
        _findMatchState.value = 0 to 0
        webViews[tabId]?.clearMatches()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(
        tabId: String,
        isDesktopMode: Boolean,
        isIncognito: Boolean,
    ): WebView {
        return WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            isFocusable = true
            isFocusableInTouchMode = true

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                @Suppress("DEPRECATION")
                databaseEnabled = !isIncognito
                allowFileAccess = false
                allowContentAccess = true
                builtInZoomControls = true
                displayZoomControls = false
                useWideViewPort = true
                loadWithOverviewMode = true
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                setSupportZoom(true)
                setSupportMultipleWindows(false)
                safeBrowsingEnabled = true
                configureUserAgent(this, isDesktopMode)
            }

            addJavascriptInterface(MediaBridge(tabId), "PrismMediaBridge")
            applyDynamicSettings(this, isDesktopMode, isIncognito)

            setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                val dy = scrollY - oldScrollY
                if (dy != 0) {
                    _scrollEvents.tryEmit(WebScrollEvent(tabId = tabId, scrollY = scrollY, deltaY = dy))
                }
            }

            setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
                val current = if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0
                _findMatchState.value = current to numberOfMatches
            }

            setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                enqueueDownload(url, userAgent, contentDisposition, mimeType)
            }

            webViewClient = createWebViewClient(tabId)
            webChromeClient = createWebChromeClient(tabId)
        }
    }

    private inner class MediaBridge(private val tabId: String) {
        @JavascriptInterface
        fun onMediaCandidate(
            url: String?,
            mime: String?,
            size: Long,
            source: String?,
            title: String?,
            durationSec: Int,
            qualityHint: String?,
        ) {
            if (url.isNullOrBlank()) return
            if (!callbacks.getPrivacyConfig().videoSnifferEnabled) return
            val pageUrl = currentPageUrlByTab[tabId].orEmpty()
            val resolvedTitle = title?.takeIf { it.isNotBlank() } ?: currentTitleByTab[tabId].orEmpty()
            val classified = MediaSniffer.classify(
                rawUrl = url,
                contentTypeHeader = mime,
                contentLengthBytes = size.takeIf { it > 0 },
                source = source ?: "dom",
                pageUrl = pageUrl,
                title = resolvedTitle,
                durationSec = durationSec,
                qualityHint = qualityHint.orEmpty(),
            ) ?: return
            callbacks.onMediaDetected(tabId, classified)
        }
    }

    private fun applyDynamicSettings(
        webView: WebView,
        isDesktopMode: Boolean,
        isIncognito: Boolean,
    ) {
        val flags = callbacks.getPrivacyConfig()
        configureUserAgent(webView.settings, isDesktopMode)
        applyDarkMode(webView, flags.darkWebContent)

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(!isIncognito)
        cookieManager.setAcceptThirdPartyCookies(
            webView,
            !isIncognito && !flags.blockThirdPartyCookies,
        )
    }

    private fun configureUserAgent(settings: WebSettings, isDesktopMode: Boolean) {
        settings.userAgentString = if (isDesktopMode) DESKTOP_USER_AGENT else MOBILE_USER_AGENT
    }

    @Suppress("DEPRECATION")
    private fun applyDarkMode(webView: WebView, dark: Boolean) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, dark)
        } else if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
            WebSettingsCompat.setForceDark(
                webView.settings,
                if (dark) WebSettingsCompat.FORCE_DARK_ON else WebSettingsCompat.FORCE_DARK_OFF,
            )
        }
    }

    private fun createWebViewClient(tabId: String): WebViewClient {
        return object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                val uri = request?.url ?: return false
                val rawUrl = uri.toString()

                return when (val classified = SpecialUrlHandler.classify(rawUrl)) {
                    is SpecialUrlHandler.Action.LoadInWebView -> {
                        val flags = callbacks.getPrivacyConfig()
                        var target = classified.url
                        var modified = false

                        if (flags.stripTrackingParams) {
                            val clean = TrackingParameterCleaner.clean(target)
                            if (clean.strippedCount > 0) {
                                target = clean.cleanedUrl
                                callbacks.onParamsStripped(tabId, clean.strippedCount)
                                modified = true
                            }
                        }

                        if (flags.httpsUpgrade && target.startsWith("http://", ignoreCase = true)) {
                            val host = UrlResolver.extractHost(target)
                            if (host != null && !UrlResolver.isLocalHost(host) && host !in failedHttpsHosts) {
                                upgradedHttpsUrlsByTab[tabId] = target
                                target = "https://" + target.substring("http://".length)
                                callbacks.onHttpsUpgraded(tabId)
                                modified = true
                            }
                        }

                        if (modified && request.isForMainFrame) {
                            val headers = if (flags.sendGpcHeader) GPC_HEADERS else emptyMap()
                            view?.loadUrl(target, headers)
                            true
                        } else {
                            false
                        }
                    }

                    is SpecialUrlHandler.Action.LaunchExternalIntent -> {
                        callbacks.onSpecialUrl(classified)
                        true
                    }

                    SpecialUrlHandler.Action.Ignore -> true
                }
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?,
            ): WebResourceResponse? {
                if (request == null) return null
                val blocked = privacyInterceptor.shouldIntercept(
                    tabId = tabId,
                    request = request,
                    pageUrl = currentPageUrlByTab[tabId],
                )
                if (blocked != null) return blocked

                val flags = callbacks.getPrivacyConfig()
                if (flags.videoSnifferEnabled && !request.isForMainFrame) {
                    val reqUrl = request.url?.toString().orEmpty()
                    val pageUrl = currentPageUrlByTab[tabId].orEmpty()
                    val pageTitle = currentTitleByTab[tabId].orEmpty()
                    val media = MediaSniffer.classify(
                        rawUrl = reqUrl,
                        contentTypeHeader = null,
                        contentLengthBytes = null,
                        source = "network",
                        pageUrl = pageUrl,
                        title = pageTitle,
                    )
                    if (media != null) {
                        callbacks.onMediaDetected(tabId, media)
                        if (media.sizeBytes == null &&
                            (media.kind == com.prade.prismbrowser.model.MediaKind.VIDEO ||
                                media.kind == com.prade.prismbrowser.model.MediaKind.AUDIO) &&
                            markProbed(reqUrl)
                        ) {
                            val ua = request.requestHeaders["User-Agent"] ?: MOBILE_USER_AGENT
                            val socksPort = callbacks.getTorSocksPort()
                            probeExecutor.execute {
                                val probed = VideoExtractorEngine.probeUrlHeaders(reqUrl, pageUrl, ua, socksPort)
                                val size = probed?.second
                                if (size != null && size > 0L) {
                                    callbacks.onMediaDetected(
                                        tabId,
                                        media.copy(
                                            sizeBytes = size,
                                            contentType = probed.first ?: media.contentType,
                                        ),
                                    )
                                }
                            }
                        }
                    } else if (MediaSniffer.isProbeCandidate(reqUrl) && markProbed(reqUrl)) {
                        val ua = request.requestHeaders["User-Agent"] ?: MOBILE_USER_AGENT
                        val socksPort = callbacks.getTorSocksPort()
                        probeExecutor.execute {
                            val probed = VideoExtractorEngine.probeUrlHeaders(reqUrl, pageUrl, ua, socksPort)
                            if (probed != null) {
                                val classified = MediaSniffer.classify(
                                    rawUrl = reqUrl,
                                    contentTypeHeader = probed.first,
                                    contentLengthBytes = probed.second,
                                    source = "probe",
                                    pageUrl = pageUrl,
                                    title = pageTitle,
                                )
                                if (classified != null) {
                                    callbacks.onMediaDetected(tabId, classified)
                                }
                            }
                        }
                    }
                }
                return null
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                val safeUrl = url ?: return
                val previous = currentPageUrlByTab.put(tabId, safeUrl)
                if (previous != safeUrl) {
                    callbacks.onUrlUpdated(tabId, safeUrl)
                    if (callbacks.getPrivacyConfig().videoSnifferEnabled) {
                        view?.evaluateJavascript(MediaSniffer.PAGE_SNIFFER_JS, null)
                    }
                }
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                val safeUrl = url ?: return
                currentPageUrlByTab[tabId] = safeUrl
                val host = UrlResolver.extractHost(safeUrl)
                val siteRule = callbacks.getSiteRule(host)
                val flags = callbacks.getPrivacyConfig()
                val isIncognito = tabIncognitoByTab[tabId] ?: false
                view?.settings?.javaScriptEnabled = siteRule?.jsEnabled ?: true
                CookieManager.getInstance().setAcceptCookie(!isIncognito && (siteRule?.cookiesEnabled ?: true))

                if ((siteRule?.antiFingerprint ?: flags.antiFingerprintEnabled)) {
                    view?.evaluateJavascript(AntiFingerprintShield.ANTI_FINGERPRINT_JS, null)
                }
                callbacks.onPageStarted(tabId, safeUrl)
            }

            override fun onPageCommitVisible(view: WebView?, url: String?) {
                super.onPageCommitVisible(view, url)
                val safeUrl = url ?: return
                val host = UrlResolver.extractHost(safeUrl)
                val siteRule = callbacks.getSiteRule(host)
                val flags = callbacks.getPrivacyConfig()
                if (siteRule?.antiFingerprint ?: flags.antiFingerprintEnabled) {
                    view?.evaluateJavascript(AntiFingerprintShield.ANTI_FINGERPRINT_JS, null)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                val safeUrl = url ?: currentPageUrlByTab[tabId].orEmpty()
                upgradedHttpsUrlsByTab.remove(tabId)
                val title = view?.title?.takeIf { it.isNotBlank() } ?: safeUrl
                currentTitleByTab[tabId] = title

                val flags = callbacks.getPrivacyConfig()
                if (flags.videoSnifferEnabled) {
                    view?.evaluateJavascript(MediaSniffer.PAGE_SNIFFER_JS, null)
                }
                callbacks.getMatchingUserscripts(safeUrl).forEach { script ->
                    view?.evaluateJavascript("(function(){${script.script}})();", null)
                }

                callbacks.onPageFinished(
                    tabId = tabId,
                    url = safeUrl,
                    title = title,
                    canGoBack = view?.canGoBack() ?: false,
                    canGoForward = view?.canGoForward() ?: false,
                    webView = view,
                )
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    val originalHttp = upgradedHttpsUrlsByTab.remove(tabId)
                    if (originalHttp != null) {
                        UrlResolver.extractHost(originalHttp)?.let { failedHttpsHosts.add(it) }
                        view?.loadUrl(originalHttp)
                    }
                }
            }
        }
    }

    private fun createWebChromeClient(tabId: String): WebChromeClient {
        return object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                callbacks.onProgressChanged(tabId, newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    currentTitleByTab[tabId] = title
                    callbacks.onTitleChanged(tabId, title)
                }
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view != null && callback != null) {
                    callbacks.onEnterFullscreen(view, callback)
                }
            }

            override fun onHideCustomView() {
                callbacks.onExitFullscreen()
            }
        }
    }

    private fun markProbed(url: String): Boolean {
        if (probedUrls.size > 400) {
            probedUrls.clear()
        }
        return probedUrls.add(url)
    }

    private fun enqueueDownload(
        url: String?,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
    ) {
        if (url.isNullOrBlank()) return
        runCatching {
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setMimeType(mimeType)
                val cookies = CookieManager.getInstance().getCookie(url)
                if (!cookies.isNullOrBlank()) addRequestHeader("Cookie", cookies)
                if (!userAgent.isNullOrBlank()) addRequestHeader("User-Agent", userAgent)
                setTitle(fileName)
                setDescription("Downloading via Prism Browser")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            }
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val downloadId = dm.enqueue(request)
            callbacks.onDownloadStarted(
                DownloadItem(
                    fileName = fileName,
                    url = url,
                    systemDownloadId = downloadId,
                    mimeType = mimeType.orEmpty(),
                ),
            )
        }
    }

    companion object {
        private val GPC_HEADERS = mapOf(
            "Sec-GPC" to "1",
            "DNT" to "1",
        )

        private const val MOBILE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

        private const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }
}
