package com.auramovies.app.core.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalPlatformWindowInsets
import androidx.compose.ui.platform.PlatformInsets
import androidx.compose.ui.platform.PlatformWindowInsets
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.auramovies.app.features.player.desktop.DesktopHostOs

internal actual val auramoviesPlatformExtraTopPadding: Dp = 0.dp
internal actual val auramoviesPlatformExtraBottomPadding: Dp = 0.dp
internal actual val auramoviesBottomNavigationExtraVerticalPadding: Dp = 0.dp

@Composable
internal actual fun auramoviesBottomNavigationBarInsets(): WindowInsets = WindowInsets(0.dp)

@Composable
internal actual fun platformPhysicalTopInset(): Dp = 0.dp

@OptIn(InternalComposeUiApi::class)
@Composable
internal fun ProvideDesktopWindowInsets(
    isFullscreen: Boolean,
    content: @Composable () -> Unit,
) {
    if (DesktopHostOs.current != DesktopHostOs.MACOS) {
        content()
        return
    }

    val inheritedInsets = LocalPlatformWindowInsets.current
    val titleBarTop = rememberUpdatedState(with(LocalDensity.current) { if (isFullscreen) 0 else 28.dp.roundToPx() })
    val windowInsets = remember(inheritedInsets) {
        object : PlatformWindowInsets by inheritedInsets {
            override val captionBar = inheritedInsets.captionBar.withTopInset(titleBarTop)
            override val statusBars = inheritedInsets.statusBars.withTopInset(titleBarTop)
            override val systemBars = inheritedInsets.systemBars.withTopInset(titleBarTop)
        }
    }
    CompositionLocalProvider(LocalPlatformWindowInsets provides windowInsets, content = content)
}

@OptIn(InternalComposeUiApi::class)
private fun PlatformInsets.withTopInset(topInset: State<Int>): PlatformInsets =
    object : PlatformInsets by this {
        override val top: Int
            get() = maxOf(this@withTopInset.top, topInset.value)
    }

@Composable
internal actual fun ResizeForKeyboard() = Unit
