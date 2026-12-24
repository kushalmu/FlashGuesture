package com.kushal.lumen.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kushal.lumen.R

/**
 * Authentic open-licensed Dot-Matrix typeface (Doto, SIL OFL) matching Nothing OS NDot aesthetics,
 * bundled offline inside res/font/ndot_matrix.ttf.
 */
val NDotFont = FontFamily(
    Font(R.font.ndot_matrix, FontWeight.Normal),
    Font(R.font.ndot_matrix, FontWeight.Medium),
    Font(R.font.ndot_matrix, FontWeight.SemiBold),
    Font(R.font.ndot_matrix, FontWeight.Bold),
    Font(R.font.ndot_matrix, FontWeight.Black)
)

/**
 * FIELD — Swiss Editorial Gallery Light design tokens (single unified design system).
 */
object FieldTheme {
    val Background = Color(0xFFF6F6F3)
    val SoftboxBackdrop = Color(0xFFEEEEF0)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceMuted = Color(0xFFECEBE7)
    val SurfaceSubtle = Color(0xFFE1E0DC)
    val Ink = Color(0xFF0A0A0A)
    val InkSoft = Color(0xFF202024)
    val TextSecondary = Color(0xFF525258)
    val TextMuted = Color(0xFF8C8C94)
    val Border = Color(0x16000000)
    val BorderStrong = Color(0x2E000000)
    val SignalOrange = Color(0xFFFF5C1A)
    val AlertRed = Color(0xFFD92D20)
    val SignalGreen = Color(0xFF0E9F6E)
    val BeamAmber = Color(0xFFFFB247)
}

private val FieldColorScheme = lightColorScheme(
    primary = FieldTheme.Ink,
    onPrimary = Color.White,
    secondary = FieldTheme.SignalOrange,
    onSecondary = Color.White,
    background = FieldTheme.Background,
    onBackground = FieldTheme.Ink,
    surface = FieldTheme.Surface,
    onSurface = FieldTheme.Ink,
    surfaceVariant = FieldTheme.SurfaceMuted,
    onSurfaceVariant = FieldTheme.TextSecondary,
    error = FieldTheme.AlertRed
)

val FieldTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = NDotFont,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        letterSpacing = 0.4.sp,
        color = FieldTheme.Ink
    ),
    headlineMedium = TextStyle(
        fontFamily = NDotFont,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = 0.3.sp,
        color = FieldTheme.Ink
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = (-0.2).sp,
        color = FieldTheme.Ink
    ),
    labelMedium = TextStyle(
        fontFamily = NDotFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        letterSpacing = 0.9.sp,
        color = FieldTheme.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 9.5.sp,
        letterSpacing = 0.9.sp,
        color = FieldTheme.TextMuted
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = FieldTheme.TextSecondary
    )
)

@Composable
fun LumenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FieldColorScheme,
        typography = FieldTypography,
        content = content
    )
}
