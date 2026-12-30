package com.drsprojects.monitoraggiocreditidebiti

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import androidx.core.view.WindowCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.drsprojects.monitoraggiocreditidebiti.ui.ThemeMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The time and the icons of the status bar with a theme chosen in the app, different from the one of the phone. */
@RunWith(AndroidJUnit4::class)
class SystemBarsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val settings get() = context.container.settings
    private val phoneIsDark =
        context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    private lateinit var chosen: ThemeMode

    @Before
    fun chooseTheOther() {
        chosen = settings.theme.value.mode
        settings.setThemeMode(if (phoneIsDark) ThemeMode.LIGHT else ThemeMode.DARK)
    }

    @After
    fun restore() = settings.setThemeMode(chosen)

    private fun iconsForALightTheme(activity: Activity): Boolean =
        WindowCompat.getInsetsController(activity.window, activity.window.decorView).isAppearanceLightStatusBars

    @Test
    fun theIconsFollowTheThemeOfTheAppAlsoAfterAChangeOfConfiguration() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            scenario.onActivity { activity ->
                assertEquals("At the start", phoneIsDark, iconsForALightTheme(activity))

                // What the system does when the change does not need a new activity.
                activity.window.decorView.dispatchConfigurationChanged(activity.resources.configuration)

                assertEquals("After the change", phoneIsDark, iconsForALightTheme(activity))
            }
        }
    }
}
