package com.auramovies.app

import androidx.compose.runtime.Composable
import com.auramovies.app.features.calendar.CalendarScreen
import com.auramovies.app.navigation.CalendarRoute
import com.auramovies.app.navigation.DetailRoute
import com.auramovies.app.navigation.AuramoviesNavigator

@Composable
internal fun CalendarDestination(
    route: CalendarRoute,
    navController: AuramoviesNavigator,
) {
    val onBack = rememberGuardedPopBackStack(navController, route)
    CalendarScreen(
        onBack = onBack,
        onOpenSeries = { entry ->
            navController.navigate(DetailRoute(type = entry.contentType, id = entry.contentId, title = entry.name))
        },
    )
}
