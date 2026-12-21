package com.auramovies.app.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auramovies.app.controller.audio.ControllerSoundSettings
import com.auramovies.app.controller.controllerInputEnabled
import com.auramovies.app.isDesktop
import com.auramovies.app.core.ui.DialogButton
import com.auramovies.app.core.ui.DialogButtons
import com.auramovies.app.core.ui.DialogButtonStyle
import com.auramovies.app.core.ui.DialogSurface
import com.auramovies.app.core.ui.AuramoviesTokens
import com.auramovies.app.core.ui.auramovies
import com.auramovies.app.features.calendar.CalendarRepository
import com.auramovies.app.features.profiles.ProfileRepository
import com.auramovies.app.features.watchprogress.ContinueWatchingEnrichmentCache
import com.auramovies.app.features.watchprogress.WatchProgressRepository
import kotlinx.coroutines.launch
import auramovies.composeapp.generated.resources.Res
import auramovies.composeapp.generated.resources.action_cancel
import auramovies.composeapp.generated.resources.settings_advanced_clear_cw_cache
import auramovies.composeapp.generated.resources.settings_advanced_clear_cw_cache_done
import auramovies.composeapp.generated.resources.settings_advanced_clear_cw_cache_subtitle
import auramovies.composeapp.generated.resources.settings_advanced_discord_rich_presence
import auramovies.composeapp.generated.resources.settings_advanced_discord_rich_presence_description
import auramovies.composeapp.generated.resources.settings_advanced_opengl_renderer
import auramovies.composeapp.generated.resources.settings_advanced_opengl_renderer_description
import auramovies.composeapp.generated.resources.settings_advanced_opengl_renderer_external_description
import auramovies.composeapp.generated.resources.settings_advanced_remember_last_profile
import auramovies.composeapp.generated.resources.settings_advanced_remember_last_profile_description
import auramovies.composeapp.generated.resources.settings_advanced_section_cache
import auramovies.composeapp.generated.resources.settings_advanced_section_diagnostics
import auramovies.composeapp.generated.resources.settings_advanced_section_discord
import auramovies.composeapp.generated.resources.settings_advanced_section_controller
import auramovies.composeapp.generated.resources.settings_advanced_section_startup
import auramovies.composeapp.generated.resources.settings_advanced_software_renderer
import auramovies.composeapp.generated.resources.settings_advanced_software_renderer_description
import auramovies.composeapp.generated.resources.settings_advanced_section_windows_graphics
import auramovies.composeapp.generated.resources.settings_advanced_controller_input
import auramovies.composeapp.generated.resources.settings_advanced_controller_input_description
import auramovies.composeapp.generated.resources.settings_advanced_controller_sounds
import auramovies.composeapp.generated.resources.settings_advanced_controller_sounds_description
import auramovies.composeapp.generated.resources.settings_advanced_sentry_reports
import auramovies.composeapp.generated.resources.settings_advanced_sentry_reports_subtitle
import auramovies.composeapp.generated.resources.settings_advanced_sentry_reports_subtitle_desktop
import auramovies.composeapp.generated.resources.sentry_disable_dialog_subtitle
import auramovies.composeapp.generated.resources.sentry_disable_dialog_subtitle_desktop
import auramovies.composeapp.generated.resources.sentry_disable_dialog_title
import auramovies.composeapp.generated.resources.sentry_enable_dialog_subtitle
import auramovies.composeapp.generated.resources.sentry_enable_dialog_subtitle_desktop
import auramovies.composeapp.generated.resources.sentry_enable_dialog_title
import auramovies.composeapp.generated.resources.sentry_help_body
import auramovies.composeapp.generated.resources.sentry_help_body_desktop
import auramovies.composeapp.generated.resources.sentry_help_title
import auramovies.composeapp.generated.resources.sentry_keep_enabled
import auramovies.composeapp.generated.resources.sentry_not_sent_body
import auramovies.composeapp.generated.resources.sentry_not_sent_title
import auramovies.composeapp.generated.resources.sentry_sent_body
import auramovies.composeapp.generated.resources.sentry_sent_body_desktop
import auramovies.composeapp.generated.resources.sentry_sent_title
import auramovies.composeapp.generated.resources.sentry_turn_off
import auramovies.composeapp.generated.resources.sentry_turn_on
import org.jetbrains.compose.resources.stringResource

