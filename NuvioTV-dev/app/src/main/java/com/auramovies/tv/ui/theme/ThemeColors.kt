package com.auramovies.tv.ui.theme

import androidx.compose.ui.graphics.Color
import com.auramovies.tv.domain.model.AppTheme
import com.auramovies.tv.domain.model.CustomThemeColors

data class ThemeColorPalette(
    val secondary: Color,
    val secondaryVariant: Color,
    val onSecondary: Color = AuramoviesPrimitives.white,
    val onSecondaryVariant: Color = AuramoviesPrimitives.white,
    val accentGradient: List<Color> = listOf(secondary),
    val focusRing: Color,
    val focusRingGradient: List<Color> = listOf(focusRing),
    val focusBackground: Color,
    val background: Color = AuramoviesPrimitives.neutral950,
    val backgroundElevated: Color = AuramoviesPrimitives.neutral900,
    val backgroundCard: Color = AuramoviesPrimitives.neutral825,
    val surface: Color = AuramoviesPrimitives.neutral875,
    val surfaceVariant: Color = AuramoviesPrimitives.neutral800,
    val panel: Color = AuramoviesPrimitives.neutral900,
    val overlay: Color = Color(0xD9000000),
    val field: Color = AuramoviesPrimitives.neutral850,
    val menu: Color = AuramoviesPrimitives.neutral875,
    val modal: Color = AuramoviesPrimitives.neutral900,
    val playerOverlay: Color = Color(0xCC000000)
)

object ThemeColors {
    val Crimson = ThemeColorPalette(
        secondary = AuramoviesPrimitives.red500,
        secondaryVariant = AuramoviesPrimitives.red600,
        focusRing = AuramoviesPrimitives.red300,
        focusBackground = Color(0xFF3D1A1A),
        backgroundCard = Color(0xFF241A1A)
    )

    val Ocean = ThemeColorPalette(
        secondary = AuramoviesPrimitives.blue500,
        secondaryVariant = AuramoviesPrimitives.blue700,
        focusRing = AuramoviesPrimitives.blue300,
        focusBackground = Color(0xFF1A2D3D),
        background = Color(0xFF0D0D0F),
        backgroundElevated = Color(0xFF1A1A1E),
        backgroundCard = Color(0xFF1A1F24)
    )

    val Violet = ThemeColorPalette(
        secondary = AuramoviesPrimitives.violet500,
        secondaryVariant = AuramoviesPrimitives.violet700,
        focusRing = AuramoviesPrimitives.violet300,
        focusBackground = Color(0xFF2D1A3D),
        background = Color(0xFF0D0D0F),
        backgroundElevated = Color(0xFF1A1A1E),
        backgroundCard = Color(0xFF1F1A24)
    )

    val Emerald = ThemeColorPalette(
        secondary = AuramoviesPrimitives.green500,
        secondaryVariant = AuramoviesPrimitives.green700,
        focusRing = AuramoviesPrimitives.green300,
        focusBackground = Color(0xFF1A3D1E),
        backgroundCard = Color(0xFF1A241A)
    )

    val Amber = ThemeColorPalette(
        secondary = AuramoviesPrimitives.amber500,
        secondaryVariant = AuramoviesPrimitives.amber700,
        focusRing = AuramoviesPrimitives.amber300,
        focusBackground = Color(0xFF3D2D1A),
        background = Color(0xFF0F0D0D),
        backgroundElevated = Color(0xFF1E1A1A),
        backgroundCard = Color(0xFF24201A)
    )

    val Rose = ThemeColorPalette(
        secondary = AuramoviesPrimitives.rose500,
        secondaryVariant = AuramoviesPrimitives.rose700,
        focusRing = AuramoviesPrimitives.rose300,
        focusBackground = Color(0xFF3D1A2D),
        backgroundCard = Color(0xFF241A1F)
    )

    val White = ThemeColorPalette(
        secondary = AuramoviesPrimitives.neutral100,
        secondaryVariant = AuramoviesPrimitives.neutral200,
        onSecondary = AuramoviesPrimitives.neutral925,
        onSecondaryVariant = AuramoviesPrimitives.neutral925,
        focusRing = AuramoviesPrimitives.white,
        focusBackground = Color(0xFF303030),
        backgroundCard = AuramoviesPrimitives.neutral850
    )

    fun getColorPalette(
        theme: AppTheme,
        customColors: CustomThemeColors = CustomThemeColors.Default
    ): ThemeColorPalette {
        return when (theme) {
            AppTheme.CUSTOM -> customColors.toColorPalette()
            AppTheme.GOLD -> SupporterThemeColors.Gold
            AppTheme.JADE -> SupporterThemeColors.Jade
            AppTheme.ROSE_GOLD -> SupporterThemeColors.RoseGold
            AppTheme.ARCTIC_BLUE -> SupporterThemeColors.ArcticBlue
            AppTheme.GRAPHITE -> SupporterThemeColors.Graphite
            AppTheme.CRIMSON -> Crimson
            AppTheme.OCEAN -> Ocean
            AppTheme.VIOLET -> Violet
            AppTheme.EMERALD -> Emerald
            AppTheme.AMBER -> Amber
            AppTheme.ROSE -> Rose
            AppTheme.WHITE -> White
        }
    }
}
