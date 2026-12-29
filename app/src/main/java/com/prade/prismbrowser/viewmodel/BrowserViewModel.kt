package com.prade.prismbrowser.viewmodel

import android.app.Activity
import android.app.Application
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.net.VpnService
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.prade.prismbrowser.data.BrowserPreferencesStore
import com.prade.prismbrowser.data.IpCheckRepository
import com.prade.prismbrowser.data.NewsRepository
import com.prade.prismbrowser.data.ThumbnailStore
import com.prade.prismbrowser.data.WeatherRepository
import com.prade.prismbrowser.media.MediaDownloader
import com.prade.prismbrowser.media.MediaSniffer
import com.prade.prismbrowser.media.VideoExtractorEngine
import com.prade.prismbrowser.model.BlockedTracker
import com.prade.prismbrowser.model.BookmarkItem
import com.prade.prismbrowser.model.BrowserSettings
import com.prade.prismbrowser.model.BrowserTab
import com.prade.prismbrowser.model.DetectedMedia
import com.prade.prismbrowser.model.DohProvider
import com.prade.prismbrowser.model.DownloadItem
import com.prade.prismbrowser.model.ExtractedFormatOption
import com.prade.prismbrowser.model.ExtractedPageMedia
import com.prade.prismbrowser.model.GlassIntensity
import com.prade.prismbrowser.model.HistoryItem
import com.prade.prismbrowser.model.MediaKind
import com.prade.prismbrowser.model.MediaVariant
import com.prade.prismbrowser.model.NewsArticle
import com.prade.prismbrowser.model.NewsCategory
import com.prade.prismbrowser.model.OmniboxSuggestion
import com.prade.prismbrowser.model.PublicIpInfo
import com.prade.prismbrowser.model.SiteRule
import com.prade.prismbrowser.model.SpeedDialItem
import com.prade.prismbrowser.model.SuggestionSource
import com.prade.prismbrowser.model.TabWorkspace
import com.prade.prismbrowser.model.ThemeMode
import com.prade.prismbrowser.model.ThemePalette
import com.prade.prismbrowser.model.UserscriptItem
import com.prade.prismbrowser.model.VpnConnectionState
import com.prade.prismbrowser.model.VpnMode
import com.prade.prismbrowser.model.VpnProfile
import com.prade.prismbrowser.model.VpnStatusUi
import com.prade.prismbrowser.model.WeatherInfo
import com.prade.prismbrowser.privacy.OmniboxSuggestionsProvider
import com.prade.prismbrowser.privacy.PrivacyInterceptor
import com.prade.prismbrowser.privacy.SearchEngine
import com.prade.prismbrowser.privacy.SpecialUrlHandler
import com.prade.prismbrowser.privacy.UrlResolver
import com.prade.prismbrowser.privacy.WebDataWiper
import com.prade.prismbrowser.vpn.PrismLocalDnsVpnService
import com.prade.prismbrowser.vpn.TorProxyManager
import com.prade.prismbrowser.vpn.WireGuardTunnelManager
import com.prade.prismbrowser.webview.PrismWebViewManager
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ActiveSheet {
    NONE,
    TABS,
    PRIVACY_DASHBOARD,
    MEDIA_SNIFFER,
    VPN,
    BOOKMARKS_HISTORY,
    DOWNLOADS,
    SETTINGS,
}

data class FullscreenState(
    val view: View,
    val callback: WebChromeClient.CustomViewCallback,
)

data class BrowserUiState(
    val tabs: List<BrowserTab>,
    val activeTabId: String,
    val activeWorkspace: TabWorkspace = TabWorkspace.PERSONAL,
    val settings: BrowserSettings,
    val bookmarks: List<BookmarkItem>,
    val history: List<HistoryItem>,
    val downloads: List<DownloadItem> = emptyList(),
    val speedDials: List<SpeedDialItem>,
    val allowlistedHosts: Set<String> = emptySet(),
    val siteRules: Map<String, SiteRule> = emptyMap(),
    val userscripts: List<UserscriptItem> = emptyList(),
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val isTvMode: Boolean = false,
    val tvCursorEnabled: Boolean = true,
    val isBurningData: Boolean = false,
    val statusBanner: String? = null,
    val fullscreenState: FullscreenState? = null,
    val omniboxSuggestions: List<OmniboxSuggestion> = emptyList(),
    val weather: WeatherInfo? = null,
    val isWeatherLoading: Boolean = false,
    val selectedNewsCategory: NewsCategory = NewsCategory.TOP,
    val newsArticles: List<NewsArticle> = emptyList(),
    val isNewsLoading: Boolean = false,
    val downloadingMediaIds: Set<String> = emptySet(),
    val downloadingMediaProgress: Map<String, Float> = emptyMap(),
    val mediaDownloadError: String? = null,
    val downloadFolderUri: String = "",
    val downloadFolderLabel: String = "Downloads/PrismBrowser",
    val ytDlpVersion: String = "",
    val extractedMedia: ExtractedPageMedia? = null,
    val isExtractingMedia: Boolean = false,
    val extractorError: String? = null,
    val extractorDownloadProgress: Float? = null,
    val isUpdatingExtractor: Boolean = false,
    val vpnStatus: VpnStatusUi = VpnStatusUi(),
    val vpnProfiles: List<VpnProfile> = emptyList(),
    val activeVpnProfileId: String = "",
    val generatedWgKeyPair: Pair<String, String>? = null,
    val publicIpInfo: PublicIpInfo? = null,
    val isCheckingPublicIp: Boolean = false,
) {
    val activeTab: BrowserTab
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()

    val isCurrentPageBookmarked: Boolean
        get() {
            val currentUrl = activeTab.url
            return currentUrl.isNotBlank() && bookmarks.any { it.url == currentUrl }
        }

    val currentHost: String?
        get() = UrlResolver.extractHost(activeTab.url)

    val isCurrentHostAllowlisted: Boolean
        get() = currentHost?.let { it in allowlistedHosts } ?: false

    val currentSiteRule: SiteRule?
        get() = currentHost?.let { siteRules[it] }
}

sealed interface BrowserEvent {
    data class LaunchIntent(val intent: Intent, val fallbackUrl: String?) : BrowserEvent
    data class RequestVpnPermission(val intent: Intent) : BrowserEvent
    data object RequestRuntimePermissions : BrowserEvent
    data object RequestLocationPermission : BrowserEvent
    data class RequestSaveAs(val media: DetectedMedia, val suggestedName: String) : BrowserEvent
    data object RequestChooseDownloadFolder : BrowserEvent
    data object RequestChooseWallpaper : BrowserEvent
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val store = BrowserPreferencesStore(application)
    private val thumbnailStore = ThumbnailStore(application)
    private val wgManager = WireGuardTunnelManager(application)
    private val torManager = TorProxyManager(application)
    private val _events = MutableSharedFlow<BrowserEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<BrowserEvent> = _events.asSharedFlow()

    private val isTvDevice: Boolean =
        (application.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) ==
            Configuration.UI_MODE_TYPE_TELEVISION

    private val initialSettings = store.loadSettings().let { loaded ->
        if (isTvDevice && !loaded.desktopModeDefault) {
            loaded.copy(desktopModeDefault = true)
        } else {
            loaded
        }
    }

    private val initialTab = BrowserTab(
        isDesktopMode = initialSettings.desktopModeDefault,
        workspaceId = TabWorkspace.PERSONAL.id,
    )

    private val _uiState = MutableStateFlow(
        BrowserUiState(
            tabs = listOf(initialTab),
            activeTabId = initialTab.id,
            settings = initialSettings,
            bookmarks = store.loadBookmarks(),
            history = store.loadHistory(),
            downloads = store.loadDownloads(),
            speedDials = store.defaultSpeedDials(),
            allowlistedHosts = store.loadAllowlistedHosts(),
            siteRules = store.loadSiteRules(),
            userscripts = store.loadUserscripts(),
            isTvMode = isTvDevice,
            tvCursorEnabled = isTvDevice,
            vpnProfiles = store.loadVpnProfiles(),
            activeVpnProfileId = store.loadActiveVpnProfileId(),
            downloadFolderUri = store.loadDownloadFolderUri(),
            downloadFolderLabel = store.loadDownloadFolderLabel(),
            ytDlpVersion = VideoExtractorEngine.getExtractorVersion(application),
            vpnStatus = VpnStatusUi(
                browserOnlySplitTunnel = store.loadVpnSplitTunnel(),
                dohProvider = store.loadDohProvider(),
            ),
        ),
    )
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private var systemDarkTheme: Boolean = false
    private var suggestJob: Job? = null
    private var wgStatsJob: Job? = null
    private var settingsSaveJob: Job? = null
    private var pendingVpnModeAfterConsent: VpnMode? = null

