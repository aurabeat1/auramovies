package com.auramovies.app.features.profiles

import com.auramovies.app.core.ui.AuramoviesToastController
import auramovies.composeapp.generated.resources.Res
import auramovies.composeapp.generated.resources.profile_already_active
import org.jetbrains.compose.resources.getString

internal sealed interface RememberedStartup {
    data object None : RememberedStartup
    data class Enter(val profile: AuramoviesProfile) : RememberedStartup
    data class Unlock(val profile: AuramoviesProfile) : RememberedStartup
}

internal fun rememberedStartup(
    profiles: List<AuramoviesProfile>,
    rememberLastProfileEnabled: Boolean,
    hasEverSelectedProfile: Boolean,
    activeProfileIndex: Int,
): RememberedStartup {
    if (!rememberLastProfileEnabled || !hasEverSelectedProfile) return RememberedStartup.None
    val profile = profiles.find { it.profileIndex == activeProfileIndex } ?: return RememberedStartup.None
    return if (profile.pinEnabled) RememberedStartup.Unlock(profile) else RememberedStartup.Enter(profile)
}

internal fun routeProfileSelection(
    profile: AuramoviesProfile,
    isEditMode: Boolean,
    activeProfileIndex: Int? = null,
    onEditProfile: (AuramoviesProfile) -> Unit,
    onActiveProfileSelected: (AuramoviesProfile) -> Unit,
    onPinRequired: (AuramoviesProfile) -> Unit,
    onProfileSelected: (AuramoviesProfile) -> Unit,
) {
    when {
        isEditMode -> onEditProfile(profile)
        profile.profileIndex == activeProfileIndex -> onActiveProfileSelected(profile)
        profile.pinEnabled -> onPinRequired(profile)
        else -> onProfileSelected(profile)
    }
}

internal suspend fun showAlreadyActiveProfileToast(profile: AuramoviesProfile) {
    AuramoviesToastController.show(getString(Res.string.profile_already_active, profile.name))
}
