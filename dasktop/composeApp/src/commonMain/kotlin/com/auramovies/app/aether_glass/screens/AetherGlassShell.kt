package com.auramovies.app.aether_glass.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.auramovies.app.AppScreenTab
import com.auramovies.app.AppTabActions
import com.auramovies.app.aether_glass.components.AetherGlassAtmosphericBackdrop
import com.auramovies.app.aether_glass.components.AetherGlassBottomBar
import com.auramovies.app.aether_glass.components.AetherGlassNavDestination
import com.auramovies.app.aether_glass.components.AetherGlassSidebar
import com.auramovies.app.core.ui.PlatformBackHandler
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * Dual-interface Aether Glass root shell.
 *
 * Uses the exact same repositories, navigation actions, and playback pipeline
 * as the original Default interface, so switching interfaces preserves all
 * user state, watchlist entries, plugins, and playback history.
 */
@Composable
internal fun AetherGlassShell(
    selectedTab: AppScreenTab,
    rootRouteActive: Boolean,
    useTabletFloatingTabBar: Boolean,
    actions: AppTabActions,
    onBack: () -> Unit,
    onTabSelected: (AppScreenTab) -> Unit,
    onInitialHomeContentRendered: () -> Unit,
) {
    PlatformBackHandler(enabled = rootRouteActive, onBack = onBack)

    var activeDest by rememberSaveable {
        mutableStateOf(
            when (selectedTab) {
                AppScreenTab.Home -> AetherGlassNavDestination.HOME
                AppScreenTab.Search -> AetherGlassNavDestination.SEARCH
                AppScreenTab.Library -> AetherGlassNavDestination.WATCHLIST
                AppScreenTab.Settings -> AetherGlassNavDestination.SETTINGS
            },
        )
    }
    var sidebarExpanded by rememberSaveable { mutableStateOf(true) }
    val hazeState = rememberHazeState()

    val selectDestination: (AetherGlassNavDestination) -> Unit = { dest ->
        activeDest = dest
        when (dest) {
            AetherGlassNavDestination.HOME,
            AetherGlassNavDestination.DISCOVER,
            AetherGlassNavDestination.MOVIES,
            AetherGlassNavDestination.TV_SHOWS,
            -> onTabSelected(AppScreenTab.Home)
            AetherGlassNavDestination.SEARCH -> onTabSelected(AppScreenTab.Search)
            AetherGlassNavDestination.WATCHLIST -> onTabSelected(AppScreenTab.Library)
            AetherGlassNavDestination.PLUGINS,
            AetherGlassNavDestination.SETTINGS,
            -> onTabSelected(AppScreenTab.Settings)
        }
    }

    AetherGlassAtmosphericBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideLayout = useTabletFloatingTabBar || maxWidth >= 768.dp
            val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val contentBottomPadding = if (isWideLayout) bottomInset + 16.dp else bottomInset + 84.dp

            if (isWideLayout) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topInset),
                ) {
                    AetherGlassSidebar(
                        selected = activeDest,
                        expanded = sidebarExpanded,
                        onToggleExpanded = { sidebarExpanded = !sidebarExpanded },
                        onSelect = selectDestination,
                        hazeState = hazeState,
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .hazeSource(state = hazeState),
                    ) {
                        AetherGlassDestinationContent(
                            destination = activeDest,
                            isWideLayout = true,
                            contentBottomPadding = contentBottomPadding,
                            actions = actions,
                            hazeState = hazeState,
                            onInitialHomeContentRendered = onInitialHomeContentRendered,
                        )
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topInset)
                            .hazeSource(state = hazeState),
                    ) {
                        AetherGlassDestinationContent(
                            destination = activeDest,
                            isWideLayout = false,
                            contentBottomPadding = contentBottomPadding,
                            actions = actions,
                            hazeState = hazeState,
                            onInitialHomeContentRendered = onInitialHomeContentRendered,
                        )
                    }
                    AetherGlassBottomBar(
                        selected = activeDest,
                        onSelect = selectDestination,
                        hazeState = hazeState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = bottomInset),
                    )
                }
            }
        }
    }
}

