package com.auramovies.app.aether_glass.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.auramovies.app.aether_glass.components.AetherGlassButton
import com.auramovies.app.aether_glass.components.AetherGlassEmptyState
import com.auramovies.app.aether_glass.components.AetherGlassLoadingRail
import com.auramovies.app.aether_glass.components.AetherGlassMovieCard
import com.auramovies.app.aether_glass.components.AetherGlassSectionHeader
import com.auramovies.app.aether_glass.components.AetherGlassSurface
import com.auramovies.app.aether_glass.recommendations.RecommendationEngine
import com.auramovies.app.aether_glass.theme.AetherGlassColors
import com.auramovies.app.aether_glass.theme.AetherGlassMaterial
import com.auramovies.app.aether_glass.theme.AetherGlassMotion
import com.auramovies.app.aether_glass.theme.AetherGlassRadius
import com.auramovies.app.aether_glass.theme.AetherGlassSpacing
import com.auramovies.app.aether_glass.theme.AetherGlassTypography
import com.auramovies.app.features.addons.AddonRepository
import com.auramovies.app.features.home.HomeCatalogSection
import com.auramovies.app.features.home.HomeRepository
import com.auramovies.app.features.home.MetaPreview
import com.auramovies.app.features.watchprogress.WatchProgressRepository
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay

