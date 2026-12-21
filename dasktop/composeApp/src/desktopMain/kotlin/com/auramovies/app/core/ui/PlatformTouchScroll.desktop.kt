package com.auramovies.app.core.ui

import androidx.compose.ui.Modifier
import com.auramovies.app.windowsTouchScroll

internal actual fun Modifier.platformTouchScroll(): Modifier = windowsTouchScroll()
