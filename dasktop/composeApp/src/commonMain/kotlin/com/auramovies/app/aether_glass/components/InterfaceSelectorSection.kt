package com.auramovies.app.aether_glass.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auramovies.app.aether_glass.theme.AetherGlassColors
import com.auramovies.app.aether_glass.theme.AetherGlassRadius
import com.auramovies.app.features.settings.AppInterfaceMode

/**
 * Dual-interface selector displayed inside Settings -> Appearance in BOTH
 * Aether Glass and Default interfaces. Switching never resets data, watchlist,
 * plugins, or playback history.
 */
@Composable
fun InterfaceSelectorSection(
    selectedMode: AppInterfaceMode,
    onSelectMode: (AppInterfaceMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var previewMode by remember { mutableStateOf<AppInterfaceMode?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Choose Interface",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Switch between Aether Glass and the original AuraMovies interface. Your movies, watchlist, plugins, and history stay intact.",
            color = Color(0xB8DCE2F0),
            fontSize = 12.sp,
            lineHeight = 16.sp,
        )

        AppInterfaceMode.entries.forEach { mode ->
            val isSelected = mode == selectedMode
            InterfaceOptionCard(
                mode = mode,
                selected = isSelected,
                onPreview = { previewMode = mode },
                onSelect = { onSelectMode(mode) },
            )
        }
    }

    previewMode?.let { mode ->
        AetherGlassDialog(
            title = "${mode.displayName} Preview",
            onDismiss = { previewMode = null },
        ) {
            InterfaceMiniPreview(mode = mode, modifier = Modifier.fillMaxWidth().height(132.dp))
            Text(
                text = mode.description,
                color = AetherGlassColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                AetherGlassButton(
                    label = if (mode == selectedMode) "Selected" else "Use ${mode.displayName}",
                    primary = mode != selectedMode,
                    onClick = {
                        onSelectMode(mode)
                        previewMode = null
                    },
                )
            }
        }
    }
}

@Composable
private fun InterfaceOptionCard(
    mode: AppInterfaceMode,
    selected: Boolean,
    onPreview: () -> Unit,
    onSelect: () -> Unit,
) {
    val borderColor = if (selected) AetherGlassColors.Accent else Color(0x28FFFFFF)
    val bgColor = if (selected) Color(0x243B66F5) else Color(0x18FFFFFF)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AetherGlassRadius.Lg))
            .background(bgColor)
            .border(width = if (selected) 1.5.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(AetherGlassRadius.Lg))
            .clickable(onClick = onSelect)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        InterfaceMiniPreview(mode = mode, modifier = Modifier.fillMaxWidth().height(74.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (mode == AppInterfaceMode.AETHER_GLASS) Icons.Rounded.AutoAwesome else Icons.Rounded.Layers,
                    contentDescription = null,
                    tint = if (selected) AetherGlassColors.Accent else Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = mode.displayName,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (selected) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = AetherGlassColors.Accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Selected",
                        color = AetherGlassColors.Accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Text(
            text = mode.description,
            color = Color(0xB8DCE2F0),
            fontSize = 12.sp,
            lineHeight = 16.sp,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AetherGlassButton(
                label = "Preview",
                icon = Icons.Rounded.Visibility,
                onClick = onPreview,
            )
            AetherGlassButton(
                label = if (selected) "Active" else "Select Interface",
                primary = !selected,
                onClick = onSelect,
            )
        }
    }
}

@Composable
private fun InterfaceMiniPreview(
    mode: AppInterfaceMode,
    modifier: Modifier = Modifier,
) {
    val bgBrush = if (mode == AppInterfaceMode.AETHER_GLASS) {
        Brush.linearGradient(
            listOf(Color(0xFF0E1B3B), Color(0xFF1A1238), Color(0xFF070A12)),
        )
    } else {
        Brush.linearGradient(
            listOf(Color(0xFF161618), Color(0xFF101012), Color(0xFF0B0B0D)),
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgBrush)
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(12.dp))
            .padding(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (mode == AppInterfaceMode.AETHER_GLASS) {
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x30FFFFFF)),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (mode == AppInterfaceMode.AETHER_GLASS) Color(0x336688FF) else Color(0x26FFFFFF),
                        ),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(4) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0x22FFFFFF)),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(1.dp))
    }
}
