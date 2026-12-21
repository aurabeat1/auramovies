package com.auramovies.app.features.downloads

internal expect object DownloadsClock {
    fun nowEpochMs(): Long
}
