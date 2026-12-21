package com.auramovies.app.core.storage

import com.auramovies.app.core.build.AppFeaturePolicy
import com.auramovies.app.core.sync.SyncManager
import com.auramovies.app.core.sync.ProfileSettingsSync
import com.auramovies.app.core.tracking.ensureTrackingProvidersRegistered
import com.auramovies.app.features.addons.AddonRepository
import com.auramovies.app.features.catalog.CatalogRepository
import com.auramovies.app.features.collection.CollectionMobileSettingsRepository
import com.auramovies.app.features.collection.CollectionRepository
import com.auramovies.app.features.details.MetaDetailsRepository
import com.auramovies.app.features.details.MetaScreenSettingsRepository
import com.auramovies.app.features.home.HomeCatalogSettingsRepository
import com.auramovies.app.features.home.HomeRepository
import com.auramovies.app.features.calendar.CalendarRepository
import com.auramovies.app.features.library.LibraryRepository
import com.auramovies.app.features.membership.MemberAccessRepository
import com.auramovies.app.features.library.LibraryDisplaySettingsRepository
import com.auramovies.app.features.notifications.EpisodeReleaseNotificationsRepository
import com.auramovies.app.features.player.PlayerLaunchStore
import com.auramovies.app.features.player.PlayerSettingsRepository
import com.auramovies.app.features.p2p.P2pSettingsRepository
import com.auramovies.app.features.plugins.PluginRepository
import com.auramovies.app.features.player.SubtitleRepository
import com.auramovies.app.features.profiles.ProfileRepository
import com.auramovies.app.features.profiles.MAX_PROFILES
import com.auramovies.app.features.search.SearchRepository
import com.auramovies.app.features.servers.ServerRepository
import com.auramovies.app.features.settings.ThemeSettingsRepository
import com.auramovies.app.features.streams.StreamContextStore
import com.auramovies.app.features.streams.StreamBadgeSettingsRepository
import com.auramovies.app.features.streams.StreamLaunchStore
import com.auramovies.app.features.streams.StreamsRepository
import com.auramovies.app.features.tracking.TrackingProviderRegistry
import com.auramovies.app.features.tracking.TrackingSettingsRepository
import com.auramovies.app.core.ui.CardDepthStyleRepository
import com.auramovies.app.core.ui.PosterCardStyleRepository
import com.auramovies.app.features.usenet.UsenetRepository
import com.auramovies.app.features.watchprogress.ContinueWatchingPreferencesRepository
import com.auramovies.app.features.watchprogress.ContinueWatchingEnrichmentCache
import com.auramovies.app.features.watchprogress.WatchProgressRepository
import com.auramovies.app.features.watchprogress.WatchProgressSourceCoordinator
import com.auramovies.app.features.watched.WatchedRepository

internal object LocalAccountDataCleaner {
    fun wipe() {
        ensureTrackingProvidersRegistered()
        TrackingProviderRegistry.removeStoredProfiles(1..MAX_PROFILES)
        SyncManager.cancelAccountSync()
        WatchProgressSourceCoordinator.clearLocalState()
        ProfileSettingsSync.clearAccountState()
        ContinueWatchingEnrichmentCache.clearLocalState()
        WatchProgressRepository.clearLocalState()
        WatchedRepository.clearLocalState()
        LibraryRepository.runAccountStorageWipe {
            wipePlatformStorage()
        }

        ProfileRepository.clearInMemory()
        MemberAccessRepository.clearLocalState()
        AddonRepository.clearLocalState()
        ServerRepository.clearLocalState()
        if (AppFeaturePolicy.pluginsEnabled) {
            PluginRepository.clearLocalState()
        }
        HomeRepository.clear()
        HomeCatalogSettingsRepository.clearLocalState()
        MetaScreenSettingsRepository.clearLocalState()
        com.auramovies.app.features.shuffle.EpisodeShuffleRepository.clearLocalState()
        LibraryRepository.clearLocalState()
        LibraryDisplaySettingsRepository.clearLocalState()
        ContinueWatchingPreferencesRepository.clearLocalState()
        EpisodeReleaseNotificationsRepository.clearLocalState()
        CalendarRepository.clearLocalState()
        CollectionMobileSettingsRepository.clearLocalState()
        CollectionRepository.clearLocalState()
        ThemeSettingsRepository.clearLocalState()
        PosterCardStyleRepository.clearLocalState()
        CardDepthStyleRepository.clearLocalState()
        TrackingProviderRegistry.clearLocalState()
        TrackingSettingsRepository.clearLocalState()
        PlayerSettingsRepository.clearLocalState()
        StreamBadgeSettingsRepository.clearLocalState()
        P2pSettingsRepository.clearLocalState()
        UsenetRepository.clearLocalState()
        CatalogRepository.clear()
        StreamsRepository.clear()
        MetaDetailsRepository.clear()
        SearchRepository.reset()
        SubtitleRepository.clear()
        PlayerLaunchStore.clear()
        StreamLaunchStore.clear()
        StreamContextStore.clear()
    }

    internal fun wipePlatformStorage(wipeStorage: () -> Unit = PlatformLocalAccountDataCleaner::wipe) {
        try {
            wipeStorage()
        } finally {
            ContinueWatchingEnrichmentCache.clearLocalState()
        }
    }
}

internal expect object PlatformLocalAccountDataCleaner {
    fun wipe()
}
