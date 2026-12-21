package com.auramovies.app.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Typography
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import com.auramovies.app.isDesktop
import auramovies.composeapp.generated.resources.Res
import auramovies.composeapp.generated.resources.jetbrains_sans_bold
import auramovies.composeapp.generated.resources.jetbrains_sans_regular
import auramovies.composeapp.generated.resources.jetbrains_sans_semibold
import org.jetbrains.compose.resources.Font

val LocalAppTheme = staticCompositionLocalOf { AppTheme.WHITE }
val LocalThemePalette = staticCompositionLocalOf { ThemeColors.White }

val MaterialTheme.themePalette: ThemeColorPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalThemePalette.current

internal val LocalAuramoviesPlatformDensity = staticCompositionLocalOf<Density> {
    error("Platform density is unavailable outside AuramoviesTheme")
}

val MaterialTheme.appTheme: AppTheme
    @Composable
    @ReadOnlyComposable
    get() = LocalAppTheme.current

private fun contentColorFor(background: Color): Color =
    if (background.luminance() > 0.5f) Color(0xFF111111) else Color(0xFFF5F7F8)

private fun buildColorScheme(palette: ThemeColorPalette, amoled: Boolean = false) = darkColorScheme(
    primary = palette.secondary,
    onPrimary = palette.onSecondary,
    primaryContainer = palette.focusBackground,
    onPrimaryContainer = contentColorFor(palette.focusBackground),
    secondary = palette.secondaryVariant,
    onSecondary = palette.onSecondaryVariant,
    background = if (amoled) Color.Black else palette.background,
    onBackground = Color(0xFFF5F7F8),
    surface = palette.backgroundElevated,
    onSurface = Color(0xFFF5F7F8),
    surfaceVariant = palette.backgroundCard,
    onSurfaceVariant = Color(0xFF969CA3),
    outline = Color(0xFF252A2A),
    error = Color(0xFFE36A8A),
    onError = Color(0xFFFCE5EC),
)

private val JetBrainsSans: FontFamily
    @Composable
    get() = FontFamily(
        Font(Res.font.jetbrains_sans_bold, FontWeight.Bold, FontStyle.Normal),
        Font(Res.font.jetbrains_sans_semibold, FontWeight.SemiBold, FontStyle.Normal),
        Font(Res.font.jetbrains_sans_regular, FontWeight.Normal, FontStyle.Normal),
    )

private val AuramoviesTypography: Typography
    @Composable
    get() = Typography(
        displayLarge = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.pageDisplay,
            lineHeight = AuramoviesTokens.LineHeight.pageDisplay,
            fontWeight = FontWeight.Bold,
            letterSpacing = AuramoviesTokens.LetterSpacing.pageDisplay,
        ),
        headlineLarge = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.headline,
            lineHeight = AuramoviesTokens.LineHeight.headline,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = AuramoviesTokens.LetterSpacing.headline,
        ),
        titleLarge = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.titleSm,
            lineHeight = AuramoviesTokens.LineHeight.materialTitleLarge,
            fontWeight = FontWeight.SemiBold,
        ),
        titleMedium = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.bodyLg,
            lineHeight = AuramoviesTokens.LineHeight.bodyMd,
            fontWeight = FontWeight.SemiBold,
        ),
        bodyLarge = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.bodyApp,
            lineHeight = AuramoviesTokens.LineHeight.bodyApp,
            fontWeight = FontWeight.Normal,
        ),
        bodyMedium = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.bodyMd,
            lineHeight = AuramoviesTokens.LineHeight.bodyMd,
            fontWeight = FontWeight.Normal,
        ),
        labelLarge = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.bodyMd,
            lineHeight = AuramoviesTokens.LineHeight.bodySm,
            fontWeight = FontWeight.SemiBold,
        ),
        labelMedium = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.labelSm,
            lineHeight = AuramoviesTokens.LineHeight.labelXs,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = AuramoviesTokens.LetterSpacing.label,
        ),
    )

