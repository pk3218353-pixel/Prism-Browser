package com.prade.prismbrowser.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prade.prismbrowser.model.BookmarkItem
import com.prade.prismbrowser.model.BrowserSettings
import com.prade.prismbrowser.model.HistoryItem
import com.prade.prismbrowser.model.NewsArticle
import com.prade.prismbrowser.model.NewsCategory
import com.prade.prismbrowser.model.OmniboxSuggestion
import com.prade.prismbrowser.model.SpeedDialItem
import com.prade.prismbrowser.model.VpnConnectionState
import com.prade.prismbrowser.model.VpnStatusUi
import com.prade.prismbrowser.model.WeatherInfo
import com.prade.prismbrowser.privacy.SearchEngine
import com.prade.prismbrowser.ui.components.GlassIconButton
import com.prade.prismbrowser.ui.components.GlassPillBadge
import com.prade.prismbrowser.ui.components.GlassSurface
import com.prade.prismbrowser.ui.components.OmniboxSuggestionsDropdown
import com.prade.prismbrowser.ui.components.PageThumbnailCard
import com.prade.prismbrowser.ui.components.rememberRemoteImageBitmap
import com.prade.prismbrowser.ui.theme.LocalPrismColors

@Composable
fun BrowserHomeScreen(
    isTvMode: Boolean,
    isIncognito: Boolean,
    settings: BrowserSettings,
    speedDials: List<SpeedDialItem>,
    bookmarks: List<BookmarkItem>,
    history: List<HistoryItem>,
    weather: WeatherInfo?,
    isWeatherLoading: Boolean,
    vpnStatus: VpnStatusUi,
    selectedNewsCategory: NewsCategory,
    newsArticles: List<NewsArticle>,
    isNewsLoading: Boolean,
    suggestions: List<OmniboxSuggestion>,
    onQueryChange: (String) -> Unit,
    onSelectSuggestion: (OmniboxSuggestion) -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onNavigate: (String) -> Unit,
    onRefreshWeather: () -> Unit,
    onRequestWeatherLocation: () -> Unit,
    onSetWeatherCity: (String) -> Unit,
    onAddSpeedDial: (String, String) -> Unit,
    onUpdateSpeedDial: (String, String, String) -> Unit,
    onRemoveSpeedDial: (String) -> Unit,
    onSelectNewsCategory: (NewsCategory) -> Unit,
    onOpenPrivacyDashboard: () -> Unit,
    onOpenVpn: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPrismColors.current
    var query by remember { mutableStateOf("") }
    var showEnginePicker by remember { mutableStateOf(false) }
    var managingPins by remember { mutableStateOf(false) }
    var editingPin by remember { mutableStateOf<SpeedDialItem?>(null) }
    var showAddPinEditor by remember { mutableStateOf(false) }
    var pinTitleInput by remember { mutableStateOf("") }
    var pinUrlInput by remember { mutableStateOf("") }
    val searchEngine = SearchEngine.fromId(settings.searchEngineId)
    val columns = if (isTvMode) 8 else 4

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(
            start = if (isTvMode) 40.dp else 16.dp,
            end = if (isTvMode) 40.dp else 16.dp,
            top = if (isTvMode) 18.dp else 20.dp,
            bottom = if (isTvMode) 36.dp else 110.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // Decluttered Brand + Gradient Search Hero
        item(span = { GridItemSpan(columns) }) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                (if (isIncognito) colors.incognitoTint else colors.accent)
                                    .copy(alpha = if (colors.isDark) 0.14f else 0.12f),
                                colors.accentSecondary
                                    .copy(alpha = if (colors.isDark) 0.10f else 0.08f),
                                Color.Transparent,
                            ),
                        ),
                    )
                    .padding(horizontal = 14.dp, vertical = if (isTvMode) 16.dp else 18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        if (isIncognito) colors.incognitoTint else colors.accent,
                                        colors.accentSecondary,
                                    ),
                                ),
                            ),
                    ) {
                        Icon(
                            imageVector = if (isIncognito) Icons.Rounded.VisibilityOff else Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = if (isIncognito) "Prism Private" else "Prism Browser",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                GlassSurface(
                    shape = RoundedCornerShape(999.dp),
                    elevated = true,
                    accentTint = if (isIncognito) colors.incognitoTint else colors.accent,
                    modifier = Modifier
                        .fillMaxWidth(if (isTvMode) 0.74f else 1f)
                        .height(54.dp)
                        .border(
                            width = 1.25.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    (if (isIncognito) colors.incognitoTint else colors.accent).copy(alpha = 0.65f),
                                    colors.accentSecondary.copy(alpha = 0.50f),
                                ),
                            ),
                            shape = RoundedCornerShape(999.dp),
                        ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 16.dp, end = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search or enter URL…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = {
                                    query = it
                                    onQueryChange(it)
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = colors.textPrimary,
                                ),
                                cursorBrush = SolidColor(colors.accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        if (query.isNotBlank()) {
                                            onNavigate(query)
                                            query = ""
                                        }
                                    },
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (query.isNotEmpty()) {
                            GlassIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                size = 30.dp,
                                onClick = {
                                    query = ""
                                    onQueryChange("")
                                },
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        GlassSurface(
                            shape = RoundedCornerShape(999.dp),
                            accentTint = Color(searchEngine.badgeColorHex),
                            onClick = { showEnginePicker = !showEnginePicker },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            ) {
                                SearchEngineLogo(
                                    engine = searchEngine,
                                    size = 22.dp,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Search engine: ${searchEngine.displayName}",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                if (suggestions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OmniboxSuggestionsDropdown(
                        suggestions = suggestions,
                        onSelect = {
                            query = ""
                            onSelectSuggestion(it)
                        },
                        modifier = Modifier.fillMaxWidth(if (isTvMode) 0.74f else 1f),
                    )
                }

                // Expandable search engine logo picker keeps the hero clean unless changing engine
                AnimatedVisibility(visible = showEnginePicker) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth(if (isTvMode) 0.74f else 1f)
                            .padding(top = 10.dp),
                    ) {
                        items(SearchEngine.entries, key = { it.id }) { engine ->
                            val active = engine.id == searchEngine.id
                            val badgeColor = Color(engine.badgeColorHex)
                            GlassSurface(
                                shape = CircleShape,
                                elevated = active,
                                accentTint = if (active) badgeColor else colors.glassBorderStart,
                                onClick = {
                                    onSelectSearchEngine(engine)
                                    showEnginePicker = false
                                },
                                modifier = Modifier
                                    .size(42.dp)
                                    .then(
                                        if (active) {
                                            Modifier.border(1.5.dp, badgeColor, CircleShape)
                                        } else {
                                            Modifier
                                        },
                                    ),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    SearchEngineLogo(
                                        engine = engine,
                                        size = 26.dp,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Minimal Privacy, VPN & Theme strip
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val vpnConnected = vpnStatus.connectionState == VpnConnectionState.CONNECTED
                    GlassPillBadge(
                        text = if (vpnConnected) vpnStatus.mode.label else "VPN Off",
                        icon = if (vpnConnected) Icons.Rounded.VpnLock else Icons.Rounded.VpnKey,
                        tint = if (vpnConnected) colors.shieldGreen else colors.textSecondary,
                        onClick = onOpenVpn,
                    )
                    GlassPillBadge(
                        text = "${settings.totalLifetimeTrackersBlocked} Blocked",
                        icon = Icons.Rounded.Shield,
                        tint = colors.shieldGreen,
                        onClick = onOpenPrivacyDashboard,
                    )
                    GlassPillBadge(
                        text = "Themes",
                        icon = Icons.Rounded.Palette,
                        tint = colors.accentSecondary,
                        onClick = onOpenSettings,
                    )
                }
            }
        }

        // Weather Glass Card with Device Location & Quick City Override
        if (settings.showHomeWeatherAndNews && !isIncognito) {
            item(span = { GridItemSpan(columns) }) {
                WeatherGlassCard(
                    weather = weather,
                    cityOverride = settings.weatherCityOverride,
                    isLoading = isWeatherLoading,
                    onRefresh = onRefreshWeather,
                    onUseDeviceLocation = onRequestWeatherLocation,
                    onSaveCityOverride = onSetWeatherCity,
                    onOpenForecast = {
                        val city = settings.weatherCityOverride.ifBlank { weather?.locationName.orEmpty() }
                        val target = if (city.isNotBlank()) "https://wttr.in/$city" else "https://wttr.in"
                        onNavigate(target)
                    },
                )
            }
        }

        // Recently Opened Pages (with Visual Thumbnails)
        if (history.isNotEmpty() && !isIncognito) {
            item(span = { GridItemSpan(columns) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Recently Opened",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(history.take(10), key = { it.id }) { item ->
                            PageThumbnailCard(
                                title = item.title,
                                url = item.url,
                                thumbnailPath = item.thumbnailPath,
                                accentColor = colors.accent,
                                onClick = { onNavigate(item.url) },
                            )
                        }
                    }
                }
            }
        }

        // Bookmarked Pages (with Visual Thumbnails)
        if (bookmarks.isNotEmpty()) {
            item(span = { GridItemSpan(columns) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Bookmarked Pages",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(bookmarks.take(10), key = { it.id }) { bm ->
                            PageThumbnailCard(
                                title = bm.title,
                                url = bm.url,
                                thumbnailPath = bm.thumbnailPath,
                                accentColor = colors.accentSecondary,
                                onClick = { onNavigate(bm.url) },
                            )
                        }
                    }
                }
            }
        }

        // Quick Launch Icon Grid (4 columns mobile, 8 TV) with custom add/edit/remove
        item(span = { GridItemSpan(columns) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 4.dp),
                ) {
                    Text(
                        text = "Quick Launch",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassPillBadge(
                            text = if (managingPins) "Done" else "Edit",
                            icon = Icons.Rounded.Edit,
                            tint = if (managingPins) colors.shieldGreen else colors.textSecondary,
                            onClick = {
                                managingPins = !managingPins
                                if (!managingPins) editingPin = null
                            },
                        )
                        GlassPillBadge(
                            text = "Add Pin",
                            icon = Icons.Rounded.Add,
                            tint = colors.accent,
                            onClick = {
                                editingPin = null
                                pinTitleInput = ""
                                pinUrlInput = ""
                                showAddPinEditor = !showAddPinEditor
                            },
                        )
                    }
                }

                AnimatedVisibility(visible = showAddPinEditor || editingPin != null) {
                    GlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        accentTint = colors.accent,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Text(
                                text = if (editingPin != null) "Edit Quick Launch Pin" else "Add Custom Quick Launch Pin",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                            GlassSurface(
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                ) {
                                    if (pinTitleInput.isEmpty()) {
                                        Text(
                                            text = "Title (e.g. Reddit, Gmail)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary,
                                        )
                                    }
                                    BasicTextField(
                                        value = pinTitleInput,
                                        onValueChange = { pinTitleInput = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                        cursorBrush = SolidColor(colors.accent),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            GlassSurface(
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                ) {
                                    if (pinUrlInput.isEmpty()) {
                                        Text(
                                            text = "URL (e.g. https://reddit.com)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary,
                                        )
                                    }
                                    BasicTextField(
                                        value = pinUrlInput,
                                        onValueChange = { pinUrlInput = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                        cursorBrush = SolidColor(colors.accent),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (pinUrlInput.isNotBlank()) {
                                                    val target = editingPin
                                                    if (target != null) {
                                                        onUpdateSpeedDial(target.id, pinTitleInput, pinUrlInput)
                                                    } else {
                                                        onAddSpeedDial(pinTitleInput, pinUrlInput)
                                                    }
                                                    editingPin = null
                                                    showAddPinEditor = false
                                                }
                                            },
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassPillBadge(
                                    text = if (editingPin != null) "Save" else "Pin Site",
                                    tint = colors.shieldGreen,
                                    onClick = {
                                        if (pinUrlInput.isNotBlank()) {
                                            val target = editingPin
                                            if (target != null) {
                                                onUpdateSpeedDial(target.id, pinTitleInput, pinUrlInput)
                                            } else {
                                                onAddSpeedDial(pinTitleInput, pinUrlInput)
                                            }
                                            editingPin = null
                                            showAddPinEditor = false
                                        }
                                    },
                                )
                                editingPin?.let { target ->
                                    GlassPillBadge(
                                        text = "Remove",
                                        icon = Icons.Rounded.Close,
                                        tint = colors.fireCoral,
                                        onClick = {
                                            onRemoveSpeedDial(target.id)
                                            editingPin = null
                                            showAddPinEditor = false
                                        },
                                    )
                                }
                                GlassPillBadge(
                                    text = "Cancel",
                                    tint = colors.textSecondary,
                                    onClick = {
                                        editingPin = null
                                        showAddPinEditor = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        items(speedDials, key = { it.id }) { item ->
            SpeedDialIconTile(
                item = item,
                isEditing = managingPins,
                onClick = {
                    if (managingPins) {
                        editingPin = item
                        pinTitleInput = item.title
                        pinUrlInput = item.url
                        showAddPinEditor = false
                    } else {
                        onNavigate(item.url)
                    }
                },
                onRemove = { onRemoveSpeedDial(item.id) },
            )
        }

        // Visual Live News Thumbnail Carousel
        if (settings.showHomeWeatherAndNews && !isIncognito) {
            item(span = { GridItemSpan(columns) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Newspaper,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Live News",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (isNewsLoading) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = colors.accent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NewsCategory.entries.forEach { cat ->
                            val selected = cat == selectedNewsCategory
                            GlassPillBadge(
                                text = cat.label,
                                tint = if (selected) colors.accent else colors.textSecondary,
                                onClick = { onSelectNewsCategory(cat) },
                            )
                        }
                    }

                    if (newsArticles.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(newsArticles, key = { it.id }) { article ->
                                NewsThumbnailTile(
                                    article = article,
                                    onClick = { onNavigate(article.url) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherGlassCard(
    weather: WeatherInfo?,
    cityOverride: String,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onUseDeviceLocation: () -> Unit,
    onSaveCityOverride: (String) -> Unit,
    onOpenForecast: () -> Unit,
) {
    val colors = LocalPrismColors.current
    var editingCity by remember { mutableStateOf(false) }
    var cityDraft by remember(cityOverride) { mutableStateOf(cityOverride) }

    val cond = weather?.condition?.lowercase().orEmpty()
    val warmSky = cond.contains("sun") || cond.contains("clear")
    val gradientStart = if (warmSky) Color(0xFFF59E0B) else colors.accent
    val gradientEnd = if (warmSky) colors.accent else colors.accentSecondary

    GlassSurface(
        shape = RoundedCornerShape(22.dp),
        accentTint = gradientStart,
        onClick = onOpenForecast,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            gradientStart.copy(alpha = if (colors.isDark) 0.16f else 0.14f),
                            gradientEnd.copy(alpha = if (colors.isDark) 0.08f else 0.07f),
                        ),
                    ),
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(gradientStart.copy(alpha = 0.20f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = "Weather",
                        tint = if (warmSky) Color(0xFFFBBF24) else colors.accent,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    if (weather != null) {
                        Text(
                            text = "${weather.locationName} • ${weather.temperatureC}°C",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "${weather.condition} • H ${weather.highC}° / L ${weather.lowC}° • Feels ${weather.feelsLikeC}°C",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WaterDrop,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "${weather.humidityPercent}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Air,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "${weather.windKmh} km/h",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    } else {
                        Text(
                            text = if (isLoading) "Loading local weather…" else "Weather unavailable offline",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Tap GPS icon for local city or edit city manually",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassIconButton(
                        icon = Icons.Rounded.MyLocation,
                        contentDescription = "Use current device location",
                        tint = if (cityOverride.isBlank()) colors.shieldGreen else colors.textSecondary,
                        size = 32.dp,
                        onClick = {
                            editingCity = false
                            onUseDeviceLocation()
                        },
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Edit,
                        contentDescription = "Set city manually",
                        active = editingCity,
                        size = 32.dp,
                        onClick = { editingCity = !editingCity },
                    )
                    if (isLoading) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = colors.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        GlassIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Refresh weather",
                            size = 32.dp,
                            onClick = onRefresh,
                        )
                    }
                }
            }

            AnimatedVisibility(visible = editingCity) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                ) {
                    GlassSurface(
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                        ) {
                            if (cityDraft.isEmpty()) {
                                Text(
                                    text = "Enter city (e.g. Bengaluru, London)…",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = cityDraft,
                                onValueChange = { cityDraft = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                cursorBrush = SolidColor(colors.accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        onSaveCityOverride(cityDraft)
                                        editingCity = false
                                    },
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    GlassPillBadge(
                        text = "Apply",
                        tint = colors.shieldGreen,
                        onClick = {
                            onSaveCityOverride(cityDraft)
                            editingCity = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun NewsThumbnailTile(
    article: NewsArticle,
    onClick: () -> Unit,
) {
    val colors = LocalPrismColors.current
    val heroBitmap = rememberRemoteImageBitmap(article.imageUrl)

    GlassSurface(
        shape = RoundedCornerShape(20.dp),
        accentTint = colors.accent,
        onClick = onClick,
        modifier = Modifier
            .width(228.dp)
            .height(192.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 16:9 Thumbnail Area
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                colors.accent.copy(alpha = 0.28f),
                                colors.accentSecondary.copy(alpha = 0.22f),
                            ),
                        ),
                    ),
            ) {
                if (heroBitmap != null) {
                    Image(
                        bitmap = heroBitmap,
                        contentDescription = article.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Newspaper,
                        contentDescription = null,
                        tint = colors.accent.copy(alpha = 0.85f),
                        modifier = Modifier.size(32.dp),
                    )
                }

                // Bottom contrast gradient + source chip
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.52f),
                                ),
                            ),
                        ),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.62f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = article.source,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }

            // Uniform 2-Line Headline Footer
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (article.publishedLabel.isNotBlank()) {
                    Text(
                        text = article.publishedLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedDialIconTile(
    item: SpeedDialItem,
    isEditing: Boolean = false,
    onClick: () -> Unit,
    onRemove: () -> Unit = {},
) {
    val colors = LocalPrismColors.current
    val accent = Color(item.accentHex)
    val iconVector = when (item.id) {
        "ddg" -> Icons.Rounded.Shield
        "wiki" -> Icons.Rounded.MenuBook
        "yt" -> Icons.Rounded.PlayArrow
        "gh" -> Icons.Rounded.Code
        "hn" -> Icons.Rounded.TrendingUp
        "mdn" -> Icons.Rounded.Description
        "archive" -> Icons.Rounded.AccountBalance
        "weather" -> Icons.Rounded.WbSunny
        else -> Icons.Rounded.Language
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            GlassSurface(
                shape = RoundedCornerShape(18.dp),
                accentTint = if (isEditing) colors.accent else accent,
                onClick = onClick,
                modifier = Modifier.size(56.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accent.copy(alpha = if (colors.isDark) 0.28f else 0.22f),
                                    colors.accentSecondary.copy(alpha = 0.08f),
                                ),
                            ),
                        ),
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = item.title,
                        tint = accent,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            if (isEditing) {
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Remove pin",
                    tint = colors.fireCoral,
                    size = 20.dp,
                    onClick = onRemove,
                )
            }
        }
        Text(
            text = item.title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SearchEngineLogo(
    engine: SearchEngine,
    size: Dp,
) {
    val bitmap = rememberRemoteImageBitmap(engine.faviconUrl)
    val badgeColor = Color(engine.badgeColorHex)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (bitmap != null) Color.White.copy(alpha = 0.94f) else badgeColor),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = engine.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .clip(CircleShape),
            )
        } else {
            Text(
                text = engine.shortLabel.take(2),
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}
