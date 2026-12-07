package com.drsprojects.monitoraggiocreditidebiti

import android.graphics.Color
import android.os.Bundle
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
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderPreferences
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderWorker
import com.drsprojects.monitoraggiocreditidebiti.security.LockPreferences
import com.drsprojects.monitoraggiocreditidebiti.ui.AppNavigation
import com.drsprojects.monitoraggiocreditidebiti.ui.FirstRunNotice
import com.drsprojects.monitoraggiocreditidebiti.ui.LedgerTheme
import com.drsprojects.monitoraggiocreditidebiti.ui.LedgerViewModel
import com.drsprojects.monitoraggiocreditidebiti.ui.LockScreen
import com.drsprojects.monitoraggiocreditidebiti.ui.ThemeSettings
import com.drsprojects.monitoraggiocreditidebiti.widget.NextDueWidget

/**
 * AppCompatActivity (a FragmentActivity, as BiometricPrompt requires for app locking)
 * also applies the language chosen in settings.
 */
class MainActivity : AppCompatActivity() {

    private val vm: LedgerViewModel by viewModels { LedgerViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Set before the first frame: the screenshot in the recent apps must never show the data.
        if (LockPreferences(this).enabled) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent {
            val themeSettings by vm.theme.collectAsStateWithLifecycle()
            val dark = themeSettings.mode.dark(isSystemInDarkTheme())
            // System bar icons follow app theme instead of phone theme.
            LaunchedEffect(dark) { applySystemBars(dark) }
            val lockActive by vm.lockEnabled.collectAsStateWithLifecycle()
            // With lock active, content is hidden in screenshots and recent apps.
            LaunchedEffect(lockActive) {
                if (lockActive) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            AppRoot(vm, themeSettings)
        }
    }

    override fun onStart() {
        super.onStart()
        vm.onForegrounded()
    }

    override fun onResume() {
        super.onResume()
        // Record past due payments even if app comes to foreground on a later day.
        vm.onResumed()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) vm.onBackgrounded()
        // Data may have changed while the app was open: keep the home screen widget in step.
        NextDueWidget.update(applicationContext)
        // Same for the dot on the app icon; this also starts the daily check if only the dot is on.
        val reminders = ReminderPreferences(applicationContext).load()
        if (reminders.isActive) ReminderWorker.schedule(applicationContext, true)
    }

    private fun applySystemBars(dark: Boolean) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
            navigationBarStyle = SystemBarStyle.auto(
                Color.argb(0xE6, 0xFF, 0xFF, 0xFF),
                Color.argb(0x80, 0x1B, 0x1B, 0x1B),
            ) { dark },
        )
    }
}

private val MAX_CONTENT_WIDTH = 640.dp

@Composable
private fun AppRoot(vm: LedgerViewModel, themeSettings: ThemeSettings) {
    val unlocked by vm.unlocked.collectAsStateWithLifecycle()
    val noticeAccepted by vm.noticeAccepted.collectAsStateWithLifecycle()
    // Preserve navigation state while lock screen is displayed.
    val state = rememberSaveableStateHolder()
    LedgerTheme(themeSettings) {
        Surface(Modifier.fillMaxSize()) {
            // On tablets and in landscape the content stays readable: a centered column of limited width.
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxSize()) {
                    if (unlocked) {
                        state.SaveableStateProvider("app") { AppNavigation(vm) }
                        if (!noticeAccepted) FirstRunNotice(onAccept = vm::acceptNotice)
                    } else {
                        LockScreen(onUnlocked = vm::unlock)
                    }
                }
            }
        }
    }
}
