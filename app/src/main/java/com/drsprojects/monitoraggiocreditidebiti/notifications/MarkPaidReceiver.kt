package com.drsprojects.monitoraggiocreditidebiti.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.drsprojects.monitoraggiocreditidebiti.container
import com.drsprojects.monitoraggiocreditidebiti.domain.Analytics
import com.drsprojects.monitoraggiocreditidebiti.security.LockPreferences
import com.drsprojects.monitoraggiocreditidebiti.widget.NextDueWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Notification action: records the full installment with today's date, if it is still to settle. Not exported.
 */
class MarkPaidReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // A notification posted before the lock was switched on may still carry the action.
        if (LockPreferences(context).enabled) return
        val positionId = intent.getLongExtra(POSITION_ID, 0L)
        val number = intent.getIntExtra(INSTALLMENT, 0)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = context.container
                // Paid meanwhile from the app: the amount and the date typed there must not be overwritten.
                val installment = container.dao.positionOnce(positionId)
                    ?.takeUnless { it.archived }
                    ?.let { Analytics.openInstallments(it, container.dao.paymentsFor(positionId)) }
                    ?.firstOrNull { it.number == number }
                if (installment != null) {
                    container.repository.recordPayment(positionId, number, installment.amount, LocalDate.now())
                }
                NotificationManagerCompat.from(context).cancel(Notifier.notificationId(positionId, number))
                // The home screen widget must not keep showing the installment that was just settled.
                NextDueWidget.update(context)
                // The icon dot must not stay for the installment that was just settled.
                ReminderWorker.runNow(context)
            } catch (_: Exception) {
                // The notification stays: the user can retry from it or from the app. A receiver must never crash the app.
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val POSITION_ID = "positionId"
        const val INSTALLMENT = "installment"
    }
}
