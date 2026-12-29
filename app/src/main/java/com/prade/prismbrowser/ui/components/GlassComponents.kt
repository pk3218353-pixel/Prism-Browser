package com.prade.prismbrowser.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.prade.prismbrowser.model.OmniboxSuggestion
import com.prade.prismbrowser.model.SuggestionSource
import com.prade.prismbrowser.privacy.UrlResolver
import com.prade.prismbrowser.ui.theme.LocalGlassIntensity
import com.prade.prismbrowser.ui.theme.LocalPrismColors
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Animated ambient aurora background (or custom wallpaper) that gives translucent
 * glass elements depth in both Dark Glass and Light Glass themes.
 */
@Composable
fun AuroraBackdrop(
    isIncognito: Boolean = false,
    animate: Boolean = true,
    wallpaperPath: String = "",
    modifier: Modifier = Modifier,
) {
    val colors = LocalPrismColors.current
    val wallpaperBitmap = rememberThumbnailBitmap(
        path = if (!isIncognito && wallpaperPath.isNotBlank()) wallpaperPath else null,
    )

    if (wallpaperBitmap != null) {
        Box(modifier = modifier.fillMaxSize()) {
            Image(
                bitmap = wallpaperBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Soft theme scrim ensures glass panels and text stay crisp over bright or busy photos
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.backgroundTop.copy(alpha = if (colors.isDark) 0.56f else 0.42f),
                                colors.backgroundMid.copy(alpha = if (colors.isDark) 0.44f else 0.34f),
                                colors.backgroundBottom.copy(alpha = if (colors.isDark) 0.64f else 0.50f),
                            ),
                        ),
                    ),
            )
        }
        return
    }

    val drift = if (animate) {
        val infiniteTransition = rememberInfiniteTransition(label = "aurora")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "aurora_drift",
        )
        animated
    } else {
        0.35f
    }

    val primaryOrb = if (isIncognito) colors.incognitoTint else colors.orbPrimary
    val secondaryOrb = if (isIncognito) Color(0xFF6366F1) else colors.orbSecondary
    val bgBrush = remember(colors.backgroundTop, colors.backgroundMid, colors.backgroundBottom, isIncognito) {
        Brush.linearGradient(
            colors = if (isIncognito) {
                listOf(
                    colors.backgroundTop,
                    Color(0xFF1A1038),
                    colors.backgroundBottom,
                )
            } else {
                listOf(
                    colors.backgroundTop,
                    colors.backgroundMid,
                    colors.backgroundBottom,
                )
            },
            start = Offset.Zero,
            end = Offset(1100f, 1900f),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush),
    ) {
        // Multi-layer soft aurora orbs + diagonal prism sheen for translucent glass depth
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            primaryOrb.copy(alpha = if (colors.isDark) 0.14f else 0.16f),
                            Color.Transparent,
                            secondaryOrb.copy(alpha = if (colors.isDark) 0.12f else 0.14f),
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(1200f, 1600f),
                    ),
                )
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            primaryOrb.copy(alpha = if (colors.isDark) 0.26f else 0.30f),
                            primaryOrb.copy(alpha = if (colors.isDark) 0.08f else 0.10f),
                            Color.Transparent,
                        ),
                        center = Offset(180f + drift * 220f, 220f + drift * 120f),
                        radius = 780f,
                    ),
                )
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            secondaryOrb.copy(alpha = if (colors.isDark) 0.22f else 0.24f),
                            secondaryOrb.copy(alpha = if (colors.isDark) 0.07f else 0.09f),
                            Color.Transparent,
                        ),
                        center = Offset(860f - drift * 200f, 640f + drift * 180f),
                        radius = 740f,
                    ),
                )
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            colors.orbTertiary.copy(alpha = if (colors.isDark) 0.16f else 0.20f),
                            Color.Transparent,
                        ),
                        center = Offset(420f + drift * 160f, 1280f - drift * 240f),
                        radius = 720f,
                    ),
                ),
        )
    }
}

