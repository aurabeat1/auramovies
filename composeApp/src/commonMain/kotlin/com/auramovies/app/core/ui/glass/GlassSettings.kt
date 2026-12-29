package com.auramovies.app.core.ui.glass

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The three glass appearance styles from the premium UI spec.
 *
 * [PREMIUM] — full liquid glass: strongest blur, visible refraction edge, animated
 *   sheen. The signature AuraMovies look.
 * [CLEAN] — modern clean glass: moderate blur, no sheen, subtle solid fill.
 * [SOLID] — classic solid surfaces: no blur, opaque fill, no glass.
 */
enum class GlassStyle(val key: String) {
    PREMIUM("premium"),
    CLEAN("clean"),
    SOLID("solid"),
    ;

    companion object {
        fun fromKey(key: String?): GlassStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PREMIUM

        /** Default blur strength (0..100) for each style. */
        fun defaultBlurPercent(style: GlassStyle): Int = when (style) {
            PREMIUM -> 80
            CLEAN -> 50
            SOLID -> 0
        }
    }
}

/**
 * Tunable glass appearance for the whole app, applied to every glass surface
 * (navigation bar, dialogs, bottom sheets, player controls, cards).
 *
 * @param style Which of the three glass appearance styles.
 * @param blurPercent 0..100. Drives Haze blur radius. SOLID forces 0.
 * @param transparencyPercent 0..100. Higher = more translucent fill. SOLID ignores.
 */
@Immutable
data class GlassSettings(
    val style: GlassStyle = GlassStyle.PREMIUM,
    val blurPercent: Int = GlassStyle.defaultBlurPercent(GlassStyle.PREMIUM),
    val transparencyPercent: Int = 70,
) {
    init {
        require(blurPercent in 0..100) { "blurPercent must be 0..100" }
        require(transparencyPercent in 0..100) { "transparencyPercent must be 0..100" }
    }

    /** SOLID disables blur entirely. */
    val isGlass: Boolean get() = style != GlassStyle.SOLID

    /** Resolved blur radius in dp. Capped at 16dp to keep glass surfaces smooth at 60fps. */
    fun blurRadiusDp(): Int =
        if (!isGlass) 0 else (blurPercent * 16) / 100

    /**
     * Fill alpha for glass surfaces. More transparency → less opaque.
     * [Color.Transparent] when SOLID so surfaces fall back to solid chrome.
     */
    fun fillAlpha(): Float = when (style) {
        GlassStyle.SOLID -> 0f
        GlassStyle.CLEAN -> (100 - transparencyPercent) / 100f * 0.7f + 0.10f
        GlassStyle.PREMIUM -> (100 - transparencyPercent) / 100f * 0.6f + 0.08f
    }

    /** Edge highlight strength (the refraction-inspired rim light). 0 for SOLID/CLEAN. */
    fun edgeHighlightAlpha(): Float = when (style) {
        GlassStyle.PREMIUM -> 0.27f
        GlassStyle.CLEAN -> 0.12f
        GlassStyle.SOLID -> 0f
    }

    companion object {
        val Default = GlassSettings()

        fun encode(style: GlassStyle, blurPercent: Int, transparencyPercent: Int): String =
            "${style.key}|$blurPercent|$transparencyPercent"

        fun decode(value: String?): GlassSettings {
            val parts = value?.split("|")
            if (parts == null || parts.size != 3) return Default
            val style = GlassStyle.fromKey(parts[0])
            val blur = parts[1].toIntOrNull()?.coerceIn(0, 100) ?: GlassStyle.defaultBlurPercent(style)
            val transparency = parts[2].toIntOrNull()?.coerceIn(0, 100) ?: 70
            return GlassSettings(style, blur, transparency)
        }
    }
}

val LocalGlassSettings = staticCompositionLocalOf { GlassSettings.Default }

val GlassSettings.glassSurfaceColor: Color
    get() = Color(0xFF1C1C1E)