    private val privacyInterceptor = PrivacyInterceptor(
        isBlockingEnabled = { _uiState.value.settings.adTrackerBlocking },
        isHostAllowlisted = { host -> host in _uiState.value.allowlistedHosts },
        getCustomRules = { _uiState.value.settings.customFilterRules },
        onTrackerBlocked = { tabId, tracker -> recordBlockedTracker(tabId, tracker) },
    )

    val webViewManager = PrismWebViewManager(
        context = application,
        privacyInterceptor = privacyInterceptor,
        callbacks = object : PrismWebViewManager.Callbacks {
            override fun onPageStarted(tabId: String, url: String) {
                updateTab(tabId) { tab ->
                    val sameOriginReset = UrlResolver.extractHost(tab.url) != UrlResolver.extractHost(url) ||
                        tab.url != url
                    tab.copy(
                        url = url,
                        isLoading = true,
                        progress = 12,
                        isHttps = url.startsWith("https://", ignoreCase = true),
                        blockedTrackers = emptyList(),
                        detectedMedia = if (sameOriginReset) emptyList() else tab.detectedMedia,
                    )
                }
                if (tabId == _uiState.value.activeTabId) {
                    _uiState.update { it.copy(extractedMedia = null, extractorError = null) }
                }
            }

            override fun onUrlUpdated(tabId: String, url: String) {
                updateTab(tabId) { tab ->
                    tab.copy(
                        url = url,
                        isHttps = url.startsWith("https://", ignoreCase = true),
                        detectedMedia = if (tab.url != url) emptyList() else tab.detectedMedia,
                    )
                }
                if (tabId == _uiState.value.activeTabId) {
                    _uiState.update { it.copy(extractedMedia = null, extractorError = null) }
                }
            }

            override fun onPageFinished(
                tabId: String,
                url: String,
                title: String,
                canGoBack: Boolean,
                canGoForward: Boolean,
                webView: WebView?,
            ) {
                updateTab(tabId) { tab ->
                    tab.copy(
                        url = url,
                        title = title,
                        isLoading = false,
                        progress = 100,
                        canGoBack = canGoBack,
                        canGoForward = canGoForward,
                        isHttps = url.startsWith("https://", ignoreCase = true),
                    )
                }
                val tab = _uiState.value.tabs.firstOrNull { it.id == tabId }
                if (tab != null && !tab.isIncognito && url.startsWith("http")) {
                    addToHistory(title = title, url = url, thumbnailPath = tab.thumbnailPath)
                    if (webView != null) {
                        viewModelScope.launch {
                            delay(350)
                            val thumbPath = thumbnailStore.captureAndSave(webView, url)
                            if (thumbPath != null) {
                                attachThumbnail(tabId, url, thumbPath)
                            }
                        }
                    }
                }
            }

            override fun onProgressChanged(tabId: String, progress: Int) {
                val existing = _uiState.value.tabs.firstOrNull { it.id == tabId }
                if (existing?.progress == progress) return
                updateTab(tabId) { tab ->
                    tab.copy(
                        progress = progress,
                        isLoading = progress in 1..99,
                    )
                }
            }

            override fun onTitleChanged(tabId: String, title: String) {
                updateTab(tabId) { it.copy(title = title) }
            }

            override fun onHttpsUpgraded(tabId: String) {
                updateTab(tabId) { it.copy(httpsUpgradedCount = it.httpsUpgradedCount + 1) }
                updateSettings {
                    it.copy(totalLifetimeHttpsUpgrades = it.totalLifetimeHttpsUpgrades + 1)
                }
            }

            override fun onParamsStripped(tabId: String, count: Int) {
                updateTab(tabId) { it.copy(strippedParamsCount = it.strippedParamsCount + count) }
                updateSettings {
                    it.copy(totalLifetimeParamsStripped = it.totalLifetimeParamsStripped + count)
                }
            }

            override fun onMediaDetected(tabId: String, media: DetectedMedia) {
                recordDetectedMedia(tabId, media)
            }

            override fun onSpecialUrl(action: SpecialUrlHandler.Action.LaunchExternalIntent) {
                _events.tryEmit(BrowserEvent.LaunchIntent(action.intent, action.fallbackUrl))
            }

            override fun onDownloadStarted(item: DownloadItem) {
                recordDownloadItem(item, "Downloading ${item.fileName}")
            }

            override fun onEnterFullscreen(view: View, callback: WebChromeClient.CustomViewCallback) {
                _uiState.update { it.copy(fullscreenState = FullscreenState(view, callback)) }
            }

            override fun onExitFullscreen() {
                _uiState.update { it.copy(fullscreenState = null) }
            }

            override fun getPrivacyConfig(): PrismWebViewManager.PrivacyFlags {
                val s = _uiState.value.settings
                return PrismWebViewManager.PrivacyFlags(
                    httpsUpgrade = s.httpsUpgrade,
                    stripTrackingParams = s.stripTrackingParams,
                    sendGpcHeader = s.sendGpcHeader,
                    blockThirdPartyCookies = s.blockThirdPartyCookies,
                    darkWebContent = isEffectiveDarkTheme(),
                    videoSnifferEnabled = s.videoSnifferEnabled,
                    antiFingerprintEnabled = s.antiFingerprintEnabled,
                )
            }

            override fun getSiteRule(host: String?): SiteRule? {
                if (host == null) return null
                return _uiState.value.siteRules[host]
            }

            override fun getMatchingUserscripts(url: String): List<UserscriptItem> {
                if (!url.startsWith("http")) return emptyList()
                return _uiState.value.userscripts.filter { script ->
                    script.enabled &&
                        (script.urlContains.isBlank() ||
                            script.urlContains == "*" ||
                            url.contains(script.urlContains, ignoreCase = true))
                }
            }

            override fun getTorSocksPort(): Int? {
                val status = _uiState.value.vpnStatus
                return if (status.mode == VpnMode.TOR_ONION && status.torSocksPort > 0) {
                    status.torSocksPort
                } else {
                    null
                }
            }
        },
    )

    init {
        if (initialSettings.showHomeWeatherAndNews) {
            refreshWeather()
            refreshNews(NewsCategory.TOP)
        }
        observeLocalDohVpn()
        observeTorVpn()
        wgManager.setStateListener { connState ->
            _uiState.update { state ->
                if (state.vpnStatus.mode == VpnMode.WIREGUARD || connState == VpnConnectionState.CONNECTED) {
                    state.copy(
                        vpnStatus = state.vpnStatus.copy(
                            mode = if (connState == VpnConnectionState.DISCONNECTED) VpnMode.OFF else VpnMode.WIREGUARD,
                            connectionState = connState,
                        ),
                    )
                } else {
                    state
                }
            }
        }
    }

    private fun observeLocalDohVpn() {
        viewModelScope.launch {
            PrismLocalDnsVpnService.isRunning.collect { running ->
                _uiState.update { state ->
                    if (state.vpnStatus.mode == VpnMode.LOCAL_DOH || running) {
                        state.copy(
                            vpnStatus = state.vpnStatus.copy(
                                mode = if (running) VpnMode.LOCAL_DOH else VpnMode.OFF,
                                connectionState = if (running) VpnConnectionState.CONNECTED else VpnConnectionState.DISCONNECTED,
                            ),
                        )
                    } else {
                        state
                    }
                }
            }
        }
        viewModelScope.launch {
            PrismLocalDnsVpnService.blockedQueries.collect { count ->
                _uiState.update { state ->
                    state.copy(vpnStatus = state.vpnStatus.copy(blockedDnsQueries = count))
                }
            }
        }
    }

    private fun observeTorVpn() {
        viewModelScope.launch {
            var lastConn = VpnConnectionState.DISCONNECTED
            torManager.state.collect { tor ->
                _uiState.update { state ->
                    val shouldUpdate = state.vpnStatus.mode == VpnMode.TOR_ONION ||
                        tor.connectionState != VpnConnectionState.DISCONNECTED
                    if (!shouldUpdate) {
                        state
                    } else {
                        state.copy(
                            vpnStatus = state.vpnStatus.copy(
                                mode = if (tor.connectionState == VpnConnectionState.DISCONNECTED) {
                                    VpnMode.OFF
                                } else {
                                    VpnMode.TOR_ONION
                                },
                                connectionState = tor.connectionState,
                                activeProfileName = "Tor Onion Network",
                                torSocksPort = tor.socksPort,
                                torBootstrapStatus = tor.bootstrapMessage,
                                errorMessage = tor.errorMessage,
                            ),
                        )
                    }
                }
                if (tor.connectionState == VpnConnectionState.CONNECTED &&
                    lastConn != VpnConnectionState.CONNECTED
                ) {
                    showStatus("Tor connected • Public IP rotated")
                    checkPublicIp()
                }
                lastConn = tor.connectionState
            }
        }
    }

    // --- VPN Actions ---

