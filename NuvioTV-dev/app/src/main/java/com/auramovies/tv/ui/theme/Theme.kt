package com.auramovies.tv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import com.auramovies.tv.domain.model.AppFont
import com.auramovies.tv.domain.model.AppTheme
import com.auramovies.tv.domain.model.CustomThemeColors
import com.auramovies.tv.domain.model.SettingsUiStyle

data class AuramoviesExtendedColors(
    val backgroundElevated: Color,
    val backgroundCard: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val focusRing: Color,
    val focusBackground: Color,
    val rating: Color
)

val LocalAuramoviesColors = staticCompositionLocalOf {
    AuramoviesColorScheme(ThemeColors.Ocean)
}

val LocalAuramoviesExtendedColors = staticCompositionLocalOf {
    AuramoviesExtendedColors(
        backgroundElevated = Color(0xFF1A1A1A),
        backgroundCard = Color(0xFF242424),
        textSecondary = Color(0xFFB3B3B3),
        textTertiary = Color(0xFF808080),
        focusRing = ThemeColors.Ocean.focusRing,
        focusBackground = ThemeColors.Ocean.focusBackground,
        rating = Color(0xFFFFD700)
    )
}

val LocalAuramoviesTextStyles = staticCompositionLocalOf { AuramoviesTextStyles }

val LocalAppTheme = staticCompositionLocalOf { AppTheme.WHITE }

val LocalThemePalette = staticCompositionLocalOf { ThemeColors.White }

val LocalSettingsUiStyle = staticCompositionLocalOf { SettingsUiStyle.CLASSIC }

val LocalAuramoviesFocusRingStyle = staticCompositionLocalOf {
    createFocusRingStyle(ThemeColors.Ocean)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun AuramoviesTheme(
    appTheme: AppTheme = AppTheme.WHITE,
    appFont: AppFont = AppFont.INTER,
    amoledMode: Boolean = false,
    amoledSurfacesMode: Boolean = false,
    settingsUiStyle: SettingsUiStyle = SettingsUiStyle.CLASSIC,
    customThemeColors: CustomThemeColors = CustomThemeColors.Default,
    content: @Composable () -> Unit
) {
    val palette = androidx.compose.runtime.remember(appTheme, customThemeColors) {
        ThemeColors.getColorPalette(appTheme, customThemeColors)
    }
    val focusRingStyle = createFocusRingStyle(palette)
    val colorScheme = AuramoviesColorScheme(
        palette = palette,
        amoledMode = amoledMode,
        amoledSurfacesMode = amoledSurfacesMode
    )
    val typography = buildAuramoviesTypography(getFontFamily(appFont))
    val textStyles = buildAuramoviesTextStyles(typography)

    val materialColorScheme = darkColorScheme(
        primary = colorScheme.Primary,
        onPrimary = colorScheme.OnPrimary,
        secondary = colorScheme.Secondary,
        onSecondary = colorScheme.OnSecondary,
        background = colorScheme.Background,
        surface = colorScheme.Surface,
        surfaceVariant = colorScheme.SurfaceVariant,
        onBackground = colorScheme.TextPrimary,
        onSurface = colorScheme.TextPrimary,
        onSurfaceVariant = colorScheme.TextSecondary,
        error = colorScheme.Error
    )

    val extendedColors = AuramoviesExtendedColors(
        backgroundElevated = colorScheme.BackgroundElevated,
        backgroundCard = colorScheme.BackgroundCard,
        textSecondary = colorScheme.TextSecondary,
        textTertiary = colorScheme.TextTertiary,
        focusRing = colorScheme.FocusRing,
        focusBackground = colorScheme.FocusBackground,
        rating = colorScheme.Rating
    )

    CompositionLocalProvider(
        LocalAuramoviesColors provides colorScheme,
        LocalAuramoviesExtendedColors provides extendedColors,
        LocalAuramoviesTextStyles provides textStyles,
        LocalAppTheme provides appTheme,
        LocalThemePalette provides palette,
        LocalSettingsUiStyle provides settingsUiStyle,
        LocalAuramoviesFocusRingStyle provides focusRingStyle
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = typography,
            content = content
        )
    }
}

object AuramoviesTheme {
    val palette: ThemeColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalThemePalette.current

    val colors: AuramoviesColorScheme
        @Composable
        @ReadOnlyComposable
        get() = LocalAuramoviesColors.current

    val extendedColors: AuramoviesExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAuramoviesExtendedColors.current

    val textStyles: AuramoviesTextStyleTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalAuramoviesTextStyles.current

    val spacing: AuramoviesSpacingTokens
        get() = AuramoviesSpacing.tokens

    val radii: AuramoviesRadiusTokens
        get() = AuramoviesRadii.tokens

    val shapes: AuramoviesShapeTokens
        get() = AuramoviesShapes.tokens

    val sizes: AuramoviesSizeTokens
        get() = AuramoviesSizes.tokens

    val strokes: AuramoviesStrokeTokens
        get() = AuramoviesStrokes.tokens

    val elevations: AuramoviesElevationTokens
        get() = AuramoviesElevations.tokens

    val effects: AuramoviesEffectTokens
        get() = AuramoviesEffects.tokens

    val motion: AuramoviesMotionTokens
        get() = AuramoviesMotion.tokens

    val focus: AuramoviesFocusTokens
        get() = AuramoviesFocus.tokens

    val focusRing: AuramoviesFocusRingStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalAuramoviesFocusRingStyle.current

    val layout: AuramoviesLayoutTokens
        get() = AuramoviesLayout.tokens

    val media: AuramoviesMediaTokens
        get() = AuramoviesMedia.tokens

    val components: AuramoviesComponentTokens
        get() = AuramoviesComponents.tokens

    val currentTheme: AppTheme
        @Composable
        @ReadOnlyComposable
        get() = LocalAppTheme.current

    val settingsUiStyle: SettingsUiStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalSettingsUiStyle.current
}
