package com.auramovies.app.features.watchprogress

internal expect object WatchProgressClock {
    fun nowEpochMs(): Long
}
