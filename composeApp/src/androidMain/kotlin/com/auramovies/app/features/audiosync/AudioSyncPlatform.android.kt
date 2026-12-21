package com.auramovies.app.features.audiosync

import com.auramovies.app.features.player.PlayerSettingsStorage

internal actual fun ensureAudioSyncInitialized() {
    PlayerSettingsStorage.applicationContext()?.let(AudioSyncFallback::initialize)
}
