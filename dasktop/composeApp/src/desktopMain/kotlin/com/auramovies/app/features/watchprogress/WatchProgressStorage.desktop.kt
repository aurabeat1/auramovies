package com.auramovies.app.features.watchprogress

import com.auramovies.app.core.storage.DesktopStorage

internal actual object WatchProgressStorage {
    private val store = DesktopStorage.store("auramovies_watch_progress")

    actual fun loadPayload(profileId: Int): String? =
        store.getString("watch_progress_$profileId")

    actual fun savePayload(profileId: Int, payload: String) {
        store.putString("watch_progress_$profileId", payload)
    }
}
