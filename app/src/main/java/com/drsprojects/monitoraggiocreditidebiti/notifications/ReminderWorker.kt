package com.drsprojects.monitoraggiocreditidebiti.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.drsprojects.monitoraggiocreditidebiti.data.AppDatabase
import com.drsprojects.monitoraggiocreditidebiti.data.LedgerRepository
import com.drsprojects.monitoraggiocreditidebiti.domain.Reminders
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Periodic check: records automatic payments and notifies upcoming due dates. */
open class ReminderWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val preferences = ReminderPreferences(applicationContext)
        val settings = preferences.load()
        if (!settings.enabled || !Notifier.hasPermission(applicationContext)) return Result.success()

        val dao = AppDatabase.get(applicationContext).dao()
        val today = LocalDate.now()
        LedgerRepository(dao).syncDueDates(today)
        val reminders = Reminders.due(dao.positionsOnce(), dao.paymentsOnce(), today, settings.leadDays)
        val shown = preferences.shownKeys()
        reminders.filterNot { it.key in shown }.forEach { Notifier.show(applicationContext, it) }
        // Only current keys are kept, so the list does not grow forever.
        preferences.markShown(reminders.map { it.key }.toSet())
        return Result.success()
    }

    companion object {
        private const val PERIODIC = "reminders"
        private const val IMMEDIATE = "reminders-immediate"

        fun schedule(context: Context, enabled: Boolean) {
            val manager = WorkManager.getInstance(context)
            if (!enabled) {
                manager.cancelUniqueWork(PERIODIC)
                manager.cancelUniqueWork(IMMEDIATE)
                return
            }
            manager.enqueueUniquePeriodicWork(
                PERIODIC,
                ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<ReminderWorker>(12, TimeUnit.HOURS).build(),
            )
            manager.enqueueUniqueWork(
                IMMEDIATE,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<ReminderWorker>().build(),
            )
        }
    }
}
