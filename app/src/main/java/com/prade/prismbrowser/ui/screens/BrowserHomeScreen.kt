package com.prade.prismbrowser.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    onSelectNewsCategory: (NewsCategory) -> Unit,
    onOpenPrivacyDashboard: () -> Unit,
    onOpenVpn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPrismColors.current
    var query by remember { mutableStateOf("") }
    val searchEngine = SearchEngine.fromId(settings.searchEngineId)
    val columns = if (isTvMode) 4 else 2

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(
            start = if (isTvMode) 40.dp else 16.dp,
            end = if (isTvMode) 40.dp else 16.dp,
            top = if (isTvMode) 16.dp else 12.dp,
            bottom = if (isTvMode) 36.dp else 110.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // Brand + Search Capsule + Live Suggestions + Quick Search Engines
        item(span = { GridItemSpan(columns) }) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (isTvMode) 6.dp else 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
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
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column {
                        Text(
                            text = if (isIncognito) "Prism Private" else "Prism Browser",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = if (isIncognito) {
                                "Ephemeral session • No history saved"
                            } else {
                                "Glass UI • Media Sniffer • Mobile & TV"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                GlassSurface(
                    shape = RoundedCornerShape(999.dp),
                    elevated = true,
                    accentTint = if (isIncognito) colors.incognitoTint else colors.accent,
                    modifier = Modifier
                        .fillMaxWidth(if (isTvMode) 0.74f else 1f)
                        .height(54.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = colors.accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search ${searchEngine.displayName} or enter URL…",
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
                        Spacer(modifier = Modifier.width(8.dp))
                        GlassPillBadge(
                            text = searchEngine.displayName,
                            onClick = {
                                if (query.isNotBlank()) {
                                    onNavigate(query)
                                    query = ""
                                }
                            },
                        )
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

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Search Engine Switcher Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(if (isTvMode) 0.85f else 1f),
                ) {
                    items(SearchEngine.entries, key = { it.id }) { engine ->
                        val active = engine.id == searchEngine.id
                        GlassPillBadge(
                            text = engine.displayName,
                            tint = if (active) colors.accent else colors.textSecondary,
                            onClick = { onSelectSearchEngine(engine) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Live Privacy & VPN Pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val vpnConnected = vpnStatus.connectionState == VpnConnectionState.CONNECTED
                    GlassPillBadge(
                        text = if (vpnConnected) "VPN: ${vpnStatus.mode.label}" else "VPN: Off",
                        icon = if (vpnConnected) Icons.Rounded.VpnLock else Icons.Rounded.VpnKey,
                        tint = if (vpnConnected) colors.shieldGreen else colors.accentSecondary,
                        onClick = onOpenVpn,
                    )
                    GlassPillBadge(
                        text = "${settings.totalLifetimeTrackersBlocked} Blocked",
                        icon = Icons.Rounded.Shield,
                        tint = colors.shieldGreen,
                        onClick = onOpenPrivacyDashboard,
                    )
                    GlassPillBadge(
                        text = "${settings.totalLifetimeHttpsUpgrades} HTTPS",
                        icon = Icons.Rounded.PrivacyTip,
                        tint = colors.accent,
                        onClick = onOpenPrivacyDashboard,
                    )
                }
            }
        }

        // Weather Glass Card
        if (settings.showHomeWeatherAndNews && !isIncognito) {
            item(span = { GridItemSpan(columns) }) {
                WeatherGlassCard(
                    weather = weather,
                    isLoading = isWeatherLoading,
                    onRefresh = onRefreshWeather,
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

        // Quick Launch Speed Dial Grid
        item(span = { GridItemSpan(columns) }) {
            Text(
                text = "Quick Launch",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp),
            )
        }

        items(speedDials, key = { it.id }) { item ->
            SpeedDialGlassCard(
                item = item,
                onClick = { onNavigate(item.url) },
            )
        }

        // Live News Feed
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
                }
            }

            items(newsArticles, key = { it.id }) { article ->
                NewsGlassCard(
                    article = article,
                    onClick = { onNavigate(article.url) },
                )
            }
        }
    }
}

@Composable
private fun WeatherGlassCard(
    weather: WeatherInfo?,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onOpenForecast: () -> Unit,
) {
    val colors = LocalPrismColors.current
    GlassSurface(
        shape = RoundedCornerShape(22.dp),
        accentTint = Color(0xFF38BDF8),
        onClick = onOpenForecast,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF38BDF8).copy(alpha = 0.20f)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = "Weather",
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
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
                        text = "Tap to open wttr.in forecast or refresh",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                }
            }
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
                    size = 36.dp,
                    onClick = onRefresh,
                )
            }
        }
    }
}

@Composable
private fun NewsGlassCard(
    article: NewsArticle,
    onClick: () -> Unit,
) {
    val colors = LocalPrismColors.current
    GlassSurface(
        shape = RoundedCornerShape(18.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = article.source,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.accent,
                )
                if (article.publishedLabel.isNotBlank()) {
                    Text(
                        text = article.publishedLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                }
            }
            Text(
                text = article.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SpeedDialGlassCard(
    item: SpeedDialItem,
    onClick: () -> Unit,
) {
    val colors = LocalPrismColors.current
    val accent = Color(item.accentHex)

    GlassSurface(
        shape = RoundedCornerShape(20.dp),
        accentTint = accent,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(86.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f)),
            ) {
                Text(
                    text = item.title.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Rounded.NorthEast,
                contentDescription = null,
                tint = colors.textSecondary.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
