package com.auramovies.app.features.watchprogress

import com.auramovies.app.features.tracking.WatchProgressSource

internal fun projectWatchProgressSourceEntries(
    source: WatchProgressSource,
    auramoviesEntries: Collection<WatchProgressEntry>,
    providerEntries: Collection<WatchProgressEntry>,
): List<WatchProgressEntry> = if (source.providerId == null) {
    auramoviesEntries.toList()
} else {
    providerEntries.toList()
}
