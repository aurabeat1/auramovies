package com.auramovies.app.aether_glass.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auramovies.app.aether_glass.components.AetherGlassButton
import com.auramovies.app.aether_glass.components.AetherGlassEmptyState
import com.auramovies.app.aether_glass.components.AetherGlassSurface
import com.auramovies.app.aether_glass.theme.AetherGlassColors
import com.auramovies.app.aether_glass.theme.AetherGlassMaterial
import com.auramovies.app.aether_glass.theme.AetherGlassRadius
import com.auramovies.app.aether_glass.theme.AetherGlassSpacing
import com.auramovies.app.aether_glass.theme.AetherGlassTypography
import com.auramovies.app.features.addons.AddonRepository
import dev.chrisbanes.haze.HazeState

@Composable
fun AetherGlassPluginsScreen(
    isWideLayout: Boolean,
    contentBottomPadding: Dp,
    onAddonsClick: () -> Unit = {},
    onPluginsClick: () -> Unit = {},
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier,
) {
    val addonsState by AddonRepository.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = AetherGlassSpacing.Xl,
            start = AetherGlassSpacing.Lg,
            end = AetherGlassSpacing.Lg,
            bottom = contentBottomPadding + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "plugins_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Plugins & Providers",
                    style = if (isWideLayout) AetherGlassTypography.HeroTitle else AetherGlassTypography.HeroTitleCompact,
                )
                Text(
                    text = "Shared directly with your Default interface. Manage addons, streaming sources, and plugin repositories without altering backend credentials.",
                    style = AetherGlassTypography.Body,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AetherGlassButton(
                        label = "Manage Addons",
                        icon = Icons.Rounded.Add,
                        primary = true,
                        onClick = onAddonsClick,
                    )
                    AetherGlassButton(
                        label = "Plugins",
                        icon = Icons.Rounded.Tune,
                        hazeState = hazeState,
                        onClick = onPluginsClick,
                    )
                }
            }
        }

        if (addonsState.addons.isEmpty()) {
            item(key = "plugins_empty") {
                AetherGlassEmptyState(
                    icon = Icons.Rounded.Extension,
                    title = "No addons installed",
                    message = "Open Manage Addons to install catalog and streaming providers.",
                    actionLabel = "Add Source",
                    onActionClick = onAddonsClick,
                )
            }
        } else {
            items(
                items = addonsState.addons,
                key = { it.manifestUrl },
            ) { addon ->
                val title = addon.displayTitle
                val catalogCount = addon.manifest?.catalogs?.size ?: 0
                val statusLabel = if (addon.isActive) "Active" else if (addon.enabled) "Loading" else "Disabled"
                val statusColor = if (addon.isActive) AetherGlassColors.Success else AetherGlassColors.TextMuted

                AetherGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    material = AetherGlassMaterial.CARD,
                    cornerRadius = AetherGlassRadius.Lg,
                    hazeState = hazeState,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = title,
                                color = AetherGlassColors.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$catalogCount catalogs · ${addon.manifest?.version ?: "—"}",
                                style = AetherGlassTypography.Caption,
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = statusLabel,
                            color = statusColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
