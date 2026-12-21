package com.auramovies.app.core.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal expect val auramoviesPlatformExtraTopPadding: Dp
internal expect val auramoviesPlatformExtraBottomPadding: Dp
internal expect val auramoviesBottomNavigationExtraVerticalPadding: Dp
@Composable
internal expect fun auramoviesBottomNavigationBarInsets(): WindowInsets

/** Physical display-safe top inset, excluding any enclosing native toolbar. */
@Composable
internal expect fun platformPhysicalTopInset(): Dp

@Composable
internal expect fun ResizeForKeyboard()

internal val LocalAuramoviesBottomNavigationOverlayPadding = staticCompositionLocalOf { 0.dp }

internal val LocalBottomInsetsConsumed = staticCompositionLocalOf { false }

/** CompositionLocal providing the shared [AuramoviesNavBarScrollState] so child screens can attach the nestedScrollConnection. */
val LocalAuramoviesNavBarScrollState = staticCompositionLocalOf<AuramoviesNavBarScrollState?> { null }

@Composable
internal fun auramoviesSafeBottomPadding(extra: Dp = 0.dp): Dp {
	if (LocalBottomInsetsConsumed.current) return extra
	val navigationBarBottom = auramoviesBottomNavigationBarInsets()
		.asPaddingValues()
		.calculateBottomPadding()
	return navigationBarBottom.coerceAtLeast(auramoviesPlatformExtraBottomPadding) +
		LocalAuramoviesBottomNavigationOverlayPadding.current +
		extra
}
