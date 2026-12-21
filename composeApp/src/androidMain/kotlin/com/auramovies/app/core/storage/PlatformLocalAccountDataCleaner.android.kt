package com.auramovies.app.core.storage

import android.content.Context

internal actual object PlatformLocalAccountDataCleaner {
    private val preferenceNames = listOf(
        "episode_shuffle",
        "auramovies_addons",
        "auramovies_library",
        "auramovies_library_display_settings",
        "auramovies_home_catalog_settings",
        "auramovies_player_settings",
        "torrent_settings",
        "auramovies_profile_cache",
        "auramovies_avatar_cache",
        "auramovies_profile_pin_cache",
        "auramovies_theme_settings",
        "auramovies_poster_card_style",
        "auramovies_debrid_settings",
        "auramovies_mdblist_settings",
        "auramovies_mdblist_auth",
        "auramovies_mdblist_sync",
        "auramovies_auth",
        "auramovies_trakt_auth",
        "auramovies_simkl_auth",
        "auramovies_simkl_sync",
        "auramovies_trakt_library",
        "auramovies_trakt_settings",
        "auramovies_watched",
        "auramovies_stream_link_cache",
        "auramovies_stream_badge_settings",
        "auramovies_continue_watching_preferences",
        "auramovies_cw_enrichment",
        "auramovies_episode_release_notifications",
        "auramovies_episode_release_notifications_platform",
        "auramovies_calendar",
        "auramovies_watch_progress",
        "auramovies_discover_selection",
        "auramovies_collection_mobile_settings",
        "auramovies_collections",
        "auramovies_plugins",
        "auramovies_member_access",
    )

    private var appContext: Context? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    actual fun wipe() {
        val context = appContext ?: return
        preferenceNames.forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }
        context.filesDir.resolve("auramovies_plugin_scrapers").deleteRecursively()
    }
}
