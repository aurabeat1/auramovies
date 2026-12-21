package com.auramovies.app.features.downloads

import android.content.Context
import android.content.SharedPreferences
import com.auramovies.app.core.storage.ProfileScopedKey

internal actual object DownloadsStorage {
    private const val preferencesName = "auramovies_downloads"
    private const val payloadKey = "downloads_payload"

    private var preferences: SharedPreferences? = null

    fun initialize(context: Context) {
        preferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
    }

    actual fun loadPayload(): String? =
        preferences?.getString(ProfileScopedKey.of(payloadKey), null)

    actual fun savePayload(payload: String) {
        preferences
            ?.edit()
            ?.putString(ProfileScopedKey.of(payloadKey), payload)
            ?.apply()
    }
}
