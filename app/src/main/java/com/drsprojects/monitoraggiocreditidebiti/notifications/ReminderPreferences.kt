package com.drsprojects.monitoraggiocreditidebiti.notifications

import android.content.Context

data class ReminderSettings(val enabled: Boolean = false, val leadDays: Int = 3) {
    companion object {
        val LEAD_CHOICES = listOf(1, 3, 7)
    }
}

class ReminderPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("notifiche", Context.MODE_PRIVATE)

    fun load() = ReminderSettings(
        enabled = prefs.getBoolean("attive", false),
        leadDays = prefs.getInt("preavviso", 3),
    )

    fun save(settings: ReminderSettings) {
        prefs.edit()
            .putBoolean("attive", settings.enabled)
            .putInt("preavviso", settings.leadDays)
            .apply()
    }

    /** Keys of the reminders already shown. */
    fun shownKeys(): Set<String> = prefs.getStringSet("mostrati", emptySet()).orEmpty().toSet()

    fun markShown(keys: Set<String>) {
        prefs.edit().putStringSet("mostrati", keys).apply()
    }
}