    fun startTorVpn() {
        _events.tryEmit(BrowserEvent.RequestRuntimePermissions)
        viewModelScope.launch {
            when (_uiState.value.vpnStatus.mode) {
                VpnMode.LOCAL_DOH -> stopLocalDohService()
                VpnMode.WIREGUARD -> wgManager.disconnect()
                else -> Unit
            }
            _uiState.update {
                it.copy(
                    vpnStatus = it.vpnStatus.copy(
                        mode = VpnMode.TOR_ONION,
                        connectionState = VpnConnectionState.CONNECTING,
                        activeProfileName = "Tor Onion Network",
                        torBootstrapStatus = "Starting Tor onion daemon…",
                        errorMessage = null,
                    ),
                )
            }
            torManager.start()
        }
    }

    fun requestNewTorIdentity() {
        viewModelScope.launch {
            torManager.requestNewIdentity().fold(
                onSuccess = {
                    showStatus("New Tor circuit requested…")
                    delay(1200)
                    checkPublicIp()
                },
                onFailure = { err ->
                    showStatus(err.message ?: "Tor not connected")
                },
            )
        }
    }

    fun startLocalDohVpn() {
        _events.tryEmit(BrowserEvent.RequestRuntimePermissions)
        viewModelScope.launch {
            if (_uiState.value.vpnStatus.mode == VpnMode.TOR_ONION) {
                torManager.stop()
            }
            if (_uiState.value.vpnStatus.mode == VpnMode.WIREGUARD) {
                wgManager.disconnect()
            }
            val prepareIntent = VpnService.prepare(getApplication())
            if (prepareIntent != null) {
                pendingVpnModeAfterConsent = VpnMode.LOCAL_DOH
                _events.tryEmit(BrowserEvent.RequestVpnPermission(prepareIntent))
                return@launch
            }
            launchLocalDohService()
        }
    }

    fun startWireGuardVpn() {
        _events.tryEmit(BrowserEvent.RequestRuntimePermissions)
        viewModelScope.launch {
            val profile = _uiState.value.vpnProfiles.firstOrNull {
                it.id == _uiState.value.activeVpnProfileId
            } ?: _uiState.value.vpnProfiles.firstOrNull()

            if (profile == null) {
                showStatus("Add a WireGuard .conf profile first")
                return@launch
            }

            if (_uiState.value.vpnStatus.mode == VpnMode.TOR_ONION) {
                torManager.stop()
            }
            if (_uiState.value.vpnStatus.mode == VpnMode.LOCAL_DOH) {
                stopLocalDohService()
            }

            val prepareIntent = VpnService.prepare(getApplication())
            if (prepareIntent != null) {
                pendingVpnModeAfterConsent = VpnMode.WIREGUARD
                _events.tryEmit(BrowserEvent.RequestVpnPermission(prepareIntent))
                return@launch
            }
            connectWireGuardInternal(profile)
        }
    }

    fun onVpnPermissionResult(granted: Boolean) {
        val pending = pendingVpnModeAfterConsent
        pendingVpnModeAfterConsent = null
        if (!granted) {
            showStatus("VPN permission denied")
            return
        }
        when (pending) {
            VpnMode.LOCAL_DOH -> launchLocalDohService()
            VpnMode.WIREGUARD -> startWireGuardVpn()
            else -> Unit
        }
    }

    private fun launchLocalDohService() {
        val status = _uiState.value.vpnStatus
        val intent = Intent(getApplication(), PrismLocalDnsVpnService::class.java).apply {
            action = PrismLocalDnsVpnService.ACTION_START
            putExtra(PrismLocalDnsVpnService.EXTRA_DOH_PROVIDER, status.dohProvider.name)
            putExtra(PrismLocalDnsVpnService.EXTRA_BROWSER_ONLY, status.browserOnlySplitTunnel)
        }
        ContextCompat.startForegroundService(getApplication(), intent)
        _uiState.update {
            it.copy(
                vpnStatus = it.vpnStatus.copy(
                    mode = VpnMode.LOCAL_DOH,
                    connectionState = VpnConnectionState.CONNECTED,
                    activeProfileName = status.dohProvider.label,
                    errorMessage = null,
                ),
                statusBanner = "DoH Privacy Shield connected (${status.dohProvider.label})",
            )
        }
        viewModelScope.launch {
            delay(800)
            checkPublicIp()
        }
    }

    private fun stopLocalDohService() {
        val intent = Intent(getApplication(), PrismLocalDnsVpnService::class.java).apply {
            action = PrismLocalDnsVpnService.ACTION_STOP
        }
        getApplication<Application>().startService(intent)
    }

    private suspend fun connectWireGuardInternal(profile: VpnProfile) {
        val split = _uiState.value.vpnStatus.browserOnlySplitTunnel
        _uiState.update {
            it.copy(
                vpnStatus = it.vpnStatus.copy(
                    mode = VpnMode.WIREGUARD,
                    connectionState = VpnConnectionState.CONNECTING,
                    activeProfileName = profile.name,
                    errorMessage = null,
                ),
            )
        }
        val result = wgManager.connect(profile, split)
        result.fold(
            onSuccess = {
                _uiState.update {
                    it.copy(
                        vpnStatus = it.vpnStatus.copy(
                            mode = VpnMode.WIREGUARD,
                            connectionState = VpnConnectionState.CONNECTED,
                            activeProfileName = profile.name,
                        ),
                        statusBanner = "WireGuard connected (${profile.name})",
                    )
                }
                startWgStatsPolling()
                delay(800)
                checkPublicIp()
            },
            onFailure = { err ->
                _uiState.update {
                    it.copy(
                        vpnStatus = it.vpnStatus.copy(
                            mode = VpnMode.OFF,
                            connectionState = VpnConnectionState.ERROR,
                            errorMessage = err.message ?: "WireGuard handshake failed",
                        ),
                        statusBanner = "WireGuard error: ${err.message ?: "Invalid config"}",
                    )
                }
            },
        )
    }

    private fun startWgStatsPolling() {
        wgStatsJob?.cancel()
        wgStatsJob = viewModelScope.launch {
            while (isActive && _uiState.value.vpnStatus.mode == VpnMode.WIREGUARD) {
                val (rx, tx) = wgManager.getTrafficStats()
                _uiState.update {
                    it.copy(vpnStatus = it.vpnStatus.copy(rxBytes = rx, txBytes = tx))
                }
                delay(1500)
            }
        }
    }

    fun disconnectVpn() {
        wgStatsJob?.cancel()
        viewModelScope.launch {
            when (_uiState.value.vpnStatus.mode) {
                VpnMode.TOR_ONION -> torManager.stop()
                VpnMode.LOCAL_DOH -> stopLocalDohService()
                VpnMode.WIREGUARD -> wgManager.disconnect()
                VpnMode.OFF -> Unit
            }
            _uiState.update {
                it.copy(
                    vpnStatus = it.vpnStatus.copy(
                        mode = VpnMode.OFF,
                        connectionState = VpnConnectionState.DISCONNECTED,
                        rxBytes = 0L,
                        txBytes = 0L,
                        torSocksPort = 0,
                        torBootstrapStatus = "",
                        errorMessage = null,
                    ),
                    statusBanner = "VPN disconnected",
                )
            }
            delay(600)
            checkPublicIp()
        }
    }