/**
 * Translucent glassmorphic surface with specular gradient fill, hairline rim border,
 * and automatic D-pad focus scaling + glow ring for Android TV.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    elevated: Boolean = false,
    accentTint: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalPrismColors.current
    val intensity = LocalGlassIntensity.current
    var isFocused by remember { mutableStateOf(false) }

    val baseAlpha = if (colors.isDark) {
        if (elevated) 0.72f else 0.54f
    } else {
        if (elevated) 0.82f else 0.64f
    }
    val adjustedAlpha = (baseAlpha * intensity.alphaMultiplier).coerceIn(0.32f, 0.92f)

    val fillColor = (if (elevated) colors.glassElevatedFill else colors.glassFill)
        .copy(alpha = adjustedAlpha)

    val borderBrush = if (isFocused) {
        Brush.linearGradient(
            listOf(colors.focusRing, colors.accentSecondary),
        )
    } else {
        Brush.linearGradient(
            listOf(colors.glassBorderStart, colors.glassBorderEnd),
        )
    }
    val borderWidth = if (isFocused) 2.dp else 1.dp
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.03f else 1.0f,
        animationSpec = tween(160),
        label = "glass_focus_scale",
    )

    val interactiveMod = if (onClick != null) {
        Modifier
            .scale(scale)
            .clip(shape)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
    } else {
        Modifier.clip(shape)
    }

    Box(
        modifier = modifier
            .then(interactiveMod)
            .background(fillColor, shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        accentTint?.copy(alpha = if (colors.isDark) 0.16f else 0.12f)
                            ?: colors.glassHighlight,
                        Color.Transparent,
                    ),
                ),
                shape,
            )
            .border(BorderStroke(borderWidth, borderBrush), shape),
        content = content,
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color? = null,
    active: Boolean = false,
    size: Dp = 40.dp,
) {
    val colors = LocalPrismColors.current
    var isFocused by remember { mutableStateOf(false) }

    val resolvedTint by animateColorAsState(
        targetValue = when {
            !enabled -> colors.textSecondary.copy(alpha = 0.35f)
            tint != null -> tint
            active -> colors.accent
            else -> colors.textPrimary
        },
        label = "icon_tint",
    )

    val borderColor = when {
        isFocused -> colors.focusRing
        active -> colors.accent.copy(alpha = 0.65f)
        else -> colors.glassBorderStart.copy(alpha = 0.55f)
    }

    val fillAlpha = when {
        isFocused -> if (colors.isDark) 0.35f else 0.85f
        active -> if (colors.isDark) 0.24f else 0.78f
        else -> if (colors.isDark) 0.14f else 0.55f
    }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1.0f,
        animationSpec = tween(140),
        label = "icon_scale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .background(
                (if (active) colors.accent else colors.glassFill).copy(alpha = fillAlpha),
                CircleShape,
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = borderColor,
                shape = CircleShape,
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable(enabled = enabled)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
fun GlassPillBadge(
    text: String,
    icon: ImageVector? = null,
    tint: Color? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPrismColors.current
    val resolvedTint = tint ?: colors.accent
    GlassSurface(
        modifier = modifier.defaultMinSize(minHeight = 32.dp),
        shape = RoundedCornerShape(999.dp),
        accentTint = resolvedTint,
        onClick = onClick,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedTint,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val remoteImageCache = object : LruCache<String, ImageBitmap>(28) {}

@Composable
fun rememberRemoteImageBitmap(url: String?): ImageBitmap? {
    val cached = if (!url.isNullOrBlank()) remoteImageCache.get(url) else null
    val state by produceState<ImageBitmap?>(initialValue = cached, key1 = url) {
        if (url.isNullOrBlank() || !url.startsWith("http")) {
            value = null
            return@produceState
        }
        remoteImageCache.get(url)?.let {
            value = it
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 6000
                    setRequestProperty("User-Agent", "PrismBrowser/1.3")
                }
                try {
                    if (conn.responseCode !in 200..299) return@runCatching null
                    val bytes = conn.inputStream.use { it.readBytes() }
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                    if (decoded != null) {
                        remoteImageCache.put(url, decoded)
                    }
                    decoded
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }
    }
    return state
}

@Composable
fun rememberThumbnailBitmap(path: String?): ImageBitmap? {
    val state by produceState<ImageBitmap?>(initialValue = null, key1 = path) {
        value = if (path.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(path)
                    if (file.exists()) {
                        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                    } else {
                        null
                    }
                }.getOrNull()
            }
        }
    }
    return state
}

@Composable
fun PageThumbnailCard(
    title: String,
    url: String,
    thumbnailPath: String?,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPrismColors.current
    val bitmap = rememberThumbnailBitmap(thumbnailPath)
    val host = remember(url) { UrlResolver.extractHost(url) ?: url }

    GlassSurface(
        shape = RoundedCornerShape(18.dp),
        accentTint = accentColor,
        onClick = onClick,
        modifier = modifier
            .width(158.dp)
            .height(124.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accentColor.copy(alpha = 0.28f),
                                colors.accentSecondary.copy(alpha = 0.18f),
                            ),
                        ),
                    ),
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = host.removePrefix("www.").take(2).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary.copy(alpha = 0.85f),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Text(
                    text = title.ifBlank { host },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = host,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun OmniboxSuggestionsDropdown(
    suggestions: List<OmniboxSuggestion>,
    onSelect: (OmniboxSuggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (suggestions.isEmpty()) return
    val colors = LocalPrismColors.current

    GlassSurface(
        elevated = true,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            suggestions.forEachIndexed { index, suggestion ->
                val icon = when (suggestion.source) {
                    SuggestionSource.INSTANT_ANSWER -> Icons.Rounded.AutoAwesome
                    SuggestionSource.BOOKMARK -> Icons.Rounded.Bookmark
                    SuggestionSource.HISTORY -> Icons.Rounded.History
                    SuggestionSource.SPEED_DIAL -> Icons.Rounded.Star
                    SuggestionSource.DIRECT_URL -> Icons.Rounded.Language
                    SuggestionSource.SEARCH_ENGINE -> Icons.Rounded.Search
                }
                val iconTint = when (suggestion.source) {
                    SuggestionSource.INSTANT_ANSWER -> colors.shieldGreen
                    SuggestionSource.BOOKMARK -> colors.accentSecondary
                    SuggestionSource.DIRECT_URL -> colors.shieldGreen
                    else -> colors.accent
                }

                var isFocused by remember { mutableStateOf(false) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isFocused) colors.accent.copy(alpha = 0.16f) else Color.Transparent,
                        )
                        .onFocusChanged { isFocused = it.isFocused }
                        .focusable()
                        .clickable { onSelect(suggestion) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = suggestion.text,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (suggestion.subtitle.isNotBlank()) {
                            Text(
                                text = suggestion.subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.NorthWest,
                        contentDescription = null,
                        tint = colors.textSecondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(15.dp),
                    )
                }
                if (index < suggestions.lastIndex) {
                    HorizontalDivider(color = colors.glassBorderStart.copy(alpha = 0.25f))
                }
            }
        }
    }
}
