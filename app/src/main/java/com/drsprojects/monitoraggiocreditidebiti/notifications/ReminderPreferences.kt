package com.drsprojects.monitoraggiocreditidebiti.notifications

import android.content.Context

/**
 * @property leadDays how many days before the due date the first reminder comes.
 * @property overdueEvery every how many days an overdue installment is notified again; 0 = never.
 * @property badge a quiet notification that keeps the dot on the app icon while something is due or late.
 */
data class ReminderSettings(
    val enabled: Boolean = false,
    val leadDays: Int = 3,
    val overdueEvery: Int = 1,
    val badge: Boolean = true,
) {
    /** True when anything has to be posted: the reminders, the dot on the icon, or both. */
    val isActive get() = enabled || badge

    companion object {
        val LEAD_CHOICES = listOf(1, 3, 7)
        val OVERDUE_CHOICES = listOf(0, 1, 3, 7)
    }
}

class ReminderPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("reminders", Context.MODE_PRIVATE)

    fun load() = ReminderSettings(
        enabled = prefs.getBoolean("enabled", false),
        leadDays = prefs.getInt("leadDays", 3),
        overdueEvery = prefs.getInt("overdueEvery", 1),
        badge = prefs.getBoolean("badge", true),
    )

    fun save(settings: ReminderSettings) {
        prefs.edit()
            .putBoolean("enabled", settings.enabled)
            .putInt("leadDays", settings.leadDays)
            .putInt("overdueEvery", settings.overdueEvery)
            .putBoolean("badge", settings.badge)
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
