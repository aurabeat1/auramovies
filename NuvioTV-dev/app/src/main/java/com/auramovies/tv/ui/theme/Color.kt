package com.auramovies.tv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

@Immutable
data class AuramoviesSurfaceColors(
    val background: Color,
    val raised: Color,
    val card: Color,
    val default: Color,
    val variant: Color,
    val panel: Color,
    val overlay: Color,
    val field: Color,
    val menu: Color,
    val modal: Color,
    val playerOverlay: Color,
    val divider: Color
)

@Immutable
data class AuramoviesTextColors(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val disabled: Color,
    val inverse: Color,
    val onAccent: Color,
    val onOverlay: Color,
    val metadata: Color
)

@Immutable
data class AuramoviesFocusColors(
    val ring: Color,
    val background: Color,
    val content: Color,
    val accent: Color,
    val scrim: Color
)

@Immutable
data class AuramoviesSelectionColors(
    val background: Color,
    val foreground: Color,
    val border: Color,
    val mutedBackground: Color,
    val mutedForeground: Color
)

@Immutable
data class AuramoviesMediaColors(
    val heroScrim: Color,
    val imageScrim: Color,
    val posterFallback: Color,
    val videoControlsScrim: Color,
    val glassPanelTop: Color,
    val glassPanelMiddle: Color,
    val glassPanelBottom: Color,
    val glow: Color
)

@Immutable
data class AuramoviesStatusColors(
    val rating: Color,
    val error: Color,
    val warning: Color,
    val success: Color,
    val info: Color,
    val watched: Color,
    val unwatched: Color,
    val cached: Color,
    val torrent: Color,
    val premium: Color
)

@Immutable
data class AuramoviesDisabledColors(
    val container: Color,
    val content: Color,
    val border: Color,
    val overlay: Color
)

@Immutable
data class AuramoviesSourceColors(
    val trakt: Color,
    val tmdb: Color,
    val imdb: Color,
    val mdblist: Color
)

@Immutable
data class AuramoviesContrastPair(
    val foreground: Color,
    val background: Color
)

class AuramoviesColorScheme(
    palette: ThemeColorPalette,
    amoledMode: Boolean = false,
    amoledSurfacesMode: Boolean = false
) {
    private val pureBlack = AuramoviesPrimitives.black
    private val pureBlackSurfaces = amoledMode && amoledSurfacesMode

    val Background = if (amoledMode) pureBlack else palette.background
    val BackgroundElevated = if (pureBlackSurfaces) pureBlack else palette.backgroundElevated
    val BackgroundCard = if (pureBlackSurfaces) pureBlack else palette.backgroundCard
    val Surface = if (pureBlackSurfaces) pureBlack else palette.surface
    val SurfaceVariant = if (pureBlackSurfaces) pureBlack else palette.surfaceVariant
    val Panel = if (pureBlackSurfaces) pureBlack else palette.panel
    val Overlay = palette.overlay
    val Field = if (pureBlackSurfaces) pureBlack else palette.field
    val Menu = if (pureBlackSurfaces) pureBlack else palette.menu
    val Modal = if (pureBlackSurfaces) pureBlack else palette.modal
    val PlayerOverlay = palette.playerOverlay
    val Divider = AuramoviesPrimitives.neutral750

    val Primary = AuramoviesPrimitives.neutral500
    val PrimaryVariant = AuramoviesPrimitives.neutral650
    val OnPrimary = AuramoviesPrimitives.white
    val Secondary = palette.secondary
    val SecondaryVariant = palette.secondaryVariant
    val OnSecondary = palette.onSecondary
    val OnSecondaryVariant = palette.onSecondaryVariant

    val TextPrimary = AuramoviesPrimitives.white
    val TextSecondary = AuramoviesPrimitives.neutral400
    val TextTertiary = AuramoviesPrimitives.neutral600
    val TextDisabled = AuramoviesPrimitives.neutral700
    val TextInverse = AuramoviesPrimitives.neutral925

    val FocusRing = palette.focusRing
    val FocusBackground = palette.focusBackground
    val FocusContent = AuramoviesPrimitives.white
    val FocusScrim = AuramoviesPrimitives.black.copy(alpha = 0.32f)

    val Rating = AuramoviesPrimitives.rating
    val Error = AuramoviesPrimitives.error
    val Warning = AuramoviesPrimitives.warning
    val Success = AuramoviesPrimitives.success
    val Info = AuramoviesPrimitives.info
    val Watched = AuramoviesPrimitives.success
    val Unwatched = AuramoviesPrimitives.neutral600
    val Cached = AuramoviesPrimitives.blue300
    val Torrent = AuramoviesPrimitives.torrent
    val Premium = AuramoviesPrimitives.premium

    val Border = AuramoviesPrimitives.neutral750
    val BorderFocused = FocusRing
    val BorderMuted = AuramoviesPrimitives.neutral750.copy(alpha = 0.58f)

    val Scrim = AuramoviesPrimitives.black.copy(alpha = 0.62f)
    val ImageScrim = AuramoviesPrimitives.black.copy(alpha = 0.58f)
    val VideoControlsScrim = AuramoviesPrimitives.black.copy(alpha = 0.72f)
    val PosterFallback = BackgroundCard

    val DisabledContainer = SurfaceVariant.copy(alpha = 0.42f)
    val DisabledContent = TextDisabled
    val DisabledBorder = Border.copy(alpha = 0.48f)
    val DisabledOverlay = AuramoviesPrimitives.black.copy(alpha = 0.42f)

    val surfaces = AuramoviesSurfaceColors(
        background = Background,
        raised = BackgroundElevated,
        card = BackgroundCard,
        default = Surface,
        variant = SurfaceVariant,
        panel = Panel,
        overlay = Overlay,
        field = Field,
        menu = Menu,
        modal = Modal,
        playerOverlay = PlayerOverlay,
        divider = Divider
    )

    val text = AuramoviesTextColors(
        primary = TextPrimary,
        secondary = TextSecondary,
        tertiary = TextTertiary,
        disabled = TextDisabled,
        inverse = TextInverse,
        onAccent = OnSecondary,
        onOverlay = AuramoviesPrimitives.white,
        metadata = TextSecondary
    )

    val focus = AuramoviesFocusColors(
        ring = FocusRing,
        background = FocusBackground,
        content = FocusContent,
        accent = Secondary,
        scrim = FocusScrim
    )

    val selection = AuramoviesSelectionColors(
        background = Secondary,
        foreground = OnSecondary,
        border = SecondaryVariant,
        mutedBackground = FocusBackground,
        mutedForeground = TextPrimary
    )

    val media = AuramoviesMediaColors(
        heroScrim = Scrim,
        imageScrim = ImageScrim,
        posterFallback = PosterFallback,
        videoControlsScrim = VideoControlsScrim,
        glassPanelTop = Color(0xD64A4F59),
        glassPanelMiddle = Color(0xCC3F454F),
        glassPanelBottom = Color(0xC640474F),
        glow = FocusRing.copy(alpha = 0.32f)
    )

    val status = AuramoviesStatusColors(
        rating = Rating,
        error = Error,
        warning = Warning,
        success = Success,
        info = Info,
        watched = Watched,
        unwatched = Unwatched,
        cached = Cached,
        torrent = Torrent,
        premium = Premium
    )

    val disabled = AuramoviesDisabledColors(
        container = DisabledContainer,
        content = DisabledContent,
        border = DisabledBorder,
        overlay = DisabledOverlay
    )

    val source = AuramoviesSourceColors(
        trakt = AuramoviesPrimitives.trakt,
        tmdb = AuramoviesPrimitives.tmdb,
        imdb = AuramoviesPrimitives.imdb,
        mdblist = AuramoviesPrimitives.mdblist
    )

    val contrastPairs = listOf(
        AuramoviesContrastPair(TextPrimary, Background),
        AuramoviesContrastPair(TextPrimary, BackgroundCard),
        AuramoviesContrastPair(TextSecondary, Background),
        AuramoviesContrastPair(OnSecondary, Secondary),
        AuramoviesContrastPair(FocusContent, FocusBackground),
        AuramoviesContrastPair(AuramoviesPrimitives.white, PlayerOverlay)
    )
}

