package com.auramovies.app.features.plugins.unified

/**
 * Unified plugin record model.
 *
 * Two record kinds exist:
 *  - `stremio-addon`: remote HTTP service (manifest.json + /stream/…), managed by [com.auramovies.app.features.addons.AddonRepository]
 *  - `js-scraper`: local QuickJS provider repo, managed by [com.auramovies.app.features.plugins.PluginRepository]
 *
 * Record ids follow the versioned manifest `auramovies.plugin/v1`:
 *  - `stremio:<manifest_url>`
 *  - `js:<repo_manifest_url>`
 */

enum class PluginRecordKind(val value: String) {
    StremioAddon("stremio-addon"),
    JsScraper("js-scraper");

    companion object {
        fun fromValue(value: String): PluginRecordKind =
            entries.firstOrNull { it.value == value } ?: StremioAddon
    }

    fun recordId(url: String): String = "$value:$url"
}

enum class PluginRecordHealth {
    Unknown,
    Healthy,
    Error,
}

data class PluginRecord(
    val recordId: String,
    val kind: PluginRecordKind,
    val name: String,
    val url: String,
    val enabled: Boolean = true,
    val sortOrder: Int = 0,
    val settings: Map<String, String> = emptyMap(),
    val health: PluginRecordHealth = PluginRecordHealth.Unknown,
    val lastChecked: Long = 0L,
    val lastError: String? = null,
    /** Present on this device. Server-only records are shown as "Available". */
    val installed: Boolean = true,
    /** Where this record came from: "legacy_addons", "legacy_plugins", "unified", "server". */
    val migratedFrom: String = "unified",
) {
    /** One-line row status for the numbered dynamic list. */
    val rowStatus: String
        get() = when {
            !installed -> "Available"
            !enabled -> "Disabled"
            lastError != null -> "Unhealthy"
            health == PluginRecordHealth.Healthy -> "Enabled"
            else -> "Installed"
        }
}

data class UnifiedPluginsUiState(
    val records: List<PluginRecord> = emptyList(),
    val isLoading: Boolean = false,
    val jsScrapersEnabled: Boolean = true,
    val serverPullError: String? = null,
) {
    val stremioRecords: List<PluginRecord> get() = records.filter { it.kind == PluginRecordKind.StremioAddon }
    val jsRecords: List<PluginRecord> get() = records.filter { it.kind == PluginRecordKind.JsScraper }
    val installedRecords: List<PluginRecord> get() = records.filter { it.installed }
}

sealed interface UnifiedAddResult {
    data object RequiresAccessCode : UnifiedAddResult
    data class TrackingConsentRequired(
        val manifest: com.auramovies.app.features.addons.AddonManifest,
    ) : UnifiedAddResult
    data class Success(val recordId: String, val name: String) : UnifiedAddResult
    data class Error(val message: String) : UnifiedAddResult
}

sealed interface AccessCodeState {
    data object Idle : AccessCodeState
    data object Verifying : AccessCodeState
    data object Granted : AccessCodeState
    data object InvalidCode : AccessCodeState
    data class RateLimited(val retryAfterSeconds: Int) : AccessCodeState
    data class NetworkError(val message: String? = null) : AccessCodeState
}

/** Wire shape of the server `plugin_records` rows (RPC `sync_pull_plugin_records`). */
data class ServerPluginRecord(
    val recordId: String,
    val kind: String,
    val name: String,
    val url: String,
    val enabled: Boolean,
    val sortOrder: Int,
    val settings: Map<String, String> = emptyMap(),
)
