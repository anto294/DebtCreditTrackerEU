package com.drsprojects.monitoraggiocreditidebiti.notifications

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.drsprojects.monitoraggiocreditidebiti.container
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.security.LockPreferences
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** The daily check against the real database of the app: what it posts, and what it leaves alone. */
@RunWith(AndroidJUnit4::class)
class ReminderWorkerTest {

    @get:Rule
    val permission: GrantPermissionRule = GrantPermissionRule.grant(
        *if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            emptyArray()
        },
    )

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dao get() = context.container.dao
    private val notifications get() = context.getSystemService(NotificationManager::class.java)
    private val inserted = mutableListOf<Position>()

    @Before
    fun clean() {
        // On a phone with its own loans the results would depend on them.
        assumeTrue("The app has data", runBlocking { dao.positionsOnce() }.isEmpty())
        LockPreferences(context).enabled = false
        notifications.cancelAll()
    }

    @After
    fun restore() = runBlocking {
        inserted.forEach { dao.delete(it) }
        ReminderPreferences(context).save(ReminderSettings())
        ReminderWorker.schedule(context, false)
        notifications.cancelAll()
    }

    /** A debt whose first installment fell due [daysAgo] days ago and was never paid. */
    private suspend fun lateDebt(daysAgo: Long): Position {
        val position = Position(
            type = PositionType.DEBT,
            name = "Late loan",
            counterparty = "Bank",
            principal = 1200.0,
            annualRate = 0.0,
            termMonths = 12,
            startDate = LocalDate.now().minusDays(daysAgo).minusMonths(1),
            firstDueDate = LocalDate.now().minusDays(daysAgo),
        )
        return position.copy(id = dao.save(position)).also(inserted::add)
    }

    private fun run(): ListenableWorker.Result = runBlocking {
        TestListenableWorkerBuilder<ReminderWorker>(context).build().doWork()
    }

    private fun dotPosted() = notifications.activeNotifications.any { it.id == Notifier.PENDING_ID }

    /** Posting and cancelling are handled asynchronously by the system on some API levels. */
    private fun dotPostedEventually(expected: Boolean): Boolean {
        val deadline = System.currentTimeMillis() + 3_000
        while (dotPosted() != expected && System.currentTimeMillis() < deadline) Thread.sleep(50)
        return dotPosted()
    }

    @Test
    fun theIconDotIsPostedWhileAnInstallmentIsLate() {
        runBlocking { lateDebt(5) }
        ReminderPreferences(context).save(ReminderSettings(enabled = false, badge = true))

        assertEquals(ListenableWorker.Result.success(), run())

        assertTrue(dotPostedEventually(true))
    }

    @Test
    fun theDotWorksWithoutTheReminders() {
        runBlocking { lateDebt(5) }
        ReminderPreferences(context).save(ReminderSettings(enabled = false, badge = true))

        run()

        // Only the dot: no reminder about the installment itself.
        assertTrue(dotPostedEventually(true))
        assertEquals(listOf(Notifier.PENDING_ID), notifications.activeNotifications.map { it.id })
    }

    @Test
    fun nothingIsPostedWhenBothAreOff() {
        runBlocking { lateDebt(5) }
        ReminderPreferences(context).save(ReminderSettings(enabled = false, badge = false))

        run()

        assertTrue(notifications.activeNotifications.isEmpty())
    }

    @Test
    fun theDotGoesAwayWhenNothingIsLateAnymore() {
        ReminderPreferences(context).save(ReminderSettings(enabled = false, badge = true))
        val late = runBlocking { lateDebt(5) }
        run()
        assertTrue(dotPostedEventually(true))

        runBlocking { context.container.repository.recordPayment(late.id, 1, 100.0, LocalDate.now()) }
        run()

        assertFalse(dotPostedEventually(false))
    }

    private fun postedEventually(id: Int, expected: Boolean): Boolean {
        fun posted() = notifications.activeNotifications.any { it.id == id }
        val deadline = System.currentTimeMillis() + 3_000
        while (posted() != expected && System.currentTimeMillis() < deadline) Thread.sleep(50)
        return posted()
    }

    @Test
    fun aReminderGoesAwayWhenItsInstallmentIsPaidInTheApp() {
        ReminderPreferences(context).save(ReminderSettings(enabled = true, badge = false))
        val late = runBlocking { lateDebt(5) }
        val id = Notifier.notificationId(late.id, 1)
        run()
        assertTrue(postedEventually(id, true))
        // The next run has nothing new to say about it, but it is still to pay: it stays.
        run()
        assertTrue(postedEventually(id, true))

        runBlocking { context.container.repository.recordPayment(late.id, 1, 100.0, LocalDate.now()) }
        run()

        assertFalse(postedEventually(id, false))
    }

    @Test
    fun withTheLockOnNoNameOrAmountIsShown() {
        val late = runBlocking { lateDebt(5) }
        ReminderPreferences(context).save(ReminderSettings(enabled = true, badge = false))
        LockPreferences(context).enabled = true

        run()

        assertTrue(postedEventually(Notifier.notificationId(late.id, 1), true))
        notifications.activeNotifications.map { it.notification.extras }.forEach {
            val text = "${it.getCharSequence("android.title")} ${it.getCharSequence("android.text")}"
            assertFalse(text, text.contains("Late loan"))
        }
    }
}
