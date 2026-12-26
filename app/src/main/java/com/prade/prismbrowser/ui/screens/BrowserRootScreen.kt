package com.prade.prismbrowser.ui.screens

import android.app.Activity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.prade.prismbrowser.model.ThemeMode
import com.prade.prismbrowser.model.VpnConnectionState
import com.prade.prismbrowser.privacy.UrlResolver
import com.prade.prismbrowser.ui.components.AuroraBackdrop
import com.prade.prismbrowser.ui.components.GlassIconButton
import com.prade.prismbrowser.ui.components.GlassPillBadge
import com.prade.prismbrowser.ui.components.GlassSurface
import com.prade.prismbrowser.ui.components.OmniboxSuggestionsDropdown
import com.prade.prismbrowser.ui.theme.LocalPrismColors
import com.prade.prismbrowser.viewmodel.ActiveSheet
import com.prade.prismbrowser.viewmodel.BrowserUiState
import com.prade.prismbrowser.viewmodel.BrowserViewModel
import kotlinx.coroutines.delay

@Composable
fun BrowserRootScreen(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
) {
    val colors = LocalPrismColors.current
    val activeTab = state.activeTab

    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(2600)
            viewModel.clearStatusBanner()
        }
    }

    BackHandler(enabled = state.fullscreenState != null || state.activeSheet != ActiveSheet.NONE || !activeTab.isHome) {
        when {
            state.fullscreenState != null -> viewModel.exitFullscreen()
            state.activeSheet != ActiveSheet.NONE -> viewModel.closeSheet()
            else -> viewModel.goBack()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackdrop(isIncognito = activeTab.isIncognito)

        if (state.isTvMode) {
            TvBrowserShell(state = state, viewModel = viewModel)
        } else {
            MobileBrowserShell(state = state, viewModel = viewModel)
        }

        // Fullscreen Web Video Host
        state.fullscreenState?.let { fs ->
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        setBackgroundColor(android.graphics.Color.BLACK)
                        (fs.view.parent as? ViewGroup)?.removeView(fs.view)
                        addView(fs.view)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Modals (Tabs, Privacy Dashboard, Media Sniffer, Library, Settings)
        GlassModalHost(state = state, viewModel = viewModel)

        // Status Toast Pill
        AnimatedVisibility(
            visible = state.statusBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = if (state.isTvMode) 82.dp else 74.dp),
        ) {
            state.statusBanner?.let { msg ->
                GlassPillBadge(
                    text = msg,
                    icon = Icons.Rounded.Shield,
                    tint = colors.accent,
                )
            }
        }
    }
}

