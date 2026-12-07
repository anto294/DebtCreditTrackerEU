package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import com.drsprojects.monitoraggiocreditidebiti.data.CloudBackupPreferences
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderPreferences
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderSettings
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderWorker
import com.drsprojects.monitoraggiocreditidebiti.security.LockPreferences
import com.drsprojects.monitoraggiocreditidebiti.widget.NextDueWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The settings of the user, observable. One instance for the whole process (see the container): the
 * screens, the backup restore and the lock all read and change the same values, whichever ViewModel
 * they go through.
 */
class AppSettings(context: Context) {

    private val app = context.applicationContext

    // Theme

    private val themePreferences = ThemePreferences(app)
    private val _theme = MutableStateFlow(themePreferences.load())
    val theme: StateFlow<ThemeSettings> = _theme.asStateFlow()

    fun setThemeMode(mode: ThemeMode) = updateTheme(_theme.value.copy(mode = mode))

    fun setPalette(palette: ColorPalette) = updateTheme(_theme.value.copy(palette = palette))

    private fun updateTheme(settings: ThemeSettings) {
        _theme.value = settings
        themePreferences.save(settings)
    }

    // Currency

    private val currencyPreferences = CurrencyPreferences(app)
    private val _currency = MutableStateFlow(currencyPreferences.code)
    val currency: StateFlow<String> = _currency.asStateFlow()

    /** Only relabels the amounts: they are not converted. */
    fun setCurrency(code: String) {
        if (Currencies.isValid(code)) applyCurrency(code)
    }

    /** Also used by the restore of a backup, which brings its own currency. */
    fun applyCurrency(code: String) {
        currencyPreferences.code = code
        Format.currencyCode = code
        _currency.value = code
        NextDueWidget.update(app)
    }

    // Backup to the Google account

    private val cloudBackupPreferences = CloudBackupPreferences(app)
    private val _cloudBackup = MutableStateFlow(cloudBackupPreferences.enabled)
    val cloudBackup: StateFlow<Boolean> = _cloudBackup.asStateFlow()

    fun setCloudBackup(enabled: Boolean) {
        cloudBackupPreferences.enabled = enabled
        _cloudBackup.value = enabled
    }

    // First run notice

    private val noticePreferences = NoticePreferences(app)
    private val _noticeAccepted = MutableStateFlow(noticePreferences.accepted)
    val noticeAccepted: StateFlow<Boolean> = _noticeAccepted.asStateFlow()

    fun acceptNotice() {
        noticePreferences.accepted = true
        _noticeAccepted.value = true
    }

    // App lock (whether it is on; whether it is open right now is the state of a session, see SettingsViewModel)

    private val lockPreferences = LockPreferences(app)
    private val _lockEnabled = MutableStateFlow(lockPreferences.enabled)
    val lockEnabled: StateFlow<Boolean> = _lockEnabled.asStateFlow()

    fun setLockEnabled(enabled: Boolean) {
        lockPreferences.enabled = enabled
        _lockEnabled.value = enabled
        if (enabled) {
            // Notifications already posted show names and amounts: remove them (the dot comes back right away).
            NotificationManagerCompat.from(app).cancelAll()
            ReminderWorker.runNow(app)
        }
    }

    // Reminders

    private val reminderPreferences = ReminderPreferences(app)
    private val _reminders = MutableStateFlow(reminderPreferences.load())
    val reminders: StateFlow<ReminderSettings> = _reminders.asStateFlow()

    fun setReminders(settings: ReminderSettings) {
        _reminders.value = settings
        reminderPreferences.save(settings)
        ReminderWorker.schedule(app, settings.isActive)
    }
}
