package com.auramovies.app.features.catalog

import com.auramovies.app.core.ui.auramoviesDesktopDragScroll
import com.auramovies.app.core.ui.auramoviesFocusBorder
import androidx.compose.foundation.gestures.Orientation
import com.auramovies.app.core.ui.rememberAnimatedArtworkAnimation
import com.auramovies.app.controller.RegisterControllerVerticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.auramovies.app.core.ui.AnimatedArtworkMode
import com.auramovies.app.core.ui.AuramoviesBackButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auramovies.app.core.network.NetworkCondition
import com.auramovies.app.core.network.NetworkStatusRepository
import com.auramovies.app.core.ui.AuramoviesNetworkOfflineCard
import com.auramovies.app.core.ui.AuramoviesAsyncImage as AsyncImage
import com.auramovies.app.core.format.formatReleaseDateForDisplay
import com.auramovies.app.core.ui.AuramoviesDesktopVerticalScrollbar
import com.auramovies.app.core.ui.AuramoviesCardDepthSurface
import com.auramovies.app.core.ui.AuramoviesPosterWatchedOverlay
import com.auramovies.app.core.ui.PosterLandscapeAspectRatio
import com.auramovies.app.core.ui.catalogPosterBaseWidthDp
import com.auramovies.app.core.ui.desktopPageHorizontalPaddingForWidth
import com.auramovies.app.core.ui.landscapePosterWidth
import com.auramovies.app.core.ui.rememberPosterCardStyleUiState
import com.auramovies.app.core.ui.desktopPosterHoverScale
import com.auramovies.app.features.library.LocalLibraryMembershipLookup
import com.auramovies.app.core.ui.auramoviesCardDepth
import com.auramovies.app.core.ui.posterCardClickable
import com.auramovies.app.core.ui.posterGridColumnCountForViewport
import com.auramovies.app.core.ui.AuramoviesLoadingIndicator
import com.auramovies.app.core.ui.SkeletonPoster
import com.auramovies.app.core.ui.auramoviesSafeBottomPadding
import com.auramovies.app.core.ui.posterCardClickable
import com.auramovies.app.core.ui.rememberPosterCardStyleUiState
import com.auramovies.app.core.ui.withDuplicateSafeLazyKeys
import com.auramovies.app.isDesktop
import com.auramovies.app.features.home.MetaPreview
import com.auramovies.app.features.home.HomeCatalogSettingsRepository
import com.auramovies.app.features.home.PosterShape
import com.auramovies.app.features.home.components.HomeEmptyStateCard
import com.auramovies.app.features.home.components.HomePosterHoverPreview
import com.auramovies.app.features.home.components.HomePosterCard
import com.auramovies.app.features.home.components.prefetchDesktopPosterItems
import com.auramovies.app.features.home.stableKey
import com.auramovies.app.features.watched.WatchedRepository
import com.auramovies.app.features.watching.application.WatchingState
import com.auramovies.app.navigation.LocalUseNativeNavigation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import auramovies.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun CatalogScreen(
    title: String,
    subtitle: String,
    target: CatalogTarget,
    onBack: () -> Unit,
    onPosterClick: ((MetaPreview) -> Unit)? = null,
    onPosterLongClick: ((MetaPreview) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val uiState by CatalogRepository.uiState.collectAsStateWithLifecycle()
    val homeCatalogSettingsUiState by HomeCatalogSettingsRepository.uiState.collectAsStateWithLifecycle()
    val posterCardStyle = rememberPosterCardStyleUiState()
    val networkStatusUiState by NetworkStatusRepository.uiState.collectAsStateWithLifecycle()
    val watchedUiState by remember {
        WatchedRepository.ensureLoaded()
        WatchedRepository.uiState
    }.collectAsStateWithLifecycle()
    val fullyWatchedSeriesKeys by WatchedRepository.fullyWatchedSeriesKeys.collectAsStateWithLifecycle()
    val initialScrollPosition = remember(
        target,
        homeCatalogSettingsUiState.hideUnreleasedContent,
    ) {
        CatalogRepository.scrollPosition(
            target = target,
        )
    }
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = initialScrollPosition.firstVisibleItemIndex,
        initialFirstVisibleItemScrollOffset = initialScrollPosition.firstVisibleItemScrollOffset,
    )

    // Lets the controller spatial engine scroll this grid when focus reaches the bottom edge.
    val scrollViewportModifier = RegisterControllerVerticalScroll(lazyGridState = gridState)
    var headerHeightPx by remember { mutableIntStateOf(0) }
    var observedOfflineState by remember { mutableStateOf(false) }

    LaunchedEffect(target, homeCatalogSettingsUiState.hideUnreleasedContent) {
        CatalogRepository.load(
            target = target,
        )
    }

    LaunchedEffect(gridState, target, homeCatalogSettingsUiState.hideUnreleasedContent) {
        snapshotFlow { gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) ->
                CatalogRepository.saveScrollPosition(
                    target = target,
                    firstVisibleItemIndex = index,
                    firstVisibleItemScrollOffset = offset,
                )
            }
    }

    LaunchedEffect(networkStatusUiState.condition, target) {
        when (networkStatusUiState.condition) {
            NetworkCondition.NoInternet,
            NetworkCondition.ServersUnreachable,
            -> {
                observedOfflineState = true
            }

            NetworkCondition.Online -> {
                if (!observedOfflineState) return@LaunchedEffect
                observedOfflineState = false
                CatalogRepository.load(
                    target = target,
                    force = true,
                )
            }

            NetworkCondition.Unknown,
            NetworkCondition.Checking,
            -> Unit
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val pageHorizontalPadding = if (isDesktop) {
            desktopPageHorizontalPaddingForWidth(maxWidth.value)
        } else {
            16.dp
        }
        val columns = remember(maxWidth, maxHeight, posterCardStyle.widthDp, isDesktop) {
            if (isDesktop) {
                posterGridColumnCountForViewport(maxWidth, maxHeight, posterCardStyle.widthDp)
            } else {
                catalogGridColumnsForWidth(maxWidth)
            }
        }
        val basePosterWidthDp = catalogPosterBaseWidthDp(posterCardStyle.widthDp)
        val desktopCellWidthDp = if (posterCardStyle.catalogLandscapeModeEnabled) {
            landscapePosterWidth(basePosterWidthDp)
        } else {
            basePosterWidthDp.dp
        }
        val effectiveColumns = remember(
            isDesktop,
            maxWidth,
            pageHorizontalPadding,
            desktopCellWidthDp,
            columns,
        ) {
            if (isDesktop) {
                val availableWidthDp = (maxWidth.value - pageHorizontalPadding.value * 2f).coerceAtLeast(0f)
                ((availableWidthDp + 12f) / (desktopCellWidthDp.value + 12f)).toInt().coerceAtLeast(1)
            } else {
                columns
            }
        }
        val loadMoreThreshold = if (isDesktop) (effectiveColumns * 3).coerceAtLeast(18) else 6
        LaunchedEffect(gridState, loadMoreThreshold, uiState.canLoadMore, uiState.isLoading) {
            snapshotFlow { gridState.layoutInfo }
                .map { layoutInfo ->
                    val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                    layoutInfo.totalItemsCount > 0 && lastVisible >= layoutInfo.totalItemsCount - loadMoreThreshold
                }
                .distinctUntilChanged()
                .filter { it && uiState.canLoadMore && !uiState.isLoading }
                .collect {
                    CatalogRepository.loadMore()
                }
        }
        if (isDesktop && uiState.items.isNotEmpty()) {
            val platformContext = coil3.compose.LocalPlatformContext.current
            val isLandscapeMode = posterCardStyle.catalogLandscapeModeEnabled
            val alwaysShowLandscapeClearlogo = posterCardStyle.alwaysShowLandscapeClearlogo
            val animatedPrefetch = posterCardStyle.animatedArtworkMode != AnimatedArtworkMode.Off
            val prefetchAheadCount = (effectiveColumns * 3).coerceAtLeast(18)
            val prefetchBehindCount = effectiveColumns.coerceAtLeast(6)
            LaunchedEffect(
                gridState,
                uiState.items,
                prefetchAheadCount,
                prefetchBehindCount,
                isLandscapeMode,
                alwaysShowLandscapeClearlogo,
                animatedPrefetch,
            ) {
                snapshotFlow {
                    val visible = gridState.layoutInfo.visibleItemsInfo
                    val first = visible.firstOrNull()?.index ?: return@snapshotFlow null
                    val last = visible.lastOrNull()?.index ?: return@snapshotFlow null
                    first to last
                }
                    .distinctUntilChanged()
                    .collectLatest { range ->
                        if (range == null) return@collectLatest
                        delay(40L)
                        val (firstVisible, lastVisible) = range
                        prefetchDesktopPosterItems(
                            platformContext = platformContext,
                            items = uiState.items,
                            startIndex = lastVisible + 1,
                            endIndexExclusive = lastVisible + prefetchAheadCount + 1,
                            isLandscapeMode = isLandscapeMode,
                            alwaysShowLandscapeClearlogo = alwaysShowLandscapeClearlogo,
                            animated = animatedPrefetch,
                        )
                        if (firstVisible > 0) {
                            prefetchDesktopPosterItems(
                                platformContext = platformContext,
                                items = uiState.items,
                                startIndex = firstVisible - prefetchBehindCount,
                                endIndexExclusive = firstVisible,
                                isLandscapeMode = isLandscapeMode,
                                alwaysShowLandscapeClearlogo = alwaysShowLandscapeClearlogo,
                                animated = animatedPrefetch,
                            )
                        }
                    }
            }
        }
        val keyedItems = remember(uiState.items) {
            uiState.items.withDuplicateSafeLazyKeys { item -> item.stableKey() }
        }
        val gridCells = if (isDesktop) {
            GridCells.FixedSize(desktopCellWidthDp)
        } else {
            GridCells.Fixed(columns)
        }

        Box(modifier = Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = gridCells,
                state = gridState,
                modifier = Modifier.fillMaxSize()
                    .then(scrollViewportModifier)
                    .auramoviesDesktopDragScroll(gridState, Orientation.Vertical),
                contentPadding = PaddingValues(
                    start = pageHorizontalPadding,
                    top = with(androidx.compose.ui.platform.LocalDensity.current) { headerHeightPx.toDp() } + 12.dp,
                    end = pageHorizontalPadding,
                    bottom = auramoviesSafeBottomPadding(28.dp),
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                if (uiState.items.isEmpty() && uiState.isLoading) {
                    items(columns * 3) {
                        if (isDesktop) {
                            CatalogSkeletonTile(
                                cornerRadiusDp = posterCardStyle.cornerRadiusDp,
                                aspectRatio = if (posterCardStyle.catalogLandscapeModeEnabled) {
                                    PosterLandscapeAspectRatio
                                } else {
                                    0.68f
                                },
                            )
                        } else {
                            SkeletonPoster(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = posterCardStyle.cornerRadiusDp.dp,
                                showLabels = !posterCardStyle.hideLabelsEnabled,
                            )
                        }
                    }
                } else if (uiState.items.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        CatalogEmptyState(
                            errorMessage = uiState.errorMessage,
                            networkCondition = networkStatusUiState.condition,
                            onRetry = {
                                NetworkStatusRepository.requestRefresh(force = true)
                                CatalogRepository.load(
                                    target = target,
                                    force = true,
                                )
                            },
                        )
                    }
                } else {
                    items(
                        items = keyedItems,
                        key = { item -> item.lazyKey },
                        contentType = { "poster" },
                    ) { keyedItem ->
                        val item = keyedItem.value
                        val isWatched = WatchingState.isPosterWatched(
                            watchedKeys = watchedUiState.watchedKeys,
                            item = item,
                            fullyWatchedSeriesKeys = fullyWatchedSeriesKeys,
                        )
                        val isInLibrary = target !is CatalogTarget.Library &&
                            LocalLibraryMembershipLookup.current.contains(item.id, item.type)
                        val itemOnClick = remember(onPosterClick, item) { onPosterClick?.let { cb -> { cb(item) } } }
                        val itemOnLongClick = remember(onPosterLongClick, item) { onPosterLongClick?.let { cb -> { cb(item) } } }
                        if (isDesktop) {
                            HomePosterCard(
                                item = item,
                                useLandscapeBackdropMode = posterCardStyle.catalogLandscapeModeEnabled,
                                isWatched = isWatched,
                                isInLibrary = isInLibrary,
                                onClick = itemOnClick,
                                onLongClick = itemOnLongClick,
                            )
                        } else {
                            CatalogPosterTile(
                                item = item,
                                cornerRadiusDp = posterCardStyle.cornerRadiusDp,
                                hideLabels = posterCardStyle.hideLabelsEnabled,
                                isWatched = isWatched,
                                isInLibrary = isInLibrary,
                                onClick = itemOnClick,
                                onLongClick = itemOnLongClick,
                            )
                        }
                    }
                    if (uiState.isLoading) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            CatalogLoadingFooter()
                        }
                    }
                }
            }
            AuramoviesDesktopVerticalScrollbar(
                state = gridState,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp, horizontal = 4.dp),
            )

            CatalogHeader(
                title = title,
                subtitle = subtitle,
                pageHorizontalPadding = pageHorizontalPadding,
                modifier = Modifier.onSizeChanged { headerHeightPx = it.height },
                onBack = onBack,
            )
        }
    }
}