@Composable
fun AetherGlassHomeScreen(
    isWideLayout: Boolean,
    contentBottomPadding: androidx.compose.ui.unit.Dp,
    filterType: String? = null,
    pageTitle: String? = null,
    onPosterClick: ((MetaPreview) -> Unit)? = null,
    onPosterLongClick: ((MetaPreview) -> Unit)? = null,
    onCatalogClick: ((HomeCatalogSection) -> Unit)? = null,
    onInitialContentRendered: () -> Unit = {},
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier,
) {
    val homeState by HomeRepository.uiState.collectAsStateWithLifecycle()
    val addonsState by AddonRepository.uiState.collectAsStateWithLifecycle()
    val progressState by WatchProgressRepository.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(addonsState.addons) {
        WatchProgressRepository.ensureLoaded()
        if (homeState.sections.isEmpty() && addonsState.addons.isNotEmpty()) {
            HomeRepository.refresh(addons = addonsState.addons, force = false)
        }
        onInitialContentRendered()
    }

    val filteredSections = remember(homeState.sections, filterType) {
        val base = if (filterType == null) {
            homeState.sections
        } else {
            homeState.sections.filter { section ->
                section.target.contentType.equals(filterType, ignoreCase = true) ||
                    section.items.any { it.type.equals(filterType, ignoreCase = true) }
            }
        }
        base.filter { it.items.isNotEmpty() }
    }

    val recommendationPlan = remember(progressState.entries, filteredSections, homeState.heroItems, filterType) {
        val scopedHistory = if (filterType == null) {
            progressState.entries
        } else {
            progressState.entries.filter { it.parentMetaType.equals(filterType, ignoreCase = true) }
        }
        RecommendationEngine.buildPlan(
            history = scopedHistory,
            sections = filteredSections,
            defaultHero = if (filterType == null) homeState.heroItems else emptyList(),
        )
    }

    val heroItems = remember(recommendationPlan.heroItems) {
        recommendationPlan.heroItems
            .filter { !it.banner.isNullOrBlank() || !it.poster.isNullOrBlank() || it.id.startsWith("tt", true) }
            .take(8)
    }

    val continueWatchingPreviews = remember(progressState.entries, filterType) {
        progressState.entries
            .asSequence()
            .filter { filterType == null || it.parentMetaType.equals(filterType, ignoreCase = true) }
            .distinctBy { "${it.parentMetaType}:${it.parentMetaId}" }
            .take(12)
            .map { entry ->
                MetaPreview(
                    id = entry.parentMetaId,
                    type = entry.parentMetaType,
                    name = entry.title.ifBlank { entry.parentMetaId },
                    poster = entry.poster ?: entry.episodeThumbnail,
                    banner = entry.background,
                )
            }
            .toList()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentBottomPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        if (pageTitle != null) {
            item(key = "aether_page_title") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = AetherGlassSpacing.Lg,
                            end = AetherGlassSpacing.Lg,
                            top = AetherGlassSpacing.Xl,
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = pageTitle,
                        style = if (isWideLayout) AetherGlassTypography.HeroTitle else AetherGlassTypography.HeroTitleCompact,
                    )
                    IconButton(
                        onClick = {
                            if (addonsState.addons.isNotEmpty()) {
                                HomeRepository.refresh(addons = addonsState.addons, force = true)
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh",
                            tint = AetherGlassColors.TextSecondary,
                        )
                    }
                }
            }
        }

        if (heroItems.isNotEmpty()) {
            item(key = "aether_hero_carousel") {
                AetherGlassHeroCarousel(
                    items = heroItems,
                    isWideLayout = isWideLayout,
                    hazeState = hazeState,
                    onWatchClick = { item -> onPosterClick?.invoke(item) },
                    onDetailsClick = { item -> onPosterClick?.invoke(item) },
                )
            }
        } else if (homeState.isLoading) {
            item(key = "aether_hero_skeleton") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isWideLayout) 380.dp else 320.dp)
                        .padding(horizontal = AetherGlassSpacing.Lg, vertical = AetherGlassSpacing.Md)
                        .clip(RoundedCornerShape(AetherGlassRadius.Xl))
                        .background(Color(0x14FFFFFF)),
                )
            }
        }

        if (continueWatchingPreviews.isNotEmpty()) {
            item(key = "aether_continue_watching") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AetherGlassSectionHeader(
                        title = "Continue Watching",
                        subtitle = "${continueWatchingPreviews.size} in progress",
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = AetherGlassSpacing.Lg),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            items = continueWatchingPreviews,
                            key = { "cw:${it.type}:${it.id}" },
                        ) { item ->
                            AetherGlassMovieCard(
                                item = item,
                                cardWidth = if (isWideLayout) 152.dp else 128.dp,
                                onClick = { onPosterClick?.invoke(item) },
                                onLongClick = { onPosterLongClick?.invoke(item) },
                            )
                        }
                    }
                }
            }
        }

        if (recommendationPlan.sections.isNotEmpty()) {
            items(
                items = recommendationPlan.sections,
                key = { it.id },
            ) { section ->
                val uniqueItems = remember(section.items) {
                    section.items.distinctBy { "${it.type}:${it.id}" }
                }
                val sourceSection = section.sourceSection
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AetherGlassSectionHeader(
                        title = section.title,
                        subtitle = section.reason,
                        actionLabel = if (sourceSection != null && (sourceSection.hasMore || sourceSection.availableItemCount > uniqueItems.size)) "See all" else null,
                        onActionClick = if (sourceSection != null && onCatalogClick != null) {
                            { onCatalogClick(sourceSection) }
                        } else {
                            null
                        },
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = AetherGlassSpacing.Lg),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            items = uniqueItems,
                            key = { "${section.id}:${it.type}:${it.id}" },
                        ) { item ->
                            AetherGlassMovieCard(
                                item = item,
                                cardWidth = if (isWideLayout) 152.dp else 128.dp,
                                onClick = { onPosterClick?.invoke(item) },
                                onLongClick = { onPosterLongClick?.invoke(item) },
                            )
                        }
                    }
                }
            }
        } else if (homeState.isLoading) {
            items(2, key = { "loading_rail_$it" }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = AetherGlassSpacing.Lg)
                            .width(160.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x18FFFFFF)),
                    )
                    AetherGlassLoadingRail(cardWidth = if (isWideLayout) 152.dp else 128.dp)
                }
            }
        } else {
            item(key = "aether_home_empty") {
                AetherGlassEmptyState(
                    icon = Icons.Rounded.Explore,
                    title = "No catalogs loaded yet",
                    message = homeState.errorMessage
                        ?: "Install or enable an addon catalog in Plugins to populate your cinematic discovery feed.",
                    actionLabel = "Refresh",
                    onActionClick = {
                        if (addonsState.addons.isNotEmpty()) {
                            HomeRepository.refresh(addons = addonsState.addons, force = true)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun AetherGlassHeroCarousel(
    items: List<MetaPreview>,
    isWideLayout: Boolean,
    hazeState: HazeState?,
    onWatchClick: (MetaPreview) -> Unit,
    onDetailsClick: (MetaPreview) -> Unit,
) {
    var activeIndex by remember(items.size) { mutableIntStateOf(0) }
    var autoRotatePaused by remember { mutableStateOf(false) }

    LaunchedEffect(items.size, autoRotatePaused) {
        if (items.size <= 1 || autoRotatePaused) return@LaunchedEffect
        while (true) {
            delay(AetherGlassMotion.HeroAutoRotateMs)
            activeIndex = (activeIndex + 1) % items.size
        }
    }

    val safeIndex = activeIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val current = items[safeIndex]
    val backdropUrl = current.banner?.takeIf { it.isNotBlank() }
        ?: current.landscapePoster?.takeIf { it.isNotBlank() }
        ?: current.poster?.takeIf { it.isNotBlank() }
        ?: current.id.takeIf { it.startsWith("tt", true) }
            ?.let { "https://images.metahub.space/background/medium/$it/img" }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isWideLayout) 410.dp else 360.dp)
            .padding(horizontal = if (isWideLayout) AetherGlassSpacing.Lg else 12.dp)
            .padding(top = AetherGlassSpacing.Md)
            .clip(RoundedCornerShape(AetherGlassRadius.Xl))
            .background(AetherGlassColors.BackgroundNavy),
    ) {
        AnimatedContent(
            targetState = current,
            transitionSpec = {
                fadeIn(tween(AetherGlassMotion.HeroTransitionMs)) togetherWith
                    fadeOut(tween(AetherGlassMotion.HeroTransitionMs))
            },
            label = "aether_hero_slide",
        ) { item ->
            val slideArtwork = item.banner?.takeIf { it.isNotBlank() }
                ?: item.landscapePoster?.takeIf { it.isNotBlank() }
                ?: item.poster?.takeIf { it.isNotBlank() }
                ?: backdropUrl
            Box(modifier = Modifier.fillMaxSize()) {
                if (slideArtwork != null) {
                    AsyncImage(
                        model = slideArtwork,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to Color(0x2805070B),
                                    0.45f to Color(0x80070A12),
                                    1f to Color(0xF005070B),
                                ),
                            ),
                        ),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0f to Color(0xCC060912),
                                    0.55f to Color(0x40060912),
                                    1f to Color.Transparent,
                                ),
                            ),
                        ),
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(if (isWideLayout) 0.62f else 1f)
                .padding(if (isWideLayout) 28.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AetherGlassSurface(
                    material = AetherGlassMaterial.SECONDARY,
                    cornerRadius = AetherGlassRadius.Pill,
                ) {
                    Text(
                        text = current.type.replaceFirstChar { it.uppercase() },
                        style = AetherGlassTypography.Badge,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                current.releaseInfo?.take(4)?.takeIf { it.isNotBlank() }?.let { year ->
                    Text(text = year, style = AetherGlassTypography.Caption, color = AetherGlassColors.TextSecondary)
                }
                current.imdbRating?.takeIf { it.isNotBlank() }?.let { rating ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = AetherGlassColors.RatingGold,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(text = rating, style = AetherGlassTypography.Badge)
                    }
                }
            }

            Text(
                text = current.name,
                style = if (isWideLayout) AetherGlassTypography.HeroTitle else AetherGlassTypography.HeroTitleCompact,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (current.genres.isNotEmpty()) {
                Text(
                    text = current.genres.take(3).joinToString(" · "),
                    style = AetherGlassTypography.Caption,
                    color = AetherGlassColors.Accent,
                    maxLines = 1,
                )
            }

            current.description?.takeIf { it.isNotBlank() }?.let { desc ->
                Text(
                    text = desc,
                    style = AetherGlassTypography.Body,
                    maxLines = if (isWideLayout) 3 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp),
            ) {
                AetherGlassButton(
                    label = "Watch Now",
                    icon = Icons.Rounded.PlayArrow,
                    primary = true,
                    onClick = { onWatchClick(current) },
                )
                AetherGlassButton(
                    label = "More Details",
                    icon = Icons.Rounded.Info,
                    hazeState = hazeState,
                    onClick = { onDetailsClick(current) },
                )
            }
        }

        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isWideLayout) {
                    IconButton(
                        onClick = {
                            autoRotatePaused = true
                            activeIndex = (safeIndex - 1 + items.size) % items.size
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(AetherGlassRadius.Pill))
                            .background(Color(0x660B0E17)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous slide",
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = {
                            autoRotatePaused = true
                            activeIndex = (safeIndex + 1) % items.size
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(AetherGlassRadius.Pill))
                            .background(Color(0x660B0E17)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next slide",
                            tint = Color.White,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    items.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .width(if (idx == safeIndex) 18.dp else 6.dp)
                                .clip(RoundedCornerShape(AetherGlassRadius.Pill))
                                .background(if (idx == safeIndex) Color.White else Color(0x55FFFFFF))
                                .clickable {
                                    autoRotatePaused = true
                                    activeIndex = idx
                                },
                        )
                    }
                }
            }
        }
    }
}
