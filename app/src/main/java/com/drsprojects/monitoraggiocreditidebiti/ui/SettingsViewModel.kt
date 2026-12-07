package com.drsprojects.monitoraggiocreditidebiti.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.drsprojects.monitoraggiocreditidebiti.container
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderSettings
import com.drsprojects.monitoraggiocreditidebiti.security.AppLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Settings of the app and the lock session. The values live in [AppSettings]; what belongs to this
 * ViewModel is only whether the app is open right now and when it was left.
 */
class SettingsViewModel(
    private val settings: AppSettings,
    /** Clock used for the grace period of the lock; replaced in the tests. */
    private val elapsedRealtime: () -> Long = SystemClock::elapsedRealtime,
) : ViewModel() {

    val theme = settings.theme
    val currency = settings.currency
    val cloudBackup = settings.cloudBackup
    val noticeAccepted = settings.noticeAccepted
    val lockEnabled = settings.lockEnabled
    val reminders = settings.reminders

    fun setThemeMode(mode: ThemeMode) = settings.setThemeMode(mode)

    fun setPalette(palette: ColorPalette) = settings.setPalette(palette)

    fun setCurrency(code: String) = settings.setCurrency(code)

    fun setCloudBackup(enabled: Boolean) = settings.setCloudBackup(enabled)

    fun acceptNotice() = settings.acceptNotice()

    fun setReminders(value: ReminderSettings) = settings.setReminders(value)

    // Lock session

    private val _unlocked = MutableStateFlow(!settings.lockEnabled.value)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()
    private var leftAt: Long? = null

    fun setLockEnabled(enabled: Boolean) {
        settings.setLockEnabled(enabled)
        _unlocked.value = true
    }

    fun unlock() {
        _unlocked.value = true
    }

    fun onBackgrounded() {
        // If already locked there is no need to remember when the app was left.
        if (_unlocked.value) leftAt = elapsedRealtime()
    }

    fun onForegrounded() {
        if (AppLock.shouldLock(settings.lockEnabled.value, leftAt, elapsedRealtime())) {
            _unlocked.value = false
        }
        leftAt = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                SettingsViewModel(application.container.settings)
            }
        }
    }
}