internal fun LazyListScope.advancedSettingsContent(
    isTablet: Boolean,
    rememberLastProfileEnabled: Boolean,
) {
    item {
        SettingsSection(
            title = stringResource(Res.string.settings_advanced_section_startup),
            isTablet = isTablet,
        ) {
            SettingsGroup(isTablet = isTablet) {
                SettingsSwitchRow(
                    title = stringResource(Res.string.settings_advanced_remember_last_profile),
                    description = stringResource(Res.string.settings_advanced_remember_last_profile_description),
                    checked = rememberLastProfileEnabled,
                    isTablet = isTablet,
                    onCheckedChange = ProfileRepository::setRememberLastProfileEnabled,
                )
            }
        }
    }
    if (DesktopRendererSettings.isSupported) {
        item {
            val externallyControlled = remember { DesktopRendererSettings.isExternallyControlled }
            var useOpenGl by remember { mutableStateOf(DesktopRendererSettings.useOpenGl) }
            var useSoftware by remember { mutableStateOf(DesktopRendererSettings.useSoftware) }
            val rendererDescription = Res.string.settings_advanced_opengl_renderer_external_description

            SettingsSection(
                title = stringResource(Res.string.settings_advanced_section_windows_graphics),
                isTablet = isTablet,
            ) {
                SettingsGroup(isTablet = isTablet) {
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_advanced_opengl_renderer),
                        description = stringResource(
                            if (externallyControlled) rendererDescription
                            else Res.string.settings_advanced_opengl_renderer_description,
                        ),
                        checked = useOpenGl,
                        enabled = !externallyControlled && !useSoftware,
                        isTablet = isTablet,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                DesktopRendererSettings.setUseSoftware(false)
                                useSoftware = false
                            }
                            DesktopRendererSettings.setUseOpenGl(enabled)
                            useOpenGl = enabled
                        },
                    )
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_advanced_software_renderer),
                        description = stringResource(
                            if (externallyControlled) rendererDescription
                            else Res.string.settings_advanced_software_renderer_description,
                        ),
                        checked = useSoftware,
                        enabled = !externallyControlled && !useOpenGl,
                        isTablet = isTablet,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                DesktopRendererSettings.setUseOpenGl(false)
                                useOpenGl = false
                            }
                            DesktopRendererSettings.setUseSoftware(enabled)
                            useSoftware = enabled
                        },
                    )
                }
            }
        }
    }
    if (SentrySettingsRepository.isSupported) {
        item {
            val sentryEnabledFlow = remember {
                SentrySettingsRepository.ensureLoaded()
                SentrySettingsRepository.enabled
            }
            val sentryEnabled by sentryEnabledFlow.collectAsStateWithLifecycle()
            var showSentryDialog by rememberSaveable { mutableStateOf(false) }

            SettingsSection(
                title = stringResource(Res.string.settings_advanced_section_diagnostics),
                isTablet = isTablet,
            ) {
                SettingsGroup(isTablet = isTablet) {
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_advanced_sentry_reports),
                        description = stringResource(
                            if (SentrySettingsPlatform.usesDesktopCopy) {
                                Res.string.settings_advanced_sentry_reports_subtitle_desktop
                            } else {
                                Res.string.settings_advanced_sentry_reports_subtitle
                            },
                        ),
                        checked = sentryEnabled,
                        isTablet = isTablet,
                        onCheckedChange = { showSentryDialog = true },
                    )
                }
            }

            if (showSentryDialog) {
                SentrySettingsDialog(
                    enabled = sentryEnabled,
                    onConfirm = {
                        SentrySettingsRepository.setEnabled(!sentryEnabled)
                    },
                    onDismiss = {
                        showSentryDialog = false
                    },
                )
            }
        }
    }
    if (DiscordRichPresenceRepository.isSupported) {
        item {
            val discordEnabledFlow = remember {
                DiscordRichPresenceRepository.ensureLoaded()
                DiscordRichPresenceRepository.enabled
            }
            val discordEnabled by discordEnabledFlow.collectAsStateWithLifecycle()

            SettingsSection(
                title = stringResource(Res.string.settings_advanced_section_discord),
                isTablet = isTablet,
            ) {
                SettingsGroup(isTablet = isTablet) {
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_advanced_discord_rich_presence),
                        description = stringResource(Res.string.settings_advanced_discord_rich_presence_description),
                        checked = discordEnabled,
                        isTablet = isTablet,
                        onCheckedChange = DiscordRichPresenceRepository::setEnabled,
                    )
                }
            }
        }
    }
    if (ControllerSoundSettings.isSupported) {
        item {
            val soundsEnabledFlow = remember {
                ControllerSoundSettings.ensureLoaded()
                ControllerSoundSettings.enabled
            }
            val soundsEnabled by soundsEnabledFlow.collectAsStateWithLifecycle()

            SettingsSection(
                title = stringResource(Res.string.settings_advanced_section_controller),
                isTablet = isTablet,
            ) {
                SettingsGroup(isTablet = isTablet) {
                    if (isDesktop) {
                        var inputEnabled by remember { mutableStateOf(controllerInputEnabled) }
                        SettingsSwitchRow(
                            title = stringResource(Res.string.settings_advanced_controller_input),
                            description = stringResource(Res.string.settings_advanced_controller_input_description),
                            checked = inputEnabled,
                            isTablet = isTablet,
                            onCheckedChange = {
                                controllerInputEnabled = it
                                inputEnabled = it
                            },
                        )
                    }
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_advanced_controller_sounds),
                        description = stringResource(Res.string.settings_advanced_controller_sounds_description),
                        checked = soundsEnabled,
                        isTablet = isTablet,
                        onCheckedChange = ControllerSoundSettings::setEnabled,
                    )
                }
            }
        }
    }
    item {
        SettingsSection(
            title = stringResource(Res.string.settings_advanced_section_cache),
            isTablet = isTablet,
        ) {
            SettingsGroup(isTablet = isTablet) {
                val scope = rememberCoroutineScope()
                var cleared by rememberSaveable { mutableStateOf(false) }
                SettingsNavigationRow(
                    title = stringResource(Res.string.settings_advanced_clear_cw_cache),
                    description = if (cleared) {
                        stringResource(Res.string.settings_advanced_clear_cw_cache_done)
                    } else {
                        stringResource(Res.string.settings_advanced_clear_cw_cache_subtitle)
                    },
                    isTablet = isTablet,
                    onClick = {
                        if (!cleared) {
                            ContinueWatchingEnrichmentCache.clearAll(ProfileRepository.activeProfileId)
                            cleared = true
                            scope.launch {
                                CalendarRepository.expireAll()
                            }
                            scope.launch {
                                WatchProgressRepository.clearLocalAndForceSnapshotRefreshFromServer(
                                    ProfileRepository.activeProfileId,
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun SentrySettingsDialog(
    enabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = MaterialTheme.auramovies
    DialogSurface(
        onDismissRequest = onDismiss,
        title = stringResource(
                        if (enabled) {
                            Res.string.sentry_disable_dialog_title
                        } else {
                            Res.string.sentry_enable_dialog_title
                        },
                    ),
    ) {
        Text(
            text = stringResource(
                when {
                    enabled && SentrySettingsPlatform.usesDesktopCopy -> {
                        Res.string.sentry_disable_dialog_subtitle_desktop
                    }
                    enabled -> Res.string.sentry_disable_dialog_subtitle
                    SentrySettingsPlatform.usesDesktopCopy -> {
                        Res.string.sentry_enable_dialog_subtitle_desktop
                    }
                    else -> Res.string.sentry_enable_dialog_subtitle
                },
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = tokens.colors.textMuted,
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(AuramoviesTokens.Space.s12),
        ) {
            SentryInfoSection(
                title = stringResource(Res.string.sentry_help_title),
                body = stringResource(
                    if (SentrySettingsPlatform.usesDesktopCopy) {
                        Res.string.sentry_help_body_desktop
                    } else {
                        Res.string.sentry_help_body
                    },
                ),
            )
            SentryInfoSection(
                title = stringResource(Res.string.sentry_sent_title),
                body = stringResource(
                    if (SentrySettingsPlatform.usesDesktopCopy) {
                        Res.string.sentry_sent_body_desktop
                    } else {
                        Res.string.sentry_sent_body
                    },
                ),
            )
            SentryInfoSection(
                title = stringResource(Res.string.sentry_not_sent_title),
                body = stringResource(Res.string.sentry_not_sent_body),
            )
        }
        DialogButtons {
            DialogButton(
                text = stringResource(
                        if (enabled) {
                            Res.string.sentry_keep_enabled
                        } else {
                            Res.string.action_cancel
                        },
                    ),
                onClick = onDismiss,
            )
            DialogButton(
                text = stringResource(
                        if (enabled) {
                            Res.string.sentry_turn_off
                        } else {
                            Res.string.sentry_turn_on
                        },
                    ),
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                style = DialogButtonStyle.Primary,
            )
        }
    }
}

@Composable
private fun SentryInfoSection(
    title: String,
    body: String,
) {
    val tokens = MaterialTheme.auramovies
    Column(
        verticalArrangement = Arrangement.spacedBy(AuramoviesTokens.Space.s4),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = tokens.colors.textPrimary,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.colors.textMuted,
        )
    }
}
