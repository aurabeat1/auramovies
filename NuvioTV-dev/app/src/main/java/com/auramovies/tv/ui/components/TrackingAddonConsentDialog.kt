package com.auramovies.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.auramovies.tv.R
import com.auramovies.tv.ui.screens.ambient.AmbientDialogEffect
import com.auramovies.tv.ui.theme.AuramoviesTheme

@Composable
fun TrackingAddonConsentDialog(
    addonName: String,
    onInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    var accepted by rememberSaveable(addonName) { mutableStateOf(false) }
    val checkboxFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        checkboxFocusRequester.requestFocus()
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AmbientDialogEffect(onDismiss)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(AuramoviesTheme.radii.xl))
                .background(AuramoviesTheme.colors.BackgroundCard)
        ) {
            Column(
                modifier = Modifier
                    .width(560.dp)
                    .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.9f).dp)
                    .padding(AuramoviesTheme.spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.addon_tracking_consent_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = AuramoviesTheme.colors.TextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(AuramoviesTheme.spacing.lg))

                    Text(
                        text = stringResource(R.string.addon_tracking_consent_body, addonName),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AuramoviesTheme.colors.TextSecondary,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(AuramoviesTheme.spacing.lg))

                    val checkboxState = stringResource(
                        if (accepted) R.string.addon_tracking_consent_checked else R.string.addon_tracking_consent_unchecked
                    )
                    Card(
                        onClick = { accepted = !accepted },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(checkboxFocusRequester)
                            .semantics {
                                role = Role.Checkbox
                                stateDescription = checkboxState
                            },
                        colors = CardDefaults.colors(
                            containerColor = AuramoviesTheme.colors.BackgroundElevated,
                            focusedContainerColor = AuramoviesTheme.colors.BackgroundElevated
                        ),
                        border = CardDefaults.border(
                            focusedBorder = Border(
                                border = AuramoviesTheme.focusRing.border(AuramoviesTheme.spacing.xxs),
                                shape = RoundedCornerShape(AuramoviesTheme.radii.md)
                            )
                        ),
                        shape = CardDefaults.shape(shape = RoundedCornerShape(AuramoviesTheme.radii.md)),
                        scale = CardDefaults.scale(focusedScale = 1.02f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = AuramoviesTheme.spacing.lg, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(AuramoviesTheme.spacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (accepted) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = if (accepted) AuramoviesTheme.colors.Secondary else AuramoviesTheme.colors.TextSecondary
                            )
                            Text(
                                text = stringResource(R.string.addon_tracking_consent_checkbox),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AuramoviesTheme.colors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(AuramoviesTheme.spacing.xl))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(AuramoviesTheme.spacing.lg),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Card(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.colors(
                            containerColor = AuramoviesTheme.colors.BackgroundElevated,
                            focusedContainerColor = AuramoviesTheme.colors.BackgroundElevated
                        ),
                        border = CardDefaults.border(
                            focusedBorder = Border(
                                border = AuramoviesTheme.focusRing.border(AuramoviesTheme.spacing.xxs),
                                shape = RoundedCornerShape(AuramoviesTheme.radii.md)
                            )
                        ),
                        shape = CardDefaults.shape(shape = RoundedCornerShape(AuramoviesTheme.radii.md)),
                        scale = CardDefaults.scale(focusedScale = 1.05f)
                    ) {
                        Text(
                            text = stringResource(R.string.addon_tracking_consent_cancel),
                            style = MaterialTheme.typography.titleMedium,
                            color = AuramoviesTheme.colors.TextPrimary,
                            modifier = Modifier
                                .padding(horizontal = AuramoviesTheme.spacing.lg, vertical = 14.dp)
                                .fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }

                    var installFocused by remember { mutableStateOf(false) }
                    Card(
                        onClick = { if (accepted) onInstall() },
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { installFocused = it.isFocused },
                        colors = CardDefaults.colors(
                            containerColor = AuramoviesTheme.colors.BackgroundElevated,
                            focusedContainerColor = if (accepted) AuramoviesTheme.colors.Secondary else AuramoviesTheme.colors.BackgroundElevated
                        ),
                        border = CardDefaults.border(
                            focusedBorder = Border(
                                border = AuramoviesTheme.focusRing.border(AuramoviesTheme.spacing.xxs),
                                shape = RoundedCornerShape(AuramoviesTheme.radii.md)
                            )
                        ),
                        shape = CardDefaults.shape(shape = RoundedCornerShape(AuramoviesTheme.radii.md)),
                        scale = CardDefaults.scale(focusedScale = 1.05f)
                    ) {
                        Text(
                            text = stringResource(R.string.addon_tracking_consent_install),
                            style = MaterialTheme.typography.titleMedium,
                            color = when {
                                !accepted -> AuramoviesTheme.colors.TextTertiary
                                installFocused -> AuramoviesTheme.colors.OnSecondary
                                else -> AuramoviesTheme.colors.TextPrimary
                            },
                            modifier = Modifier
                                .padding(horizontal = AuramoviesTheme.spacing.lg, vertical = 14.dp)
                                .fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
