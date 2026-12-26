package com.drsprojects.monitoraggiocreditidebiti

import android.app.Activity
import android.app.ActivityManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** The app opened from a notification or from the widget while it is already open. */
@RunWith(AndroidJUnit4::class)
class OpenFromOutsideTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private var activity: Activity? = null

    private fun copies(): Int =
        context.getSystemService(ActivityManager::class.java).appTasks.sumOf { it.taskInfo?.numActivities ?: 0 }

    @After
    fun close() {
        activity?.finishAndRemoveTask()
        instrumentation.waitForIdleSync()
    }

    @Test
    fun theLauncherFindsTheMainActivity() {
        val launcher = context.packageManager.getLaunchIntentForPackage(context.packageName)
        assertEquals(MainActivity::class.java.name, launcher?.component?.className)
    }

    @Test
    fun itComesBackInsteadOfOpeningASecondCopy() {
        // What the launcher starts when the user taps the icon.
        val fromLauncher = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClass(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        activity = instrumentation.startActivitySync(fromLauncher)
        assertEquals(1, copies())

        PendingIntent.getActivity(context, 1, MainActivity.openIntent(context), PendingIntent.FLAG_IMMUTABLE).send()
        Thread.sleep(2_000)
        instrumentation.waitForIdleSync()

        assertEquals(1, copies())
    }
}
