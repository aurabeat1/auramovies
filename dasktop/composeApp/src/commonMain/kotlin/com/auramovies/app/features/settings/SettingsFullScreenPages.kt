package com.auramovies.app.features.settings

import com.auramovies.app.core.build.AppFeaturePolicy
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auramovies.app.core.ui.AuramoviesScreen
import com.auramovies.app.core.ui.AuramoviesScreenHeader
import com.auramovies.app.features.addons.AddonRepository
import com.auramovies.app.features.addons.rememberAddonListRows
import com.auramovies.app.features.addons.enabledAddons
import com.auramovies.app.features.addons.firstEnabledManifestError
import com.auramovies.app.features.addons.hasPendingEnabledManifests
import com.auramovies.app.features.addons.isWaitingForFirstEnabledManifest
import com.auramovies.app.features.collection.CollectionRepository
import com.auramovies.app.features.details.MetaScreenSettingsRepository
import com.auramovies.app.features.plugins.PluginRepository
import com.auramovies.app.features.home.HomeCatalogSettingsRepository
import com.auramovies.app.features.home.buildAddonCatalogRefreshSignature
import com.auramovies.app.features.watchprogress.ContinueWatchingPreferencesRepository
import auramovies.composeapp.generated.resources.Res
import auramovies.composeapp.generated.resources.compose_settings_page_account
import auramovies.composeapp.generated.resources.compose_settings_page_addons
import auramovies.composeapp.generated.resources.compose_settings_page_catalogs
import auramovies.composeapp.generated.resources.compose_settings_page_continue_watching
import auramovies.composeapp.generated.resources.compose_settings_page_homescreen
import auramovies.composeapp.generated.resources.compose_settings_page_meta_screen
import auramovies.composeapp.generated.resources.compose_settings_page_plugins
import org.jetbrains.compose.resources.stringResource

@Composable
fun HomescreenSettingsScreen(
    onBack: () -> Unit,
) {
    SyncHomeCatalogSettings()
    val homescreenSettingsUiState by HomeCatalogSettingsRepository.uiState.collectAsStateWithLifecycle()

    AuramoviesScreen(
        modifier = Modifier.fillMaxSize(),
    ) {
        stickyHeader {
            AuramoviesScreenHeader(
                title = stringResource(Res.string.compose_settings_page_homescreen),
                onBack = onBack,
            )
        }
        homescreenSettingsContent(
            isTablet = false,
            heroEnabled = homescreenSettingsUiState.heroEnabled,
            showCatalogType = homescreenSettingsUiState.showCatalogType,
            hideUnreleasedContent = homescreenSettingsUiState.hideUnreleasedContent,
            items = homescreenSettingsUiState.items,
        )
    }
}

@Composable
fun CatalogsSettingsScreen(
    onBack: () -> Unit,
) {
    SyncHomeCatalogSettings()
    val addonsUiState by AddonRepository.uiState.collectAsStateWithLifecycle()
    val homescreenSettingsUiState by HomeCatalogSettingsRepository.uiState.collectAsStateWithLifecycle()

    AuramoviesScreen(
        modifier = Modifier.fillMaxSize(),
        onReorder = ::moveSettingsListRow,
    ) {
        stickyHeader {
            AuramoviesScreenHeader(
                title = stringResource(Res.string.compose_settings_page_catalogs),
                onBack = onBack,
            )
        }
        catalogsSettingsContent(
            isTablet = false,
            followAddonsOrder = homescreenSettingsUiState.followAddonsOrder,
            items = homescreenSettingsUiState.items,
            isCatalogLoading = addonsUiState.addons.hasPendingEnabledManifests(),
            catalogErrorMessage = addonsUiState.addons.firstEnabledManifestError(),
        )
    }
}

