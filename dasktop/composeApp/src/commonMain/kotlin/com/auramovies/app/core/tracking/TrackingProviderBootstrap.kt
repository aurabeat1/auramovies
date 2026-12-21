package com.auramovies.app.core.tracking

import com.auramovies.app.features.simkl.SimklAuthRepository
import com.auramovies.app.features.simkl.SimklMutationRepository
import com.auramovies.app.features.simkl.SimklLibraryRepository
import com.auramovies.app.features.simkl.SimklProgressRepository
import com.auramovies.app.features.simkl.SimklRatings
import com.auramovies.app.features.simkl.SimklTrackingLibraryProvider
import com.auramovies.app.features.simkl.SimklTrackingProgressProvider
import com.auramovies.app.features.simkl.SimklWatchedSyncAdapter
import com.auramovies.app.features.simkl.SimklSyncRepository
import com.auramovies.app.features.tracking.TrackingProviderRegistry
import com.auramovies.app.features.mdblist.MdbListTracker
import com.auramovies.app.features.trakt.TraktAuthRepository
import com.auramovies.app.features.trakt.TraktScrobbleRepository
import com.auramovies.app.features.trakt.TraktTrackingLibraryProvider
import com.auramovies.app.features.trakt.TraktTrackingProgressProvider
import com.auramovies.app.features.watching.sync.TraktWatchedSyncAdapter

fun ensureTrackingProvidersRegistered() {
    MdbListTracker.register()
    TraktAuthRepository.descriptor
    TraktScrobbleRepository.ensureRegistered()
    SimklAuthRepository.descriptor
    SimklSyncRepository.state
    SimklLibraryRepository.uiState
    SimklProgressRepository.uiState
    SimklMutationRepository.ensureRegistered()
    TrackingProviderRegistry.registerLibraryProvider(TraktTrackingLibraryProvider)
    TrackingProviderRegistry.registerLibraryProvider(SimklTrackingLibraryProvider)
    TrackingProviderRegistry.registerWatchedProvider(TraktWatchedSyncAdapter)
    TrackingProviderRegistry.registerWatchedProvider(SimklWatchedSyncAdapter)
    TrackingProviderRegistry.registerProgressProvider(TraktTrackingProgressProvider)
    TrackingProviderRegistry.registerProgressProvider(SimklTrackingProgressProvider)
    TrackingProviderRegistry.registerRatingProvider(SimklRatings)
}
