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

private val DarkPrismColors = PrismColors(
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

private val LightPrismColors = PrismColors(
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

val LocalPrismColors = staticCompositionLocalOf { DarkPrismColors }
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
    glassIntensity: GlassIntensity,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val prismColors = if (useDark) DarkPrismColors else LightPrismColors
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
