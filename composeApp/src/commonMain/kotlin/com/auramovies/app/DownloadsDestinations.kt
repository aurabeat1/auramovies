package com.auramovies.app

import androidx.compose.runtime.Composable
import com.auramovies.app.features.downloads.DownloadItem
import com.auramovies.app.features.downloads.DownloadsScreen
import com.auramovies.app.navigation.DetailRoute
import com.auramovies.app.navigation.DownloadShowRoute
import com.auramovies.app.navigation.DownloadsRoute
import com.auramovies.app.navigation.AuramoviesNavigator

@Composable
internal fun DownloadsDestination(
    route: DownloadsRoute,
    navController: AuramoviesNavigator,
    useNativeNavigation: Boolean,
    onOpenDownload: (DownloadItem) -> Unit,
) {
    val onBack = rememberGuardedPopBackStack(navController, route)
    DownloadsScreen(
        onBack = onBack,
        onOpenDownload = onOpenDownload,
        onOpenDetails = navController::openDownloadDetails,
        onNavigateToShow = if (useNativeNavigation) {
            { showId, title -> navController.navigate(DownloadShowRoute(showId, title)) }
        } else {
            null
        },
    )
}

@Composable
internal fun DownloadShowDestination(
    route: DownloadShowRoute,
    navController: AuramoviesNavigator,
    onOpenDownload: (DownloadItem) -> Unit,
) {
    val onBack = rememberGuardedPopBackStack(navController, route)
    DownloadsScreen(
        onBack = onBack,
        onOpenDownload = onOpenDownload,
        onOpenDetails = navController::openDownloadDetails,
        initialShowId = route.showId,
        onBackFromShow = onBack,
    )
}

private fun AuramoviesNavigator.openDownloadDetails(item: DownloadItem) {
    navigate(
        DetailRoute(
            type = item.parentMetaType,
            id = item.parentMetaId,
            title = item.title,
        ),
    )
}
