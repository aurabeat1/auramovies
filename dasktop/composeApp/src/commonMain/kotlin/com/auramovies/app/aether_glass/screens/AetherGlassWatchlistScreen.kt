package com.auramovies.app.aether_glass.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Download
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
import com.auramovies.app.aether_glass.components.AetherGlassButton
import com.auramovies.app.aether_glass.components.AetherGlassEmptyState
import com.auramovies.app.aether_glass.components.AetherGlassMovieCard
import com.auramovies.app.aether_glass.components.AetherGlassSectionHeader
import com.auramovies.app.aether_glass.theme.AetherGlassColors
import com.auramovies.app.aether_glass.theme.AetherGlassRadius
import com.auramovies.app.aether_glass.theme.AetherGlassSpacing
import com.auramovies.app.aether_glass.theme.AetherGlassTypography
import com.auramovies.app.features.library.LibraryItem
import com.auramovies.app.features.library.LibraryRepository
import com.auramovies.app.features.library.LibrarySection
import com.auramovies.app.features.library.toMetaPreview
import dev.chrisbanes.haze.HazeState

@Composable
fun AetherGlassWatchlistScreen(
    isWideLayout: Boolean,
    contentBottomPadding: Dp,
    onLibraryPosterClick: ((LibraryItem) -> Unit)? = null,
    onLibraryPosterLongClick: ((LibraryItem, LibrarySection) -> Unit)? = null,
    onDownloadsClick: () -> Unit = {},
    onCalendarClick: () -> Unit = {},
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier,
) {
    val libraryState by LibraryRepository.uiState.collectAsStateWithLifecycle()
    var filterType by rememberSaveable { mutableStateOf("all") }

    LaunchedEffect(Unit) {
        LibraryRepository.ensureLoaded()
    }

    val filteredSections = remember(libraryState.sections, filterType) {
        if (filterType == "all") {
            libraryState.sections.filter { it.items.isNotEmpty() }
        } else {
            libraryState.sections.mapNotNull { section ->
                val items = section.items.filter { it.type.equals(filterType, ignoreCase = true) }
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
        item(key = "watchlist_header") {
            Column(
                modifier = Modifier.padding(horizontal = AetherGlassSpacing.Lg),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Watchlist",
                    style = if (isWideLayout) AetherGlassTypography.HeroTitle else AetherGlassTypography.HeroTitleCompact,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("all" to "All", "movie" to "Movies", "series" to "TV Shows").forEach { (id, label) ->
                        val active = filterType == id
                        Text(
                            text = label,
                            color = if (active) AetherGlassColors.BackgroundBase else AetherGlassColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(AetherGlassRadius.Pill))
                                .background(if (active) AetherGlassColors.TextPrimary else Color(0x20FFFFFF))
                                .clickable { filterType = id }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AetherGlassButton(
                        label = "Downloads",
                        icon = Icons.Rounded.Download,
                        hazeState = hazeState,
                        onClick = onDownloadsClick,
                    )
                    AetherGlassButton(
                        label = "Calendar",
                        icon = Icons.Rounded.CalendarMonth,
                        hazeState = hazeState,
                        onClick = onCalendarClick,
                    )
                }
            }
        }

        if (filteredSections.isEmpty()) {
            item(key = "watchlist_empty") {
                AetherGlassEmptyState(
                    icon = Icons.Rounded.Bookmark,
                    title = "Your Watchlist is empty",
                    message = "Movies and series you save in either Aether Glass or Default appear here automatically.",
                )
            }
        } else {
            items(items = filteredSections, key = { it.type }) { section ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AetherGlassSectionHeader(
                        title = section.displayTitle,
                        subtitle = "${section.items.size} saved",
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = AetherGlassSpacing.Lg),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            items = section.items.distinctBy { "${it.type}:${it.id}" },
                            key = { "${section.type}:${it.type}:${it.id}" },
                        ) { item ->
                            AetherGlassMovieCard(
                                item = item.toMetaPreview(),
                                cardWidth = if (isWideLayout) 152.dp else 128.dp,
                                onClick = { onLibraryPosterClick?.invoke(item) },
                                onLongClick = { onLibraryPosterLongClick?.invoke(item, section) },
                            )
                        }
                    }
                }
            }
        }
    }
}