private val AuramoviesTypeTokens: AuramoviesTypeScale
    @Composable
    get() = AuramoviesTypeScale(
        labelXs = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.labelXs,
            lineHeight = AuramoviesTokens.LineHeight.labelXs,
            fontWeight = FontWeight.SemiBold,
        ),
        labelSm = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.labelSm,
            lineHeight = AuramoviesTokens.LineHeight.labelSm,
            fontWeight = FontWeight.SemiBold,
        ),
        bodySm = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.bodySm,
            lineHeight = AuramoviesTokens.LineHeight.bodySm,
            fontWeight = FontWeight.Normal,
        ),
        bodyMd = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.bodyMd,
            lineHeight = AuramoviesTokens.LineHeight.bodyMd,
            fontWeight = FontWeight.Normal,
        ),
        bodyLg = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.bodyLg,
            lineHeight = AuramoviesTokens.LineHeight.bodyLg,
            fontWeight = FontWeight.Normal,
        ),
        titleSm = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.titleSm,
            lineHeight = AuramoviesTokens.LineHeight.titleSm,
            fontWeight = FontWeight.SemiBold,
        ),
        titleMd = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.titleMd,
            lineHeight = AuramoviesTokens.LineHeight.titleMd,
            fontWeight = FontWeight.SemiBold,
        ),
        titleLg = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.titleLg,
            lineHeight = AuramoviesTokens.LineHeight.titleLg,
            fontWeight = FontWeight.SemiBold,
        ),
        displaySm = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.displaySm,
            lineHeight = AuramoviesTokens.LineHeight.displaySm,
            fontWeight = FontWeight.Bold,
        ),
        displayMd = TextStyle(
            fontFamily = JetBrainsSans,
            fontSize = AuramoviesTokens.Type.displayMd,
            lineHeight = AuramoviesTokens.LineHeight.displayMd,
            fontWeight = FontWeight.Bold,
        ),
    )

private val AuramoviesRippleConfiguration = RippleConfiguration(
    color = Color.Black,
)

private const val AuramoviesDesktopFontScale = 1.08f
private const val AuramoviesDesktopBaseWidthDp = 1280f
private const val AuramoviesDesktopBaseHeightDp = 820f
private const val AuramoviesDesktopMinUiScale = 1f
private const val AuramoviesDesktopMaxUiScale = 1.18f

internal fun desktopUiScaleForWindow(widthDp: Float, heightDp: Float): Float {
    if (!isDesktop || widthDp <= 0f || heightDp <= 0f) return AuramoviesDesktopMinUiScale

    val rawScale = minOf(
        widthDp / AuramoviesDesktopBaseWidthDp,
        heightDp / AuramoviesDesktopBaseHeightDp,
    )
    return rawScale.coerceIn(AuramoviesDesktopMinUiScale, AuramoviesDesktopMaxUiScale)
}

@Composable
fun AuramoviesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    appTheme: AppTheme = AppTheme.WHITE,
    amoled: Boolean = false,
    desktopUiScale: Float = AuramoviesDesktopMinUiScale,
    customThemeColors: CustomThemeColors = CustomThemeColors.Default,
    content: @Composable () -> Unit,
) {
    val palette = remember(appTheme, customThemeColors) {
        ThemeColors.getColorPalette(appTheme, customThemeColors)
    }
    val colorScheme = buildColorScheme(palette, amoled = amoled)
    val tokens = defaultAuramoviesThemeTokens(palette, amoled = amoled, colorScheme = colorScheme)

    val density = LocalDensity.current
    val effectiveDesktopUiScale = if (isDesktop) {
        desktopUiScale.coerceIn(AuramoviesDesktopMinUiScale, AuramoviesDesktopMaxUiScale)
    } else {
        AuramoviesDesktopMinUiScale
    }
    CompositionLocalProvider(
        LocalAuramoviesPlatformDensity provides density,
        LocalDensity provides Density(
            density = density.density * effectiveDesktopUiScale,
            fontScale = if (isDesktop) AuramoviesDesktopFontScale else 1f,
        ),
        LocalAuramoviesThemeTokens provides tokens,
        LocalAuramoviesTypeScale provides AuramoviesTypeTokens,
        LocalRippleConfiguration provides AuramoviesRippleConfiguration,
        LocalAppTheme provides appTheme,
        LocalThemePalette provides palette,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AuramoviesTypography,
        ) {
            SkeletonAnimationProvider(content = content)
        }
    }
}
