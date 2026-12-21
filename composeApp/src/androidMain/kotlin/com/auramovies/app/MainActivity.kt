package com.auramovies.app

import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import com.auramovies.app.features.audiosync.AudioSyncFallback
import com.auramovies.app.features.autosync.AutoSyncPreferencesAndroid
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.auramovies.app.core.auth.AuthStorage
import com.auramovies.app.core.diagnostics.SentryInitializer
import com.auramovies.app.core.deeplink.handleAppUrl
import com.auramovies.app.core.storage.PlatformLocalAccountDataCleaner
import com.auramovies.app.core.ui.CardDepthStyleStorage
import com.auramovies.app.core.ui.PosterCardStyleStorage
import com.auramovies.app.core.poster.CustomPosterUrlStorage
import com.auramovies.app.features.addons.AddonHttpClientProvider
import com.auramovies.app.features.addons.AddonStorage
import com.auramovies.app.features.collection.CollectionMobileSettingsStorage
import com.auramovies.app.features.collection.CollectionStorage
import com.auramovies.app.features.debrid.DebridSettingsStorage
import com.auramovies.app.features.downloads.DownloadsLiveStatusPlatform
import com.auramovies.app.features.downloads.DownloadsPlatformDownloader
import com.auramovies.app.features.downloads.DownloadsStorage
import com.auramovies.app.features.details.MetaScreenSettingsStorage
import com.auramovies.app.features.home.HomeCatalogSettingsStorage
import com.auramovies.app.features.library.LibraryDisplaySettingsStorage
import com.auramovies.app.features.library.LibraryStorage
import com.auramovies.app.features.membership.MemberAssetStorage
import com.auramovies.app.features.notifications.EpisodeReleaseNotificationPlatform
import com.auramovies.app.features.notifications.EpisodeReleaseNotificationsStorage
import com.auramovies.app.features.p2p.P2pSettingsStorage
import com.auramovies.app.features.p2p.P2pStreamingEngine
import com.auramovies.app.features.player.ExternalPlayerPlatform
import com.auramovies.app.features.player.PlayerPictureInPictureManager
import com.auramovies.app.features.player.PlayerSettingsStorage
import com.auramovies.app.features.player.PlayerTrackPreferenceStorage
import com.auramovies.app.features.player.PipRemoteActionReceiver
import com.auramovies.app.features.player.SubtitleFileCache
import com.auramovies.app.features.plugins.PluginStorage
import com.auramovies.app.features.profiles.AvatarStorage
import com.auramovies.app.features.profiles.ProfilePinCacheStorage
import com.auramovies.app.features.profiles.ProfileStorage
import com.auramovies.app.features.calendar.CalendarStorage
import com.auramovies.app.features.details.SeasonViewModeStorage
import com.auramovies.app.features.mdblist.MdbListSettingsStorage
import com.auramovies.app.features.mdblist.PlatformMdbListAuthPersistence
import com.auramovies.app.features.mdblist.PlatformMdbListSyncStorage
import com.auramovies.app.features.shuffle.EpisodeShuffleStorage
import com.auramovies.app.features.search.DiscoverSelectionStorage
import com.auramovies.app.features.search.SearchHistoryStorage
import com.auramovies.app.features.settings.AppIconOption
import com.auramovies.app.features.settings.AppIconPlatform
import com.auramovies.app.features.settings.SentrySettingsStorage
import com.auramovies.app.features.settings.ThemeSettingsStorage
import com.auramovies.app.features.simkl.SimklAuthStorage
import com.auramovies.app.features.simkl.SimklSyncStorage
import com.auramovies.app.features.servers.ServerStorage
import com.auramovies.app.features.streams.BingeGroupCacheStorage
import com.auramovies.app.features.streams.StreamBadgeSettingsStorage
import com.auramovies.app.features.streams.StreamLinkCacheStorage
import com.auramovies.app.features.tmdb.TmdbSettingsStorage
import com.auramovies.app.features.trakt.*
import com.auramovies.app.features.updater.AndroidAppUpdaterPlatform
import com.auramovies.app.features.usenet.UsenetPlatform
import com.auramovies.app.features.watched.WatchedStorage
import com.auramovies.app.features.watchprogress.ContinueWatchingEnrichmentStorage
import com.auramovies.app.features.watchprogress.ContinueWatchingPreferencesStorage
import com.auramovies.app.features.watchprogress.ResumePromptStorage
import com.auramovies.app.features.watchprogress.WatchProgressStorage
import com.auramovies.app.core.sync.SyncClientIdentityStorage

open class MainActivity : AppCompatActivity() {

