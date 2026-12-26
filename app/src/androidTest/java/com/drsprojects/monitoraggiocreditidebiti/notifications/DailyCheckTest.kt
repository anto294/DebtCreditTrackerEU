package com.drsprojects.monitoraggiocreditidebiti.notifications

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** When the daily check runs again, on a WorkManager that can be told to run it now, whatever the hour is. */
@RunWith(AndroidJUnit4::class)
class DailyCheckTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        ReminderPreferences(context).save(ReminderSettings(enabled = true))
    }

    @After
    fun tearDown() {
        ReminderPreferences(context).save(ReminderSettings())
        ReminderWorker.schedule(context, false)
    }

    private fun dailyCheck(): WorkInfo =
        WorkManager.getInstance(context).getWorkInfosForUniqueWork("reminders").get().single()

    private fun nextRun(): LocalTime =
        Instant.ofEpochMilli(dailyCheck().nextScheduleTimeMillis).atZone(ZoneId.systemDefault()).toLocalTime()

    /** Runs the daily check now and waits for its end: the run itself asks for the next one. */
    private fun runNow() {
        val before = dailyCheck()
        checkNotNull(WorkManagerTestInitHelper.getTestDriver(context)).setPeriodDelayMet(before.id)
        val deadline = System.currentTimeMillis() + 10_000
        while (dailyCheck().let { it.generation == before.generation || it.state != WorkInfo.State.ENQUEUED }) {
            check(System.currentTimeMillis() < deadline) { "The daily check did not run: ${dailyCheck()}" }
            Thread.sleep(50)
        }
    }

    @Test
    fun afterARunAtAnyHourTheNextOneIsInTheMorning() {
        // WorkManager leaves at least 15 minutes between two runs: it matters only if this test runs just before nine.
        val nine = LocalTime.of(ReminderWorker.MORNING_HOUR, 0)
        val morning = nine..nine.plusMinutes(15)
        ReminderWorker.schedule(context, true)
        assertTrue("${nextRun()}", nextRun() in morning)

        runNow()

        // Without a correction it would be 24 hours after this run.
        assertTrue("${nextRun()}", nextRun() in morning)
    }
}
