package com.auramovies.app.features.settings

internal expect object DesktopRendererSettings {
    val isSupported: Boolean
    val useOpenGl: Boolean
    val useSoftware: Boolean
    val isExternallyControlled: Boolean

    fun setUseOpenGl(enabled: Boolean)
    fun setUseSoftware(enabled: Boolean)
}
