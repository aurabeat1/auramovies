package com.auramovies.app.features.settings

/**
 * Dual-interface selector identifiers stored persistently on device.
 *
 * Internal IDs (`aether_glass`, `default`) are stable and never coupled to display strings.
 * Fresh installations open [AETHER_GLASS] by default; [DEFAULT] preserves the original
 * AuraMovies interface intact.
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

        /**
         * Resolves a stored preference string safely.
         * - `null` or blank (fresh install with no stored choice) -> [AETHER_GLASS]
         * - `"aether_glass"` -> [AETHER_GLASS]
         * - `"default"` -> [DEFAULT]
         * - Any unknown/corrupt value -> safe fallback to [DEFAULT]
         */
        fun fromStoredId(raw: String?): AppInterfaceMode {
            val normalized = raw?.trim()?.lowercase()
            if (normalized.isNullOrEmpty()) return DefaultOnFreshInstall
            return entries.firstOrNull { it.id == normalized } ?: DEFAULT
        }
    }
}