@Composable
private fun MobileBrowserShell(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
) {
    val colors = LocalPrismColors.current
    val activeTab = state.activeTab
    val activity = LocalContext.current as? Activity

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            // Top Floating Translucent Omnibox + Live Suggestions Dropdown
            MobileTopOmnibox(
                state = state,
                viewModel = viewModel,
                activity = activity,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )

            if (activeTab.isLoading) {
                LinearProgressIndicator(
                    progress = { (activeTab.progress / 100f).coerceIn(0.05f, 1f) },
                    color = colors.accent,
                    trackColor = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                if (activeTab.isHome) {
                    BrowserHomeScreen(
                        isTvMode = false,
                        isIncognito = activeTab.isIncognito,
                        settings = state.settings,
                        speedDials = state.speedDials,
                        bookmarks = state.bookmarks,
                        history = state.history,
                        weather = state.weather,
                        isWeatherLoading = state.isWeatherLoading,
                        vpnStatus = state.vpnStatus,
                        selectedNewsCategory = state.selectedNewsCategory,
                        newsArticles = state.newsArticles,
                        isNewsLoading = state.isNewsLoading,
                        suggestions = state.omniboxSuggestions,
                        onQueryChange = viewModel::updateOmniboxQuery,
                        onSelectSuggestion = viewModel::openSuggestion,
                        onSelectSearchEngine = viewModel::setSearchEngine,
                        onNavigate = viewModel::navigateFromOmnibox,
                        onRefreshWeather = viewModel::refreshWeather,
                        onSelectNewsCategory = viewModel::refreshNews,
                        onOpenPrivacyDashboard = { viewModel.openSheet(ActiveSheet.PRIVACY_DASHBOARD) },
                        onOpenVpn = { viewModel.openSheet(ActiveSheet.VPN) },
                    )
                } else {
                    WebViewStage(
                        tabId = activeTab.id,
                        isDesktopMode = activeTab.isDesktopMode,
                        isIncognito = activeTab.isIncognito,
                        isTvMode = false,
                        tvCursorEnabled = false,
                        webViewManager = viewModel.webViewManager,
                        modifier = Modifier.padding(bottom = 76.dp),
                    )
                }

                // Floating Suggestions above webpage when editing top omnibox
                if (!activeTab.isHome && state.omniboxSuggestions.isNotEmpty()) {
                    OmniboxSuggestionsDropdown(
                        suggestions = state.omniboxSuggestions,
                        onSelect = viewModel::openSuggestion,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // Bottom Floating Frosted Glass Dock
        GlassSurface(
            elevated = true,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .fillMaxWidth()
                .height(58.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
            ) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    enabled = !activeTab.isHome,
                    size = 31.dp,
                    onClick = { viewModel.goBack() },
                )
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Forward",
                    enabled = activeTab.canGoForward,
                    size = 31.dp,
                    onClick = viewModel::goForward,
                )
                GlassIconButton(
                    icon = Icons.Rounded.Home,
                    contentDescription = "Home",
                    active = activeTab.isHome,
                    size = 31.dp,
                    onClick = viewModel::goHome,
                )
                GlassIconButton(
                    icon = Icons.Rounded.Movie,
                    contentDescription = "Media Extractor & Sniffer",
                    tint = if (activeTab.mediaCount > 0) colors.shieldGreen else colors.textPrimary,
                    active = activeTab.mediaCount > 0,
                    size = 31.dp,
                    onClick = { viewModel.openSheet(ActiveSheet.MEDIA_SNIFFER) },
                )
                val vpnConnected = state.vpnStatus.connectionState == VpnConnectionState.CONNECTED
                GlassIconButton(
                    icon = if (vpnConnected) Icons.Rounded.VpnLock else Icons.Rounded.VpnKey,
                    contentDescription = "Embedded VPN",
                    tint = if (vpnConnected) colors.shieldGreen else colors.textPrimary,
                    active = vpnConnected,
                    size = 31.dp,
                    onClick = { viewModel.openSheet(ActiveSheet.VPN) },
                )
                GlassIconButton(
                    icon = Icons.Rounded.LocalFireDepartment,
                    contentDescription = "Burn session data",
                    tint = colors.fireCoral,
                    size = 31.dp,
                    onClick = viewModel::fireWipeAllData,
                )
                GlassPillBadge(
                    text = "${state.tabs.size}",
                    icon = Icons.Rounded.Layers,
                    tint = colors.accent,
                    onClick = { viewModel.openSheet(ActiveSheet.TABS) },
                )
                GlassIconButton(
                    icon = Icons.Rounded.Bookmark,
                    contentDescription = "Bookmarks & History",
                    size = 31.dp,
                    onClick = { viewModel.openSheet(ActiveSheet.BOOKMARKS_HISTORY) },
                )
                GlassIconButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    size = 31.dp,
                    onClick = { viewModel.openSheet(ActiveSheet.SETTINGS) },
                )
            }
        }
    }
}

