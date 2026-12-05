package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context

/** Stores theme settings in SharedPreferences. */
class ThemePreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("impostazioni", Context.MODE_PRIVATE)

    fun load(): ThemeSettings {
        val mode = when (val name = prefs.getString(KEY_MODE, null)) {
            "CHIARO" -> ThemeMode.LIGHT
            "SCURO" -> ThemeMode.DARK
            else -> ThemeMode.entries.firstOrNull { it.name == name } ?: ThemeMode.SYSTEM
        }
        val palette = when (val name = prefs.getString(KEY_PALETTE, null)) {
            "BLU" -> ColorPalette.BLUE
            "VIOLA" -> ColorPalette.PURPLE
            "ARANCIO" -> ColorPalette.ORANGE
            "DINAMICO" -> ColorPalette.DYNAMIC
            else -> ColorPalette.entries.firstOrNull { it.name == name } ?: ColorPalette.GREEN
        }
        return ThemeSettings(mode, palette)
    }

    fun save(settings: ThemeSettings) {
        prefs.edit()
            .putString(KEY_MODE, settings.mode.name)
            .putString(KEY_PALETTE, settings.palette.name)
            .apply()
    }

    private companion object {
        const val KEY_MODE = "modalita"
        const val KEY_PALETTE = "palette"
    }
}
