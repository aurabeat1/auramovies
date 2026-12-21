package com.auramovies.app.features.settings

import com.auramovies.app.core.storage.DesktopStorage
import java.util.Locale

private const val OpenGlRenderer = "OPENGL"
private const val SoftwareRenderer = "SOFTWARE"
private const val RenderApiEnvironmentVariable = "SKIKO_RENDER_API"
private const val RenderApiSystemProperty = "skiko.renderApi"

internal actual object DesktopRendererSettings {
    private const val openGlEnabledKey = "open_gl_enabled"
    private const val softwareEnabledKey = "software_enabled"
    private val store by lazy { DesktopStorage.store("auramovies_desktop_renderer") }
    private var appliedStoredPreference = false

    actual val isSupported: Boolean
        get() = supportsWindowsOpenGlRenderer(
            osName = System.getProperty("os.name").orEmpty(),
            osArchitecture = System.getProperty("os.arch").orEmpty(),
        )

    actual val useOpenGl: Boolean
        get() {
            val externalRenderer = externalRendererOverride()
            return if (externalRenderer != null && !appliedStoredPreference) {
                externalRenderer.equals(OpenGlRenderer, ignoreCase = true)
            } else {
                loadStoredOpenGlPreference()
            }
        }

    actual val useSoftware: Boolean
        get() {
            val externalRenderer = externalRendererOverride()
            return if (externalRenderer != null && !appliedStoredPreference) {
                externalRenderer.equals(SoftwareRenderer, ignoreCase = true)
            } else {
                loadStoredSoftwarePreference()
            }
        }

    actual val isExternallyControlled: Boolean
        get() = externalRendererOverride() != null && !appliedStoredPreference

    actual fun setUseOpenGl(enabled: Boolean) {
        if (enabled) {
            store.putBoolean(openGlEnabledKey, true)
            // OpenGL and software are mutually exclusive renderer overrides.
            store.remove(softwareEnabledKey)
        } else {
            store.remove(openGlEnabledKey)
        }
    }

    actual fun setUseSoftware(enabled: Boolean) {
        if (enabled) {
            store.putBoolean(softwareEnabledKey, true)
            store.remove(openGlEnabledKey)
        } else {
            store.remove(softwareEnabledKey)
        }
    }

    fun applyBeforeCompose() {
        // Skiko's render-API parser is case-sensitive (it matches String.equals on the
        // system property / SKIKO_RENDER_API value) and only accepts the uppercase names
        // below. A lowercase value such as "software" is silently ignored, leaving the
        // app on its default (GPU) path even when the user clearly asked for software.
        // Normalize a case-variant of a known API to its canonical form before Skiko
        // reads it, so e.g. "-Dskiko.renderApi=software" behaves the same as "SOFTWARE".
        normalizeExternalRenderApi()
        if (!isSupported) return
        val environmentRenderer = System.getenv(RenderApiEnvironmentVariable)
        val systemPropertyRenderer = System.getProperty(RenderApiSystemProperty)
        // A stored override only takes effect when nothing external has already chosen
        // the render API (otherwise the external value wins, as useOpenGl/useSoftware report).
        if (environmentRenderer != null || systemPropertyRenderer != null) return

        val renderer = when {
            shouldApplyStoredSoftwareRenderer(
                storedSoftwareEnabled = runCatching { loadStoredSoftwarePreference() }.getOrDefault(false),
            ) -> SoftwareRenderer
            shouldApplyStoredOpenGlRenderer(
                osName = System.getProperty("os.name").orEmpty(),
                osArchitecture = System.getProperty("os.arch").orEmpty(),
                environmentRenderer = environmentRenderer,
                systemPropertyRenderer = systemPropertyRenderer,
                storedOpenGlEnabled = runCatching(::loadStoredOpenGlPreference).getOrDefault(false),
            ) -> OpenGlRenderer
            else -> return
        }
        runCatching { System.setProperty(RenderApiSystemProperty, renderer) }.onSuccess {
            appliedStoredPreference = true
        }
    }

    private fun loadStoredOpenGlPreference(): Boolean =
        store.getBoolean(openGlEnabledKey) ?: false

    private fun loadStoredSoftwarePreference(): Boolean =
        store.getBoolean(softwareEnabledKey) ?: false

    private fun externalRendererOverride(): String? =
        System.getenv(RenderApiEnvironmentVariable) ?: System.getProperty(RenderApiSystemProperty)

    private fun normalizeExternalRenderApi() {
        val raw = System.getProperty(RenderApiSystemProperty) ?: return
        val canonical = raw.trim().uppercase(Locale.ROOT)
        if (canonical in KNOWN_RENDER_APIS && canonical != raw) {
            System.setProperty(RenderApiSystemProperty, canonical)
        }
    }
}

// The exact names Skiko's parseRenderApi accepts (case-sensitive). Used to canonicalize a
// case-variant that a user may have set via -Dskiko.renderApi (e.g. through JAVA_TOOL_OPTIONS).
private val KNOWN_RENDER_APIS = setOf(
    "SOFTWARE",
    "SOFTWARE_FAST",
    "SOFTWARE_COMPAT",
    "DIRECT_SOFTWARE",
    "OPENGL",
    "ANGLE",
    "DIRECT3D",
    "METAL",
)

internal fun applyDesktopRendererPreference() {
    DesktopRendererSettings.applyBeforeCompose()
}

internal fun supportsWindowsOpenGlRenderer(
    osName: String,
    osArchitecture: String,
): Boolean {
    val normalizedOsName = osName.lowercase(Locale.ROOT)
    val normalizedArchitecture = osArchitecture.lowercase(Locale.ROOT)
    val isArm64 = normalizedArchitecture.contains("aarch64") ||
        normalizedArchitecture.contains("arm64")
    return normalizedOsName.startsWith("windows") && !isArm64
}

internal fun shouldApplyStoredOpenGlRenderer(
    osName: String,
    osArchitecture: String,
    environmentRenderer: String?,
    systemPropertyRenderer: String?,
    storedOpenGlEnabled: Boolean,
): Boolean =
    storedOpenGlEnabled &&
        environmentRenderer == null &&
        systemPropertyRenderer == null &&
        supportsWindowsOpenGlRenderer(osName, osArchitecture)

// Fallback for a broken/mismatched GPU driver; scoped the same as the OpenGL
// toggle via isSupported, and applied in applyBeforeCompose() when enabled.
internal fun shouldApplyStoredSoftwareRenderer(storedSoftwareEnabled: Boolean): Boolean =
    storedSoftwareEnabled