object AuramoviesColors {
    val Background: Color
        @Composable
        @ReadOnlyComposable
        get() = AuramoviesTheme.colors.Background

    val BackgroundElevated: Color
        @Composable
        @ReadOnlyComposable
        get() = AuramoviesTheme.colors.BackgroundElevated

    val BackgroundCard: Color
        @Composable
        @ReadOnlyComposable
        get() = AuramoviesTheme.colors.BackgroundCard

    val Surface: Color
        @Composable
        @ReadOnlyComposable
        get() = AuramoviesTheme.colors.Surface

    val SurfaceVariant: Color
        @Composable
        @ReadOnlyComposable
        get() = AuramoviesTheme.colors.SurfaceVariant

    val Primary = AuramoviesPrimitives.neutral500
    val PrimaryVariant = AuramoviesPrimitives.neutral650
    val OnPrimary = AuramoviesPrimitives.white
    val TextPrimary = AuramoviesPrimitives.white
    val TextSecondary = AuramoviesPrimitives.neutral400
    val TextTertiary = AuramoviesPrimitives.neutral600
    val TextDisabled = AuramoviesPrimitives.neutral700
    val Rating = AuramoviesPrimitives.rating
    val Error = AuramoviesPrimitives.error
    val Success = AuramoviesPrimitives.success
    val Warning = AuramoviesPrimitives.warning
    val Info = AuramoviesPrimitives.info
    val Border = AuramoviesPrimitives.neutral750

    val Secondary: Color
        @Composable
        @ReadOnlyComposable
        get() = AuramoviesTheme.colors.Secondary

    val SecondaryVariant: Color
        @Composable
        @ReadOnlyComposable
        get() = AuramoviesTheme.colors.SecondaryVariant

    val OnSecondary: Color
        @Composable
        @ReadOnlyComposable
        get() = AuramoviesTheme.colors.OnSecondary

    val OnSecondaryVariant: Color
        @Composable
        @ReadOnlyComposable
        get() = AuramoviesTheme.colors.OnSecondaryVariant

    val FocusRing: Color
        @Composable
        @ReadOnlyComposable
        get() = AuramoviesTheme.colors.FocusRing

    val FocusBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = AuramoviesTheme.colors.FocusBackground

    val BorderFocused: Color
        @Composable
        @ReadOnlyComposable
        get() = AuramoviesTheme.colors.BorderFocused
}
