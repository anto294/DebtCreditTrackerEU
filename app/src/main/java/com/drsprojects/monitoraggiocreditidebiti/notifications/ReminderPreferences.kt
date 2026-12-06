package com.drsprojects.monitoraggiocreditidebiti.notifications

import android.content.Context

data class ReminderSettings(val enabled: Boolean = false, val leadDays: Int = 3) {
    companion object {
        val LEAD_CHOICES = listOf(1, 3, 7)
    }
}

class ReminderPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("reminders", Context.MODE_PRIVATE)

    fun load() = ReminderSettings(
        enabled = prefs.getBoolean("enabled", false),
        leadDays = prefs.getInt("leadDays", 3),
    )

    fun save(settings: ReminderSettings) {
        prefs.edit()
            .putBoolean("enabled", settings.enabled)
            .putInt("leadDays", settings.leadDays)
            .apply()
    }

    /** Month (yyyy-MM) of the last monthly summary shown. */
    var digestMonth: String?
        get() = prefs.getString("digestMonth", null)
        set(value) {
            prefs.edit().putString("digestMonth", value).apply()
        }

    /** Month (yyyy-MM) of the last warning about installments weighing too much on income. */
    var loadAlertMonth: String?
        get() = prefs.getString("loadAlertMonth", null)
        set(value) {
            prefs.edit().putString("loadAlertMonth", value).apply()
        }

    /** Keys of the reminders already shown. */
    fun shownKeys(): Set<String> = prefs.getStringSet("shown", emptySet()).orEmpty().toSet()

    fun markShown(keys: Set<String>) {
        prefs.edit().putStringSet("shown", keys).apply()
    }
}
