package com.kushal.lumen.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object LumenColors {
    val Obsidian = Color(0xFF060608)
    val Void = Color(0xFF0A0B0F)
    val Surface1 = Color(0xFF101218)
    val Surface2 = Color(0xFF171A23)
    val Surface3 = Color(0xFF202430)
    val BorderHairline = Color(0x18FFFFFF)
    val BorderBright = Color(0x34FFFFFF)

    val TextPrimary = Color(0xFFF5F6FA)
    val TextSecondary = Color(0xFF9AA1B2)
    val TextMuted = Color(0xFF5E6575)

    // Teenage Engineering & Nothing OS signature accents
    val SafetyOrange = Color(0xFFFF5C1A)
    val AlertRed = Color(0xFFFF2E43)
    val SignalCyan = Color(0xFF38BDF8)
    val SignalViolet = Color(0xFFA78BFA)
    val SignalEmerald = Color(0xFF34D399)
    val SignalAmber = Color(0xFFFBBF24)

    // Beam color temperature endpoints
    val XenonCool = Color(0xFFEBF2FF)
    val TungstenWarm = Color(0xFFFFB247)

    fun beamColor(warmth: Float): Color = lerp(XenonCool, TungstenWarm, warmth.coerceIn(0f, 1f))
}

private val DarkColors = darkColorScheme(
    primary = LumenColors.SafetyOrange,
    onPrimary = Color.White,
    secondary = LumenColors.SignalCyan,
    background = LumenColors.Obsidian,
    onBackground = LumenColors.TextPrimary,
    surface = LumenColors.Surface1,
    onSurface = LumenColors.TextPrimary,
    surfaceVariant = LumenColors.Surface2,
    onSurfaceVariant = LumenColors.TextSecondary,
    error = LumenColors.AlertRed
)

val LumenTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 36.sp,
        letterSpacing = (-1.2).sp,
        color = LumenColors.TextPrimary
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        letterSpacing = (-0.5).sp,
        color = LumenColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = (-0.1).sp,
        color = LumenColors.TextPrimary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp,
        color = LumenColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 9.5.sp,
        letterSpacing = 1.1.sp,
        color = LumenColors.TextMuted
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        color = LumenColors.TextSecondary
    )
)

@Composable
fun LumenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = LumenTypography,
        content = content
    )
}