@Composable
private fun MobileTopOmnibox(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    activity: Activity?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPrismColors.current
    val activeTab = state.activeTab
    var isEditing by remember { mutableStateOf(false) }
    var textValue by remember(activeTab.id, activeTab.url) {
        mutableStateOf(activeTab.url)
    }

    GlassSurface(
        elevated = true,
        shape = RoundedCornerShape(999.dp),
        accentTint = if (activeTab.isIncognito) colors.incognitoTint else null,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
        ) {
            // Privacy Shield Button
            GlassIconButton(
                icon = if (activeTab.isHome || activeTab.isHttps) Icons.Rounded.Shield else Icons.Rounded.LockOpen,
                contentDescription = "Privacy Shield",
                tint = when {
                    state.isCurrentHostAllowlisted -> colors.fireCoral
                    activeTab.totalBlockedCount > 0 -> colors.shieldGreen
                    activeTab.isHttps -> colors.shieldGreen
                    activeTab.isHome -> colors.accent
                    else -> colors.fireCoral
                },
                size = 34.dp,
                onClick = { viewModel.openSheet(ActiveSheet.PRIVACY_DASHBOARD) },
            )

            Spacer(modifier = Modifier.width(8.dp))

            Box(modifier = Modifier.weight(1f)) {
                val displayText = if (isEditing) {
                    textValue
                } else {
                    UrlResolver.extractHost(activeTab.url) ?: activeTab.url
                }
                if (displayText.isEmpty() && !isEditing) {
                    Text(
                        text = "Search or type URL…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = if (isEditing) textValue else displayText,
                    onValueChange = {
                        textValue = it
                        viewModel.updateOmniboxQuery(it)
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.textPrimary,
                        fontWeight = if (isEditing) FontWeight.Normal else FontWeight.Medium,
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            if (textValue.isNotBlank()) {
                                viewModel.navigateFromOmnibox(textValue)
                                isEditing = false
                            }
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focus ->
                            isEditing = focus.isFocused
                            if (focus.isFocused) {
                                textValue = activeTab.url
                                viewModel.updateOmniboxQuery(textValue)
                            } else {
                                viewModel.clearOmniboxSuggestions()
                            }
                        },
                )
            }

            if (!activeTab.isHome) {
                if (activeTab.mediaCount > 0) {
                    GlassPillBadge(
                        text = "${activeTab.mediaCount}",
                        icon = Icons.Rounded.Movie,
                        tint = colors.shieldGreen,
                        onClick = { viewModel.openSheet(ActiveSheet.MEDIA_SNIFFER) },
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                GlassIconButton(
                    icon = Icons.Rounded.PictureAsPdf,
                    contentDescription = "Print to PDF",
                    size = 32.dp,
                    onClick = { viewModel.printCurrentPageToPdf(activity) },
                )
                Spacer(modifier = Modifier.width(3.dp))
                GlassIconButton(
                    icon = if (state.isCurrentPageBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Bookmark page",
                    tint = if (state.isCurrentPageBookmarked) colors.accentSecondary else colors.textPrimary,
                    size = 32.dp,
                    onClick = viewModel::toggleCurrentBookmark,
                )
                Spacer(modifier = Modifier.width(3.dp))
                GlassIconButton(
                    icon = if (activeTab.isDesktopMode) Icons.Rounded.DesktopWindows else Icons.Rounded.Smartphone,
                    contentDescription = "Toggle Desktop mode",
                    active = activeTab.isDesktopMode,
                    size = 32.dp,
                    onClick = viewModel::toggleDesktopMode,
                )
                Spacer(modifier = Modifier.width(3.dp))
                GlassIconButton(
                    icon = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                    contentDescription = if (activeTab.isLoading) "Stop" else "Reload",
                    size = 32.dp,
                    onClick = viewModel::reloadOrStop,
                )
            }
        }
    }
}

@Composable
private fun TvBrowserShell(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
) {
    val colors = LocalPrismColors.current
    val activeTab = state.activeTab
    val activity = LocalContext.current as? Activity
    var isEditing by remember { mutableStateOf(false) }
    var textValue by remember(activeTab.id, activeTab.url) { mutableStateOf(activeTab.url) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        // 10-Foot Glass Top Command Rail
        GlassSurface(
            elevated = true,
            shape = RoundedCornerShape(24.dp),
            accentTint = if (activeTab.isIncognito) colors.incognitoTint else null,
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
            ) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    enabled = !activeTab.isHome,
                    size = 38.dp,
                    onClick = { viewModel.goBack() },
                )
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Forward",
                    enabled = activeTab.canGoForward,
                    size = 38.dp,
                    onClick = viewModel::goForward,
                )
                GlassIconButton(
                    icon = Icons.Rounded.Home,
                    contentDescription = "Home",
                    active = activeTab.isHome,
                    size = 38.dp,
                    onClick = viewModel::goHome,
                )
                if (!activeTab.isHome) {
                    GlassIconButton(
                        icon = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                        contentDescription = "Reload",
                        size = 38.dp,
                        onClick = viewModel::reloadOrStop,
                    )
                }

                // TV Omnibox Field
                GlassSurface(
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                    ) {
                        Icon(
                            imageVector = if (activeTab.isHttps || activeTab.isHome) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = if (activeTab.isHttps || activeTab.isHome) colors.shieldGreen else colors.fireCoral,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            val displayText = if (isEditing) textValue else activeTab.url
                            if (displayText.isEmpty() && !isEditing) {
                                Text(
                                    text = "Search or enter URL with remote / keyboard…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = displayText,
                                onValueChange = {
                                    textValue = it
                                    viewModel.updateOmniboxQuery(it)
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                cursorBrush = SolidColor(colors.accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        if (textValue.isNotBlank()) {
                                            viewModel.navigateFromOmnibox(textValue)
                                            isEditing = false
                                        }
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { focus ->
                                        isEditing = focus.isFocused
                                        if (focus.isFocused) {
                                            textValue = activeTab.url
                                            viewModel.updateOmniboxQuery(textValue)
                                        } else {
                                            viewModel.clearOmniboxSuggestions()
                                        }
                                    },
                            )
                        }
                    }
                }

                if (!activeTab.isHome) {
                    GlassPillBadge(
                        text = if (state.tvCursorEnabled) "Pointer" else "Scroll",
                        icon = Icons.Rounded.Mouse,
                        tint = if (state.tvCursorEnabled) colors.accent else colors.textSecondary,
                        onClick = viewModel::toggleTvCursorMode,
                    )
                    GlassIconButton(
                        icon = if (activeTab.isDesktopMode) Icons.Rounded.DesktopWindows else Icons.Rounded.Smartphone,
                        contentDescription = "Desktop mode",
                        active = activeTab.isDesktopMode,
                        size = 38.dp,
                        onClick = viewModel::toggleDesktopMode,
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.PictureAsPdf,
                        contentDescription = "Print to PDF",
                        size = 38.dp,
                        onClick = { viewModel.printCurrentPageToPdf(activity) },
                    )
                }

                val tvVpnConnected = state.vpnStatus.connectionState == VpnConnectionState.CONNECTED
                GlassPillBadge(
                    text = if (tvVpnConnected) "VPN" else "VPN Off",
                    icon = if (tvVpnConnected) Icons.Rounded.VpnLock else Icons.Rounded.VpnKey,
                    tint = if (tvVpnConnected) colors.shieldGreen else colors.textSecondary,
                    onClick = { viewModel.openSheet(ActiveSheet.VPN) },
                )
                GlassPillBadge(
                    text = "${activeTab.mediaCount}",
                    icon = Icons.Rounded.Movie,
                    tint = if (activeTab.mediaCount > 0) colors.shieldGreen else colors.textSecondary,
                    onClick = { viewModel.openSheet(ActiveSheet.MEDIA_SNIFFER) },
                )
                GlassPillBadge(
                    text = "${activeTab.totalBlockedCount}",
                    icon = Icons.Rounded.Shield,
                    tint = colors.shieldGreen,
                    onClick = { viewModel.openSheet(ActiveSheet.PRIVACY_DASHBOARD) },
                )
                GlassPillBadge(
                    text = "${state.tabs.size}",
                    icon = Icons.Rounded.Layers,
                    tint = colors.accent,
                    onClick = { viewModel.openSheet(ActiveSheet.TABS) },
                )
                GlassIconButton(
                    icon = if (viewModel.isEffectiveDarkTheme()) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Toggle Light/Dark Glass",
                    size = 38.dp,
                    onClick = {
                        val next = if (viewModel.isEffectiveDarkTheme()) ThemeMode.LIGHT else ThemeMode.DARK
                        viewModel.setThemeMode(next)
                    },
                )
                GlassIconButton(
                    icon = Icons.Rounded.LocalFireDepartment,
                    contentDescription = "Burn session data",
                    tint = colors.fireCoral,
                    size = 38.dp,
                    onClick = viewModel::fireWipeAllData,
                )
                GlassIconButton(
                    icon = Icons.Rounded.Bookmark,
                    contentDescription = "Bookmarks & History",
                    size = 38.dp,
                    onClick = { viewModel.openSheet(ActiveSheet.BOOKMARKS_HISTORY) },
                )
                GlassIconButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    size = 38.dp,
                    onClick = { viewModel.openSheet(ActiveSheet.SETTINGS) },
                )
            }
        }

        if (activeTab.isLoading) {
            LinearProgressIndicator(
                progress = { (activeTab.progress / 100f).coerceIn(0.05f, 1f) },
                color = colors.accent,
                trackColor = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(3.dp),
            )
        } else {
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Main TV Stage
        GlassSurface(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (activeTab.isHome) {
                    BrowserHomeScreen(
                        isTvMode = true,
                        isIncognito = activeTab.isIncognito,
                        settings = state.settings,
                        speedDials = state.speedDials,
                        bookmarks = state.bookmarks,
                        history = state.history,
                        weather = state.weather,
                        isWeatherLoading = state.isWeatherLoading,
                        vpnStatus = state.vpnStatus,
                        selectedNewsCategory = state.selectedNewsCategory,
                        newsArticles = state.newsArticles,
                        isNewsLoading = state.isNewsLoading,
                        suggestions = state.omniboxSuggestions,
                        onQueryChange = viewModel::updateOmniboxQuery,
                        onSelectSuggestion = viewModel::openSuggestion,
                        onSelectSearchEngine = viewModel::setSearchEngine,
                        onNavigate = viewModel::navigateFromOmnibox,
                        onRefreshWeather = viewModel::refreshWeather,
                        onSelectNewsCategory = viewModel::refreshNews,
                        onOpenPrivacyDashboard = { viewModel.openSheet(ActiveSheet.PRIVACY_DASHBOARD) },
                        onOpenVpn = { viewModel.openSheet(ActiveSheet.VPN) },
                    )
                } else {
                    WebViewStage(
                        tabId = activeTab.id,
                        isDesktopMode = activeTab.isDesktopMode,
                        isIncognito = activeTab.isIncognito,
                        isTvMode = true,
                        tvCursorEnabled = state.tvCursorEnabled,
                        webViewManager = viewModel.webViewManager,
                        modifier = Modifier.clip(RoundedCornerShape(24.dp)),
                    )

                    if (state.omniboxSuggestions.isNotEmpty()) {
                        OmniboxSuggestionsDropdown(
                            suggestions = state.omniboxSuggestions,
                            onSelect = viewModel::openSuggestion,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
        }
    }
}