@Composable
private fun SyncHomeCatalogSettings() {
    val addonsUiState by AddonRepository.uiState.collectAsStateWithLifecycle()
    val homescreenCatalogRefreshKey = remember(addonsUiState.addons) {
        buildAddonCatalogRefreshSignature(addonsUiState.addons)
    }
    remember { HomeCatalogSettingsRepository.snapshot() }
    val collections by CollectionRepository.collections.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        AddonRepository.initialize()
        CollectionRepository.initialize()
    }

    LaunchedEffect(homescreenCatalogRefreshKey) {
        val enabledAddons = addonsUiState.addons.enabledAddons()
        if (!enabledAddons.isWaitingForFirstEnabledManifest()) {
            HomeCatalogSettingsRepository.syncCatalogs(enabledAddons)
        }
    }

    LaunchedEffect(collections) {
        HomeCatalogSettingsRepository.syncCollections(collections)
    }
}

@Composable
fun MetaScreenSettingsScreen(
    onBack: () -> Unit,
) {
    val metaScreenSettingsUiState by remember {
        MetaScreenSettingsRepository.ensureLoaded()
        MetaScreenSettingsRepository.uiState
    }.collectAsStateWithLifecycle()

    AuramoviesScreen(
        modifier = Modifier.fillMaxSize(),
    ) {
        stickyHeader {
            AuramoviesScreenHeader(
                title = stringResource(Res.string.compose_settings_page_meta_screen),
                onBack = onBack,
            )
        }
        metaScreenSettingsContent(
            isTablet = false,
            uiState = metaScreenSettingsUiState,
        )
    }
}

@Composable
fun ContinueWatchingSettingsScreen(
    onBack: () -> Unit,
) {
    val continueWatchingPreferencesUiState by remember {
        ContinueWatchingPreferencesRepository.ensureLoaded()
        ContinueWatchingPreferencesRepository.uiState
    }.collectAsStateWithLifecycle()

    AuramoviesScreen(
        modifier = Modifier.fillMaxSize(),
    ) {
        stickyHeader {
            AuramoviesScreenHeader(
                title = stringResource(Res.string.compose_settings_page_continue_watching),
                onBack = onBack,
            )
        }
        continueWatchingSettingsContent(
            isTablet = false,
            isVisible = continueWatchingPreferencesUiState.isVisible,
            style = continueWatchingPreferencesUiState.style,
            upNextFromFurthestEpisode = continueWatchingPreferencesUiState.upNextFromFurthestEpisode,
            useEpisodeThumbnails = continueWatchingPreferencesUiState.useEpisodeThumbnails,
            showUnairedNextUp = continueWatchingPreferencesUiState.showUnairedNextUp,
            showPremieresInCw = continueWatchingPreferencesUiState.showPremieresInCw,
            blurNextUp = continueWatchingPreferencesUiState.blurNextUp,
            showResumePromptOnLaunch = continueWatchingPreferencesUiState.showResumePromptOnLaunch,
            sortMode = continueWatchingPreferencesUiState.sortMode,
            clickAction = continueWatchingPreferencesUiState.clickAction,
        )
    }
}

@Composable
fun AddonsSettingsScreen(
    onBack: () -> Unit,
) {
    val addonListRows = rememberAddonListRows()

    AuramoviesScreen(
        modifier = Modifier.fillMaxSize(),
        onReorder = ::moveSettingsListRow,
    ) {
        stickyHeader {
            AuramoviesScreenHeader(
                title = stringResource(Res.string.compose_settings_page_addons),
                onBack = onBack,
            )
        }
        addonsSettingsContent(addonListRows)
    }
}

@Composable
fun PluginsSettingsScreen(
    onBack: () -> Unit,
) {
    if (!AppFeaturePolicy.pluginsEnabled) {
        AddonsSettingsScreen(onBack = onBack)
        return
    }

    LaunchedEffect(Unit) {
        PluginRepository.initialize()
    }

    AuramoviesScreen(
        modifier = Modifier.fillMaxSize(),
    ) {
        stickyHeader {
            AuramoviesScreenHeader(
                title = stringResource(Res.string.compose_settings_page_plugins),
                onBack = onBack,
            )
        }
        pluginsSettingsContent()
    }
}

@Composable
fun AccountSettingsScreen(
    onBack: () -> Unit,
) {
    AuramoviesScreen(
        modifier = Modifier.fillMaxSize(),
    ) {
        stickyHeader {
            AuramoviesScreenHeader(
                title = stringResource(Res.string.compose_settings_page_account),
                onBack = onBack,
            )
        }
        accountSettingsContent(
            isTablet = false,
        )
    }
}