    fun checkPublicIp() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingPublicIp = true) }
            val socksPort = _uiState.value.vpnStatus.let {
                if (it.mode == VpnMode.TOR_ONION && it.torSocksPort > 0) it.torSocksPort else null
            }
            val result = IpCheckRepository.fetchPublicIp(socksPort)
            _uiState.update { state ->
                state.copy(
                    publicIpInfo = result.getOrNull() ?: state.publicIpInfo,
                    isCheckingPublicIp = false,
                )
            }
        }
    }

    fun addVpnProfile(name: String, rawConfig: String): Boolean {
        if (!WireGuardTunnelManager.isValidWireGuardConfig(rawConfig)) {
            showStatus("Invalid WireGuard config: needs [Interface], PrivateKey, [Peer], PublicKey, Endpoint")
            return false
        }
        val profile = VpnProfile(
            name = name.trim().ifBlank { "My WireGuard Server" },
            wireguardConfig = rawConfig.trim(),
            endpointHost = WireGuardTunnelManager.extractEndpointHost(rawConfig),
        )
        val updated = listOf(profile) + _uiState.value.vpnProfiles
        store.saveVpnProfiles(updated)
        store.saveActiveVpnProfileId(profile.id)
        _uiState.update {
            it.copy(
                vpnProfiles = updated,
                activeVpnProfileId = profile.id,
                statusBanner = "Saved VPN profile: ${profile.name}",
            )
        }
        return true
    }

    fun selectVpnProfile(id: String) {
        store.saveActiveVpnProfileId(id)
        _uiState.update { it.copy(activeVpnProfileId = id) }
    }

    fun removeVpnProfile(id: String) {
        val updated = _uiState.value.vpnProfiles.filterNot { it.id == id }
        val nextActive = if (_uiState.value.activeVpnProfileId == id) {
            updated.firstOrNull()?.id.orEmpty()
        } else {
            _uiState.value.activeVpnProfileId
        }
        store.saveVpnProfiles(updated)
        store.saveActiveVpnProfileId(nextActive)
        _uiState.update { it.copy(vpnProfiles = updated, activeVpnProfileId = nextActive) }
    }

    fun setVpnSplitTunnel(browserOnly: Boolean) {
        store.saveVpnSplitTunnel(browserOnly)
        _uiState.update {
            it.copy(vpnStatus = it.vpnStatus.copy(browserOnlySplitTunnel = browserOnly))
        }
    }

    fun setDohProvider(provider: DohProvider) {
        store.saveDohProvider(provider)
        _uiState.update {
            it.copy(vpnStatus = it.vpnStatus.copy(dohProvider = provider))
        }
    }

    fun generateWireGuardKeyPair() {
        val kp = wgManager.generateClientKeyPair()
        _uiState.update { it.copy(generatedWgKeyPair = kp) }
    }

    // --- Phase 1 Video Extractor (yt-dlp + FFmpeg) ---

    fun requestChooseDownloadFolder() {
        _events.tryEmit(BrowserEvent.RequestChooseDownloadFolder)
    }

    fun onDownloadFolderPicked(treeUri: Uri?) {
        if (treeUri == null) return
        val lastSeg = treeUri.lastPathSegment?.substringAfterLast(':')?.ifBlank { "Selected Folder" }
            ?: "Selected Folder"
        val label = "Folder: $lastSeg"
        store.saveDownloadFolder(treeUri.toString(), label)
        _uiState.update {
            it.copy(
                downloadFolderUri = treeUri.toString(),
                downloadFolderLabel = label,
                statusBanner = "Save location set to $label",
            )
        }
    }

    fun resetDownloadFolderToDefault() {
        store.saveDownloadFolder("", "Downloads/PrismBrowser")
        _uiState.update {
            it.copy(
                downloadFolderUri = "",
                downloadFolderLabel = "Downloads/PrismBrowser",
                statusBanner = "Save location reset to Downloads/PrismBrowser",
            )
        }
    }

    fun extractCurrentPageMedia() {
        val active = _uiState.value.activeTab
        if (active.isHome || !active.url.startsWith("http")) {
            _uiState.update { it.copy(extractorError = "Open a webpage with a video first.") }
            return
        }
        val ua = webViewManager.getUserAgent(active.id, active.isDesktopMode)
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isExtractingMedia = true,
                    extractorError = null,
                    ytDlpVersion = VideoExtractorEngine.getExtractorVersion(getApplication()),
                )
            }
            val result = VideoExtractorEngine.extractPageMedia(getApplication(), active.url, ua)
            _uiState.update { state ->
                result.fold(
                    onSuccess = { extracted ->
                        state.copy(
                            isExtractingMedia = false,
                            extractedMedia = extracted,
                            extractorError = null,
                            ytDlpVersion = VideoExtractorEngine.getExtractorVersion(getApplication()),
                        )
                    },
                    onFailure = { err ->
                        state.copy(
                            isExtractingMedia = false,
                            extractorError = err.message ?: "Could not extract stream via yt-dlp",
                        )
                    },
                )
            }
        }
    }

    fun downloadExtractedOption(option: ExtractedFormatOption) {
        _events.tryEmit(BrowserEvent.RequestRuntimePermissions)
        val extracted = _uiState.value.extractedMedia ?: return
        val active = _uiState.value.activeTab
        val ua = webViewManager.getUserAgent(active.id, active.isDesktopMode)
        val customTreeUri = _uiState.value.downloadFolderUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    extractorDownloadProgress = 0.02f,
                    extractorError = null,
                    statusBanner = "Downloading ${option.label} to ${_uiState.value.downloadFolderLabel}…",
                )
            }
            var result = VideoExtractorEngine.downloadAndMux(
                context = getApplication(),
                pageUrl = extracted.pageUrl,
                title = extracted.title,
                option = option,
                userAgent = ua,
                customTreeUri = customTreeUri,
                onProgress = { pct ->
                    _uiState.update { it.copy(extractorDownloadProgress = pct) }
                },
            )

            // Fallback: if yt-dlp execute failed and a direct progressive URL was extracted, stream it directly
            if (result.isFailure && !option.directUrl.isNullOrBlank()) {
                val fallbackItem = com.prade.prismbrowser.model.DetectedMedia(
                    dedupKey = option.directUrl,
                    url = option.directUrl,
                    downloadUrl = option.directUrl,
                    kind = if (option.isAudioOnly) MediaKind.AUDIO else com.prade.prismbrowser.model.MediaKind.VIDEO,
                    formatLabel = option.extension.uppercase(),
                    extension = option.extension,
                    sizeBytes = option.fileSizeBytes,
                    title = extracted.title,
                    pageUrl = extracted.pageUrl,
                )
                val socksPort = _uiState.value.vpnStatus.let {
                    if (it.mode == VpnMode.TOR_ONION && it.torSocksPort > 0) it.torSocksPort else null
                }
                val directTry = MediaDownloader.downloadDirectStream(
                    context = getApplication(),
                    item = fallbackItem,
                    userAgent = ua,
                    socksProxyPort = socksPort,
                    customTreeUri = customTreeUri,
                    onProgress = { pct ->
                        _uiState.update { it.copy(extractorDownloadProgress = pct) }
                    },
                )
                if (directTry.isSuccess) {
                    result = directTry
                }
            }

            _uiState.update { state ->
                result.fold(
                    onSuccess = { dl ->
                        val next = (listOf(dl) + state.downloads).take(150)
                        store.saveDownloads(next)
                        state.copy(
                            extractorDownloadProgress = null,
                            extractorError = null,
                            downloads = next,
                            statusBanner = "Saved: ${dl.fileName}",
                        )
                    },
                    onFailure = { err ->
                        val msg = err.message ?: "yt-dlp execution failed"
                        state.copy(
                            extractorDownloadProgress = null,
                            extractorError = msg,
                            statusBanner = "Download failed — see details in Media Sniffer",
                        )
                    },
                )
            }
        }
    }

    fun updateVideoExtractor() {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingExtractor = true, extractorError = null) }
            val result = VideoExtractorEngine.updateExtractor(getApplication())
            _uiState.update { state ->
                state.copy(
                    isUpdatingExtractor = false,
                    ytDlpVersion = VideoExtractorEngine.getExtractorVersion(getApplication()),
                    statusBanner = result.fold(
                        onSuccess = { "yt-dlp updated: $it" },
                        onFailure = { "Update failed: ${it.message ?: "Offline"}" },
                    ),
                )
            }
        }
    }

    // --- Phase 2 Site Controls, Workspaces, Filter Rules, Userscripts ---

    fun selectWorkspace(workspace: TabWorkspace) {
        val tabsInWorkspace = _uiState.value.tabs.filter { it.workspaceId == workspace.id }
        if (tabsInWorkspace.isEmpty()) {
            val newTab = BrowserTab(
                workspaceId = workspace.id,
                isDesktopMode = _uiState.value.settings.desktopModeDefault,
            )
            _uiState.update {
                it.copy(
                    activeWorkspace = workspace,
                    tabs = it.tabs + newTab,
                    activeTabId = newTab.id,
                )
            }
        } else {
            val nextId = if (tabsInWorkspace.any { it.id == _uiState.value.activeTabId }) {
                _uiState.value.activeTabId
            } else {
                tabsInWorkspace.last().id
            }
            _uiState.update {
                it.copy(activeWorkspace = workspace, activeTabId = nextId)
            }
        }
    }

    fun toggleCurrentSiteJs() = updateCurrentSiteRule { it.copy(jsEnabled = !it.jsEnabled) }
    fun toggleCurrentSiteCookies() = updateCurrentSiteRule { it.copy(cookiesEnabled = !it.cookiesEnabled) }
    fun toggleCurrentSiteAntiFp() = updateCurrentSiteRule { it.copy(antiFingerprint = !it.antiFingerprint) }

    private inline fun updateCurrentSiteRule(transform: (SiteRule) -> SiteRule) {
        val host = _uiState.value.currentHost ?: return
        val current = _uiState.value.siteRules[host] ?: SiteRule(
            host = host,
            antiFingerprint = _uiState.value.settings.antiFingerprintEnabled,
        )
        val nextMap = _uiState.value.siteRules.toMutableMap().apply {
            put(host, transform(current))
        }
        store.saveSiteRules(nextMap)
        _uiState.update { it.copy(siteRules = nextMap) }
        webViewManager.getExistingWebView(_uiState.value.activeTabId)?.reload()
    }

    fun toggleUserscript(id: String) {
        val updated = _uiState.value.userscripts.map {
            if (it.id == id) it.copy(enabled = !it.enabled) else it
        }
        store.saveUserscripts(updated)
        _uiState.update { it.copy(userscripts = updated) }
    }

    fun addUserscript(name: String, urlContains: String, script: String) {
        if (name.isBlank() || script.isBlank()) return
        val updated = listOf(
            UserscriptItem(
                name = name.trim(),
                urlContains = urlContains.trim().ifBlank { "*" },
                script = script.trim(),
                enabled = true,
            ),
        ) + _uiState.value.userscripts
        store.saveUserscripts(updated)
        _uiState.update { it.copy(userscripts = updated, statusBanner = "Userscript added") }
    }

    fun removeUserscript(id: String) {
        val updated = _uiState.value.userscripts.filterNot { it.id == id }
        store.saveUserscripts(updated)
        _uiState.update { it.copy(userscripts = updated) }
    }

    fun setAntiFingerprintEnabled(enabled: Boolean) {
        updateSettings { it.copy(antiFingerprintEnabled = enabled) }
    }

    fun setCustomFilterRules(rawText: String) {
        val rules = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        updateSettings { it.copy(customFilterRules = rules) }
        showStatus("Saved ${rules.size} custom filter rule(s)")
    }

    // --- Weather, News & Omnibox ---

    fun refreshWeather() {
        viewModelScope.launch {
            _uiState.update { it.copy(isWeatherLoading = true) }
            val cityOverride = _uiState.value.settings.weatherCityOverride
            val deviceLoc = if (cityOverride.isBlank()) {
                WeatherRepository.readDeviceCoarseLocation(getApplication())
            } else {
                null
            }
            val result = WeatherRepository.fetchCurrentWeather(
                cityOverride = cityOverride,
                deviceCoordinates = deviceLoc?.first,
                deviceCityName = deviceLoc?.second.orEmpty(),
            )
            _uiState.update { state ->
                state.copy(
                    weather = result.getOrNull() ?: state.weather,
                    isWeatherLoading = false,
                )
            }
        }
    }

    fun requestWeatherLocationPermission() {
        _events.tryEmit(BrowserEvent.RequestLocationPermission)
    }

    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) {
            if (_uiState.value.settings.weatherCityOverride.isNotBlank()) {
                updateSettings { it.copy(weatherCityOverride = "") }
            }
            refreshWeather()
            showStatus("Updating weather from device location…")
        } else {
            showStatus("Location denied — tap Edit City on weather card to set manually")
        }
    }

    fun refreshNews(category: NewsCategory = _uiState.value.selectedNewsCategory) {
        viewModelScope.launch {
            _uiState.update { it.copy(selectedNewsCategory = category, isNewsLoading = true) }
            val result = NewsRepository.fetchHeadlines(category)
            _uiState.update { state ->
                state.copy(
                    newsArticles = result.getOrNull() ?: state.newsArticles,
                    isNewsLoading = false,
                )
            }
        }
    }

    fun updateOmniboxQuery(query: String) {
        suggestJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(omniboxSuggestions = emptyList()) }
            return
        }

        val stateSnapshot = _uiState.value
        val engine = SearchEngine.fromId(stateSnapshot.settings.searchEngineId)
        val local = OmniboxSuggestionsProvider.localSuggestions(
            query = trimmed,
            bookmarks = stateSnapshot.bookmarks,
            history = stateSnapshot.history,
            speedDials = stateSnapshot.speedDials,
            searchEngine = engine,
        )
        _uiState.update { it.copy(omniboxSuggestions = local) }

        if (stateSnapshot.settings.liveSearchSuggestions && trimmed.length >= 2) {
            suggestJob = viewModelScope.launch {
                delay(180)
                val remote = OmniboxSuggestionsProvider.fetchRemoteSuggestions(trimmed, engine)
                _uiState.update { current ->
                    val instant = remote.filter { it.source == SuggestionSource.INSTANT_ANSWER }
                    val merged = (instant + local + remote).distinctBy { it.text.lowercase() to it.url }
                    current.copy(omniboxSuggestions = merged.take(8))
                }
            }
        }
    }

    fun clearOmniboxSuggestions() {
        suggestJob?.cancel()
        _uiState.update { it.copy(omniboxSuggestions = emptyList()) }
    }

    fun setSystemDarkTheme(isDark: Boolean) {
        if (systemDarkTheme != isDark) {
            systemDarkTheme = isDark
            webViewManager.applyThemeToAll(isEffectiveDarkTheme())
        }
    }

    fun isEffectiveDarkTheme(): Boolean {
        return when (_uiState.value.settings.themeMode) {
            ThemeMode.SYSTEM -> systemDarkTheme
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
        }
    }

    fun navigateFromOmnibox(rawInput: String) {
        clearOmniboxSuggestions()
        val currentSettings = _uiState.value.settings
        val engine = SearchEngine.fromId(currentSettings.searchEngineId)
        val resolved = UrlResolver.resolveInput(
            rawInput = rawInput,
            searchEngine = engine,
            upgradeHttpToHttps = currentSettings.httpsUpgrade,
        )
        if (resolved.isBlank()) return
        loadUrlInActiveTab(resolved)
    }

    fun openSuggestion(suggestion: OmniboxSuggestion) {
        clearOmniboxSuggestions()
        loadUrlInActiveTab(suggestion.url)
    }

    fun loadUrlInActiveTab(url: String) {
        clearOmniboxSuggestions()
        val active = _uiState.value.activeTab
        updateTab(active.id) {
            it.copy(
                url = url,
                title = UrlResolver.extractHost(url) ?: url,
                isLoading = true,
                progress = 10,
                blockedTrackers = emptyList(),
                detectedMedia = emptyList(),
            )
        }
        _uiState.update { it.copy(extractedMedia = null, extractorError = null) }
        webViewManager.getOrCreateWebView(
            tabId = active.id,
            isDesktopMode = active.isDesktopMode,
            isIncognito = active.isIncognito,
        )
        webViewManager.loadUrl(active.id, url)
    }

    fun goHome() {
        clearOmniboxSuggestions()
        val active = _uiState.value.activeTab
        webViewManager.destroyWebView(active.id)
        updateTab(active.id) {
            it.copy(
                title = if (it.isIncognito) "Private Tab" else "New Tab",
                url = "",
                isLoading = false,
                progress = 0,
                canGoBack = false,
                canGoForward = false,
                isHttps = false,
                blockedTrackers = emptyList(),
                detectedMedia = emptyList(),
            )
        }
        _uiState.update { it.copy(extractedMedia = null, extractorError = null) }
    }

    fun goBack(): Boolean {
        val active = _uiState.value.activeTab
        val wv = webViewManager.getExistingWebView(active.id)
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
            return true
        }
        if (!active.isHome) {
            goHome()
            return true
        }
        return false
    }

    fun goForward() {
        val wv = webViewManager.getExistingWebView(_uiState.value.activeTabId)
        if (wv != null && wv.canGoForward()) {
            wv.goForward()
        }
    }

    fun reloadOrStop() {
        val active = _uiState.value.activeTab
        val wv = webViewManager.getExistingWebView(active.id) ?: return
        if (active.isLoading) {
            wv.stopLoading()
            updateTab(active.id) { it.copy(isLoading = false, progress = 0) }
        } else {
            wv.reload()
        }
    }

    fun createNewTab(
        incognito: Boolean = false,
        initialUrl: String = "",
        workspace: TabWorkspace = _uiState.value.activeWorkspace,
    ) {
        val defaultDesktop = _uiState.value.settings.desktopModeDefault
        val newTab = BrowserTab(
            title = if (incognito) "Private Tab" else "New Tab",
            url = initialUrl,
            workspaceId = workspace.id,
            isIncognito = incognito,
            isDesktopMode = defaultDesktop,
        )
        _uiState.update { state ->
            state.copy(
                activeWorkspace = workspace,
                tabs = state.tabs + newTab,
                activeTabId = newTab.id,
                activeSheet = ActiveSheet.NONE,
                extractedMedia = null,
                extractorError = null,
            )
        }
        if (initialUrl.isNotBlank()) {
            loadUrlInActiveTab(initialUrl)
        }
    }

    fun selectTab(tabId: String) {
        val target = _uiState.value.tabs.firstOrNull { it.id == tabId }
        val ws = TabWorkspace.entries.firstOrNull { it.id == target?.workspaceId }
            ?: _uiState.value.activeWorkspace
        _uiState.update {
            it.copy(
                activeWorkspace = ws,
                activeTabId = tabId,
                activeSheet = ActiveSheet.NONE,
                extractedMedia = null,
                extractorError = null,
            )
        }
    }

    fun closeTab(tabId: String) {
        webViewManager.destroyWebView(tabId)
        _uiState.update { state ->
            val remaining = state.tabs.filterNot { it.id == tabId }
            if (remaining.isEmpty()) {
                val fresh = BrowserTab(
                    workspaceId = state.activeWorkspace.id,
                    isDesktopMode = state.settings.desktopModeDefault,
                )
                state.copy(
                    tabs = listOf(fresh),
                    activeTabId = fresh.id,
                    activeSheet = ActiveSheet.NONE,
                )
            } else {
                val nextActiveId = if (state.activeTabId == tabId) {
                    remaining.last().id
                } else {
                    state.activeTabId
                }
                state.copy(tabs = remaining, activeTabId = nextActiveId)
            }
        }
    }

    fun toggleDesktopMode() {
        val active = _uiState.value.activeTab
        val next = !active.isDesktopMode
        updateTab(active.id) { it.copy(isDesktopMode = next) }
        webViewManager.applyDesktopMode(active.id, next, reload = !active.isHome)
        showStatus(if (next) "Desktop site enabled" else "Mobile site enabled")
    }

    fun toggleCurrentBookmark() {
        val active = _uiState.value.activeTab
        if (active.url.isBlank()) return
        val existing = _uiState.value.bookmarks
        val updated = if (existing.any { it.url == active.url }) {
            showStatus("Removed from Bookmarks")
            existing.filterNot { it.url == active.url }
        } else {
            showStatus("Saved to Bookmarks")
            listOf(
                BookmarkItem(
                    title = active.title.ifBlank { active.url },
                    url = active.url,
                    thumbnailPath = active.thumbnailPath,
                ),
            ) + existing
        }
        store.saveBookmarks(updated)
        _uiState.update { it.copy(bookmarks = updated) }
    }

    fun removeBookmark(id: String) {
        val updated = _uiState.value.bookmarks.filterNot { it.id == id }
        store.saveBookmarks(updated)
        _uiState.update { it.copy(bookmarks = updated) }
    }

    fun clearHistory() {
        store.saveHistory(emptyList())
        _uiState.update { it.copy(history = emptyList(), statusBanner = "History cleared") }
    }

    fun toggleAllowlistForCurrentHost() {
        val host = _uiState.value.currentHost ?: return
        val updated = _uiState.value.allowlistedHosts.toMutableSet()
        val nowAllowlisted = if (host in updated) {
            updated.remove(host)
            false
        } else {
            updated.add(host)
            true
        }
        store.saveAllowlistedHosts(updated)
        _uiState.update {
            it.copy(
                allowlistedHosts = updated,
                statusBanner = if (nowAllowlisted) "Shields paused for $host" else "Shields enabled for $host",
            )
        }
        webViewManager.getExistingWebView(_uiState.value.activeTabId)?.reload()
    }

    fun printCurrentPageToPdf(activity: Activity?) {
        val active = _uiState.value.activeTab
        if (active.isHome) {
            showStatus("Open a webpage first to save as PDF")
            return
        }
        if (activity == null) {
            showStatus("Print service unavailable")
            return
        }
        val launched = webViewManager.printPageToPdf(activity, active.id, active.title)
        if (!launched) {
            showStatus("Android Print/PDF service not supported on this device")
        }
    }

    fun rescanCurrentTabMedia() {
        webViewManager.rescanMedia(_uiState.value.activeTabId)
        extractCurrentPageMedia()
    }

    fun clearCurrentTabMedia() {
        updateTab(_uiState.value.activeTabId) { it.copy(detectedMedia = emptyList()) }
        _uiState.update { it.copy(extractedMedia = null, extractorError = null) }
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        showStatus("Copied $label to clipboard")
    }

    fun requestSaveAsSniffedMedia(media: DetectedMedia) {
        _events.tryEmit(BrowserEvent.RequestRuntimePermissions)
        val suggested = MediaDownloader.buildSafeFileName(media)
        _events.tryEmit(BrowserEvent.RequestSaveAs(media, suggested))
    }

    fun downloadHlsVariant(media: DetectedMedia, variant: MediaVariant) {
        downloadSniffedMedia(
            media = media,
            overridePlaylistUrl = variant.url,
            variantLabel = variant.label,
        )
    }

    fun downloadSniffedMedia(
        media: DetectedMedia,
        destinationUri: Uri? = null,
        overridePlaylistUrl: String? = null,
        variantLabel: String = "",
    ) {
        _events.tryEmit(BrowserEvent.RequestRuntimePermissions)
        val active = _uiState.value.activeTab
        val ua = webViewManager.getUserAgent(active.id, active.isDesktopMode)
        val socksPort = _uiState.value.vpnStatus.let {
            if (it.mode == VpnMode.TOR_ONION && it.torSocksPort > 0) it.torSocksPort else null
        }
        val customTreeUri = _uiState.value.downloadFolderUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }

        if (media.kind == MediaKind.HLS) {
            viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        downloadingMediaIds = it.downloadingMediaIds + media.id,
                        downloadingMediaProgress = it.downloadingMediaProgress + (media.id to 0.02f),
                        mediaDownloadError = null,
                    )
                }
                val labelInfo = variantLabel.ifBlank { media.quality }.let { if (it.isNotBlank()) " ($it)" else "" }
                showStatus("Downloading HLS stream$labelInfo…")
                val result = MediaDownloader.downloadHlsStream(
                    context = getApplication(),
                    item = media,
                    userAgent = ua,
                    socksProxyPort = socksPort,
                    customTreeUri = customTreeUri,
                    overridePlaylistUrl = overridePlaylistUrl,
                    variantLabel = variantLabel,
                    onProgress = { pct ->
                        _uiState.update {
                            it.copy(downloadingMediaProgress = it.downloadingMediaProgress + (media.id to pct))
                        }
                    },
                )
                _uiState.update { state ->
                    val nextSet = state.downloadingMediaIds - media.id
                    val nextProg = state.downloadingMediaProgress - media.id
                    result.fold(
                        onSuccess = { dl ->
                            val nextDownloads = (listOf(dl) + state.downloads).take(150)
                            store.saveDownloads(nextDownloads)
                            state.copy(
                                downloadingMediaIds = nextSet,
                                downloadingMediaProgress = nextProg,
                                mediaDownloadError = null,
                                downloads = nextDownloads,
                                statusBanner = "Saved ${dl.fileName}",
                            )
                        },
                        onFailure = { err ->
                            val msg = err.message ?: "Could not download HLS stream"
                            state.copy(
                                downloadingMediaIds = nextSet,
                                downloadingMediaProgress = nextProg,
                                mediaDownloadError = msg,
                                statusBanner = msg,
                            )
                        },
                    )
                }
            }
        } else if (media.kind == MediaKind.VIDEO || media.kind == MediaKind.AUDIO) {
            viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        downloadingMediaIds = it.downloadingMediaIds + media.id,
                        downloadingMediaProgress = it.downloadingMediaProgress + (media.id to 0.02f),
                        mediaDownloadError = null,
                    )
                }
                showStatus("Downloading ${media.formatLabel}…")
                val result = MediaDownloader.downloadDirectStream(
                    context = getApplication(),
                    item = media,
                    userAgent = ua,
                    socksProxyPort = socksPort,
                    destinationUri = destinationUri,
                    customTreeUri = customTreeUri,
                    onProgress = { pct ->
                        _uiState.update {
                            it.copy(downloadingMediaProgress = it.downloadingMediaProgress + (media.id to pct))
                        }
                    },
                )
                _uiState.update { state ->
                    val nextSet = state.downloadingMediaIds - media.id
                    val nextProg = state.downloadingMediaProgress - media.id
                    result.fold(
                        onSuccess = { dl ->
                            val nextDownloads = (listOf(dl) + state.downloads).take(150)
                            store.saveDownloads(nextDownloads)
                            state.copy(
                                downloadingMediaIds = nextSet,
                                downloadingMediaProgress = nextProg,
                                mediaDownloadError = null,
                                downloads = nextDownloads,
                                statusBanner = "Saved ${dl.fileName}",
                            )
                        },
                        onFailure = { err ->
                            val msg = err.message ?: "Download failed"
                            state.copy(
                                downloadingMediaIds = nextSet,
                                downloadingMediaProgress = nextProg,
                                mediaDownloadError = msg,
                                statusBanner = "Download failed: $msg",
                            )
                        },
                    )
                }
            }
        } else {
            copyToClipboard("DASH stream URL", media.downloadUrl)
        }
    }

    fun fireWipeAllData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBurningData = true, activeSheet = ActiveSheet.NONE) }
            WebDataWiper.wipeAll(getApplication(), webViewManager.getAllWebViews())
            webViewManager.destroyAll()
            thumbnailStore.clearAll()
            store.saveHistory(emptyList())
            val fresh = BrowserTab(
                workspaceId = _uiState.value.activeWorkspace.id,
                isDesktopMode = _uiState.value.settings.desktopModeDefault,
            )
            _uiState.update { state ->
                state.copy(
                    tabs = listOf(fresh),
                    activeTabId = fresh.id,
                    history = emptyList(),
                    isBurningData = false,
                    extractedMedia = null,
                    statusBanner = "Session burned: tabs, cache, cookies & history wiped",
                )
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        updateSettings { it.copy(themeMode = mode) }
        webViewManager.applyThemeToAll(isEffectiveDarkTheme())
    }

    fun setThemePalette(palette: ThemePalette) {
        updateSettings { it.copy(themePalette = palette) }
        showStatus("Theme: ${palette.label}")
    }

    fun requestChooseWallpaper() {
        _events.tryEmit(BrowserEvent.RequestChooseWallpaper)
    }

    fun onWallpaperPicked(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val app = getApplication<Application>()
                    val dir = File(app.filesDir, "wallpapers").apply { if (!exists()) mkdirs() }
                    val outFile = File(dir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
                    // Clean up older wallpapers
                    dir.listFiles()?.forEach { it.delete() }

                    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    app.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, boundsOpts)
                    }
                    val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
                    val sample = if (maxDim > 1600) (maxDim / 1600).coerceAtLeast(1) else 1
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                    val bmp = app.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, decodeOpts)
                    } ?: return@runCatching null

                    FileOutputStream(outFile).use { out ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
                    }
                    bmp.recycle()
                    outFile.absolutePath
                }.getOrNull()
            }
            if (savedPath != null) {
                updateSettings { it.copy(customWallpaperPath = savedPath) }
                showStatus("Custom wallpaper applied")
            } else {
                showStatus("Could not load selected image")
            }
        }
    }

    fun clearCustomWallpaper() {
        val oldPath = _uiState.value.settings.customWallpaperPath
        if (oldPath.isNotBlank()) {
            runCatching { File(oldPath).delete() }
        }
        updateSettings { it.copy(customWallpaperPath = "") }
        showStatus("Restored gradient theme backdrop")
    }

    fun setGlassIntensity(intensity: GlassIntensity) {
        updateSettings { it.copy(glassIntensity = intensity) }
    }

    fun setSearchEngine(engine: SearchEngine) {
        updateSettings { it.copy(searchEngineId = engine.id) }
    }

    fun setTrackerBlocking(enabled: Boolean) {
        updateSettings { it.copy(adTrackerBlocking = enabled) }
    }

    fun setHttpsUpgrade(enabled: Boolean) {
        updateSettings { it.copy(httpsUpgrade = enabled) }
    }

    fun setStripTrackingParams(enabled: Boolean) {
        updateSettings { it.copy(stripTrackingParams = enabled) }
    }

    fun setGpcHeader(enabled: Boolean) {
        updateSettings { it.copy(sendGpcHeader = enabled) }
    }

    fun setBlockThirdPartyCookies(enabled: Boolean) {
        updateSettings { it.copy(blockThirdPartyCookies = enabled) }
    }

    fun setDesktopDefault(enabled: Boolean) {
        updateSettings { it.copy(desktopModeDefault = enabled) }
    }

    fun setLiveSearchSuggestions(enabled: Boolean) {
        updateSettings { it.copy(liveSearchSuggestions = enabled) }
        if (!enabled) clearOmniboxSuggestions()
    }

    fun setVideoSnifferEnabled(enabled: Boolean) {
        updateSettings { it.copy(videoSnifferEnabled = enabled) }
    }

    fun setShowHomeWeatherAndNews(enabled: Boolean) {
        updateSettings { it.copy(showHomeWeatherAndNews = enabled) }
        if (enabled && _uiState.value.weather == null) {
            refreshWeather()
            refreshNews()
        }
    }

    fun setWeatherCityOverride(city: String) {
        updateSettings { it.copy(weatherCityOverride = city.trim()) }
        refreshWeather()
    }

    fun toggleTvCursorMode() {
        _uiState.update {
            val next = !it.tvCursorEnabled
            it.copy(
                tvCursorEnabled = next,
                statusBanner = if (next) "TV Pointer Mode" else "TV D-Pad Scroll Mode",
            )
        }
    }

    fun openSheet(sheet: ActiveSheet) {
        clearOmniboxSuggestions()
        _uiState.update { it.copy(activeSheet = sheet) }
        if (sheet == ActiveSheet.TABS) {
            captureActiveTabThumbnail()
        } else if (sheet == ActiveSheet.MEDIA_SNIFFER) {
            val active = _uiState.value.activeTab
            if (!active.isHome) {
                val extractedForSameUrl = _uiState.value.extractedMedia?.pageUrl == active.url
                if (!extractedForSameUrl && !_uiState.value.isExtractingMedia) {
                    _uiState.update { it.copy(extractedMedia = null, extractorError = null) }
                    extractCurrentPageMedia()
                }
                enrichSniffedStreamsForActiveTab()
            }
        } else if (sheet == ActiveSheet.VPN && !_uiState.value.isCheckingPublicIp) {
            checkPublicIp()
        }
    }

    private fun captureActiveTabThumbnail() {
        val active = _uiState.value.activeTab
        if (active.isHome || active.isIncognito || !active.url.startsWith("http")) return
        val webView = webViewManager.getExistingWebView(active.id) ?: return
        val tabId = active.id
        val url = active.url
        viewModelScope.launch {
            val path = thumbnailStore.captureAndSave(webView, url, forceRefresh = true)
            if (path != null) {
                attachThumbnail(tabId, url, path)
            }
        }
    }

    private fun enrichSniffedStreamsForActiveTab() {
        val active = _uiState.value.activeTab
        val tabId = active.id
        val items = active.detectedMedia
        if (items.isEmpty()) return
        val ua = webViewManager.getUserAgent(tabId, active.isDesktopMode)
        val socksPort = _uiState.value.vpnStatus.let {
            if (it.mode == VpnMode.TOR_ONION && it.torSocksPort > 0) it.torSocksPort else null
        }

        items.forEach { media ->
            if (media.kind == MediaKind.HLS && media.variants.isEmpty()) {
                viewModelScope.launch {
                    val masterText = MediaDownloader.fetchPlaylistText(
                        url = media.downloadUrl,
                        referer = media.pageUrl,
                        userAgent = ua,
                        socksProxyPort = socksPort,
                    ) ?: return@launch
                    val knownDuration = media.durationSec.takeIf { it > 0 }
                        ?: _uiState.value.extractedMedia?.takeIf { it.pageUrl == media.pageUrl }?.durationSec
                        ?: 0
                    val rawVariants = MediaSniffer.parseHlsMasterVariants(
                        playlistText = masterText,
                        baseUrl = media.downloadUrl,
                        durationSec = knownDuration,
                    )
                    if (rawVariants.isNotEmpty()) {
                        var resolvedDuration = knownDuration
                        if (resolvedDuration == 0) {
                            val firstMediaText = MediaDownloader.fetchPlaylistText(
                                url = rawVariants.first().url,
                                referer = media.pageUrl,
                                userAgent = ua,
                                socksProxyPort = socksPort,
                            )
                            if (firstMediaText != null) {
                                resolvedDuration = MediaSniffer.computeHlsPlaylistDurationSec(firstMediaText)
                            }
                        }
                        val finalVariants = if (resolvedDuration > 0 && knownDuration == 0) {
                            MediaSniffer.parseHlsMasterVariants(masterText, media.downloadUrl, resolvedDuration)
                        } else {
                            rawVariants
                        }
                        val bestVariant = finalVariants.firstOrNull()
                        recordDetectedMedia(
                            tabId,
                            media.copy(
                                variants = finalVariants,
                                durationSec = resolvedDuration.coerceAtLeast(media.durationSec),
                                quality = media.quality.ifBlank { bestVariant?.label.orEmpty() },
                                sizeBytes = media.sizeBytes ?: bestVariant?.estimatedSizeBytes,
                            ),
                        )
                    } else if (knownDuration == 0) {
                        val d = MediaSniffer.computeHlsPlaylistDurationSec(masterText)
                        if (d > 0) {
                            recordDetectedMedia(tabId, media.copy(durationSec = d))
                        }
                    }
                }
            } else if ((media.kind == MediaKind.VIDEO || media.kind == MediaKind.AUDIO) && media.sizeBytes == null) {
                viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    val probed = VideoExtractorEngine.probeUrlHeaders(
                        url = media.downloadUrl,
                        pageUrl = media.pageUrl,
                        userAgent = ua,
                        socksProxyPort = socksPort,
                    )
                    val len = probed?.second
                    if (len != null && len > 0L) {
                        recordDetectedMedia(
                            tabId,
                            media.copy(
                                sizeBytes = len,
                                contentType = probed.first ?: media.contentType,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun closeSheet() {
        _uiState.update { it.copy(activeSheet = ActiveSheet.NONE) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun exitFullscreen() {
        _uiState.value.fullscreenState?.callback?.onCustomViewHidden()
        _uiState.update { it.copy(fullscreenState = null) }
    }

    override fun onCleared() {
        super.onCleared()
        settingsSaveJob?.cancel()
        store.saveSettings(_uiState.value.settings)
        wgStatsJob?.cancel()
        torManager.stop()
        webViewManager.destroyAll()
    }

    private fun scheduleDebouncedSettingsSave() {
        settingsSaveJob?.cancel()
        settingsSaveJob = viewModelScope.launch {
            delay(1500)
            store.saveSettings(_uiState.value.settings)
        }
    }

    private fun recordBlockedTracker(tabId: String, tracker: BlockedTracker) {
        _uiState.update { state ->
            val updatedTabs = state.tabs.map { tab ->
                if (tab.id != tabId) {
                    tab
                } else {
                    val existingIdx = tab.blockedTrackers.indexOfFirst { it.host == tracker.host }
                    val nextList = if (existingIdx >= 0) {
                        tab.blockedTrackers.toMutableList().apply {
                            val current = this[existingIdx]
                            this[existingIdx] = current.copy(count = current.count + 1)
                        }
                    } else {
                        tab.blockedTrackers + tracker
                    }
                    tab.copy(blockedTrackers = nextList)
                }
            }
            val nextSettings = state.settings.copy(
                totalLifetimeTrackersBlocked = state.settings.totalLifetimeTrackersBlocked + 1,
            )
            state.copy(tabs = updatedTabs, settings = nextSettings)
        }
        scheduleDebouncedSettingsSave()
    }

    private fun recordDetectedMedia(tabId: String, item: DetectedMedia) {
        _uiState.update { state ->
            val updatedTabs = state.tabs.map { tab ->
                if (tab.id != tabId) {
                    tab
                } else {
                    val list = tab.detectedMedia.toMutableList()
                    val existingIdx = list.indexOfFirst { it.dedupKey == item.dedupKey }
                    if (existingIdx >= 0) {
                        val existing = list[existingIdx]
                        val preferNew = item.source != "dom" && existing.source == "dom"
                        val mergedVariants = if (item.variants.isNotEmpty()) item.variants else existing.variants
                        list[existingIdx] = existing.copy(
                            kind = if (preferNew) item.kind else existing.kind,
                            formatLabel = if (preferNew) item.formatLabel else existing.formatLabel,
                            extension = if (preferNew) item.extension else existing.extension,
                            source = if (preferNew) item.source else existing.source,
                            url = item.downloadUrl.ifBlank { existing.url },
                            downloadUrl = item.downloadUrl.ifBlank { existing.downloadUrl },
                            sizeBytes = listOfNotNull(existing.sizeBytes, item.sizeBytes).maxOrNull(),
                            title = existing.title.ifBlank { item.title },
                            quality = if (preferNew) item.quality.ifBlank { existing.quality } else existing.quality.ifBlank { item.quality },
                            durationSec = maxOf(existing.durationSec, item.durationSec),
                            trackRole = if (preferNew) item.trackRole else existing.trackRole,
                            contentType = item.contentType.ifBlank { existing.contentType },
                            variants = mergedVariants,
                        )
                    } else {
                        list.add(0, item)
                        if (list.size > 100) {
                            list.removeAt(list.lastIndex)
                        }
                    }
                    tab.copy(detectedMedia = list)
                }
            }
            state.copy(tabs = updatedTabs)
        }
    }

    private fun attachThumbnail(tabId: String, url: String, thumbPath: String) {
        _uiState.update { state ->
            val updatedTabs = state.tabs.map {
                if (it.id == tabId && it.url == url) it.copy(thumbnailPath = thumbPath) else it
            }
            val updatedHistory = state.history.map {
                if (it.url == url) it.copy(thumbnailPath = thumbPath) else it
            }
            val updatedBookmarks = state.bookmarks.map {
                if (it.url == url) it.copy(thumbnailPath = thumbPath) else it
            }
            store.saveHistory(updatedHistory)
            store.saveBookmarks(updatedBookmarks)
            state.copy(
                tabs = updatedTabs,
                history = updatedHistory,
                bookmarks = updatedBookmarks,
            )
        }
    }

    private fun addToHistory(title: String, url: String, thumbnailPath: String?) {
        _uiState.update { state ->
            val existingThumb = thumbnailPath ?: state.history.firstOrNull { it.url == url }?.thumbnailPath
            val deduped = state.history.filterNot { it.url == url }
            val next = listOf(HistoryItem(title = title, url = url, thumbnailPath = existingThumb)) + deduped
            store.saveHistory(next)
            state.copy(history = next.take(250))
        }
    }

    private inline fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _uiState.update { state ->
            state.copy(tabs = state.tabs.map { if (it.id == tabId) transform(it) else it })
        }
    }

    private inline fun updateSettings(transform: (BrowserSettings) -> BrowserSettings) {
        _uiState.update { state ->
            val next = transform(state.settings)
            store.saveSettings(next)
            state.copy(settings = next)
        }
    }

    fun showExitHint() {
        showStatus("Press back again to exit")
    }

    private fun recordDownloadItem(item: DownloadItem, banner: String) {
        _uiState.update { state ->
            val next = (listOf(item) + state.downloads).take(150)
            store.saveDownloads(next)
            state.copy(
                downloads = next,
                statusBanner = banner,
            )
        }
    }

    fun removeDownload(id: String) {
        val next = _uiState.value.downloads.filterNot { it.id == id }
        store.saveDownloads(next)
        _uiState.update { it.copy(downloads = next) }
    }

    fun clearDownloads() {
        store.saveDownloads(emptyList())
        _uiState.update {
            it.copy(
                downloads = emptyList(),
                statusBanner = "Download list cleared (files kept on storage)",
            )
        }
    }

    fun openDownloadedFile(item: DownloadItem) {
        val resolved = resolveShareableUri(item)
        if (resolved == null) {
            showStatus("File unavailable — open Downloads/${VideoExtractorEngine.DOWNLOADS_SUBFOLDER} in Files app")
            return
        }
        val (uri, mime) = resolved
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        _events.tryEmit(BrowserEvent.LaunchIntent(viewIntent, fallbackUrl = null))
    }

    fun shareDownloadedFile(item: DownloadItem) {
        val resolved = resolveShareableUri(item)
        if (resolved == null) {
            copyToClipboard("download URL", item.url)
            return
        }
        val (uri, mime) = resolved
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, item.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share ${item.fileName}")
        _events.tryEmit(BrowserEvent.LaunchIntent(chooser, fallbackUrl = null))
    }

    private fun resolveShareableUri(item: DownloadItem): Pair<Uri, String>? {
        val app = getApplication<Application>()
        var targetUri: Uri? = null

        if (item.localUri.isNotBlank()) {
            val parsed = runCatching { Uri.parse(item.localUri) }.getOrNull()
            if (parsed != null) {
                targetUri = if (parsed.scheme == "file") {
                    val file = parsed.path?.let { File(it) }
                    if (file != null && file.exists()) {
                        runCatching {
                            FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
                        }.getOrNull()
                    } else {
                        null
                    }
                } else {
                    val canOpen = runCatching {
                        app.contentResolver.openAssetFileDescriptor(parsed, "r")?.use { true } ?: false
                    }.getOrDefault(false)
                    if (canOpen) parsed else null
                }
            }
        }

        if (targetUri == null && item.systemDownloadId > 0L) {
            val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            targetUri = runCatching { dm?.getUriForDownloadedFile(item.systemDownloadId) }.getOrNull()
        }

        val finalUri = targetUri ?: return null
        val inferredMime = inferMimeType(item, finalUri, app)
        return finalUri to inferredMime
    }

    private fun inferMimeType(item: DownloadItem, uri: Uri, context: Context): String {
        val fromItem = item.mimeType.trim()
        if (fromItem.isNotBlank() && fromItem != "application/octet-stream") return fromItem
        val ext = item.fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "mp4", "m4v" -> "video/mp4"
            "webm" -> "video/webm"
            "mkv" -> "video/x-matroska"
            "ts" -> "video/mp2t"
            "m4a", "aac" -> "audio/mp4"
            "mp3" -> "audio/mpeg"
            "opus", "ogg" -> "audio/ogg"
            "pdf" -> "application/pdf"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            else -> context.contentResolver.getType(uri) ?: "*/*"
        }
    }

    private fun showStatus(message: String) {
        _uiState.update { it.copy(statusBanner = message) }
    }
}
