package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context

/** Stores theme settings in SharedPreferences. */
class ThemePreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(): ThemeSettings {
        val mode = ThemeMode.entries.firstOrNull { it.name == prefs.getString(KEY_MODE, null) }
            ?: ThemeMode.SYSTEM
        val palette = ColorPalette.entries.firstOrNull { it.name == prefs.getString(KEY_PALETTE, null) }
            ?: ColorPalette.GREEN
        return ThemeSettings(mode, palette)
    }

    fun save(settings: ThemeSettings) {
        prefs.edit()
            .putString(KEY_MODE, settings.mode.name)
            .putString(KEY_PALETTE, settings.palette.name)
            .apply()
    }

    private companion object {
        const val KEY_MODE = "mode"
        const val KEY_PALETTE = "palette"
    }
}
