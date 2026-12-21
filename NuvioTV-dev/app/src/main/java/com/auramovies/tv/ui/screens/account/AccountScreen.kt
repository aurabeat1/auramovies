@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.auramovies.tv.ui.screens.account

import com.auramovies.tv.ui.theme.AuramoviesPrimitives
import com.auramovies.tv.ui.theme.AuramoviesTheme

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.compose.ui.res.stringResource
import com.auramovies.tv.R
import com.auramovies.tv.domain.model.AuthState
import androidx.compose.material.icons.automirrored.filled.Logout

private const val SHOW_SYNC_CODE_FEATURES = false

@Composable
fun AccountScreen(
    onNavigateToAuthSignIn: () -> Unit = {},
    onNavigateToSyncGenerate: () -> Unit = {},
    onNavigateToSyncClaim: () -> Unit = {},
    onBackPress: () -> Unit = {},
    viewModel: AccountViewModel = hiltViewModel()
) {
    BackHandler { onBackPress() }

    val uiState by viewModel.uiState.collectAsState()
    var showSignOutConfirmation by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.authState) {
        if (uiState.authState is AuthState.FullAccount) {
            viewModel.loadLinkedDevices()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = AuramoviesTheme.spacing.xxxl),
        contentPadding = PaddingValues(vertical = AuramoviesTheme.spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(AuramoviesTheme.spacing.lg)
    ) {
        item {
            Text(
                text = stringResource(R.string.account_title),
                style = MaterialTheme.typography.headlineMedium,
                color = AuramoviesTheme.colors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(AuramoviesTheme.spacing.sm))
        }

        when (val authState = uiState.authState) {
            is AuthState.Loading -> {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.account_loading),
                            style = MaterialTheme.typography.bodyLarge,
                            color = AuramoviesTheme.colors.TextSecondary
                        )
                    }
                }
            }

            is AuthState.SignedOut -> {
                item {
                    Text(
                        text = stringResource(R.string.account_sign_in_description),
                        style = MaterialTheme.typography.bodyLarge,
                        color = AuramoviesTheme.colors.TextSecondary
                    )
                }
                item {
                    AccountActionCard(
                        icon = Icons.Default.Person,
                        title = stringResource(R.string.account_signin_create_title),
                        description = stringResource(R.string.account_signin_create_desc),
                        onClick = onNavigateToAuthSignIn
                    )
                }
                if (SHOW_SYNC_CODE_FEATURES) {
                    item {
                        Spacer(modifier = Modifier.height(AuramoviesTheme.spacing.sm))
                        Text(
                            text = stringResource(R.string.account_sync_code_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = AuramoviesTheme.colors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(AuramoviesTheme.spacing.xs))
                        Text(
                            text = stringResource(R.string.account_sync_code_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AuramoviesTheme.colors.TextSecondary
                        )
                    }
                    item {
                        AccountActionCard(
                            icon = Icons.Default.VpnKey,
                            title = stringResource(R.string.sync_generate_title),
                            description = stringResource(R.string.account_generate_sync_desc),
                            onClick = onNavigateToSyncGenerate
                        )
                    }
                    item {
                        AccountActionCard(
                            icon = Icons.Default.Sync,
                            title = stringResource(R.string.sync_claim_title),
                            description = stringResource(R.string.account_enter_sync_desc),
                            onClick = onNavigateToSyncClaim
                        )
                    }
                }
            }

            is AuthState.FullAccount -> {
                item {
                    AccountInfoCard(
                        label = stringResource(R.string.account_signed_in_as),
                        value = authState.email
                    )
                }
                item {
                    LinkedDevicesSection(
                        devices = uiState.linkedDevices,
                        onUnlink = { viewModel.unlinkDevice(it) }
                    )
                }
                if (SHOW_SYNC_CODE_FEATURES) {
                    item {
                        AccountActionCard(
                            icon = Icons.Default.VpnKey,
                            title = stringResource(R.string.sync_generate_title),
                            description = stringResource(R.string.account_generate_sync_signed_in_desc),
                            onClick = onNavigateToSyncGenerate
                        )
                    }
                }
                item {
                    SignOutButton(onClick = { showSignOutConfirmation = true })
                }
            }

        }
    }

    if (showSignOutConfirmation) {
        AccountSignOutConfirmationDialog(
            onConfirm = {
                viewModel.signOut()
                showSignOutConfirmation = false
            },
            onDismiss = { showSignOutConfirmation = false }
        )
    }
}

