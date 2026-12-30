package com.auramovies.tv.domain.model

/**
 * Dual-interface selector identifiers stored persistently on Android TV / Fire TV.
 * Fresh installs open [AETHER_GLASS] by default; [DEFAULT] keeps the original TV UI intact.
 */
enum class AppInterfaceMode(
    val id: String,
    val displayName: String,
    val description: String,
) {
    AETHER_GLASS(
        id = "aether_glass",
        displayName = "Aether Glass",
        description = "Experience AuraMovies through a premium cinematic glass interface.",
    ),
    DEFAULT(
        id = "default",
        displayName = "Default",
        description = "Return to the original AuraMovies interface.",
    ),
    ;

    companion object {
        val DefaultOnFreshInstall: AppInterfaceMode = AETHER_GLASS

        fun fromStoredId(raw: String?): AppInterfaceMode {
            val normalized = raw?.trim()?.lowercase()
            if (normalized.isNullOrEmpty()) return DefaultOnFreshInstall
            return entries.firstOrNull { it.id == normalized } ?: DEFAULT
        }
    }
}
