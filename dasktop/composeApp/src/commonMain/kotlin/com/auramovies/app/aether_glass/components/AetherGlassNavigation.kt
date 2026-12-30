package com.auramovies.app.aether_glass.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auramovies.app.aether_glass.theme.AetherGlassColors
import com.auramovies.app.aether_glass.theme.AetherGlassMaterial
import com.auramovies.app.aether_glass.theme.AetherGlassRadius
import com.auramovies.app.aether_glass.theme.AetherGlassSpacing
import dev.chrisbanes.haze.HazeState

enum class AetherGlassNavDestination(
    val label: String,
    val icon: ImageVector,
) {
    HOME("Home", Icons.Rounded.Home),
    DISCOVER("Discover", Icons.Rounded.Explore),
    MOVIES("Movies", Icons.Rounded.Movie),
    TV_SHOWS("TV Shows", Icons.Rounded.LiveTv),
    SEARCH("Search", Icons.Rounded.Search),
    WATCHLIST("Watchlist", Icons.Rounded.Bookmark),
    PLUGINS("Plugins", Icons.Rounded.Extension),
    SETTINGS("Settings", Icons.Rounded.Settings),
}

@Composable
fun AetherGlassSidebar(
    selected: AetherGlassNavDestination,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelect: (AetherGlassNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
) {
    val width = if (expanded) AetherGlassSpacing.SidebarExpandedWidth else AetherGlassSpacing.SidebarCompactWidth
    AetherGlassSurface(
        modifier = modifier
            .width(width)
            .fillMaxHeight()
            .padding(AetherGlassSpacing.Md),
        material = AetherGlassMaterial.FLOATING_NAV,
        cornerRadius = AetherGlassRadius.Xl,
        hazeState = hazeState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 16.dp, horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (expanded) Arrangement.spacedBy(10.dp) else Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AetherGlassColors.AccentStrong),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (expanded) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AuraMovies",
                            color = AetherGlassColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        Text(
                            text = "Aether Glass",
                            color = AetherGlassColors.Accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            AetherGlassNavDestination.entries.forEach { dest ->
                SidebarNavItem(
                    destination = dest,
                    selected = dest == selected,
                    expanded = expanded,
                    onClick = { onSelect(dest) },
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AetherGlassRadius.Md))
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = if (expanded) Arrangement.spacedBy(10.dp) else Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
                    contentDescription = if (expanded) "Collapse sidebar" else "Expand sidebar",
                    tint = AetherGlassColors.TextMuted,
                    modifier = Modifier.size(20.dp),
                )
                if (expanded) {
                    Text(
                        text = "Compact",
                        color = AetherGlassColors.TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun SidebarNavItem(
    destination: AetherGlassNavDestination,
    selected: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val itemModifier = if (selected || focused) {
        Modifier
            .fillMaxWidth()
            .aetherGlassSurface(
                material = if (selected) AetherGlassMaterial.SELECTED else AetherGlassMaterial.INTERACTIVE,
                cornerRadius = AetherGlassRadius.Md,
                focused = focused,
            )
    } else {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AetherGlassRadius.Md))
    }

    Row(
        modifier = itemModifier
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        horizontalArrangement = if (expanded) Arrangement.spacedBy(12.dp) else Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = destination.icon,
            contentDescription = destination.label,
            tint = if (selected) AetherGlassColors.TextPrimary else AetherGlassColors.TextSecondary,
            modifier = Modifier.size(20.dp),
        )
        if (expanded) {
            Text(
                text = destination.label,
                color = if (selected) AetherGlassColors.TextPrimary else AetherGlassColors.TextSecondary,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun AetherGlassBottomBar(
    selected: AetherGlassNavDestination,
    onSelect: (AetherGlassNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
) {
    val mobileItems = remember {
        listOf(
            AetherGlassNavDestination.HOME,
            AetherGlassNavDestination.DISCOVER,
            AetherGlassNavDestination.SEARCH,
            AetherGlassNavDestination.WATCHLIST,
            AetherGlassNavDestination.SETTINGS,
        )
    }

    AetherGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        material = AetherGlassMaterial.FLOATING_NAV,
        cornerRadius = AetherGlassRadius.Pill,
        hazeState = hazeState,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            mobileItems.forEach { dest ->
                val isSelected = dest == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(AetherGlassRadius.Pill))
                        .background(if (isSelected) Color(0x2E7E9EFF) else Color.Transparent)
                        .clickable { onSelect(dest) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = dest.icon,
                        contentDescription = dest.label,
                        tint = if (isSelected) AetherGlassColors.TextPrimary else AetherGlassColors.TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = dest.label,
                        color = if (isSelected) AetherGlassColors.TextPrimary else AetherGlassColors.TextMuted,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
