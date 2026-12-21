package com.auramovies.app.controller

import com.auramovies.app.core.storage.DesktopStorage

private val store = DesktopStorage.store("auramovies_controller_input")

@Volatile
internal actual var controllerInputEnabled: Boolean = store.getBoolean("enabled") ?: true
    set(value) {
        field = value
        store.putBoolean("enabled", value)
    }
