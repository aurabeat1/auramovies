package com.auramovies.app.aether_glass.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auramovies.app.aether_glass.components.AetherGlassEmptyState
import com.auramovies.app.aether_glass.components.AetherGlassLoadingRail
import com.auramovies.app.aether_glass.components.AetherGlassMovieCard
import com.auramovies.app.aether_glass.components.AetherGlassSearchBar
import com.auramovies.app.aether_glass.components.AetherGlassSectionHeader
import com.auramovies.app.aether_glass.theme.AetherGlassColors
import com.auramovies.app.aether_glass.theme.AetherGlassRadius
import com.auramovies.app.aether_glass.theme.AetherGlassSpacing
import com.auramovies.app.aether_glass.theme.AetherGlassTypography
import com.auramovies.app.features.addons.AddonRepository
import com.auramovies.app.features.home.HomeCatalogSection
import com.auramovies.app.features.home.MetaPreview
import com.auramovies.app.features.search.SearchRepository
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay

@Composable
fun AetherGlassSearchScreen(
    isWideLayout: Boolean,
    contentBottomPadding: Dp,
    onPosterClick: ((MetaPreview) -> Unit)? = null,
    onPosterLongClick: ((MetaPreview) -> Unit)? = null,
    onCatalogClick: ((HomeCatalogSection) -> Unit)? = null,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedType by rememberSaveable { mutableStateOf("all") }
    val searchState by SearchRepository.uiState.collectAsStateWithLifecycle()
    val addonsState by AddonRepository.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(query, addonsState.addons) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            SearchRepository.clear()
        } else {
            delay(160)
            SearchRepository.search(query = trimmed, addons = addonsState.addons)
        }
    }

    val filteredSections = remember(searchState.sections, selectedType) {
        if (selectedType == "all") {
            searchState.sections
        } else {
            searchState.sections.mapNotNull { section ->
                val items = section.items.filter { it.type.equals(selectedType, ignoreCase = true) }
                if (items.isEmpty()) null else section.copy(items = items)
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = AetherGlassSpacing.Xl,
            bottom = contentBottomPadding + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "search_header") {
            Column(
                modifier = Modifier.padding(horizontal = AetherGlassSpacing.Lg),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Search",
                    style = if (isWideLayout) AetherGlassTypography.HeroTitle else AetherGlassTypography.HeroTitleCompact,
                )
                AetherGlassSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    onSearch = {
                        if (query.isNotBlank()) {
                            SearchRepository.search(
                                query = query.trim(),
                                addons = addonsState.addons,
                                forceRefresh = true,
                            )
                        }
                    },
                    hazeState = hazeState,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("all" to "All", "movie" to "Movies", "series" to "TV Shows").forEach { (id, label) ->
                        val active = selectedType == id
                        Text(
                            text = label,
                            color = if (active) AetherGlassColors.BackgroundBase else AetherGlassColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(AetherGlassRadius.Pill))
                                .background(if (active) AetherGlassColors.TextPrimary else Color(0x20FFFFFF))
                                .clickable { selectedType = id }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }

        if (query.isBlank()) {
            item(key = "search_idle") {
                AetherGlassEmptyState(
                    icon = Icons.Rounded.Search,
                    title = "Discover movies and series",
                    message = "Search across all your enabled AuraMovies addons and catalogs with instant suggestions.",
                )
            }
        } else if (searchState.isLoading && filteredSections.isEmpty()) {
            item(key = "search_loading") {
                AetherGlassLoadingRail(cardWidth = if (isWideLayout) 152.dp else 128.dp)
            }
        } else if (filteredSections.isEmpty()) {
            item(key = "search_empty") {
                AetherGlassEmptyState(
                    icon = Icons.Rounded.Search,
                    title = "No results found",
                    message = searchState.errorMessage ?: "Try a different title or enable more catalog addons.",
                )
            }
        } else {
            items(items = filteredSections, key = { it.key }) { section ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AetherGlassSectionHeader(
                        title = section.title,
                        subtitle = "${section.items.size} matches",
                        actionLabel = if (section.hasMore) "More" else null,
                        onActionClick = onCatalogClick?.let { cb -> { cb(section) } },
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = AetherGlassSpacing.Lg),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            items = section.items.distinctBy { "${it.type}:${it.id}" },
                            key = { "${section.key}:${it.type}:${it.id}" },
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
    }
}
