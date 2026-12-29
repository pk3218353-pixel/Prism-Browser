package com.prade.prismbrowser.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.prade.prismbrowser.model.GlassIntensity
import com.prade.prismbrowser.model.ThemeMode
import com.prade.prismbrowser.model.ThemePalette

@Immutable
data class PrismColors(
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundMid: Color,
    val backgroundBottom: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val glassFill: Color,
    val glassElevatedFill: Color,
    val glassBorderStart: Color,
    val glassBorderEnd: Color,
    val glassHighlight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentSecondary: Color,
    val shieldGreen: Color,
    val fireCoral: Color,
    val focusRing: Color,
    val incognitoTint: Color,
)

private val DarkAuroraOcean = PrismColors(
    isDark = true,
    backgroundTop = Color(0xFF060A17),
    backgroundMid = Color(0xFF0C1733),
    backgroundBottom = Color(0xFF13132B),
    orbPrimary = Color(0xFF38BDF8),
    orbSecondary = Color(0xFFA855F7),
    orbTertiary = Color(0xFF2DD4BF),
    glassFill = Color(0xFF131E3A),
    glassElevatedFill = Color(0xFF192647),
    glassBorderStart = Color(0x66FFFFFF),
    glassBorderEnd = Color(0x2E38BDF8),
    glassHighlight = Color(0x24FFFFFF),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    accent = Color(0xFF38BDF8),
    accentSecondary = Color(0xFFC084FC),
    shieldGreen = Color(0xFF34D399),
    fireCoral = Color(0xFFFB7185),
    focusRing = Color(0xFF7DD3FC),
    incognitoTint = Color(0xFFA855F7),
)

private val LightAuroraOcean = PrismColors(
    isDark = false,
    backgroundTop = Color(0xFFE9F1FF),
    backgroundMid = Color(0xFFF6F9FF),
    backgroundBottom = Color(0xFFE4ECFA),
    orbPrimary = Color(0xFF60A5FA),
    orbSecondary = Color(0xFFC084FC),
    orbTertiary = Color(0xFF5EEAD4),
    glassFill = Color(0xFFFFFFFF),
    glassElevatedFill = Color(0xFFFFFFFF),
    glassBorderStart = Color(0xD9FFFFFF),
    glassBorderEnd = Color(0x4064748B),
    glassHighlight = Color(0x88FFFFFF),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    accent = Color(0xFF0284C7),
    accentSecondary = Color(0xFF7C3AED),
    shieldGreen = Color(0xFF059669),
    fireCoral = Color(0xFFE11D48),
    focusRing = Color(0xFF0284C7),
    incognitoTint = Color(0xFF7C3AED),
)

