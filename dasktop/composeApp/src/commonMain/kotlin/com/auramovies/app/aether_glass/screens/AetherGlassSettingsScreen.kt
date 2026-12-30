package com.auramovies.app.aether_glass.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stream
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auramovies.app.aether_glass.components.AetherGlassSurface
import com.auramovies.app.aether_glass.components.InterfaceSelectorSection
import com.auramovies.app.aether_glass.theme.AetherGlassColors
import com.auramovies.app.aether_glass.theme.AetherGlassMaterial
import com.auramovies.app.aether_glass.theme.AetherGlassRadius
import com.auramovies.app.aether_glass.theme.AetherGlassSpacing
import com.auramovies.app.aether_glass.theme.AetherGlassTypography
import com.auramovies.app.features.settings.AppInterfaceMode
import com.auramovies.app.features.settings.ThemeSettingsRepository
import dev.chrisbanes.haze.HazeState

@Composable
fun AetherGlassSettingsScreen(
    isWideLayout: Boolean,
    contentBottomPadding: Dp,
    onSettingsPageClick: ((pageName: String, title: String) -> Unit)? = null,
    onAddonsClick: () -> Unit = {},
    onPluginsClick: () -> Unit = {},
    onAccountClick: () -> Unit = {},
    onHomescreenClick: () -> Unit = {},
    onCatalogsClick: () -> Unit = {},
    onMetaScreenClick: () -> Unit = {},
    onContinueWatchingClick: () -> Unit = {},
    onCollectionsClick: () -> Unit = {},
    onLicensesClick: () -> Unit = {},
    onSwitchProfile: (() -> Unit)? = null,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier,
) {
    val interfaceMode by ThemeSettingsRepository.interfaceMode.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = AetherGlassSpacing.Xl,
            start = AetherGlassSpacing.Lg,
            end = AetherGlassSpacing.Lg,
            bottom = contentBottomPadding + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "settings_title") {
            Text(
                text = "Settings",
                style = if (isWideLayout) AetherGlassTypography.HeroTitle else AetherGlassTypography.HeroTitleCompact,
            )
        }

        item(key = "settings_appearance") {
            AetherGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                material = AetherGlassMaterial.PRIMARY,
                cornerRadius = AetherGlassRadius.Xl,
                hazeState = hazeState,
            ) {
                Column {
                    Text(
                        text = "APPEARANCE",
                        style = AetherGlassTypography.Badge,
                        color = AetherGlassColors.Accent,
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp),
                    )
                    InterfaceSelectorSection(
                        selectedMode = interfaceMode,
                        onSelectMode = { mode ->
                            ThemeSettingsRepository.setInterfaceMode(mode)
                        },
                    )
                    SettingsRowItem(
                        icon = Icons.Rounded.Person,
                        title = "Theme, Icons & Language",
                        subtitle = "Customize colors, blur intensity, and app language",
                        onClick = { onSettingsPageClick?.invoke("Appearance", "Appearance") },
                    )
                }
            }
        }

        item(key = "settings_playback_streaming") {
            AetherGlassSettingsGroup(title = "PLAYBACK & STREAMING", hazeState = hazeState) {
                SettingsRowItem(
                    icon = Icons.Rounded.PlayArrow,
                    title = "Playback",
                    subtitle = "Engine, audio, spatial audio, subtitles, buffering & skip",
                    onClick = { onSettingsPageClick?.invoke("Playback", "Playback") },
                )
                SettingsRowItem(
                    icon = Icons.Rounded.Stream,
                    title = "Streaming",
                    subtitle = "Auto-play, quality preferences, and stream sorting",
                    onClick = { onSettingsPageClick?.invoke("Streams", "Streaming") },
                )
            }
        }

        item(key = "settings_plugins_library") {
            AetherGlassSettingsGroup(title = "PLUGINS & LIBRARY", hazeState = hazeState) {
                SettingsRowItem(
                    icon = Icons.Rounded.Extension,
                    title = "Addons & Plugins",
                    subtitle = "Manage installed providers and repositories",
                    onClick = onAddonsClick,
                )
                SettingsRowItem(
                    icon = Icons.Rounded.Extension,
                    title = "Plugin Repositories",
                    subtitle = "Advanced plugin source configuration",
                    onClick = onPluginsClick,
                )
                SettingsRowItem(
                    icon = Icons.Rounded.Bookmark,
                    title = "Homescreen & Catalogs",
                    subtitle = "Customize rails, ordering, and discovery rows",
                    onClick = onHomescreenClick,
                )
                SettingsRowItem(
                    icon = Icons.Rounded.Bookmark,
                    title = "Catalog Sources",
                    subtitle = "Reorder and toggle active catalogs",
                    onClick = onCatalogsClick,
                )
                SettingsRowItem(
                    icon = Icons.Rounded.Bookmark,
                    title = "Continue Watching & Collections",
                    subtitle = "Configure resume cards and folder shelves",
                    onClick = onContinueWatchingClick,
                )
                SettingsRowItem(
                    icon = Icons.Rounded.Bookmark,
                    title = "Collections",
                    subtitle = "Organize custom lists and folders",
                    onClick = onCollectionsClick,
                )
                SettingsRowItem(
                    icon = Icons.Rounded.Bookmark,
                    title = "Title Details Screen",
                    subtitle = "Customize poster style and detail layout",
                    onClick = onMetaScreenClick,
                )
            }
        }

        item(key = "settings_account_system") {
            AetherGlassSettingsGroup(title = "NOTIFICATIONS, PRIVACY & ABOUT", hazeState = hazeState) {
                SettingsRowItem(
                    icon = Icons.Rounded.Person,
                    title = "Account & Sync",
                    subtitle = "Manage your signed-in AuraMovies account",
                    onClick = onAccountClick,
                )
                if (onSwitchProfile != null) {
                    SettingsRowItem(
                        icon = Icons.Rounded.Person,
                        title = "Switch Profile",
                        subtitle = "Change active viewer profile",
                        onClick = onSwitchProfile,
                    )
                }
                SettingsRowItem(
                    icon = Icons.Rounded.Notifications,
                    title = "Notifications",
                    subtitle = "Episode releases and update reminders",
                    onClick = { onSettingsPageClick?.invoke("Notifications", "Notifications") },
                )
                SettingsRowItem(
                    icon = Icons.Rounded.Security,
                    title = "Privacy & Advanced",
                    subtitle = "Diagnostics, logs, and advanced flags",
                    onClick = { onSettingsPageClick?.invoke("Advanced", "Advanced") },
                )
                SettingsRowItem(
                    icon = Icons.Rounded.Info,
                    title = "About & Licenses",
                    subtitle = "Version info, credits, and open-source licenses",
                    onClick = onLicensesClick,
                )
            }
        }

        item(key = "settings_switch_hint") {
            Text(
                text = "Active Interface: ${interfaceMode.displayName} (${interfaceMode.id}). Switching between ${AppInterfaceMode.AETHER_GLASS.displayName} and ${AppInterfaceMode.DEFAULT.displayName} preserves all data.",
                style = AetherGlassTypography.Caption,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun AetherGlassSettingsGroup(
    title: String,
    hazeState: HazeState?,
    content: @Composable () -> Unit,
) {
    AetherGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        material = AetherGlassMaterial.SECONDARY,
        cornerRadius = AetherGlassRadius.Xl,
        hazeState = hazeState,
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                text = title,
                style = AetherGlassTypography.Badge,
                color = AetherGlassColors.Accent,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            content()
        }
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AetherGlassColors.TextSecondary,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = AetherGlassColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                style = AetherGlassTypography.Caption,
                maxLines = 1,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = AetherGlassColors.TextMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}
