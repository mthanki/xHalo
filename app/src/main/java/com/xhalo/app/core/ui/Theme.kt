package com.xhalo.app.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object XHaloColors {
    val Obsidian = Color(0xFF08090C)
    val Surface = Color(0xFF11141B)
    val SurfaceElevated = Color(0xFF181C25)
    val SurfaceStroke = Color(0x1FFFFFFF)
    val InkPrimary = Color(0xFFF4F5F7)
    val InkSecondary = Color(0xFF9AA3B5)
    val InkMuted = Color(0xFF5D6577)
    val Amber = Color(0xFFFF8A3D)
    val AmberSoft = Color(0x28FF8A3D)
    val Mint = Color(0xFF34D399)
    val MintSoft = Color(0x2234D399)
    val Ruby = Color(0xFFFF3B2F)
    val RubyDim = Color(0xFFB82018)
    val RubySoft = Color(0x26FF3B2F)
    val SunriseGold = Color(0xFFFFB05A)
    val SunriseCoral = Color(0xFFFF6D3F)
    val PureBlack = Color(0xFF000000)
}

@Immutable
data class StandByPalette(
    val background: Color,
    val cardBg: Color,
    val cardStroke: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val accent: Color,
    val accentSoft: Color,
    val mintOrAccent: Color,
    val isRedNight: Boolean
)

val NormalStandByPalette = StandByPalette(
    background = Color(0xFF000000),
    cardBg = Color(0xFF0E1117),
    cardStroke = Color(0x1FFFFFFF),
    primaryText = Color(0xFFF3F4F6),
    secondaryText = Color(0xFFA2ABBC),
    mutedText = Color(0xFF5E6778),
    accent = Color(0xFFFF8A3D),
    accentSoft = Color(0x2BFF8A3D),
    mintOrAccent = Color(0xFF34D399),
    isRedNight = false
)

val RedNightStandByPalette = StandByPalette(
    background = Color(0xFF000000),
    cardBg = Color(0xFF0B0101),
    cardStroke = Color(0xFF2B0706),
    primaryText = Color(0xFFDF291F),
    secondaryText = Color(0xFFA21D16),
    mutedText = Color(0xFF61130F),
    accent = Color(0xFFB62018),
    accentSoft = Color(0x26E02D22),
    mintOrAccent = Color(0xFFD62920),
    isRedNight = true
)

val LocalStandByPalette = staticCompositionLocalOf { NormalStandByPalette }

private val XHaloDarkScheme = darkColorScheme(
    primary = Color(0xFFFF5C52),
    onPrimary = Color(0xFF2B0705),
    primaryContainer = Color(0xFF5E1612),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFE7BDBA),
    onSecondary = Color(0xFF442927),
    secondaryContainer = Color(0xFF5A2521),
    onSecondaryContainer = Color(0xFFFFDAD6),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF003825),
    tertiaryContainer = Color(0xFF0F3D2C),
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = Color(0xFF0F0E10),
    onBackground = Color(0xFFF2ECEB),
    surface = Color(0xFF0F0E10),
    onSurface = Color(0xFFF2ECEB),
    surfaceVariant = Color(0xFF252021),
    onSurfaceVariant = Color(0xFFCBBDBB),
    surfaceContainerLowest = Color(0xFF0A090B),
    surfaceContainerLow = Color(0xFF161416),
    surfaceContainer = Color(0xFF1C191C),
    surfaceContainerHigh = Color(0xFF252124),
    surfaceContainerHighest = Color(0xFF302B2E),
    outline = Color(0xFF4D4241),
    outlineVariant = Color(0xFF2F2828),
    error = Color(0xFFFF5449)
)

private val XHaloTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 48.sp,
        lineHeight = 52.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.9.sp
    )
)

@Composable
fun XHaloTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalStandByPalette provides NormalStandByPalette) {
        MaterialTheme(
            colorScheme = XHaloDarkScheme,
            typography = XHaloTypography,
            content = content
        )
    }
}
