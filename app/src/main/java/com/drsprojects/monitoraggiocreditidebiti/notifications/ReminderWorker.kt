package com.drsprojects.monitoraggiocreditidebiti.notifications

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.container
import com.drsprojects.monitoraggiocreditidebiti.data.Income
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.domain.Digest
import com.drsprojects.monitoraggiocreditidebiti.ui.Format
import com.drsprojects.monitoraggiocreditidebiti.ui.LoadPreferences
import com.drsprojects.monitoraggiocreditidebiti.ui.inAppLanguage
import com.drsprojects.monitoraggiocreditidebiti.domain.Pending
import com.drsprojects.monitoraggiocreditidebiti.domain.Reminders
import com.drsprojects.monitoraggiocreditidebiti.domain.SubscriptionReminder
import com.drsprojects.monitoraggiocreditidebiti.domain.Subscriptions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/** Periodic check: records automatic payments and notifies upcoming due dates. */
open class ReminderWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {

    /** What the notifications are written with: in the language chosen for the app. */
    private val texts by lazy { applicationContext.inAppLanguage() }

    /**
     * One run at a time: the daily check and the one after the app is left can start together, and the slower one
     * would post again, from data read before, a reminder that the other has just removed.
     */
    override suspend fun doWork(): Result = oneAtATime.withLock { check() }

    private suspend fun check(): Result {
        val preferences = ReminderPreferences(applicationContext)
        val settings = preferences.load()
        if (settings.isActive) keepTheMorningHour()
        val container = applicationContext.container
        val dao = container.dao
        val today = LocalDate.now()
        // Before anything else: the automatic payments do not depend on the notifications being allowed.
        container.repository.syncDueDates(today)
        // The reminders and the dot on the icon are separate settings; both need the permission.
        if (!settings.isActive || !Notifier.hasPermission(applicationContext)) return Result.success()

        // One read of each table for the whole run.
        val positions = dao.positionsOnce()
        val payments = dao.paymentsOnce()
        var current = emptySet<Int>()
        if (settings.enabled) {
            val reminders = Reminders.due(positions, payments, today, settings.leadDays, settings.overdueEvery)
            val shown = preferences.shownKeys()
            reminders.filterNot { it.key in shown }.forEach { Notifier.show(texts, it) }
            val renewals = Subscriptions.reminders(dao.subscriptionsOnce(), today, settings.leadDays)
            renewals.filterNot { it.key in shown }.forEach { showRenewal(it) }
            // Only current keys are kept, so the list does not grow forever.
            preferences.markShown(reminders.map { it.key }.toSet() + renewals.map { it.key })
            showMonthlyNotices(preferences, positions, payments, dao.incomesOnce(), today)
            // An installment is reminded in some days only, but its notification stays true until it is settled.
            current = Reminders.toSettle(positions, payments, today)
                .map { (position, installment) -> Notifier.notificationId(position.id, installment.number) }
                .toSet() + renewals.map { it.key.hashCode() }
        }
        Notifier.removeOutdated(applicationContext, current)
        // The dot on the app icon follows the notification: it is posted while something is due or late.
        val pending = Pending.summarize(positions, payments, today)
        if (settings.badge && !pending.isEmpty) {
            Notifier.showPending(texts, pending)
        } else {
            Notifier.clearPending(applicationContext)
        }
        return Result.success()
    }

    /**
     * WorkManager repeats a daily work 24 hours after its last run, however late that was: a phone turned off one
     * morning moved the check to the afternoon for good. After each daily run the next one goes back to the morning.
     */
    private suspend fun keepTheMorningHour() {
        val manager = WorkManager.getInstance(applicationContext)
        // Not from a run after the app was left, nor for a check the user has just turned off.
        val daily = manager.getWorkInfosForUniqueWorkFlow(PERIODIC).first()
            .any { it.id == id && it.state == WorkInfo.State.RUNNING }
        if (daily) enqueueDaily(manager, ExistingPeriodicWorkPolicy.UPDATE)
    }

