package com.auramovies.app.features.home.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.auramovies.app.core.format.formatReleaseDateForDisplay
import com.auramovies.app.core.ui.AuramoviesPosterCard
import com.auramovies.app.core.ui.AuramoviesPosterShape
import com.auramovies.app.core.ui.desktopCatalogShelfPosterBaseWidthDp
import com.auramovies.app.core.ui.rememberPosterCardStyleUiState
import com.auramovies.app.features.home.MetaPreview
import com.auramovies.app.features.library.LocalLibraryMembershipLookup
import com.auramovies.app.features.home.PosterShape
import com.auramovies.app.isDesktop

@Composable
fun HomePosterCard(
    item: MetaPreview,
    modifier: Modifier = Modifier,
    useLandscapeBackdropMode: Boolean = false,
    isWatched: Boolean = false,
    isInLibrary: Boolean? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    showLandscapeOverlay: Boolean = true,
) {
    val posterCardStyle = rememberPosterCardStyleUiState()
    val isLandscapeMode = useLandscapeBackdropMode || posterCardStyle.catalogLandscapeModeEnabled
    val effectiveLandscapePoster = if (posterCardStyle.alwaysShowLandscapeClearlogo) null else item.landscapePoster
    val imageUrl = if (isLandscapeMode) {
        effectiveLandscapePoster ?: item.banner ?: item.poster
    } else item.poster
    val fallbackImageUrl = if (isLandscapeMode && !effectiveLandscapePoster.isNullOrBlank()) {
        // Landscape custom poster -> fall back to original backdrop, then portrait
        item.banner ?: item.rawPosterUrl
    } else {
        item.rawPosterUrl
    }
    val detailLine = if (isLandscapeMode || posterCardStyle.hideLabelsEnabled) {
        null
    } else {
        androidx.compose.runtime.remember(item.releaseInfo) {
            item.releaseInfo?.let { formatReleaseDateForDisplay(it) }
        }
    }

    val sharedHoverSource = if (isDesktop && posterCardStyle.hoverPreviewEnabled) {
        remember { MutableInteractionSource() }
    } else {
        null
    }

    HomePosterHoverPreview(
        item = item,
        isWatched = isWatched,
        onClick = onClick,
        onLongClick = onLongClick,
        anchorInteractionSource = sharedHoverSource,
    ) { hoverModifier ->
        AuramoviesPosterCard(
            title = item.name,
            imageUrl = imageUrl,
            modifier = modifier.then(hoverModifier),
            fallbackImageUrl = fallbackImageUrl,
            basePosterWidthDp = desktopCatalogShelfPosterBaseWidthDp(posterCardStyle.widthDp),
            shape = if (isLandscapeMode) AuramoviesPosterShape.Landscape else item.posterShape.toAuramoviesPosterShape(),
            detailLine = detailLine,
            showTitleBelow = !posterCardStyle.hideLabelsEnabled,
            bottomLeftLogoUrl = if (isLandscapeMode && showLandscapeOverlay && effectiveLandscapePoster.isNullOrBlank()) item.logo else null,
            bottomLeftText = if (isLandscapeMode && showLandscapeOverlay && effectiveLandscapePoster.isNullOrBlank() && item.logo.isNullOrBlank() && !posterCardStyle.hideLabelsEnabled) item.name else null,
            isWatched = isWatched,
            isInLibrary = isInLibrary ?: LocalLibraryMembershipLookup.current.contains(item.id, item.type),
            onClick = onClick,
            onLongClick = onLongClick,
            hoverInteractionSource = sharedHoverSource,
        )
    }
}

private fun PosterShape.toAuramoviesPosterShape(): AuramoviesPosterShape =
    when (this) {
        PosterShape.Poster -> AuramoviesPosterShape.Poster
        PosterShape.Square -> AuramoviesPosterShape.Square
        PosterShape.Landscape -> AuramoviesPosterShape.Landscape
    }
