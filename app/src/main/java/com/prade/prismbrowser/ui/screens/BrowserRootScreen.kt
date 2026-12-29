package com.prade.prismbrowser.ui.screens

import android.app.Activity
import android.os.SystemClock
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
    val activity = LocalContext.current as? Activity
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(2600)
            viewModel.clearStatusBanner()
        }
    }

    BackHandler(enabled = true) {
        when {
            state.fullscreenState != null -> viewModel.exitFullscreen()
            state.activeSheet != ActiveSheet.NONE -> viewModel.closeSheet()
            state.omniboxSuggestions.isNotEmpty() -> viewModel.clearOmniboxSuggestions()
            !activeTab.isHome -> viewModel.goBack()
            else -> {
                val now = SystemClock.elapsedRealtime()
                if (now - lastBackPressMs <= 2000L) {
                    viewModel.clearStatusBanner()
                    activity?.finish()
                } else {
                    lastBackPressMs = now
                    viewModel.showExitHint()
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackdrop(
            isIncognito = activeTab.isIncognito,
            animate = activeTab.isHome || state.activeSheet != ActiveSheet.NONE,
            wallpaperPath = state.settings.customWallpaperPath,
        )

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
    var topBarVisible by remember(activeTab.id) { mutableStateOf(true) }
    var isEditingAddress by remember(activeTab.id) { mutableStateOf(false) }
    var showQuickActions by remember(activeTab.id, activeTab.url) { mutableStateOf(false) }
    var showFindBar by remember(activeTab.id, activeTab.url) { mutableStateOf(false) }
    val findMatchState by viewModel.webViewManager.findMatchState.collectAsStateWithLifecycle()

    // Reveal top bar when returning Home or loading a new page; auto-hide on downward scroll
    LaunchedEffect(activeTab.isHome, activeTab.url) {
        topBarVisible = true
        showQuickActions = false
        showFindBar = false
        viewModel.clearFindInPage()
    }

    LaunchedEffect(activeTab.id) {
        viewModel.webViewManager.scrollEvents.collect { evt ->
            if (evt.tabId != activeTab.id || isEditingAddress || showQuickActions) return@collect
            if (evt.scrollY <= 48 || evt.deltaY < -16) {
                topBarVisible = true
            } else if (evt.deltaY > 18 && evt.scrollY > 120) {
                topBarVisible = false
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (activeTab.isHome) {
            // Home uses a single clean Search Hero inside BrowserHomeScreen + bottom dock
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
                onRequestWeatherLocation = viewModel::requestWeatherLocationPermission,
                onSetWeatherCity = viewModel::setWeatherCityOverride,
                onAddSpeedDial = viewModel::addSpeedDial,
                onUpdateSpeedDial = viewModel::updateSpeedDial,
                onRemoveSpeedDial = viewModel::removeSpeedDial,
                onSelectNewsCategory = viewModel::refreshNews,
                onOpenPrivacyDashboard = { viewModel.openSheet(ActiveSheet.PRIVACY_DASHBOARD) },
                onOpenVpn = { viewModel.openSheet(ActiveSheet.VPN) },
                onOpenSettings = { viewModel.openSheet(ActiveSheet.SETTINGS) },
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            )

            // Bottom Floating Frosted Glass Dock shown on Home only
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
                        icon = Icons.Rounded.Download,
                        contentDescription = "Downloads",
                        size = 31.dp,
                        onClick = { viewModel.openSheet(ActiveSheet.DOWNLOADS) },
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
                        active = true,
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
        } else {
            // Top bar and status bar stay strictly above the webpage (zero overlap),
            // while WebView extends edge-to-edge all the way to the bottom (zero bottom bar).
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                AnimatedVisibility(
                    visible = topBarVisible,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    MobileTopOmnibox(
                        state = state,
                        viewModel = viewModel,
                        showQuickActions = showQuickActions,
                        onToggleQuickActions = { showQuickActions = !showQuickActions },
                        onEditingChanged = {
                            isEditingAddress = it
                            if (it) showQuickActions = false
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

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

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    WebViewStage(
                        tabId = activeTab.id,
                        isDesktopMode = activeTab.isDesktopMode,
                        isIncognito = activeTab.isIncognito,
                        isTvMode = false,
                        tvCursorEnabled = false,
                        webViewManager = viewModel.webViewManager,
                        modifier = Modifier.fillMaxSize(),
                    )

                    if (topBarVisible && showQuickActions) {
                        MobileQuickActionsMenu(
                            state = state,
                            viewModel = viewModel,
                            activity = activity,
                            onOpenFindInPage = {
                                showFindBar = true
                                showQuickActions = false
                            },
                            onDismiss = { showQuickActions = false },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }

                    if (showFindBar) {
                        FindInPageGlassBar(
                            matchState = findMatchState,
                            onQueryChange = viewModel::findInPage,
                            onPrev = { viewModel.findNextInPage(forward = false) },
                            onNext = { viewModel.findNextInPage(forward = true) },
                            onClose = {
                                showFindBar = false
                                viewModel.clearFindInPage()
                            },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }

                    if (topBarVisible && state.omniboxSuggestions.isNotEmpty()) {
                        OmniboxSuggestionsDropdown(
                            suggestions = state.omniboxSuggestions,
                            onSelect = viewModel::openSuggestion,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }

                    if (!topBarVisible) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 4.dp)
                                .clip(CircleShape)
                                .background(colors.glassElevatedFill.copy(alpha = 0.65f))
                                .clickable { topBarVisible = true }
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent.copy(alpha = 0.85f)),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MobileTopOmnibox(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    showQuickActions: Boolean,
    onToggleQuickActions: () -> Unit,
    onEditingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPrismColors.current
    val activeTab = state.activeTab
    var isEditing by remember { mutableStateOf(false) }
    var textValue by remember(activeTab.id, activeTab.url) {
        mutableStateOf(activeTab.url)
    }

    val rimBrush = Brush.linearGradient(
        listOf(
            if (isEditing) colors.accent else colors.glassBorderStart.copy(alpha = 0.55f),
            if (isEditing) colors.accentSecondary else colors.accent.copy(alpha = 0.35f),
        ),
    )
    GlassSurface(
        elevated = true,
        shape = RoundedCornerShape(999.dp),
        accentTint = if (activeTab.isIncognito) colors.incognitoTint else colors.accent,
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .border(1.1.dp, rimBrush, RoundedCornerShape(999.dp)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
        ) {
            // Privacy Shield Button
            GlassIconButton(
                icon = if (activeTab.isHttps) Icons.Rounded.Shield else Icons.Rounded.LockOpen,
                contentDescription = "Privacy Shield",
                tint = when {
                    state.isCurrentHostAllowlisted -> colors.fireCoral
                    activeTab.totalBlockedCount > 0 -> colors.shieldGreen
                    activeTab.isHttps -> colors.shieldGreen
                    else -> colors.fireCoral
                },
                size = 30.dp,
                onClick = { viewModel.openSheet(ActiveSheet.PRIVACY_DASHBOARD) },
            )

            Spacer(modifier = Modifier.width(8.dp))

            Box(modifier = Modifier.weight(1f)) {
                val displayText = if (isEditing) {
                    textValue
                } else {
                    UrlResolver.extractHost(activeTab.url)?.removePrefix("www.") ?: activeTab.url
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
                                onEditingChanged(false)
                            }
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focus ->
                            isEditing = focus.isFocused
                            onEditingChanged(focus.isFocused)
                            if (focus.isFocused) {
                                textValue = activeTab.url
                                viewModel.updateOmniboxQuery(textValue)
                            } else {
                                viewModel.clearOmniboxSuggestions()
                            }
                        },
                )
            }

            if (isEditing && textValue.isNotEmpty()) {
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Clear address",
                    size = 28.dp,
                    onClick = {
                        textValue = ""
                        viewModel.updateOmniboxQuery("")
                    },
                )
                Spacer(modifier = Modifier.width(2.dp))
            } else {
                if (activeTab.mediaCount > 0) {
                    GlassPillBadge(
                        text = "${activeTab.mediaCount}",
                        icon = Icons.Rounded.Movie,
                        tint = colors.shieldGreen,
                        onClick = { viewModel.openSheet(ActiveSheet.MEDIA_SNIFFER) },
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                }
                GlassPillBadge(
                    text = "${state.tabs.size}",
                    icon = Icons.Rounded.Layers,
                    tint = colors.accent,
                    onClick = { viewModel.openSheet(ActiveSheet.TABS) },
                )
                Spacer(modifier = Modifier.width(3.dp))
                GlassIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = "Browser & page menu",
                    active = showQuickActions,
                    size = 30.dp,
                    onClick = onToggleQuickActions,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MobileQuickActionsMenu(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    activity: Activity?,
    onOpenFindInPage: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPrismColors.current
    val activeTab = state.activeTab
    val vpnConnected = state.vpnStatus.connectionState == VpnConnectionState.CONNECTED

    GlassSurface(
        elevated = true,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(10.dp),
        ) {
            GlassPillBadge(
                text = "Back",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                tint = colors.textPrimary,
                onClick = {
                    viewModel.goBack()
                    onDismiss()
                },
            )
            if (activeTab.canGoForward) {
                GlassPillBadge(
                    text = "Forward",
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    tint = colors.textPrimary,
                    onClick = {
                        viewModel.goForward()
                        onDismiss()
                    },
                )
            }
            GlassPillBadge(
                text = "Home",
                icon = Icons.Rounded.Home,
                tint = colors.accent,
                onClick = {
                    viewModel.goHome()
                    onDismiss()
                },
            )
            GlassPillBadge(
                text = if (activeTab.isLoading) "Stop" else "Reload",
                icon = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                tint = colors.accent,
                onClick = {
                    viewModel.reloadOrStop()
                    onDismiss()
                },
            )
            GlassPillBadge(
                text = "Media",
                icon = Icons.Rounded.Movie,
                tint = colors.shieldGreen,
                onClick = {
                    viewModel.openSheet(ActiveSheet.MEDIA_SNIFFER)
                    onDismiss()
                },
            )
            GlassPillBadge(
                text = if (state.downloads.isNotEmpty()) "Downloads (${state.downloads.size})" else "Downloads",
                icon = Icons.Rounded.Download,
                tint = colors.accent,
                onClick = {
                    viewModel.openSheet(ActiveSheet.DOWNLOADS)
                    onDismiss()
                },
            )
            GlassPillBadge(
                text = if (vpnConnected) "VPN On" else "VPN",
                icon = if (vpnConnected) Icons.Rounded.VpnLock else Icons.Rounded.VpnKey,
                tint = if (vpnConnected) colors.shieldGreen else colors.textSecondary,
                onClick = {
                    viewModel.openSheet(ActiveSheet.VPN)
                    onDismiss()
                },
            )
            GlassPillBadge(
                text = if (state.isCurrentPageBookmarked) "Bookmarked" else "Bookmark",
                icon = if (state.isCurrentPageBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                tint = if (state.isCurrentPageBookmarked) colors.accentSecondary else colors.accent,
                onClick = {
                    viewModel.toggleCurrentBookmark()
                    onDismiss()
                },
            )
            GlassPillBadge(
                text = if (activeTab.isDesktopMode) "Mobile" else "Desktop",
                icon = if (activeTab.isDesktopMode) Icons.Rounded.Smartphone else Icons.Rounded.DesktopWindows,
                tint = if (activeTab.isDesktopMode) colors.accent else colors.textSecondary,
                onClick = {
                    viewModel.toggleDesktopMode()
                    onDismiss()
                },
            )
            GlassPillBadge(
                text = "Print PDF",
                icon = Icons.Rounded.PictureAsPdf,
                tint = colors.accentSecondary,
                onClick = {
                    viewModel.printCurrentPageToPdf(activity)
                    onDismiss()
                },
            )
            GlassPillBadge(
                text = "Find in Page",
                icon = Icons.Rounded.Search,
                tint = colors.accent,
                onClick = onOpenFindInPage,
            )
            GlassPillBadge(
                text = "Pin to Home",
                icon = Icons.Rounded.PushPin,
                tint = colors.shieldGreen,
                onClick = {
                    viewModel.pinCurrentPageToQuickLaunch()
                    onDismiss()
                },
            )
            GlassPillBadge(
                text = "Library",
                icon = Icons.Rounded.Bookmark,
                tint = colors.textPrimary,
                onClick = {
                    viewModel.openSheet(ActiveSheet.BOOKMARKS_HISTORY)
                    onDismiss()
                },
            )
            GlassPillBadge(
                text = "Fire Wipe",
                icon = Icons.Rounded.LocalFireDepartment,
                tint = colors.fireCoral,
                onClick = {
                    viewModel.fireWipeAllData()
                    onDismiss()
                },
            )
            GlassPillBadge(
                text = "Settings",
                icon = Icons.Rounded.Settings,
                tint = colors.textSecondary,
                onClick = {
                    viewModel.openSheet(ActiveSheet.SETTINGS)
                    onDismiss()
                },
            )
        }
    }
}

@Composable
private fun FindInPageGlassBar(
    matchState: Pair<Int, Int>,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPrismColors.current
    var findQuery by remember { mutableStateOf("") }
    val (currentIdx, totalCount) = matchState

    GlassSurface(
        elevated = true,
        shape = RoundedCornerShape(18.dp),
        accentTint = colors.accent,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp),
            )
            Box(modifier = Modifier.weight(1f)) {
                if (findQuery.isEmpty()) {
                    Text(
                        text = "Find in page…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
                BasicTextField(
                    value = findQuery,
                    onValueChange = {
                        findQuery = it
                        onQueryChange(it)
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onNext() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (findQuery.isNotEmpty()) {
                Text(
                    text = "$currentIdx/$totalCount",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (totalCount > 0) colors.shieldGreen else colors.fireCoral,
                )
            }
            GlassIconButton(
                icon = Icons.Rounded.KeyboardArrowUp,
                contentDescription = "Previous match",
                enabled = totalCount > 0,
                size = 28.dp,
                onClick = onPrev,
            )
            GlassIconButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Next match",
                enabled = totalCount > 0,
                size = 28.dp,
                onClick = onNext,
            )
            GlassIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Close find bar",
                size = 28.dp,
                onClick = onClose,
            )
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
                    icon = Icons.Rounded.Download,
                    contentDescription = "Downloads",
                    size = 38.dp,
                    onClick = { viewModel.openSheet(ActiveSheet.DOWNLOADS) },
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
                        onRequestWeatherLocation = viewModel::requestWeatherLocationPermission,
                        onSetWeatherCity = viewModel::setWeatherCityOverride,
                        onAddSpeedDial = viewModel::addSpeedDial,
                        onUpdateSpeedDial = viewModel::updateSpeedDial,
                        onRemoveSpeedDial = viewModel::removeSpeedDial,
                        onSelectNewsCategory = viewModel::refreshNews,
                        onOpenPrivacyDashboard = { viewModel.openSheet(ActiveSheet.PRIVACY_DASHBOARD) },
                        onOpenVpn = { viewModel.openSheet(ActiveSheet.VPN) },
                        onOpenSettings = { viewModel.openSheet(ActiveSheet.SETTINGS) },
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
