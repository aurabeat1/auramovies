package com.auramovies.app.features.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import com.auramovies.app.core.ui.AuramoviesToastController
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import auramovies.composeapp.generated.resources.Res
import auramovies.composeapp.generated.resources.external_player_failed
import org.jetbrains.compose.resources.getString

@Composable
actual fun rememberExternalPlayerLauncher(
    onResult: (ExternalPlaybackResult?) -> Unit,
): (ExternalPlayerIntentResult.Success) -> Boolean {
    val scope = rememberCoroutineScope()
    val currentResult by rememberUpdatedState(onResult)
    return { intentResult ->
        val process = launchExternalPlayer(intentResult.intent) { result ->
            if (scope.isActive) {
                currentResult(result)
            } else if (result != null) {
                recordExternalPlaybackProgress(result, null)
            }
        }
        process?.onExit()?.thenAccept { finished ->
            scope.launch {
                if (finished.exitValue() in 1..4) {
                    AuramoviesToastController.show(getString(Res.string.external_player_failed))
                }
            }
        }
        process != null
    }
}
