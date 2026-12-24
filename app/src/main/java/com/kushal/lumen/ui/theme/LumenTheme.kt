package com.kushal.lumen.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kushal.lumen.data.AppSkin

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

    // Accents
    val SafetyOrange = Color(0xFFFF5C1A)
    val AlertRed = Color(0xFFFF2E43)
    val SignalCyan = Color(0xFF38BDF8)
    val SignalViolet = Color(0xFFA78BFA)
    val SignalEmerald = Color(0xFF34D399)
    val SignalAmber = Color(0xFFFBBF24)

    // Option B Pastel Deck palette
    val PastelLavender = Color(0xFFF2A8FF)
    val PastelMint = Color(0xFF9BE7A8)
    val PastelCyan = Color(0xFF78DCF5)
    val PastelCobalt = Color(0xFF5C8BFF)
    val PastelPeach = Color(0xFFFFC194)

    // Option C Aurora palette
    val AuroraPeach = Color(0xFFFFB97A)
    val AuroraSky = Color(0xFFA8D4FF)
    val Porcelain = Color(0xFFF6F4EF)
    val Charcoal = Color(0xFF1C1C1F)

    // Option A Editorial Field palette
    val Alabaster = Color(0xFFF7F7F5)
    val InkBlack = Color(0xFF0A0A0A)

    // Beam color temperature endpoints
    val XenonCool = Color(0xFFEBF2FF)
    val TungstenWarm = Color(0xFFFFB247)

    fun beamColor(warmth: Float): Color = lerp(XenonCool, TungstenWarm, warmth.coerceIn(0f, 1f))
}

@Immutable
data class SkinTokens(
    val skin: AppSkin,
    val isLight: Boolean,
    val background: Color,
    val surface1: Color,
    val surface2: Color,
    val surface3: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentContrast: Color,
    val scopeAccent: Color,
    val dockBg: Color,
    val dockPill: Color,
    val ctaBg: Color,
    val ctaText: Color,
    val danger: Color,
    val success: Color,
    val warning: Color
)

fun tokensFor(skin: AppSkin): SkinTokens = when (skin) {
    AppSkin.EDITORIAL_FIELD -> SkinTokens(
        skin = skin,
        isLight = true,
        background = LumenColors.Alabaster,
        surface1 = Color(0xFFFFFFFF),
        surface2 = Color(0xFFEFEEEB),
        surface3 = Color(0xFFE3E2DE),
        border = Color(0x18000000),
        borderStrong = Color(0x32000000),
        textPrimary = Color(0xFF0A0A0A),
        textSecondary = Color(0xFF4A4A4F),
        textMuted = Color(0xFF8A8A91),
        accent = Color(0xFF0A0A0A),
        accentContrast = Color.White,
        scopeAccent = Color(0xFF111114),
        dockBg = Color(0xF5FFFFFF),
        dockPill = Color(0xFF0A0A0A),
        ctaBg = Color(0xFF0A0A0A),
        ctaText = Color.White,
        danger = Color(0xFFD92D20),
        success = Color(0xFF067647),
        warning = Color(0xFFB54708)
    )

    AppSkin.OBSIDIAN_DECK -> SkinTokens(
        skin = skin,
        isLight = false,
        background = Color(0xFF040406),
        surface1 = Color(0xFF111116),
        surface2 = Color(0xFF191922),
        surface3 = Color(0xFF232330),
        border = Color(0x1AFFFFFF),
        borderStrong = Color(0x36FFFFFF),
        textPrimary = Color(0xFFF6F5FA),
        textSecondary = Color(0xFFA09EB3),
        textMuted = Color(0xFF636175),
        accent = LumenColors.PastelLavender,
        accentContrast = Color(0xFF120C18),
        scopeAccent = LumenColors.PastelLavender,
        dockBg = Color(0xEC0E0E14),
        dockPill = Color(0xFF262033),
        ctaBg = LumenColors.PastelLavender,
        ctaText = Color(0xFF120C18),
        danger = Color(0xFFFF4D6D),
        success = LumenColors.PastelMint,
        warning = LumenColors.PastelPeach
    )

    AppSkin.PORCELAIN_AURORA -> SkinTokens(
        skin = skin,
        isLight = true,
        background = LumenColors.Porcelain,
        surface1 = Color(0xDDFDFCFA),
        surface2 = Color(0xCCF2EFE8),
        surface3 = Color(0xFFE6E1D7),
        border = Color(0x1F1C1C1F),
        borderStrong = Color(0x301C1C1F),
        textPrimary = Color(0xFF1C1C1F),
        textSecondary = Color(0xFF5D5B56),
        textMuted = Color(0xFF949088),
        accent = LumenColors.Charcoal,
        accentContrast = Color.White,
        scopeAccent = Color(0xFFE87A3E),
        dockBg = Color(0xE8FBF9F5),
        dockPill = Color(0xFF1C1C1F),
        ctaBg = Color(0xFF1C1C1F),
        ctaText = Color.White,
        danger = Color(0xFFD93B3B),
        success = Color(0xFF1E8F64),
        warning = Color(0xFFD97706)
    )
}

val LocalSkin = staticCompositionLocalOf { tokensFor(AppSkin.OBSIDIAN_DECK) }

val LumenTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 36.sp,
        letterSpacing = (-1.2).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        letterSpacing = (-0.5).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = (-0.1).sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 9.5.sp,
        letterSpacing = 1.1.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    )
)

@Composable
fun LumenTheme(
    skin: AppSkin = AppSkin.OBSIDIAN_DECK,
    content: @Composable () -> Unit
) {
    val tokens = tokensFor(skin)
    val scheme = if (tokens.isLight) {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.accentContrast,
            secondary = tokens.scopeAccent,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface1,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surface2,
            onSurfaceVariant = tokens.textSecondary,
            error = tokens.danger
        )
    } else {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.accentContrast,
            secondary = tokens.scopeAccent,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface1,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surface2,
            onSurfaceVariant = tokens.textSecondary,
            error = tokens.danger
        )
    }
    CompositionLocalProvider(LocalSkin provides tokens) {
        MaterialTheme(
            colorScheme = scheme,
            typography = LumenTypography,
            content = content
        )
    }
}
