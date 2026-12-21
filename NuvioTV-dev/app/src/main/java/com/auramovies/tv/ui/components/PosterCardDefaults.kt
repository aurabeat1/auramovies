package com.auramovies.tv.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import com.auramovies.tv.ui.theme.AuramoviesComponents

val LocalLandscapePosterMode = staticCompositionLocalOf { false }
val LocalAlwaysBackdropWithLogo = staticCompositionLocalOf { false }

@Immutable
data class PosterCardStyle(
    val width: Dp = AuramoviesComponents.tokens.posterCard.width,
    val height: Dp = AuramoviesComponents.tokens.posterCard.height,
    val cornerRadius: Dp = AuramoviesComponents.tokens.posterCard.cornerRadius,
    val focusedBorderWidth: Dp = AuramoviesComponents.tokens.posterCard.focusedBorderWidth,
    val focusedScale: Float = AuramoviesComponents.tokens.posterCard.focusedScale
) {
    val aspectRatio: Float
        get() = width.value / height.value
}

object PosterCardDefaults {
    val Style = PosterCardStyle()
}
