package com.auramovies.app.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import auramovies.composeapp.generated.resources.Res
import auramovies.composeapp.generated.resources.cd_in_library
import auramovies.composeapp.generated.resources.episodes_cd_watched
import org.jetbrains.compose.resources.stringResource

@Composable
fun AuramoviesWatchedBadge(
    modifier: Modifier = Modifier,
) {
    val tokens = MaterialTheme.auramovies
    val palette = MaterialTheme.themePalette
    Box(
        modifier = modifier
            .size(AuramoviesTokens.Icon.md)
            .clip(tokens.shapes.avatar)
            .background(palette.accentBrush()),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = stringResource(Res.string.episodes_cd_watched),
            tint = palette.onSecondary,
            modifier = Modifier.size(AuramoviesTokens.Icon.xs),
        )
    }
}

@Composable
fun AuramoviesLibraryBadge(
    modifier: Modifier = Modifier,
) {
    val tokens = MaterialTheme.auramovies
    val palette = MaterialTheme.themePalette
    Box(
        modifier = modifier
            .size(AuramoviesTokens.Icon.md)
            .clip(tokens.shapes.avatar)
            .background(palette.accentBrush()),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Bookmark,
            contentDescription = stringResource(Res.string.cd_in_library),
            tint = palette.onSecondary,
            modifier = Modifier.size(AuramoviesTokens.Icon.xs),
        )
    }
}

@Composable
fun AuramoviesAnimatedWatchedBadge(
    isVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        AuramoviesWatchedBadge()
    }
}

@Composable
fun BoxScope.AuramoviesPosterWatchedOverlay(
    isWatched: Boolean,
    modifier: Modifier = Modifier,
    padding: Dp = AuramoviesTokens.Space.s6,
    isInLibrary: Boolean = false,
) {
    AuramoviesAnimatedWatchedBadge(
        isVisible = isWatched,
        modifier = modifier
            .align(Alignment.TopEnd)
            .padding(padding),
    )
    AnimatedVisibility(
        visible = isInLibrary && !isWatched,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
            .align(Alignment.TopEnd)
            .padding(padding),
    ) {
        AuramoviesLibraryBadge()
    }
}