    /**
     * Returns true if running on a TV device (Android TV, Fire TV, or Android TV box).
     */
    private val isTvDevice: Boolean
        get() {
            return run {
                val uiMode = resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
                if (uiMode == Configuration.UI_MODE_TYPE_TELEVISION) return@run true

                // Fallback: check if package manager reports TV as feature
                try {
                    val packageManager = packageManager
                    packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK) ||
                        packageManager.hasSystemFeature("android.hardware.tv.typedef")
                } catch (e: Exception) {
                    false
                }
            }
        }

    private var pipRemoteActionReceiver: PipRemoteActionReceiver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(scrim = android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(
                scrim = 0xFF020404.toInt(),
            ),
        )

        // Initialize storage
        ThemeSettingsStorage.initialize(applicationContext)
        AppIconPlatform.initialize(applicationContext)
        SentrySettingsStorage.initialize(applicationContext)
        SentryInitializer.start(application)

        super.onCreate(savedInstanceState)

        AutoSyncPreferencesAndroid.initialize(applicationContext)
        AudioSyncFallback.initialize(applicationContext)
        window.setBackgroundDrawableResource(R.color.auramovies_background)

        pipRemoteActionReceiver = PipRemoteActionReceiver.register(this)
        SyncClientIdentityStorage.initialize(applicationContext)
        AddonHttpClientProvider.initialize(applicationContext)
        AddonStorage.initialize(applicationContext)
        AuthStorage.initialize(applicationContext)
        LibraryStorage.initialize(applicationContext)
        WatchedStorage.initialize(applicationContext)
        MetaScreenSettingsStorage.initialize(applicationContext)
        EpisodeShuffleStorage.initialize(applicationContext)
        HomeCatalogSettingsStorage.initialize(applicationContext)
        PlayerSettingsStorage.initialize(applicationContext)
        PlayerTrackPreferenceStorage.initialize(applicationContext)
        P2pSettingsStorage.initialize(applicationContext)
        P2pStreamingEngine.initialize(applicationContext)
        UsenetPlatform.initialize(applicationContext)
        ExternalPlayerPlatform.initialize(applicationContext)
        SubtitleFileCache.initialize(applicationContext)
        ProfileStorage.initialize(applicationContext)
        AvatarStorage.initialize(applicationContext)
        ProfilePinCacheStorage.initialize(applicationContext)
        MemberAssetStorage.initialize(applicationContext)
        DiscoverSelectionStorage.initialize(applicationContext)
        SearchHistoryStorage.initialize(applicationContext)
        SeasonViewModeStorage.initialize(applicationContext)
        PosterCardStyleStorage.initialize(applicationContext)
        CustomPosterUrlStorage.initialize(applicationContext)
        CardDepthStyleStorage.initialize(applicationContext)
        DebridSettingsStorage.initialize(applicationContext)
        TmdbSettingsStorage.initialize(applicationContext)
        MdbListSettingsStorage.initialize(applicationContext)
        TraktAuthStorage.initialize(applicationContext)
        TraktCommentsStorage.initialize(applicationContext)
        TraktLibraryStorage.initialize(applicationContext)
        TraktSettingsStorage.initialize(applicationContext)
        PlatformMdbListAuthPersistence.initialize(applicationContext)
        ServerStorage.initialize(applicationContext)
        PlatformMdbListSyncStorage.initialize(applicationContext)
        SimklAuthStorage.initialize(applicationContext)
        SimklSyncStorage.initialize(applicationContext)
        LibraryDisplaySettingsStorage.initialize(applicationContext)
        ContinueWatchingPreferencesStorage.initialize(applicationContext)
        ResumePromptStorage.initialize(applicationContext)
        ContinueWatchingEnrichmentStorage.initialize(applicationContext)
        EpisodeReleaseNotificationsStorage.initialize(applicationContext)
        CalendarStorage.initialize(applicationContext)
        WatchProgressStorage.initialize(applicationContext)
        StreamLinkCacheStorage.initialize(applicationContext)
        StreamBadgeSettingsStorage.initialize(applicationContext)
        BingeGroupCacheStorage.initialize(applicationContext)
        PluginStorage.initialize(applicationContext)
        CollectionMobileSettingsStorage.initialize(applicationContext)
        CollectionStorage.initialize(applicationContext)
        DownloadsStorage.initialize(applicationContext)
        DownloadsPlatformDownloader.initialize(applicationContext)
        DownloadsLiveStatusPlatform.initialize(applicationContext)
        AndroidAppUpdaterPlatform.initialize(applicationContext)
        PlatformLocalAccountDataCleaner.initialize(applicationContext)
        EpisodeReleaseNotificationPlatform.initialize(applicationContext)
        EpisodeReleaseNotificationPlatform.bindActivity(this)

        handleIncomingAppIntent(intent)

        var loadingAnimation = false
        val launchIcon = AppIconOption.fromPlatformName(intent?.component?.className?.substringAfterLast('.'))
        splashScreen.setKeepOnScreenCondition { loadingAnimation }
        splashScreen.setOnExitAnimationListener { it.remove() }

        setContent {
            CompositionLocalProvider(
                LocalLaunchAnimationLoading provides { loadingAnimation = it },
                LocalLaunchIcon provides launchIcon,
            ) {
                if (isTvDevice) {
                    TVApp(isTvMode = true)
                } else {
                    App()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingAppIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        PlayerPictureInPictureManager.onUserLeaveHint(this)
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        PlayerPictureInPictureManager.onPictureInPictureModeChanged(this, isInPictureInPictureMode)
    }

    override fun onDestroy() {
        EpisodeReleaseNotificationPlatform.unbindActivity(this)
        val receiver = pipRemoteActionReceiver
        if (receiver != null) {
            runCatching { unregisterReceiver(receiver) }
            pipRemoteActionReceiver = null
        }
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        if (EpisodeReleaseNotificationPlatform.handlePermissionRequestResult(requestCode, grantResults)) {
            return
        }
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
    }

    private fun handleIncomingAppIntent(intent: Intent?) {
        val appUrl = (intent?.dataString ?: intent?.getStringExtra(LinkActivity.EXTRA_LINK))?.trim().orEmpty()
        if (appUrl.isBlank()) return
        handleAppUrl(appUrl)
    }
}
