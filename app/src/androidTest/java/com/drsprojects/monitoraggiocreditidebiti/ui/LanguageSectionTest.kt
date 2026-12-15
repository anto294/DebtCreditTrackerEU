package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.drsprojects.monitoraggiocreditidebiti.MainActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LanguageSectionTest {

    private lateinit var app: ActivityScenario<MainActivity>

    @Before
    fun startApp() {
        // The language is applied through an AppCompatActivity: the real one is started so that
        // AppCompatDelegate is attached, as it always is when the section is shown in the app.
        app = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun backToSystemLanguage() {
        select(AppLanguage.SYSTEM)
        // Changing the language recreates the activity: closing the scenario may find it already gone.
        runCatching { app.close() }
    }

    private fun select(language: AppLanguage): AppLanguage {
        var current = AppLanguage.SYSTEM
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            setLanguage(language)
            current = currentLanguage()
        }
        return current
    }

    @Test
    fun choosingALanguageStoresItAndSystemClearsIt() {
        assertEquals(AppLanguage.ITALIAN, select(AppLanguage.ITALIAN))
        assertEquals(AppLanguage.ENGLISH_US, select(AppLanguage.ENGLISH_US))
        assertEquals(AppLanguage.ENGLISH_UK, select(AppLanguage.ENGLISH_UK))
        assertEquals(AppLanguage.SYSTEM, select(AppLanguage.SYSTEM))
    }
}
