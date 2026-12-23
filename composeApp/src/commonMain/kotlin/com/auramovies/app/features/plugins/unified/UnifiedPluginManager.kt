package com.auramovies.app.features.plugins.unified

import co.touchlab.kermit.Logger
import com.auramovies.app.core.build.AppFeaturePolicy
import com.auramovies.app.core.auth.AuthRepository
import com.auramovies.app.core.auth.AuthState
import com.auramovies.app.core.network.SupabaseProvider
import com.auramovies.app.core.sync.putSyncOriginClientId
import com.auramovies.app.features.addons.AddAddonResult
import com.auramovies.app.features.addons.AddonRepository
import com.auramovies.app.features.addons.AddonManifest
import com.auramovies.app.features.profiles.ProfileRepository
import com.auramovies.app.features.plugins.PluginRepository
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.contentOrNull

/**
 * Unified plugin manager: one view over both extension systems.
 *
 * - `stremio-addon` records delegate to [AddonRepository] (remote HTTP add-ons).
 * - `js-scraper` records delegate to [PluginRepository] (local QuickJS providers).
 * - Server-side shared library = Supabase `plugin_records` (RPC `sync_pull_plugin_records`),
 *   so the numbered dynamic list can show every source (installed locally or installed
 *   on another device of the same account) with no 500-cap.
 *
 * Access-code gating: only **adding** new plugins requires a verified access grant
 * (Supabase `access_grants`, RPC `verify_access_code` / `has_access_grant`).
 * Managing already-installed plugins is never gated.
 *
 * One broken record never crashes the rest: every remote call is runCatching.
 */
object UnifiedPluginManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val log = Logger.withTag("UnifiedPluginManager")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _uiState = MutableStateFlow(UnifiedPluginsUiState())
    val uiState: StateFlow<UnifiedPluginsUiState> = _uiState.asStateFlow()

    private val _accessCodeState = MutableStateFlow<AccessCodeState>(AccessCodeState.Idle)
    val accessCodeState: StateFlow<AccessCodeState> = _accessCodeState.asStateFlow()

    private var collectorJob: Job? = null
    private var initialized = false

    private fun addGated(): Boolean = _accessCodeState.value is AccessCodeState.Granted

    /** Whether the user can currently **add** new plugins. Management is never gated. */
    val canAddNow: Boolean get() = addGated()

    fun initialize() {
        if (initialized) return
        initialized = true
        collectorJob?.cancel()
        collectorJob = scope.launch {
            combine(AddonRepository.uiState, PluginRepository.uiState) { addons, plugins ->
                pairOfRecords(addons, plugins)
            }.collect { (localRecords, jsEnabled) ->
                _uiState.update { current ->
                    current.copy(
                        records = mergeWithServerRecords(localRecords),
                        jsScrapersEnabled = jsEnabled,
                        isLoading = false,
                    )
                }
            }
        }
        scope.launch { pullFromServer(ProfileRepository.activeProfileId) }
        scope.launch { refreshAccessGrant() }
    }

    private fun pairOfRecords(
        addons: com.auramovies.app.features.addons.AddonsUiState,
        plugins: com.auramovies.app.features.plugins.PluginsUiState,
    ): Pair<List<PluginRecord>, Boolean> {
        val local = mutableListOf<PluginRecord>()
        addons.addons.forEachIndexed { index, addon ->
            local += PluginRecord(
                recordId = "stremio:${addon.manifestUrl}",
                kind = PluginRecordKind.StremioAddon,
                name = addon.displayTitle,
                url = addon.manifestUrl,
                enabled = addon.enabled,
                sortOrder = index,
                health = when {
                    addon.errorMessage != null -> PluginRecordHealth.Error
                    addon.manifest != null -> PluginRecordHealth.Healthy
                    else -> PluginRecordHealth.Unknown
                },
                lastChecked = 0L,
                lastError = addon.errorMessage,
                installed = true,
            )
        }
        if (AppFeaturePolicy.pluginsEnabled) {
            plugins.repositories.forEachIndexed { index, repo ->
                local += PluginRecord(
                    recordId = "js:${repo.manifestUrl}",
                    kind = PluginRecordKind.JsScraper,
                    name = repo.name,
                    url = repo.manifestUrl,
                    enabled = plugins.pluginsEnabled,
                    sortOrder = index,
                    health = when {
                        repo.errorMessage != null -> PluginRecordHealth.Error
                        repo.isRefreshing -> PluginRecordHealth.Unknown
                        else -> PluginRecordHealth.Healthy
                    },
                    lastError = repo.errorMessage,
                    installed = true,
                )
            }
        }
        return local to plugins.pluginsEnabled
    }

    private var serverRecords: List<ServerPluginRecord> = emptyList()

    private fun mergeWithServerRecords(localRecords: List<PluginRecord>): List<PluginRecord> {
        val localIds = localRecords.mapTo(HashSet()) { it.recordId }
        val merged = localRecords.toMutableList()
        serverRecords
            .filter { it.recordId !in localIds }
            .forEach { server ->
                merged += server.toLocalRecord()
            }
        return merged
            .sortedWith(compareBy({ it.sortOrder }, { it.name.lowercase() }))
    }

    private fun ServerPluginRecord.toLocalRecord(): PluginRecord = PluginRecord(
        recordId = recordId,
        kind = PluginRecordKind.fromValue(kind),
        name = name,
        url = url,
        enabled = enabled,
        sortOrder = sortOrder,
        settings = settings,
        health = if (enabled) PluginRecordHealth.Healthy else PluginRecordHealth.Unknown,
        lastChecked = 0L,
        lastError = null,
        installed = false,
        migratedFrom = "server",
    )

    private fun isServerRecord(recordId: String): Boolean =
        serverRecords.any { it.recordId == recordId }

    /** Pulls the shared plugin library (all devices) from Supabase. Never throws. */
    suspend fun pullFromServer(profileId: Int) {
        _uiState.update { it.copy(isLoading = true, serverPullError = null) }
        runCatching {
            val params = buildJsonObject { put("p_profile_id", profileId) }
            val result = SupabaseProvider.client.postgrest.rpc("sync_pull_plugin_records", params)
            val element = runCatching { result.decodeAs<JsonElement>() }.getOrNull()
            val list = when (element) {
                is JsonArray -> json.decodeFromString<List<ServerPluginRecord>>(element.toString())
                else -> listOf()
            }
            serverRecords = list
        }.onFailure { error ->
            log.e(error) { "pullFromServer — failed" }
            _uiState.update { it.copy(serverPullError = error.message) }
        }
        _uiState.update { it.copy(isLoading = false) }
    }

    /** Pushes the local unified set to Supabase (mirrors what the user sees locally). */
    suspend fun pushToServer(profileId: Int) {
        if (AuthRepository.state.value !is AuthState.Authenticated) return
        runCatching {
            val items = JsonArray(
                uiState.value.records
                    .filter { it.installed }
                    .map { record ->
                        buildJsonObject {
                            put("record_id", record.recordId)
                            put("kind", record.kind.value)
                            put("name", record.name)
                            put("url", record.url)
                            put("enabled", record.enabled)
                            put("sort_order", record.sortOrder)
                            put("data", record.settings.toJsonObject())
                        }
                    }
            )
            val params = buildJsonObject {
                put("p_profile_id", profileId)
                put("p_records", items)
                putSyncOriginClientId()
            }
            SupabaseProvider.client.postgrest.rpc("sync_push_plugin_records", params)
        }.onFailure { error ->
            log.e(error) { "pushToServer — failed" }
        }
    }

    fun onProfileChanged(profileId: Int) {
        initialized = false
        _uiState.update { it.copy(records = emptyList(), isLoading = true) }
        initialize()
        scope.launch { pullFromServer(profileId) }
    }

    fun refreshAll() {
        AddonRepository.refreshAll()
        if (AppFeaturePolicy.pluginsEnabled) PluginRepository.refreshAll()
    }

    /** One-record diagnostics ping (live check of the source manifest). */
    fun diagnose(recordId: String) {
        when (val record = findRecord(recordId)) {
            null -> return
            is PluginRecord -> {
                when (record.kind) {
                    PluginRecordKind.StremioAddon -> AddonRepository.refreshAddon(record.url, forceRefresh = true)
                    PluginRecordKind.JsScraper -> if (AppFeaturePolicy.pluginsEnabled) {
                        PluginRepository.refreshRepository(record.url, pushAfterRefresh = true)
                    }
                }
            }
        }
    }

    private fun findRecord(recordId: String): PluginRecord? =
        uiState.value.records.firstOrNull { it.recordId == recordId }

    /** Adds a new plugin by URL. Gated: requires a verified access grant. */
    suspend fun addPlugin(rawUrl: String): UnifiedAddResult {
        if (!addGated()) return UnifiedAddResult.RequiresAccessCode
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return UnifiedAddResult.Error("Enter a plugin URL")
        // Remote Stremio add-on first (manifest with resources/types).
        if (AppFeaturePolicy.pluginsEnabled && looksLikeJsRepositoryManifest(trimmed)) {
            return when (val result = PluginRepository.addRepository(trimmed)) {
                is com.auramovies.app.features.plugins.AddPluginRepositoryResult.Success ->
                    UnifiedAddResult.Success("js:${result.repository.manifestUrl}", result.repository.name)
                is com.auramovies.app.features.plugins.AddPluginRepositoryResult.Error ->
                    UnifiedAddResult.Error(result.message)
            }
        }
        return when (val result = AddonRepository.addAddon(trimmed)) {
            is AddAddonResult.Success ->
                UnifiedAddResult.Success("stremio:${result.manifest.transportUrl}", result.manifest.name)
            is AddAddonResult.TrackingConsentRequired -> UnifiedAddResult.TrackingConsentRequired(result.manifest)
            is AddAddonResult.Error -> UnifiedAddResult.Error(result.message)
        }
    }

    /** Confirms a tracking (player/library) add-on after the user consents. */
    suspend fun confirmTrackingAdd(manifest: AddonManifest): UnifiedAddResult =
        when (val result = AddonRepository.installWithTrackingConsent(manifest)) {
            is AddAddonResult.Success ->
                UnifiedAddResult.Success("stremio:${manifest.transportUrl}", manifest.name)
            is AddAddonResult.TrackingConsentRequired -> UnifiedAddResult.TrackingConsentRequired(manifest)
            is AddAddonResult.Error -> UnifiedAddResult.Error(result.message)
        }

    private fun looksLikeJsRepositoryManifest(url: String): Boolean {
        val lowered = url.lowercase()
        return lowered.contains("nuvio-providers") ||
            (lowered.contains("manifest.json") &&
                (lowered.startsWith("https://raw.githubusercontent.com") || lowered.startsWith("http://")))
    }

    fun setRecordEnabled(recordId: String, enabled: Boolean) {
        when (val record = findRecord(recordId)) {
            null -> Unit
            is PluginRecord -> when (record.kind) {
                PluginRecordKind.StremioAddon -> AddonRepository.setAddonEnabled(record.url, enabled)
                PluginRecordKind.JsScraper -> if (AppFeaturePolicy.pluginsEnabled) {
                    PluginRepository.uiState.value.scrapers
                        .filter { it.repositoryUrl == record.url }
                        .forEach { scraper -> PluginRepository.toggleScraper(scraper.id, enabled) }
                }
            }
        }
    }

    fun removeRecord(recordId: String) {
        when (val record = findRecord(recordId)) {
            null -> Unit
            is PluginRecord -> when (record.kind) {
                PluginRecordKind.StremioAddon -> AddonRepository.removeAddon(record.url)
                PluginRecordKind.JsScraper -> if (AppFeaturePolicy.pluginsEnabled) {
                    PluginRepository.removeRepository(record.url)
                }
            }
        }
        if (isServerRecord(recordId)) {
            scope.launch { pushToServer(ProfileRepository.activeProfileId) }
        }
    }

    // ── Access code (gates **adding** only; management is never gated) ─────────────

    suspend fun verifyAccessCode(code: String, deviceHint: String? = null) {
        _accessCodeState.value = AccessCodeState.Verifying
        val result = runCatching {
            val params = buildJsonObject {
                put("p_code", code.trim())
                deviceHint?.let { put("p_device_hint", it) }
            }
            SupabaseProvider.client.postgrest.rpc("verify_access_code", params).decodeAs<JsonElement>()
        }
        result.fold(
            onSuccess = { element ->
                val obj = element as? JsonObject ?: return@fold onVerifyNetworkError()
                when (obj["reason"]?.jsonPrimitive?.content) {
                    "granted" -> _accessCodeState.value = AccessCodeState.Granted
                    "invalid_code" -> _accessCodeState.value = AccessCodeState.InvalidCode
                    "missing_code" -> _accessCodeState.value = AccessCodeState.InvalidCode
                    "rate_limited" -> {
                        val seconds = obj["retry_after_seconds"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 900
                        _accessCodeState.value = AccessCodeState.RateLimited(seconds)
                    }
                    else -> _accessCodeState.value = AccessCodeState.NetworkError("Unknown server response")
                }
            },
            onFailure = { onVerifyNetworkError() },
        )
    }

    private fun onVerifyNetworkError() {
        _accessCodeState.value = AccessCodeState.NetworkError("Verification failed — check your connection")
    }

    /** Restores a persisted grant (secure: the Supabase `access_grants` row, not a stored code). */
    suspend fun refreshAccessGrant() {
        if (AuthRepository.state.value !is AuthState.Authenticated) return
        runCatching {
            val body = SupabaseProvider.client.postgrest.rpc("has_access_grant").decodeAs<JsonElement>()
            val granted = when (val v = body) {
                is JsonPrimitive -> v.booleanOrNull ?: false
                else -> false
            }

            if (granted && _accessCodeState.value !is AccessCodeState.Granted) {
                _accessCodeState.value = AccessCodeState.Granted
            }
        }
    }

    suspend fun revokeAccessGrant() {
        runCatching { SupabaseProvider.client.postgrest.rpc("revoke_access_grant") }
        _accessCodeState.value = AccessCodeState.Idle
    }
}

internal fun Map<String, String>.toJsonObject(): JsonObject =
    buildJsonObject { forEach { (key, value) -> put(key, value) } }
