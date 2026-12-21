package com.auramovies.app.core.ui.glass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Applies a glass surface to the receiver [Modifier].
 *
 * The glass look is layered:
 *  1. Haze blur of the content behind (via [hazeState]), radius driven by
 *     [GlassSettings.blurRadiusDp].
 *  2. A translucent fill ([Color.Transparent] when SOLID so chrome shows through).
 *  3. A refraction-inspired edge highlight (a vertical white gradient stroke).
 *
 * [hazeState] may be null, in which case a subtle solid tint is used instead —
 * the surface still looks premium, just not blur-through.
 *
 * [cornerRadius] shapes the clip and the edge highlight.
 */
@Composable
fun Modifier.glassSurface(
    settings: GlassSettings,
    hazeState: HazeState? = null,
    cornerRadius: Dp = 24.dp,
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val density = LocalDensity.current
    val cornerPx = with(density) { cornerRadius.toPx() }

    return this
        .then(if (hazeState != null && settings.isGlass) Modifier.glassHaze(hazeState, settings) else Modifier)
        .clip(shape)
        .drawWithCache {
            val fill = Color(0xFF1C1C1E).copy(alpha = settings.fillAlpha())
            val edgeAlpha = settings.edgeHighlightAlpha()
            val edge = if (edgeAlpha > 0f) {
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = edgeAlpha),
                        Color.White.copy(alpha = edgeAlpha * 0.1f),
                    ),
                )
            } else {
                null
            }
            val width = with(density) { 0.75.dp.toPx() }
            onDrawBehind {
                drawRect(fill)
                if (edge != null) {
                    drawRoundRect(
                        brush = edge,
                        topLeft = Offset(width / 2, width / 2),
                        size = Size(size.width - width, size.height - width),
                        cornerRadius = CornerRadius(minOf(cornerPx, (size.height - width) / 2)),
                        style = Stroke(width),
                    )
                }
            }
        }
}

/**
 * Haze blur effect for a glass surface. Radius scales with [GlassSettings.blurPercent].
 */
private fun Modifier.glassHaze(state: HazeState, settings: GlassSettings): Modifier =
    this.then(
        Modifier.hazeEffect(state = state) {
            blurRadius = settings.blurRadiusDp().dp
            backgroundColor = Color(0xFF1C1C1E)
            tints = listOf(HazeTint(Color.Transparent))
            noiseFactor = 0f
        },
    )

/**
 * A reusable, self-contained glass container — the [GlassContainer] from the spec.
 *
 * [hazeState] should be created by the caller over the content *behind* this
 * container so the blur reads through. Use [LocalGlassSettings] or pass an explicit
 * [settings].
 */
@Composable
fun GlassContainer(
    modifier: Modifier = Modifier,
    settings: GlassSettings = LocalGlassSettings.current,
    hazeState: HazeState? = null,
    cornerRadius: Dp = 24.dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .glassSurface(settings = settings, hazeState = hazeState, cornerRadius = cornerRadius),
    ) {
        content()
    }
}

/**
 * A glass [Row] container. Convenience wrapper over [GlassContainer].
 */
@Composable
fun GlassRow(
    modifier: Modifier = Modifier,
    settings: GlassSettings = LocalGlassSettings.current,
    hazeState: HazeState? = null,
    cornerRadius: Dp = 24.dp,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.SpaceBetween,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .glassSurface(settings = settings, hazeState = hazeState, cornerRadius = cornerRadius),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = horizontalArrangement,
        ) {
            content()
        }
    }
}

/**
 * A glass [Column] container.
 */
@Composable
fun GlassColumn(
    modifier: Modifier = Modifier,
    settings: GlassSettings = LocalGlassSettings.current,
    hazeState: HazeState? = null,
    cornerRadius: Dp = 24.dp,
    verticalArrangement: Arrangement.Vertical = Arrangement.Center,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .glassSurface(settings = settings, hazeState = hazeState, cornerRadius = cornerRadius),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = verticalArrangement,
        ) {
            content()
        }
    }
}