private fun resolvePrismColors(useDark: Boolean, palette: ThemePalette): PrismColors {
    val base = if (useDark) DarkAuroraOcean else LightAuroraOcean
    return when (palette) {
        ThemePalette.AURORA_OCEAN -> base
        ThemePalette.SUNSET_EMBER -> if (useDark) {
            base.copy(
                backgroundTop = Color(0xFF1A0B18),
                backgroundMid = Color(0xFF2B1222),
                backgroundBottom = Color(0xFF1B1024),
                orbPrimary = Color(0xFFFB7185),
                orbSecondary = Color(0xFFF59E0B),
                orbTertiary = Color(0xFFE879F9),
                glassFill = Color(0xFF241427),
                glassElevatedFill = Color(0xFF2F1A32),
                glassBorderEnd = Color(0x38FB7185),
                accent = Color(0xFFFB7185),
                accentSecondary = Color(0xFFFBBF24),
                focusRing = Color(0xFFFDA4AF),
            )
        } else {
            base.copy(
                backgroundTop = Color(0xFFFFF1EC),
                backgroundMid = Color(0xFFFFF8F2),
                backgroundBottom = Color(0xFFFEECE7),
                orbPrimary = Color(0xFFFB7185),
                orbSecondary = Color(0xFFFBBF24),
                orbTertiary = Color(0xFFF472B6),
                accent = Color(0xFFE11D48),
                accentSecondary = Color(0xFFD97706),
                focusRing = Color(0xFFE11D48),
            )
        }
        ThemePalette.EMERALD_TIDE -> if (useDark) {
            base.copy(
                backgroundTop = Color(0xFF051815),
                backgroundMid = Color(0xFF092826),
                backgroundBottom = Color(0xFF081B2B),
                orbPrimary = Color(0xFF34D399),
                orbSecondary = Color(0xFF0EA5E9),
                orbTertiary = Color(0xFF2DD4BF),
                glassFill = Color(0xFF0E2524),
                glassElevatedFill = Color(0xFF14312F),
                glassBorderEnd = Color(0x3834D399),
                accent = Color(0xFF34D399),
                accentSecondary = Color(0xFF38BDF8),
                focusRing = Color(0xFF6EE7B7),
            )
        } else {
            base.copy(
                backgroundTop = Color(0xFFE6FCF5),
                backgroundMid = Color(0xFFF3FDF9),
                backgroundBottom = Color(0xFFE6F4FA),
                orbPrimary = Color(0xFF34D399),
                orbSecondary = Color(0xFF38BDF8),
                orbTertiary = Color(0xFF5EEAD4),
                accent = Color(0xFF059669),
                accentSecondary = Color(0xFF0284C7),
                focusRing = Color(0xFF059669),
            )
        }
        ThemePalette.ROYAL_VIOLET -> if (useDark) {
            base.copy(
                backgroundTop = Color(0xFF100720),
                backgroundMid = Color(0xFF1E0F3A),
                backgroundBottom = Color(0xFF170B2B),
                orbPrimary = Color(0xFFC084FC),
                orbSecondary = Color(0xFFF472B6),
                orbTertiary = Color(0xFF818CF8),
                glassFill = Color(0xFF1D1236),
                glassElevatedFill = Color(0xFF261845),
                glassBorderEnd = Color(0x38C084FC),
                accent = Color(0xFFC084FC),
                accentSecondary = Color(0xFFF472B6),
                focusRing = Color(0xFFD8B4FE),
            )
        } else {
            base.copy(
                backgroundTop = Color(0xFFF4ECFF),
                backgroundMid = Color(0xFFFAF6FF),
                backgroundBottom = Color(0xFFFCEEFF),
                orbPrimary = Color(0xFFC084FC),
                orbSecondary = Color(0xFFF472B6),
                orbTertiary = Color(0xFFA5B4FC),
                accent = Color(0xFF7C3AED),
                accentSecondary = Color(0xFFDB2777),
                focusRing = Color(0xFF7C3AED),
            )
        }
        ThemePalette.CRIMSON_DUSK -> if (useDark) {
            base.copy(
                backgroundTop = Color(0xFF170712),
                backgroundMid = Color(0xFF270E21),
                backgroundBottom = Color(0xFF12102B),
                orbPrimary = Color(0xFFF43F5E),
                orbSecondary = Color(0xFF6366F1),
                orbTertiary = Color(0xFFFB7185),
                glassFill = Color(0xFF241122),
                glassElevatedFill = Color(0xFF30162E),
                glassBorderEnd = Color(0x38F43F5E),
                accent = Color(0xFFFB7185),
                accentSecondary = Color(0xFF818CF8),
                focusRing = Color(0xFFFDA4AF),
            )
        } else {
            base.copy(
                backgroundTop = Color(0xFFFFEDF1),
                backgroundMid = Color(0xFFFFF6F8),
                backgroundBottom = Color(0xFFEEF0FF),
                orbPrimary = Color(0xFFFB7185),
                orbSecondary = Color(0xFF818CF8),
                orbTertiary = Color(0xFFF472B6),
                accent = Color(0xFFE11D48),
                accentSecondary = Color(0xFF4F46E5),
                focusRing = Color(0xFFE11D48),
            )
        }
        ThemePalette.MONOCHROME -> if (useDark) {
            base.copy(
                backgroundTop = Color(0xFF0A0B0E),
                backgroundMid = Color(0xFF13161C),
                backgroundBottom = Color(0xFF0E1015),
                orbPrimary = Color(0xFF64748B),
                orbSecondary = Color(0xFF475569),
                orbTertiary = Color(0xFF94A3B8),
                glassFill = Color(0xFF171A21),
                glassElevatedFill = Color(0xFF20252E),
                glassBorderEnd = Color(0x33CBD5E1),
                accent = Color(0xFFE2E8F0),
                accentSecondary = Color(0xFF94A3B8),
                focusRing = Color(0xFFF8FAFC),
            )
        } else {
            base.copy(
                backgroundTop = Color(0xFFF1F5F9),
                backgroundMid = Color(0xFFF8FAFC),
                backgroundBottom = Color(0xFFE2E8F0),
                orbPrimary = Color(0xFF94A3B8),
                orbSecondary = Color(0xFFCBD5E1),
                orbTertiary = Color(0xFF64748B),
                accent = Color(0xFF1E293B),
                accentSecondary = Color(0xFF475569),
                focusRing = Color(0xFF0F172A),
            )
        }
    }
}

val LocalPrismColors = staticCompositionLocalOf { DarkAuroraOcean }
val LocalGlassIntensity = staticCompositionLocalOf { GlassIntensity.BALANCED }

private val PrismTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun PrismBrowserTheme(
    themeMode: ThemeMode,
    themePalette: ThemePalette = ThemePalette.AURORA_OCEAN,
    glassIntensity: GlassIntensity,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val prismColors = resolvePrismColors(useDark = useDark, palette = themePalette)
    val materialScheme = if (useDark) {
        darkColorScheme(
            primary = prismColors.accent,
            secondary = prismColors.accentSecondary,
            background = prismColors.backgroundTop,
            surface = prismColors.glassFill,
            onPrimary = Color(0xFF041322),
            onBackground = prismColors.textPrimary,
            onSurface = prismColors.textPrimary,
            onSurfaceVariant = prismColors.textSecondary,
        )
    } else {
        lightColorScheme(
            primary = prismColors.accent,
            secondary = prismColors.accentSecondary,
            background = prismColors.backgroundTop,
            surface = prismColors.glassFill,
            onPrimary = Color.White,
            onBackground = prismColors.textPrimary,
            onSurface = prismColors.textPrimary,
            onSurfaceVariant = prismColors.textSecondary,
        )
    }

    CompositionLocalProvider(
        LocalPrismColors provides prismColors,
        LocalGlassIntensity provides glassIntensity,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = PrismTypography,
            content = content,
        )
    }
}
