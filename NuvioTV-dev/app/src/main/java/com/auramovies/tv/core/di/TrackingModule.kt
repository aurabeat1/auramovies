package com.auramovies.tv.core.di

import com.auramovies.tv.data.simkl.AndroidSimklAuthStorage
import com.auramovies.tv.data.simkl.AndroidSimklSyncStorage
import com.auramovies.tv.data.simkl.SimklAuthStorage
import com.auramovies.tv.data.simkl.SimklApiSyncRemote
import com.auramovies.tv.data.simkl.SimklSyncRemote
import com.auramovies.tv.data.simkl.SimklSyncStorage
import com.auramovies.tv.core.tracking.TrackingLibraryProvider
import com.auramovies.tv.core.tracking.TrackingProvider
import com.auramovies.tv.data.local.AndroidTraktLibraryStorage
import com.auramovies.tv.data.local.TraktLibraryStorage
import com.auramovies.tv.data.trakt.AndroidTraktSyncStorage
import com.auramovies.tv.data.trakt.TraktApiSyncRemote
import com.auramovies.tv.data.trakt.TraktRatings
import com.auramovies.tv.data.trakt.TraktSyncRemote
import com.auramovies.tv.data.trakt.TraktSyncStorage
import com.auramovies.tv.data.repository.AndroidTraktEpisodeMappingStorage
import com.auramovies.tv.data.repository.TraktEpisodeMappingStorage
import com.auramovies.tv.data.repository.TraktTrackingLibraryProvider
import com.auramovies.tv.data.repository.TraktTrackingProvider
import com.auramovies.tv.data.simkl.SimklLibraryService
import com.auramovies.tv.core.tracking.TrackingHistoryWriter
import com.auramovies.tv.core.tracking.TrackingProgressProvider
import com.auramovies.tv.core.tracking.TrackingRatingProvider
import com.auramovies.tv.data.repository.TraktTrackingHistoryWriter
import com.auramovies.tv.data.repository.TraktTrackingProgressProvider
import com.auramovies.tv.data.simkl.SimklTrackingHistoryWriter
import com.auramovies.tv.data.simkl.SimklTrackingProgressProvider
import com.auramovies.tv.data.simkl.SimklTrackingProvider
import com.auramovies.tv.core.profile.ProfileScopedCredentialStore
import com.auramovies.tv.data.mdblist.MdbListTrackingHistoryWriter
import com.auramovies.tv.data.mdblist.MdbListTrackingProgressProvider
import com.auramovies.tv.data.mdblist.MdbListTrackingProvider
import com.auramovies.tv.data.mdblist.MdbListUserRatings
import com.auramovies.tv.data.simkl.SimklRatings
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class TrackingModule {
    @Binds
    @IntoSet
    abstract fun bindMdbListLibrary(provider: com.auramovies.tv.data.mdblist.MdbListTrackingLibraryProvider): TrackingLibraryProvider

    @Binds
    @IntoSet
    abstract fun bindMdbListProvider(provider: MdbListTrackingProvider): TrackingProvider

    @Binds
    @IntoSet
    abstract fun bindMdbListProgress(provider: MdbListTrackingProgressProvider): TrackingProgressProvider

    @Binds
    @IntoSet
    abstract fun bindMdbListHistory(writer: MdbListTrackingHistoryWriter): TrackingHistoryWriter

    @Binds
    @IntoSet
    abstract fun bindMdbListRatings(provider: MdbListUserRatings): TrackingRatingProvider

    @Binds
    @IntoSet
    abstract fun bindSimklRatings(provider: SimklRatings): TrackingRatingProvider

    @Binds
    @IntoSet
    abstract fun bindTraktRatings(provider: TraktRatings): TrackingRatingProvider

    @Binds
    @Singleton
    abstract fun bindSimklAuthStorage(storage: AndroidSimklAuthStorage): SimklAuthStorage

    @Binds
    @IntoSet
    abstract fun bindSimklProfileScopedCredentialStore(
        storage: AndroidSimklAuthStorage
    ): ProfileScopedCredentialStore

    @Binds
    @Singleton
    abstract fun bindSimklSyncStorage(storage: AndroidSimklSyncStorage): SimklSyncStorage

    @Binds
    @Singleton
    abstract fun bindTraktLibraryStorage(storage: AndroidTraktLibraryStorage): TraktLibraryStorage

    @Binds
    @Singleton
    abstract fun bindTraktSyncStorage(storage: AndroidTraktSyncStorage): TraktSyncStorage

    @Binds
    @Singleton
    abstract fun bindTraktEpisodeMappingStorage(
        storage: AndroidTraktEpisodeMappingStorage
    ): TraktEpisodeMappingStorage

    @Binds
    @Singleton
    abstract fun bindTraktSyncRemote(remote: TraktApiSyncRemote): TraktSyncRemote

    @Binds
    @Singleton
    abstract fun bindSimklSyncRemote(remote: SimklApiSyncRemote): SimklSyncRemote

    @Binds
    @IntoSet
    abstract fun bindTraktTrackingLibraryProvider(
        provider: TraktTrackingLibraryProvider
    ): TrackingLibraryProvider

    @Binds
    @IntoSet
    abstract fun bindSimklTrackingLibraryProvider(
        provider: SimklLibraryService
    ): TrackingLibraryProvider

    @Binds
    @IntoSet
    abstract fun bindTraktTrackingProgressProvider(
        provider: TraktTrackingProgressProvider
    ): TrackingProgressProvider

    @Binds
    @IntoSet
    abstract fun bindSimklTrackingProgressProvider(
        provider: SimklTrackingProgressProvider
    ): TrackingProgressProvider

    @Binds
    @IntoSet
    abstract fun bindTraktTrackingHistoryWriter(
        writer: TraktTrackingHistoryWriter
    ): TrackingHistoryWriter

    @Binds
    @IntoSet
    abstract fun bindSimklTrackingHistoryWriter(
        writer: SimklTrackingHistoryWriter
    ): TrackingHistoryWriter

    @Binds
    @IntoSet
    abstract fun bindTraktTrackingProvider(
        provider: TraktTrackingProvider
    ): TrackingProvider

    @Binds
    @IntoSet
    abstract fun bindSimklTrackingProvider(
        provider: SimklTrackingProvider
    ): TrackingProvider
}
