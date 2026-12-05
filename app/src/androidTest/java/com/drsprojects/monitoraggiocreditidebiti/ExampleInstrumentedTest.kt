package com.drsprojects.monitoraggiocreditidebiti

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.assertEquals

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun appHasMainLauncherActivity() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
        assertEquals(MainActivity::class.java.name, launchIntent?.component?.className)
    }
}