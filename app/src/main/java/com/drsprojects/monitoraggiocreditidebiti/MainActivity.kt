package com.drsprojects.monitoraggiocreditidebiti

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.appcompat.app.AppCompatActivity
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderWorker
import com.drsprojects.monitoraggiocreditidebiti.security.LockPreferences
import com.drsprojects.monitoraggiocreditidebiti.ui.AppNavigation
import com.drsprojects.monitoraggiocreditidebiti.ui.FirstRunNotice
import com.drsprojects.monitoraggiocreditidebiti.ui.LedgerTheme
import com.drsprojects.monitoraggiocreditidebiti.ui.LedgerViewModel
import com.drsprojects.monitoraggiocreditidebiti.ui.LockScreen
import com.drsprojects.monitoraggiocreditidebiti.ui.SettingsViewModel
import com.drsprojects.monitoraggiocreditidebiti.ui.ThemeSettings
import com.drsprojects.monitoraggiocreditidebiti.widget.NextDueWidget

/**
 * AppCompatActivity (a FragmentActivity, as BiometricPrompt requires for app locking)
 * also applies the language chosen in settings.
 */
class MainActivity : AppCompatActivity() {

    private val vm: LedgerViewModel by viewModels { LedgerViewModel.Factory }
    private val settings: SettingsViewModel by viewModels { SettingsViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Set before the first frame: the screenshot in the recent apps must never show the data.
        if (LockPreferences(this).enabled) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        applySystemBars()
        setContent {
            val themeSettings by settings.theme.collectAsStateWithLifecycle()
            val dark = themeSettings.mode.isDark(isSystemInDarkTheme())
            LaunchedEffect(dark) { applySystemBars() }
            val lockActive by settings.lockEnabled.collectAsStateWithLifecycle()
            // With lock active, content is hidden in screenshots and recent apps.
            LaunchedEffect(lockActive) {
                if (lockActive) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            AppRoot(vm, settings, themeSettings)
        }
        keepTheFirstFocusOffTheFields()
    }

    /**
     * Before Android 9 the system gives the focus of a new window to the first view that accepts it, even if nobody
     * is using a keyboard. In the list that was the search field: turning the phone scrolled to it and opened the
     * keyboard. The container takes that focus instead, and a field gets it when it is touched.
     */
    private fun keepTheFirstFocusOffTheFields() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) return
        findViewById<View>(android.R.id.content).apply {
            isFocusableInTouchMode = true
            // Nothing to stop at for a screen reader: its children are still read.
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
    }

    override fun onStart() {
        super.onStart()
        settings.onForegrounded()
    }

    override fun onResume() {
        super.onResume()
        // Record past due payments even if app comes to foreground on a later day.
        vm.onResumed()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) settings.onBackgrounded()
        // Data may have changed while the app was open: keep the home screen widget in step.
        NextDueWidget.update(applicationContext)
        // Same for the dot on the app icon. The daily check itself is scheduled when the settings change
        // and when the process starts, not at every exit.
        if (settings.reminders.value.isActive) ReminderWorker.runNow(applicationContext)
    }

    /**
     * System bar icons follow app theme instead of phone theme. The library repeats the first of these calls whenever
     * the configuration changes and the activity stays: the theme is asked every time, or the bars would go back to
     * the one of that first call, with dark icons on a dark background.
     */
    private fun applySystemBars() {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT, ::isDark),
            navigationBarStyle = SystemBarStyle.auto(
                Color.argb(0xE6, 0xFF, 0xFF, 0xFF),
                Color.argb(0x80, 0x1B, 0x1B, 0x1B),
                ::isDark,
            ),
        )
    }

    private fun isDark(resources: Resources): Boolean {
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return settings.theme.value.mode.isDark(systemDark = night == Configuration.UI_MODE_NIGHT_YES)
    }

    companion object {
        /**
         * Opens the app from a notification or from the widget. It is the intent of the launcher, so that an app
         * already open comes back as it was: with the component alone Android put a second copy on top of it.
         */
        fun openIntent(context: Context): Intent =
            Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
    }
}

private val MAX_CONTENT_WIDTH = 640.dp

@Composable
private fun AppRoot(vm: LedgerViewModel, settings: SettingsViewModel, themeSettings: ThemeSettings) {
    val unlocked by settings.unlocked.collectAsStateWithLifecycle()
    val noticeAccepted by settings.noticeAccepted.collectAsStateWithLifecycle()
    // Preserve navigation state while lock screen is displayed.
    val state = rememberSaveableStateHolder()
    LedgerTheme(themeSettings) {
        Surface(Modifier.fillMaxSize()) {
            // On tablets and in landscape the content stays readable: a centered column of limited width.
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxSize()) {
                    if (unlocked) {
                        state.SaveableStateProvider("app") { AppNavigation(vm, settings) }
                        if (!noticeAccepted) FirstRunNotice(onAccept = settings::acceptNotice)
                    } else {
                        LockScreen(onUnlocked = settings::unlock)
                    }
                }
            }
        }
    }
}
