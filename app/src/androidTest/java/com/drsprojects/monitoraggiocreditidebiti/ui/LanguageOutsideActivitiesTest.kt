package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.drsprojects.monitoraggiocreditidebiti.MainActivity
import com.drsprojects.monitoraggiocreditidebiti.R
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

/** The language chosen in the settings, read as the reminders and the widget do: without an activity. */
@RunWith(AndroidJUnit4::class)
class LanguageOutsideActivitiesTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val originalLocale = Locale.getDefault()
    private lateinit var app: ActivityScenario<MainActivity>

    @Before
    fun startApp() {
        // The language is changed through an AppCompatActivity, as in the app.
        app = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun backToSystemLanguage() {
        select(AppLanguage.SYSTEM)
        runCatching { app.close() }
        Locale.setDefault(originalLocale)
    }

    private fun select(language: AppLanguage) =
        InstrumentationRegistry.getInstrumentation().runOnMainSync { setLanguage(language) }

    /** The choice is stored, or handed to the system, in the background. */
    private fun titleEventually(expected: String): String {
        val deadline = System.currentTimeMillis() + 5_000
        fun title() = context.inAppLanguage().getString(R.string.app_name)
        while (title() != expected && System.currentTimeMillis() < deadline) Thread.sleep(50)
        return title()
    }

    @Test
    fun textsAndNumbersFollowTheChoiceMadeInTheSettings() {
        select(AppLanguage.GERMAN)
        assertEquals("Meine Raten", titleEventually("Meine Raten"))

        // A process started by a reminder: no activity has set the default locale yet.
        Locale.setDefault(Locale.US)
        applyLanguageToFormats(context)
        // From Android 13 the system sets the locale of the process by itself: there is nothing to apply.
        val expected = if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) "de" else "en"
        assertEquals(expected, Locale.getDefault().language)
    }
}