@Composable
private fun AccountActionCard(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.colors(
            containerColor = AuramoviesTheme.colors.BackgroundCard,
            focusedContainerColor = AuramoviesTheme.colors.FocusBackground,
            contentColor = AuramoviesTheme.colors.TextPrimary,
            focusedContentColor = AuramoviesTheme.colors.TextPrimary
        ),
        shape = ButtonDefaults.shape(RoundedCornerShape(AuramoviesTheme.radii.md))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AuramoviesTheme.spacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = AuramoviesTheme.colors.Secondary
            )
            Spacer(modifier = Modifier.width(AuramoviesTheme.spacing.lg))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AuramoviesTheme.colors.TextPrimary,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = AuramoviesTheme.colors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun AccountInfoCard(label: String, value: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = AuramoviesTheme.colors.BackgroundCard,
                shape = RoundedCornerShape(AuramoviesTheme.radii.md)
            )
            .padding(AuramoviesTheme.spacing.lg)
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = AuramoviesTheme.colors.TextTertiary
            )
            Spacer(modifier = Modifier.height(AuramoviesTheme.spacing.xs))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = AuramoviesTheme.colors.TextPrimary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun LinkedDevicesSection(
    devices: List<com.auramovies.tv.data.remote.supabase.SupabaseLinkedDevice>,
    onUnlink: (String) -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Devices,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = AuramoviesTheme.colors.TextSecondary
            )
            Spacer(modifier = Modifier.width(AuramoviesTheme.spacing.sm))
            Text(
                text = stringResource(R.string.account_linked_devices, devices.size),
                style = MaterialTheme.typography.titleMedium,
                color = AuramoviesTheme.colors.TextPrimary,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.height(AuramoviesTheme.spacing.sm))
        if (devices.isEmpty()) {
            Text(
                text = stringResource(R.string.account_no_linked_devices),
                style = MaterialTheme.typography.bodyMedium,
                color = AuramoviesTheme.colors.TextTertiary
            )
        } else {
            devices.forEach { device ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = AuramoviesTheme.colors.BackgroundCard,
                            shape = RoundedCornerShape(AuramoviesTheme.radii.sm)
                        )
                        .padding(AuramoviesTheme.spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = device.deviceName ?: stringResource(R.string.account_unknown_device),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AuramoviesTheme.colors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onUnlink(device.deviceUserId) },
                        colors = ButtonDefaults.colors(
                            containerColor = AuramoviesPrimitives.red600.copy(alpha = 0.2f),
                            focusedContainerColor = AuramoviesPrimitives.red600.copy(alpha = 0.4f),
                            contentColor = Color(0xFFF44336),
                            focusedContentColor = Color(0xFFF44336)
                        ),
                        shape = ButtonDefaults.shape(RoundedCornerShape(AuramoviesTheme.radii.sm))
                    ) {
                        Icon(
                            imageVector = Icons.Default.LinkOff,
                            contentDescription = stringResource(R.string.cd_unlink),
                            modifier = Modifier.size(AuramoviesTheme.spacing.lg)
                        )
                        Spacer(modifier = Modifier.width(AuramoviesTheme.spacing.xs))
                        Text(stringResource(R.string.account_unlink), style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(modifier = Modifier.height(AuramoviesTheme.spacing.sm))
            }
        }
    }
}

@Composable
private fun SignOutButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.colors(
            containerColor = AuramoviesPrimitives.red600.copy(alpha = 0.15f),
            focusedContainerColor = AuramoviesPrimitives.red600.copy(alpha = 0.3f),
            contentColor = Color(0xFFF44336),
            focusedContentColor = Color(0xFFF44336)
        ),
        shape = ButtonDefaults.shape(RoundedCornerShape(AuramoviesTheme.radii.md))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AuramoviesTheme.spacing.lg, vertical = AuramoviesTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(AuramoviesTheme.spacing.sm))
            Text(
                text = stringResource(R.string.account_sign_out),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
