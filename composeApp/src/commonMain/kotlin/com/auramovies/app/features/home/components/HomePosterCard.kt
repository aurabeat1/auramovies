package com.auramovies.app.features.home.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.auramovies.app.core.format.formatReleaseDateForDisplay
import com.auramovies.app.core.ui.AuramoviesPosterCard
import com.auramovies.app.core.ui.AuramoviesPosterShape
import com.auramovies.app.core.ui.rememberPosterCardStyleUiState
import com.auramovies.app.features.home.MetaPreview
import com.auramovies.app.features.library.LocalLibraryMembershipLookup
import com.auramovies.app.features.home.PosterShape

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

    AuramoviesPosterCard(
        title = item.name,
        imageUrl = imageUrl,
        modifier = modifier,
        fallbackImageUrl = fallbackImageUrl,
        shape = if (isLandscapeMode) AuramoviesPosterShape.Landscape else item.posterShape.toAuramoviesPosterShape(),
        detailLine = if (isLandscapeMode || posterCardStyle.hideLabelsEnabled) null else item.releaseInfo?.let { formatReleaseDateForDisplay(it) },
        showTitleBelow = !posterCardStyle.hideLabelsEnabled,
        bottomLeftLogoUrl = if (isLandscapeMode && showLandscapeOverlay && effectiveLandscapePoster.isNullOrBlank()) item.logo else null,
        bottomLeftText = if (isLandscapeMode && showLandscapeOverlay && effectiveLandscapePoster.isNullOrBlank() && item.logo.isNullOrBlank() && !posterCardStyle.hideLabelsEnabled) item.name else null,
        isWatched = isWatched,
        isInLibrary = isInLibrary ?: LocalLibraryMembershipLookup.current.contains(item.id, item.type),
        onClick = onClick,
        onLongClick = onLongClick,
    )
}

private fun PosterShape.toAuramoviesPosterShape(): AuramoviesPosterShape =
    when (this) {
        PosterShape.Poster -> AuramoviesPosterShape.Poster
        PosterShape.Square -> AuramoviesPosterShape.Square
        PosterShape.Landscape -> AuramoviesPosterShape.Landscape
    }