    private fun showRenewal(renewal: SubscriptionReminder) {
        val whenText = if (renewal.daysLeft == 0) {
            texts.getString(R.string.subscription_today)
        } else {
            texts.resources.getQuantityString(R.plurals.subscription_in_days, renewal.daysLeft, renewal.daysLeft)
        }
        val text = texts.getString(
            R.string.subscription_reminder_text,
            renewal.subscription.name,
            Format.money(renewal.subscription.amount),
            whenText,
        )
        Notifier.showSummary(
            texts,
            renewal.key.hashCode(),
            texts.getString(R.string.subscription_reminder_title),
            text,
            monthly = false,
        )
    }

    /** Once a month: the summary of what is due and, if needed, the warning about heavy installments. */
    private fun showMonthlyNotices(
        preferences: ReminderPreferences,
        positions: List<Position>,
        payments: List<Payment>,
        incomes: List<Income>,
        today: LocalDate,
    ) {
        val digest = Digest.monthly(positions, payments, incomes, today)
        val month = digest.month.toString()
        if (!digest.isEmpty && preferences.digestMonth != month) {
            val text = texts.getString(
                R.string.digest_text,
                Format.money(digest.toPay),
                Format.money(digest.toReceive),
            )
            Notifier.showSummary(texts, Notifier.DIGEST_ID, texts.getString(R.string.digest_title), text)
            preferences.digestMonth = month
        }
        val threshold = LoadPreferences(applicationContext).threshold()
        val percent = digest.loadPercent
        if (percent != null && digest.isHeavy(threshold) && preferences.loadAlertMonth != month) {
            val text = texts.getString(
                R.string.load_alert_text,
                Format.percent(percent),
                Format.percent(threshold),
            )
            Notifier.showSummary(texts, Notifier.LOAD_ALERT_ID, texts.getString(R.string.load_alert_title), text)
            preferences.loadAlertMonth = month
        }
    }

    companion object {
        private const val PERIODIC = "reminders"
        private const val IMMEDIATE = "reminders-immediate"
        private val oneAtATime = Mutex()

        /** Hour of the day (local time) at which the daily check runs. */
        const val MORNING_HOUR = 9

        /** The next [MORNING_HOUR] of the clock on the wall, also across a change of daylight saving time. */
        internal fun nextMorning(now: ZonedDateTime): ZonedDateTime {
            val today = now.toLocalDate().atTime(MORNING_HOUR, 0).atZone(now.zone)
            return if (today.isAfter(now)) today else now.toLocalDate().plusDays(1).atTime(MORNING_HOUR, 0).atZone(now.zone)
        }

        /** Runs the check now, e.g. after the data changed, so the icon dot is up to date. */
        fun runNow(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<ReminderWorker>().build(),
            )
        }

        /** Starts the daily check when [active] (reminders or dot on), otherwise stops it and clears what it posted. */
        fun schedule(context: Context, active: Boolean) {
            val manager = WorkManager.getInstance(context)
            if (!active) {
                manager.cancelUniqueWork(PERIODIC)
                manager.cancelUniqueWork(IMMEDIATE)
                NotificationManagerCompat.from(context).cancelAll()
                return
            }
            enqueueDaily(manager, ExistingPeriodicWorkPolicy.UPDATE)
            runNow(context)
        }

        /**
         * Makes sure the daily check exists (e.g. after an update or a restore) without moving it if it
         * is already scheduled. Cheap: called when the process starts.
         */
        fun ensureScheduled(context: Context) {
            if (ReminderPreferences(context).load().isActive) {
                enqueueDaily(WorkManager.getInstance(context), ExistingPeriodicWorkPolicy.KEEP)
            }
        }

        // Once a day, in the morning: a 12 hour period would notify at whatever hour the user switched it on.
        private fun enqueueDaily(manager: WorkManager, policy: ExistingPeriodicWorkPolicy) {
            manager.enqueueUniquePeriodicWork(
                PERIODIC,
                policy,
                PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
                    .setNextScheduleTimeOverride(nextMorning(ZonedDateTime.now()).toInstant().toEpochMilli())
                    .build(),
            )
        }
    }
}
