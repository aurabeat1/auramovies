package com.auramovies.app.aether_glass.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Eight distinct glass material tiers for Aether Glass.
 * Different surfaces receive different translucency, blur, and rim-light values
 * so text contrast stays high and GPU cost stays controlled.
 */
enum class AetherGlassMaterial(
    val fillColor: Color,
    val borderColor: Color,
    val rimTopAlpha: Float,
    val rimBottomAlpha: Float,
    val maxBlurDp: Int,
) {
    PRIMARY(
        fillColor = Color(0xCC0D111C),
        borderColor = Color(0x28FFFFFF),
        rimTopAlpha = 0.22f,
        rimBottomAlpha = 0.04f,
        maxBlurDp = 16,
    ),
    SECONDARY(
        fillColor = Color(0x9E101624),
        borderColor = Color(0x1EFFFFFF),
        rimTopAlpha = 0.16f,
        rimBottomAlpha = 0.03f,
        maxBlurDp = 12,
    ),
    FLOATING_NAV(
        fillColor = Color(0xBF0B0E17),
        borderColor = Color(0x2EFFFFFF),
        rimTopAlpha = 0.26f,
        rimBottomAlpha = 0.05f,
        maxBlurDp = 16,
    ),
    MODAL(
        fillColor = Color(0xE00C101A),
        borderColor = Color(0x36FFFFFF),
        rimTopAlpha = 0.28f,
        rimBottomAlpha = 0.06f,
        maxBlurDp = 16,
    ),
    CARD(
        fillColor = Color(0x88111622),
        borderColor = Color(0x1CFFFFFF),
        rimTopAlpha = 0.16f,
        rimBottomAlpha = 0.02f,
        maxBlurDp = 8,
    ),
    TOOLBAR(
        fillColor = Color(0xAA0C1019),
        borderColor = Color(0x22FFFFFF),
        rimTopAlpha = 0.20f,
        rimBottomAlpha = 0.04f,
        maxBlurDp = 12,
    ),
    SELECTED(
        fillColor = Color(0x386688FF),
        borderColor = Color(0x6692AEFF),
        rimTopAlpha = 0.34f,
        rimBottomAlpha = 0.08f,
        maxBlurDp = 12,
    ),
    INTERACTIVE(
        fillColor = Color(0x24FFFFFF),
        borderColor = Color(0x32FFFFFF),
        rimTopAlpha = 0.28f,
        rimBottomAlpha = 0.05f,
        maxBlurDp = 10,
    ),
}

@Immutable
object AetherGlassColors {
    val BackgroundBase = Color(0xFF05070B)
    val BackgroundNavy = Color(0xFF0A0F1D)
    val BackgroundCharcoal = Color(0xFF111520)

    val GlowBlue = Color(0x333B66F5)
    val GlowViolet = Color(0x287849F7)
    val GlowCyan = Color(0x1C22B8CF)

    val TextPrimary = Color(0xFFF5F7FC)
    val TextSecondary = Color(0xB8DCE2F0)
    val TextMuted = Color(0x80B6C0D8)

    val Accent = Color(0xFF8AA8FF)
    val AccentStrong = Color(0xFF5D82FF)
    val RatingGold = Color(0xFFF5C451)
    val FocusRing = Color(0xCCFFFFFF)
    val Danger = Color(0xFFF87171)
    val Success = Color(0xFF4ADE80)
}

@Immutable
object AetherGlassSpacing {
    val Xs: Dp = 4.dp
    val Sm: Dp = 8.dp
    val Md: Dp = 12.dp
    val Lg: Dp = 16.dp
    val Xl: Dp = 24.dp
    val Xxl: Dp = 32.dp
    val SidebarExpandedWidth: Dp = 228.dp
    val SidebarCompactWidth: Dp = 76.dp
}

@Immutable
object AetherGlassRadius {
    val Sm: Dp = 10.dp
    val Md: Dp = 14.dp
    val Lg: Dp = 18.dp
    val Xl: Dp = 24.dp
    val Pill: Dp = 999.dp
}

@Immutable
object AetherGlassMotion {
    const val HeroAutoRotateMs: Long = 3_600L
    const val FastTransitionMs: Int = 180
    const val MediumTransitionMs: Int = 280
    const val HeroTransitionMs: Int = 480
}

@Immutable
object AetherGlassTypography {
    val HeroTitle = TextStyle(
        color = AetherGlassColors.TextPrimary,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.6).sp,
    )
    val HeroTitleCompact = TextStyle(
        color = AetherGlassColors.TextPrimary,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
    )
    val SectionTitle = TextStyle(
        color = AetherGlassColors.TextPrimary,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    )
    val CardTitle = TextStyle(
        color = AetherGlassColors.TextPrimary,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val Body = TextStyle(
        color = AetherGlassColors.TextSecondary,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    )
    val Caption = TextStyle(
        color = AetherGlassColors.TextMuted,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    )
    val Badge = TextStyle(
        color = AetherGlassColors.TextPrimary,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp,
    )
}
