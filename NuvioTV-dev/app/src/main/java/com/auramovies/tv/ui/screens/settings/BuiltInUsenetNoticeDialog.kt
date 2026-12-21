package com.auramovies.tv.ui.screens.settings

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.auramovies.tv.R
import com.auramovies.tv.ui.components.AuramoviesDialog
import com.auramovies.tv.ui.theme.AuramoviesTheme
import kotlinx.coroutines.launch

/** Shown before built-in Usenet is first turned on in a profile: where it connects, and what that means. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun BuiltInUsenetNoticeDialog(onTurnOn: () -> Unit, onDismiss: () -> Unit) {
    // At its own width (the platform default is narrower) the notice fits a TV screen. With a large system text size
    // it can still be taller than the dialog: it then scrolls in its own area, so the buttons always stay on screen.
    AuramoviesDialog(title = stringResource(R.string.usenet_builtin_addon_title), onDismiss = onDismiss,
        usePlatformDefaultWidth = false) {
        val scroll = rememberScrollState()
        val scope = rememberCoroutineScope()
        // The focus stays on the buttons, which sit in one row: up and down scroll the notice while there is more
        // to read. A focusable notice would open scrolled away from its start (TV scrolls a focused item to a pivot).
        Column(Modifier.weight(1f, fill = false).onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val step = scroll.viewportSize * 0.6f
            val delta = when (event.key) {
                Key.DirectionDown -> if (scroll.canScrollForward) step else return@onPreviewKeyEvent false
                Key.DirectionUp -> if (scroll.canScrollBackward) -step else return@onPreviewKeyEvent false
                else -> return@onPreviewKeyEvent false
            }
            scope.launch { scroll.animateScrollBy(delta) }
            true
        }, verticalArrangement = Arrangement.spacedBy(AuramoviesTheme.spacing.lg)) {
            Text(text = stringResource(R.string.usenet_notice_body), style = MaterialTheme.typography.bodyMedium,
                color = AuramoviesTheme.colors.TextSecondary, modifier = Modifier.weight(1f, fill = false).verticalScroll(scroll))
            SettingsDialogActionRow {
                SettingsDialogActionButton(text = stringResource(R.string.action_cancel), onClick = onDismiss)
                SettingsDialogActionButton(text = stringResource(R.string.usenet_notice_turn_on), primary = true, onClick = onTurnOn)
            }
        }
    }
}
