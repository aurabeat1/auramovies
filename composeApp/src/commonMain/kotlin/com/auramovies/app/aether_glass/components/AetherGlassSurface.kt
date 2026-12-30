package com.auramovies.app.aether_glass.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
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
import com.auramovies.app.aether_glass.theme.AetherGlassColors
import com.auramovies.app.aether_glass.theme.AetherGlassMaterial
import com.auramovies.app.aether_glass.theme.AetherGlassRadius
import com.auramovies.app.core.ui.glass.GlassSettings
import com.auramovies.app.core.ui.glass.LocalGlassSettings
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Layered atmospheric backdrop for Aether Glass: deep black base blended with
 * midnight navy and subtle blue/violet radial lighting so content feels cinematic
 * without flattening legibility.
 */
@Composable
fun AetherGlassAtmosphericBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AetherGlassColors.BackgroundBase)
            .drawWithCache {
                val baseGradient = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to AetherGlassColors.BackgroundNavy,
                        0.45f to AetherGlassColors.BackgroundBase,
                        1f to AetherGlassColors.BackgroundCharcoal.copy(alpha = 0.72f),
                    ),
                )
                val blueOrb = Brush.radialGradient(
                    colors = listOf(AetherGlassColors.GlowBlue, Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.08f),
                    radius = size.maxDimension * 0.55f,
                )
                val violetOrb = Brush.radialGradient(
                    colors = listOf(AetherGlassColors.GlowViolet, Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.22f),
                    radius = size.maxDimension * 0.50f,
                )
                onDrawBehind {
                    drawRect(baseGradient)
                    drawRect(blueOrb)
                    drawRect(violetOrb)
                }
            },
        content = content,
    )
}

/**
 * Applies an Aether Glass surface material with performance-aware blur capping.
 * Falls back cleanly to a layered translucent fill + specular rim when [hazeState]
 * is null or the user switches glass style to SOLID.
 */
@Composable
fun Modifier.aetherGlassSurface(
    material: AetherGlassMaterial = AetherGlassMaterial.PRIMARY,
    cornerRadius: Dp = AetherGlassRadius.Lg,
    hazeState: HazeState? = null,
    settings: GlassSettings = LocalGlassSettings.current,
    focused: Boolean = false,
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val density = LocalDensity.current
    val cornerPx = with(density) { cornerRadius.toPx() }
    val resolvedBlurDp = if (settings.isGlass && hazeState != null) {
        minOf(material.maxBlurDp, settings.blurRadiusDp()).coerceAtLeast(0)
    } else {
        0
    }
    val fillAlphaScale = if (settings.isGlass) {
        ((100 - settings.transparencyPercent) / 100f * 0.45f + 0.65f).coerceIn(0.6f, 1.0f)
    } else {
        1.0f
    }

    return this
        .then(
            if (hazeState != null && resolvedBlurDp > 0) {
                Modifier.hazeEffect(state = hazeState) {
                    blurRadius = resolvedBlurDp.dp
                    backgroundColor = material.fillColor.copy(alpha = 0.88f)
                    tints = listOf(HazeTint(Color.Transparent))
                    noiseFactor = 0f
                }
            } else {
                Modifier
            },
        )
        .clip(shape)
        .drawWithCache {
            val fill = material.fillColor.copy(
                alpha = (material.fillColor.alpha * fillAlphaScale).coerceIn(0.2f, 0.96f),
            )
            val rimBrush = Brush.verticalGradient(
                listOf(
                    if (focused) AetherGlassColors.FocusRing else Color.White.copy(alpha = material.rimTopAlpha),
                    if (focused) AetherGlassColors.Accent else Color.White.copy(alpha = material.rimBottomAlpha),
                ),
            )
            val strokePx = with(density) { (if (focused) 2.dp else 0.85.dp).toPx() }
            onDrawBehind {
                drawRect(fill)
                drawRoundRect(
                    brush = rimBrush,
                    topLeft = Offset(strokePx / 2f, strokePx / 2f),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = CornerRadius(minOf(cornerPx, (size.height - strokePx) / 2f)),
                    style = Stroke(strokePx),
                )
            }
        }
}

@Composable
fun AetherGlassSurface(
    modifier: Modifier = Modifier,
    material: AetherGlassMaterial = AetherGlassMaterial.PRIMARY,
    cornerRadius: Dp = AetherGlassRadius.Lg,
    hazeState: HazeState? = null,
    focused: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.aetherGlassSurface(
            material = material,
            cornerRadius = cornerRadius,
            hazeState = hazeState,
            focused = focused,
        ),
        content = content,
    )
}
