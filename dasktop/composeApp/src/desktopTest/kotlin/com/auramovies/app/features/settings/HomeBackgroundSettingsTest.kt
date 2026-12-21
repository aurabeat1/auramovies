package com.auramovies.app.features.settings

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.auramovies.app.core.storage.DesktopStorage
import com.auramovies.app.core.storage.ProfileScopedKey
import com.auramovies.app.core.ui.AuramoviesTheme
import com.auramovies.app.core.ui.PosterCardStyleRepository
import com.auramovies.app.features.details.MetaScreenBackgroundMode
import kotlinx.coroutines.runBlocking
import auramovies.composeapp.generated.resources.Res
import auramovies.composeapp.generated.resources.settings_meta_background_mode_cinematic
import auramovies.composeapp.generated.resources.settings_meta_background_mode_dominant
import auramovies.composeapp.generated.resources.settings_meta_background_mode_normal
import org.jetbrains.compose.resources.getString
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeBackgroundSettingsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun heroBackgroundDefaultsToNormalAndRestoresSavedModes() {
        val store = DesktopStorage.store("auramovies_poster_card_style")
        val key = ProfileScopedKey.of("poster_card_style")
        val original = store.getString(key)
        val repository = PosterCardStyleRepository
        val cinematic = runBlocking { getString(Res.string.settings_meta_background_mode_cinematic) }
        val dominant = runBlocking { getString(Res.string.settings_meta_background_mode_dominant) }
        val normal = runBlocking { getString(Res.string.settings_meta_background_mode_normal) }
        var heroEnabled by mutableStateOf(false)
        try {
            store.remove(key)
            repository.onProfileChanged()
            assertEquals(MetaScreenBackgroundMode.Normal, repository.uiState.value.homeBackgroundMode)
            store.putString(key, "{}")
            repository.onProfileChanged()
            compose.setContent {
                AuramoviesTheme {
                    LazyColumn {
                        homescreenSettingsContent(
                            isTablet = true,
                            heroEnabled = heroEnabled,
                            showCatalogType = false,
                            hideUnreleasedContent = false,
                            items = emptyList(),
                        )
                    }
                }
            }
            compose.onNodeWithText(cinematic).assertDoesNotExist()
            compose.runOnIdle { heroEnabled = true }
            compose.onNodeWithText(normal).assertIsSelected()
            for ((label, mode) in listOf(
                dominant to MetaScreenBackgroundMode.DominantColor,
                cinematic to MetaScreenBackgroundMode.Cinematic,
            )) {
                compose.onNodeWithText(label).performClick().assertIsSelected()
                compose.runOnIdle {
                    store.clearInMemory()
                    repository.onProfileChanged()
                    assertEquals(mode, repository.uiState.value.homeBackgroundMode)
                }
            }
        } finally {
            store.putString(key, original)
            repository.onProfileChanged()
        }
    }
}
