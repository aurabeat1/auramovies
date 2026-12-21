package com.auramovies.app.features.watched

import com.auramovies.app.core.storage.DesktopStorage

actual object WatchedStorage {
    private val store = DesktopStorage.store("auramovies_watched")

    actual fun loadPayload(profileId: Int): String? =
        store.getString("watched_$profileId")

    actual fun savePayload(profileId: Int, payload: String) {
        store.putString("watched_$profileId", payload)
    }
}