@Composable
private fun AetherGlassDestinationContent(
    destination: AetherGlassNavDestination,
    isWideLayout: Boolean,
    contentBottomPadding: androidx.compose.ui.unit.Dp,
    actions: AppTabActions,
    hazeState: dev.chrisbanes.haze.HazeState,
    onInitialHomeContentRendered: () -> Unit,
) {
    when (destination) {
        AetherGlassNavDestination.HOME -> AetherGlassHomeScreen(
            isWideLayout = isWideLayout,
            contentBottomPadding = contentBottomPadding,
            onPosterClick = actions.onPosterClick,
            onPosterLongClick = actions.onPosterLongClick,
            onCatalogClick = actions.onCatalogClick,
            onInitialContentRendered = onInitialHomeContentRendered,
            hazeState = hazeState,
        )
        AetherGlassNavDestination.DISCOVER -> AetherGlassHomeScreen(
            isWideLayout = isWideLayout,
            contentBottomPadding = contentBottomPadding,
            pageTitle = "Discover",
            onPosterClick = actions.onPosterClick,
            onPosterLongClick = actions.onPosterLongClick,
            onCatalogClick = actions.onCatalogClick,
            onInitialContentRendered = onInitialHomeContentRendered,
            hazeState = hazeState,
        )
        AetherGlassNavDestination.MOVIES -> AetherGlassHomeScreen(
            isWideLayout = isWideLayout,
            contentBottomPadding = contentBottomPadding,
            filterType = "movie",
            pageTitle = "Movies",
            onPosterClick = actions.onPosterClick,
            onPosterLongClick = actions.onPosterLongClick,
            onCatalogClick = actions.onCatalogClick,
            onInitialContentRendered = onInitialHomeContentRendered,
            hazeState = hazeState,
        )
        AetherGlassNavDestination.TV_SHOWS -> AetherGlassHomeScreen(
            isWideLayout = isWideLayout,
            contentBottomPadding = contentBottomPadding,
            filterType = "series",
            pageTitle = "TV Shows",
            onPosterClick = actions.onPosterClick,
            onPosterLongClick = actions.onPosterLongClick,
            onCatalogClick = actions.onCatalogClick,
            onInitialContentRendered = onInitialHomeContentRendered,
            hazeState = hazeState,
        )
        AetherGlassNavDestination.SEARCH -> AetherGlassSearchScreen(
            isWideLayout = isWideLayout,
            contentBottomPadding = contentBottomPadding,
            onPosterClick = actions.onPosterClick,
            onPosterLongClick = actions.onPosterLongClick,
            onCatalogClick = actions.onCatalogClick,
            hazeState = hazeState,
        )
        AetherGlassNavDestination.WATCHLIST -> AetherGlassWatchlistScreen(
            isWideLayout = isWideLayout,
            contentBottomPadding = contentBottomPadding,
            onLibraryPosterClick = actions.onLibraryPosterClick,
            onLibraryPosterLongClick = actions.onLibraryPosterLongClick,
            onDownloadsClick = actions.onDownloadsClick,
            onCalendarClick = actions.onCalendarClick,
            hazeState = hazeState,
        )
        AetherGlassNavDestination.PLUGINS -> AetherGlassPluginsScreen(
            isWideLayout = isWideLayout,
            contentBottomPadding = contentBottomPadding,
            onAddonsClick = actions.onAddonsSettingsClick,
            onPluginsClick = actions.onPluginsSettingsClick,
            hazeState = hazeState,
        )
        AetherGlassNavDestination.SETTINGS -> AetherGlassSettingsScreen(
            isWideLayout = isWideLayout,
            contentBottomPadding = contentBottomPadding,
            onSettingsPageClick = actions.onSettingsPageClick,
            onAddonsClick = actions.onAddonsSettingsClick,
            onPluginsClick = actions.onPluginsSettingsClick,
            onAccountClick = actions.onAccountSettingsClick,
            onHomescreenClick = actions.onHomescreenSettingsClick,
            onCatalogsClick = actions.onCatalogsSettingsClick,
            onMetaScreenClick = actions.onMetaScreenSettingsClick,
            onContinueWatchingClick = actions.onContinueWatchingSettingsClick,
            onCollectionsClick = actions.onCollectionsSettingsClick,
            onLicensesClick = actions.onLicensesAttributionsSettingsClick,
            onSwitchProfile = actions.onSwitchProfile,
            hazeState = hazeState,
        )
    }
}
