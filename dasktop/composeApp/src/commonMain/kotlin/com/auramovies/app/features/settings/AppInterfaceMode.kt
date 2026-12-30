package com.auramovies.app.features.settings

/**
 * Dual-interface selector identifiers stored persistently on Desktop, Android, and iOS.
 * Fresh installations open [AETHER_GLASS] by default; [DEFAULT] preserves the original UI.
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
