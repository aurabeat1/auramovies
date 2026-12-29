package com.auramovies.app.core.ui

import coil3.ImageLoader
import coil3.memory.MemoryCache

internal actual fun ImageLoader.Builder.configurePlatformImageLoader(): ImageLoader.Builder =
    memoryCache {
        MemoryCache.Builder()
            .maxSizeBytes(128L * 1024 * 1024)
            .build()
    }

internal actual val platformProvidesImageLoader: Boolean = false