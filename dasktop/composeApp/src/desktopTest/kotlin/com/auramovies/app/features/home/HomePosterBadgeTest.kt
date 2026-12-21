package com.auramovies.app.features.home

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.auramovies.app.core.ui.LocalPosterCardStyleUiState
import com.auramovies.app.core.ui.AuramoviesTheme
import com.auramovies.app.core.ui.PosterCardStyleUiState
import com.auramovies.app.features.home.components.HomePosterCard
import com.auramovies.app.features.library.LibraryMembershipLookup
import com.auramovies.app.features.library.LocalLibraryMembershipLookup
import kotlinx.coroutines.runBlocking
import auramovies.composeapp.generated.resources.Res
import auramovies.composeapp.generated.resources.cd_in_library
import auramovies.composeapp.generated.resources.episodes_cd_watched
import org.jetbrains.compose.resources.getString
import org.junit.Rule
import kotlin.test.Test

class HomePosterBadgeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun watchedTakesPriorityAndLibraryRowsCanHideMembership() {
        val item = MetaPreview(id = "movie-1", type = "movie", name = "Movie")
        val lookup = LibraryMembershipLookup { id, type -> id == item.id && type == item.type }
        var watched by mutableStateOf(false)
        var membershipOverride by mutableStateOf<Boolean?>(null)
        compose.setContent {
            AuramoviesTheme {
                CompositionLocalProvider(
                    LocalPosterCardStyleUiState provides PosterCardStyleUiState(),
                    LocalLibraryMembershipLookup provides lookup,
                ) {
                    HomePosterCard(item = item, isWatched = watched, isInLibrary = membershipOverride)
                }
            }
        }

        val libraryBadge = compose.onNodeWithContentDescription(runBlocking { getString(Res.string.cd_in_library) })
        val watchedBadge = compose.onNodeWithContentDescription(runBlocking { getString(Res.string.episodes_cd_watched) })
        libraryBadge.assertIsDisplayed()
        watchedBadge.assertDoesNotExist()

        compose.runOnIdle { watched = true }
        watchedBadge.assertIsDisplayed()
        libraryBadge.assertDoesNotExist()

        compose.runOnIdle {
            watched = false
            membershipOverride = false
        }
        watchedBadge.assertDoesNotExist()
        libraryBadge.assertDoesNotExist()
    }
}
