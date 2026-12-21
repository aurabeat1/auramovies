package com.auramovies.app.features.home.components

import com.auramovies.app.controller.rememberIsControllerNavigationActive
import com.auramovies.app.core.ui.AuramoviesDesktopAnimation
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.auramovies.app.core.build.AppFeaturePolicy
import com.auramovies.app.core.build.TrailerPlaybackMode
import com.auramovies.app.core.format.formatReleaseDateForDisplay
import com.auramovies.app.core.ui.AuramoviesAsyncImage
import com.auramovies.app.core.ui.AuramoviesPosterWatchedOverlay
import com.auramovies.app.core.ui.AuramoviesTokens
import com.auramovies.app.core.ui.PosterZoomOverlayCoordinator
import com.auramovies.app.core.ui.auramovies
import com.auramovies.app.core.ui.rememberPosterCardStyleUiState
import com.auramovies.app.core.ui.secondaryClick
import com.auramovies.app.core.ui.platformTouchScroll
import com.auramovies.app.features.home.MetaPreview
import com.auramovies.app.features.details.components.DetailIconAction
import com.auramovies.app.features.library.LibraryRepository
import com.auramovies.app.features.library.PendingTrackingMembershipRemoval
import com.auramovies.app.features.library.TrackingMembershipRemovalConfirmationHost
import com.auramovies.app.features.library.executeTrackingMembershipOperation
import com.auramovies.app.features.library.showTrackingMembershipRewriteFeedback
import com.auramovies.app.features.library.toLibraryItem
import com.auramovies.app.features.trailer.TrailerPlaybackSource
import com.auramovies.app.features.tracking.TrackingMembershipApplyResult
import com.auramovies.app.features.tracking.TrackingProviderId
import com.auramovies.app.features.watching.application.WatchingActions
import com.auramovies.app.isDesktop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import auramovies.composeapp.generated.resources.Res
import auramovies.composeapp.generated.resources.hero_add_to_library
import auramovies.composeapp.generated.resources.hero_mark_unwatched
import auramovies.composeapp.generated.resources.hero_mark_watched
import auramovies.composeapp.generated.resources.hero_remove_from_library
import auramovies.composeapp.generated.resources.home_view_details
import auramovies.composeapp.generated.resources.poster_logo_content_description
import auramovies.composeapp.generated.resources.tracking_lists_update_failed
import org.jetbrains.compose.resources.stringResource