@Composable
private fun CatalogHeader(
    title: String,
    subtitle: String,
    pageHorizontalPadding: Dp,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (LocalUseNativeNavigation.current) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(44.dp),
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .then(if (isDesktop) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
            .padding(horizontal = pageHorizontalPadding)
            .padding(top = if (isDesktop) 32.dp else 52.dp, bottom = 12.dp),
    ) {
        AuramoviesBackButton(
            onClick = onBack,
            modifier = Modifier.size(if (isDesktop) 48.dp else 40.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            iconSize = 24.dp,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CatalogPosterTile(
    item: MetaPreview,
    cornerRadiusDp: Int,
    hideLabels: Boolean,
    isWatched: Boolean,
    isInLibrary: Boolean,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    HomePosterHoverPreview(
        item = item,
        isWatched = isWatched,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .desktopPosterHoverScale()
                .then(it),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(item.posterShape.catalogAspectRatio())
                    // Compose focus border must be outside the clickable focus target; the engine
                    // ring inside posterCardClickable stays outside the clip below.
                    .auramoviesFocusBorder(RoundedCornerShape(cornerRadiusDp.dp))
                    .posterCardClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                        zoomImageUrl = item.poster,
                        zoomCornerRadius = cornerRadiusDp.dp,
                        hoverScaleEnabled = false,
                    )
                    .clip(RoundedCornerShape(cornerRadiusDp.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .auramoviesCardDepth(
                        shape = RoundedCornerShape(cornerRadiusDp.dp),
                        surface = AuramoviesCardDepthSurface.Posters,
                    ),
            ) {
                if (item.poster != null) {
                    val platformContext = coil3.compose.LocalPlatformContext.current
                    val hasFallback = !item.rawPosterUrl.isNullOrBlank() && item.rawPosterUrl != item.poster
                    val imageModel = remember(item.poster, item.rawPosterUrl, platformContext) {
                        if (hasFallback) {
                            coil3.request.ImageRequest.Builder(platformContext)
                                .data(item.poster)
                                .memoryCacheKeyExtras(
                                    mapOf(com.auramovies.app.core.poster.CustomPosterFallbackInterceptor.FALLBACK_URL_KEY to item.rawPosterUrl!!)
                                )
                                .build()
                        } else {
                            item.poster
                        }
                    }
                    AsyncImage(
                        model = imageModel,
                        contentDescription = item.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        desktopAnimation = rememberAnimatedArtworkAnimation(),
                    )
                }
                AuramoviesPosterWatchedOverlay(
                    isWatched = isWatched,
                    isInLibrary = isInLibrary,
                )
            }
            if (!hideLabels) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val detail = item.releaseInfo?.let { formatReleaseDateForDisplay(it) }
                if (detail != null) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun CatalogSkeletonTile(cornerRadiusDp: Int) {
    CatalogSkeletonTile(cornerRadiusDp = cornerRadiusDp, aspectRatio = 0.68f)
}

@Composable
private fun CatalogSkeletonTile(
    cornerRadiusDp: Int,
    aspectRatio: Float,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(cornerRadiusDp.dp))
            .background(MaterialTheme.colorScheme.surface),
    )
}

private fun PosterShape.catalogAspectRatio(): Float =
    when (this) {
        PosterShape.Poster -> 0.68f
        PosterShape.Square -> 1f
        PosterShape.Landscape -> 1.78f
    }

private fun catalogGridColumnsForWidth(screenWidth: Dp): Int =
    when {
        screenWidth >= 1400.dp -> 7
        screenWidth >= 1200.dp -> 6
        screenWidth >= 1000.dp -> 5
        screenWidth >= 840.dp -> 4
        else -> 3
    }

@Composable
private fun CatalogEmptyState(
    errorMessage: String?,
    networkCondition: NetworkCondition,
    onRetry: (() -> Unit)? = null,
) {
    if (
        !errorMessage.isNullOrBlank() &&
        (networkCondition == NetworkCondition.NoInternet || networkCondition == NetworkCondition.ServersUnreachable)
    ) {
        AuramoviesNetworkOfflineCard(
            condition = networkCondition,
            onRetry = onRetry,
        )
        return
    }

    val loadFailed = !errorMessage.isNullOrBlank()
    HomeEmptyStateCard(
        title = stringResource(
            if (loadFailed) Res.string.catalog_load_failed_title else Res.string.catalog_empty_title,
        ),
        message = errorMessage ?: stringResource(Res.string.catalog_empty_message),
        actionLabel = if (loadFailed) stringResource(Res.string.action_retry) else null,
        onActionClick = if (loadFailed) onRetry else null,
    )
}

@Composable
private fun CatalogLoadingFooter() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        AuramoviesLoadingIndicator(
            modifier = Modifier.size(22.dp),
        )
    }
}