private const val HoverPreviewCloseDelayMillis = 120L
private const val HoverPreviewEnterDurationMillis = 260
private const val HoverPreviewExitDurationMillis = 170
private const val HoverTrailerExtractionDebounceMillis = 1_000L
private val HoverPreviewWidth = 420.dp

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun HomePosterHoverPreview(
    item: MetaPreview,
    isWatched: Boolean,
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    anchorInteractionSource: MutableInteractionSource? = null,
    content: @Composable (Modifier) -> Unit,
) {
    if (!isDesktop) {
        content(modifier)
        return
    }

    val posterCardStyle = rememberPosterCardStyleUiState()
    val trailerPlaybackEnabled = AppFeaturePolicy.trailerPlaybackMode == TrailerPlaybackMode.IN_APP &&
        posterCardStyle.hoverPreviewTrailerEnabled
    if (!posterCardStyle.hoverPreviewEnabled) {
        content(modifier)
        return
    }

    val resolvedAnchor = anchorInteractionSource ?: remember { MutableInteractionSource() }
    val anchorHovered by resolvedAnchor.collectIsHoveredAsState()
    val navigating = rememberIsControllerNavigationActive()
    var popupMounted by remember(item.type, item.id, navigating) { mutableStateOf(false) }
    var previewDismissedByScroll by remember(item.type, item.id) { mutableStateOf(false) }
    var pendingTrackingRemoval by remember(item.type, item.id) {
        mutableStateOf<PendingTrackingMembershipRemoval?>(null)
    }

    if (previewDismissedByScroll && !anchorHovered && !popupMounted) {
        previewDismissedByScroll = false
    }

    val needsHoverHost = !navigating && !PosterZoomOverlayCoordinator.isVisible &&
        ((anchorHovered && !previewDismissedByScroll) || popupMounted)

    Box(modifier = modifier) {
        content(Modifier.hoverable(resolvedAnchor))

        if (needsHoverHost) {
            HomePosterHoverPreviewActiveHost(
                item = item,
                isWatched = isWatched,
                anchorHovered = anchorHovered,
                popupMounted = popupMounted,
                onPopupMountedChange = { popupMounted = it },
                previewDismissedByScroll = previewDismissedByScroll,
                onPreviewDismissedByScrollChange = { previewDismissedByScroll = it },
                onPendingTrackingRemovalChange = { pendingTrackingRemoval = it },
                openDelayMillis = posterCardStyle.hoverPreviewOpenDelayMillis,
                trailerPlaybackEnabled = trailerPlaybackEnabled,
                trailerSoundEnabled = posterCardStyle.hoverPreviewTrailerSoundEnabled,
                trailerStartSeconds = posterCardStyle.hoverPreviewTrailerStartSeconds,
                onClick = onClick,
                onLongClick = onLongClick,
            )
        }
    }

    pendingTrackingRemoval?.let { pending ->
        TrackingMembershipRemovalConfirmationHost(
            pending = pending,
            onPendingChange = { pendingTrackingRemoval = it },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun HomePosterHoverPreviewActiveHost(
    item: MetaPreview,
    isWatched: Boolean,
    anchorHovered: Boolean,
    popupMounted: Boolean,
    onPopupMountedChange: (Boolean) -> Unit,
    previewDismissedByScroll: Boolean,
    onPreviewDismissedByScrollChange: (Boolean) -> Unit,
    onPendingTrackingRemovalChange: (PendingTrackingMembershipRemoval?) -> Unit,
    openDelayMillis: Int,
    trailerPlaybackEnabled: Boolean,
    trailerSoundEnabled: Boolean,
    trailerStartSeconds: Int,
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)?,
) {
    val previewInteractionSource = remember { MutableInteractionSource() }
    val previewHovered by previewInteractionSource.collectIsHoveredAsState()
    var previewVisible by remember(item.type, item.id) { mutableStateOf(false) }
    var trailerRequestId by remember(item.type, item.id) { mutableIntStateOf(0) }
    var trailerResolutionPending by remember(item.type, item.id) { mutableStateOf(false) }
    var trailerPlaybackSource by remember(item.type, item.id) {
        mutableStateOf<TrailerPlaybackSource?>(null)
    }
    var previewIsSaved by remember(item.type, item.id) { mutableStateOf(false) }
    val actionScope = rememberCoroutineScope()
    val libraryItem = remember(item) { item.toLibraryItem(savedAtEpochMs = 0L) }
    val trackingListsUpdateFailedMessage = stringResource(Res.string.tracking_lists_update_failed)
    val density = LocalDensity.current
    val positionProvider = remember(density) {
        HomePosterPreviewPositionProvider(
            edgeMarginPx = with(density) { AuramoviesTokens.Space.s16.roundToPx() },
            topOverlapPx = with(density) { AuramoviesTokens.Space.s24.roundToPx() },
        )
    }

    LaunchedEffect(
        anchorHovered,
        previewHovered,
        openDelayMillis,
        previewDismissedByScroll,
    ) {
        if (previewDismissedByScroll) {
            if (!anchorHovered && !previewHovered) {
                onPreviewDismissedByScrollChange(false)
            }
            return@LaunchedEffect
        }
        if (anchorHovered || previewHovered) {
            if (!popupMounted) {
                delay(openDelayMillis.toLong())
                onPopupMountedChange(true)
                withFrameNanos { }
            }
            previewVisible = true
        } else if (popupMounted) {
            delay(HoverPreviewCloseDelayMillis)
            previewVisible = false
            delay(HoverPreviewExitDurationMillis.toLong())
            onPopupMountedChange(false)
        }
    }

    LaunchedEffect(anchorHovered, trailerPlaybackEnabled) {
        if (
            anchorHovered &&
            trailerPlaybackEnabled &&
            trailerPlaybackSource == null &&
            !trailerResolutionPending
        ) {
            delay(HoverTrailerExtractionDebounceMillis)
            trailerResolutionPending = true
            trailerRequestId += 1
        }
    }

    LaunchedEffect(
        trailerRequestId,
        trailerPlaybackEnabled,
        item.type,
        item.id,
    ) {
        if (!trailerPlaybackEnabled) {
            trailerPlaybackSource = null
            trailerResolutionPending = false
            return@LaunchedEffect
        }
        if (trailerRequestId == 0) return@LaunchedEffect
        try {
            trailerPlaybackSource = resolveHomePosterHoverTrailerPlaybackSource(item)
        } finally {
            trailerResolutionPending = false
        }
    }

    LaunchedEffect(popupMounted, item.type, item.id) {
        if (popupMounted) {
            previewIsSaved = LibraryRepository.isSaved(item.id, item.type)
        }
    }

    val onWatchedClick = remember(item) {
        {
            actionScope.launch {
                WatchingActions.togglePosterWatched(item)
            }
            Unit
        }
    }
    val onSaveClick = remember(libraryItem, trackingListsUpdateFailedMessage) {
        {
            actionScope.launch {
                val toggleMembership: suspend (Set<TrackingProviderId>) -> TrackingMembershipApplyResult =
                    { confirmedProviders ->
                        LibraryRepository.toggleSaved(
                            item = libraryItem,
                            confirmedRemovalProviders = confirmedProviders,
                        )
                    }
                val completeUpdate: suspend (TrackingMembershipApplyResult) -> Unit = { result ->
                    showTrackingMembershipRewriteFeedback(result)
                    previewIsSaved = LibraryRepository.isSaved(item.id, item.type)
                }
                val showFailure: suspend (Throwable) -> Unit = { error ->
                    com.auramovies.app.core.ui.AuramoviesToastController.show(
                        error.message ?: trackingListsUpdateFailedMessage,
                    )
                }
                executeTrackingMembershipOperation(
                    operation = { toggleMembership(emptySet()) },
                    onSuccess = { result ->
                        if (result.requiresRemovalConfirmation) {
                            onPendingTrackingRemovalChange(
                                PendingTrackingMembershipRemoval(
                                    itemTitle = libraryItem.name,
                                    confirmations = result.requiredRemovalConfirmations,
                                    retry = toggleMembership,
                                    onApplied = completeUpdate,
                                    onFailure = showFailure,
                                ),
                            )
                        } else {
                            completeUpdate(result)
                        }
                    },
                    onFailure = showFailure,
                )
            }
            Unit
        }
    }

    if (popupMounted) {
        Popup(
            popupPositionProvider = positionProvider,
            properties = PopupProperties(focusable = false),
        ) {
            AnimatedVisibility(
                visible = previewVisible,
                enter = fadeIn(
                    animationSpec = tween(
                        durationMillis = HoverPreviewEnterDurationMillis,
                        easing = AuramoviesTokens.Motion.decelerate,
                    ),
                ) + scaleIn(
                    animationSpec = tween(
                        durationMillis = HoverPreviewEnterDurationMillis,
                        easing = AuramoviesTokens.Motion.emphasized,
                    ),
                    initialScale = 0.9f,
                ) + slideInVertically(
                    animationSpec = tween(
                        durationMillis = HoverPreviewEnterDurationMillis,
                        easing = AuramoviesTokens.Motion.decelerate,
                    ),
                    initialOffsetY = { height -> height / 18 },
                ),
                exit = fadeOut(
                    animationSpec = tween(HoverPreviewExitDurationMillis),
                ) + scaleOut(
                    animationSpec = tween(HoverPreviewExitDurationMillis),
                    targetScale = 0.97f,
                ) + slideOutVertically(
                    animationSpec = tween(HoverPreviewExitDurationMillis),
                    targetOffsetY = { height -> height / 32 },
                ),
            ) {
                HomePosterPreviewCard(
                    item = item,
                    isWatched = isWatched,
                    isSaved = previewIsSaved,
                    trailerEnabled = trailerPlaybackEnabled,
                    trailerSoundEnabled = trailerSoundEnabled,
                    trailerStartSeconds = trailerStartSeconds,
                    trailerPlaybackSource = trailerPlaybackSource,
                    modifier = Modifier
                        .platformTouchScroll()
                        .hoverable(previewInteractionSource)
                        .onPointerEvent(PointerEventType.Scroll) {
                            onPreviewDismissedByScrollChange(true)
                            previewVisible = false
                            onPopupMountedChange(false)
                        },
                    onClick = onClick,
                    onLongClick = onLongClick,
                    onWatchedClick = onWatchedClick,
                    onSaveClick = onSaveClick,
                )
            }
        }
    }
}

@Composable
private fun HomePosterPreviewCard(
    item: MetaPreview,
    isWatched: Boolean,
    isSaved: Boolean,
    trailerEnabled: Boolean,
    trailerSoundEnabled: Boolean,
    trailerStartSeconds: Int,
    trailerPlaybackSource: TrailerPlaybackSource?,
    modifier: Modifier,
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)?,
    onWatchedClick: () -> Unit,
    onSaveClick: () -> Unit,
) {
    val tokens = MaterialTheme.auramovies
    val shape = RoundedCornerShape(AuramoviesTokens.Radius.xl)
    val previewBackground = tokens.colors.background
    val clickInteractionSource = remember { MutableInteractionSource() }
    var logoLoadError by remember(item.type, item.id, item.logo) { mutableStateOf(false) }
    val logoUrl = item.logo?.takeIf { it.isNotBlank() && !logoLoadError }

    Column(
        modifier = modifier
            .focusProperties { canFocus = false }
            .width(HoverPreviewWidth)
            .shadow(tokens.elevation.overlay, shape)
            .clip(shape)
            .background(previewBackground)
            .border(tokens.borders.hairline, tokens.colors.borderStrong, shape)
            .clickable(
                interactionSource = clickInteractionSource,
                indication = null,
                enabled = onClick != null,
            ) {
                onClick?.invoke()
            }
            .secondaryClick(onLongClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(tokens.colors.surface),
        ) {
            val artworkUrl = item.banner ?: item.poster
            if (!artworkUrl.isNullOrBlank()) {
                AuramoviesAsyncImage(
                    model = artworkUrl,
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    desktopAnimation = AuramoviesDesktopAnimation.Always,
                )
            }

            if (trailerEnabled) {
                HomePosterHoverTrailer(
                    playbackSource = trailerPlaybackSource,
                    soundEnabled = trailerSoundEnabled,
                    startPositionSeconds = trailerStartSeconds,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Transparent,
                                0.58f to previewBackground.copy(alpha = 0.08f),
                                1f to previewBackground.copy(alpha = 0.94f),
                            ),
                        ),
                    ),
            )

            if (logoUrl != null) {
                AuramoviesAsyncImage(
                    model = logoUrl,
                    contentDescription = stringResource(Res.string.poster_logo_content_description, item.name),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = AuramoviesTokens.Space.s18, bottom = AuramoviesTokens.Space.s14)
                        .width(180.dp)
                        .height(52.dp),
                    alignment = Alignment.CenterStart,
                    contentScale = ContentScale.Fit,
                    clipToBounds = false,
                    onError = { logoLoadError = true },
                )
            } else {
                Text(
                    text = item.name,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = AuramoviesTokens.Space.s18, vertical = AuramoviesTokens.Space.s16),
                    style = MaterialTheme.typography.headlineLarge,
                    color = tokens.colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            AuramoviesPosterWatchedOverlay(
                isWatched = isWatched,
                padding = AuramoviesTokens.Space.s10,
            )
        }

        Column(
            modifier = Modifier.padding(
                start = AuramoviesTokens.Space.s18,
                top = AuramoviesTokens.Space.s14,
                end = AuramoviesTokens.Space.s18,
                bottom = AuramoviesTokens.Space.s18,
            ),
            verticalArrangement = Arrangement.spacedBy(AuramoviesTokens.Space.s10),
        ) {
            Text(
                text = item.previewMetadataLine(),
                style = MaterialTheme.typography.labelLarge,
                color = tokens.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            item.genres
                .take(3)
                .joinToString(" • ")
                .takeIf { it.isNotBlank() }
                ?.let { genres ->
                    Text(
                        text = genres,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

            item.description?.takeIf { it.isNotBlank() }?.let { description ->
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (onClick != null) {
                Spacer(modifier = Modifier.height(AuramoviesTokens.Space.s2))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AuramoviesTokens.Space.s10),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(AuramoviesTokens.Space.s40),
                        color = tokens.colors.accent,
                        contentColor = tokens.colors.onAccent,
                        shape = tokens.shapes.button,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(onClick = onClick)
                                .padding(horizontal = AuramoviesTokens.Space.s16),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(Res.string.home_view_details),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.width(AuramoviesTokens.Space.s8))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(AuramoviesTokens.Icon.sm),
                            )
                        }
                    }

                    DetailIconAction(
                        label = if (isWatched) {
                            stringResource(Res.string.hero_mark_unwatched)
                        } else {
                            stringResource(Res.string.hero_mark_watched)
                        },
                        icon = if (isWatched) {
                            Icons.Default.CheckCircle
                        } else {
                            Icons.Default.CheckCircleOutline
                        },
                        active = isWatched,
                        progress = 1f,
                        onClick = onWatchedClick,
                        size = AuramoviesTokens.Space.s40,
                    )

                    DetailIconAction(
                        label = if (isSaved) {
                            stringResource(Res.string.hero_remove_from_library)
                        } else {
                            stringResource(Res.string.hero_add_to_library)
                        },
                        icon = if (isSaved) Icons.Default.Check else Icons.Default.Add,
                        active = isSaved,
                        progress = 1f,
                        onClick = onSaveClick,
                        size = AuramoviesTokens.Space.s40,
                    )
                }
            }
        }
    }
}

private fun MetaPreview.previewMetadataLine(): String =
    buildList {
        add(type.replaceFirstChar(Char::uppercase))
        releaseInfo
            ?.takeIf { it.isNotBlank() }
            ?.let(::formatReleaseDateForDisplay)
            ?.takeIf { it.isNotBlank() }
            ?.let(::add)
        imdbRating
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.let { add("IMDb $it") }
    }.joinToString(" • ")

private class HomePosterPreviewPositionProvider(
    private val edgeMarginPx: Int,
    private val topOverlapPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width - edgeMarginPx)
            .coerceAtLeast(edgeMarginPx)
        val maxY = (windowSize.height - popupContentSize.height - edgeMarginPx)
            .coerceAtLeast(edgeMarginPx)
        val centeredX = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
        val preferredY = anchorBounds.top - topOverlapPx

        return IntOffset(
            x = centeredX.coerceIn(edgeMarginPx, maxX),
            y = preferredY.coerceIn(edgeMarginPx, maxY),
        )
    }
}
