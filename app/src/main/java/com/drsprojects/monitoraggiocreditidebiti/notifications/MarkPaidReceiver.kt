package com.drsprojects.monitoraggiocreditidebiti.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.drsprojects.monitoraggiocreditidebiti.data.AppDatabase
import com.drsprojects.monitoraggiocreditidebiti.data.LedgerRepository
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import com.drsprojects.monitoraggiocreditidebiti.security.LockPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Notification action: records the full installment with today's date. Not exported. */
class MarkPaidReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // A notification posted before the lock was switched on may still carry the action.
        if (LockPreferences(context).enabled) return
        val positionId = intent.getLongExtra(POSITION_ID, 0L)
        val number = intent.getIntExtra(INSTALLMENT, 0)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = AppDatabase.get(context)
                val installment = database.dao().positionOnce(positionId)
                    ?.takeUnless { it.archived }
                    ?.let { Amortization.schedule(it).getOrNull(number - 1) }
                if (installment != null) {
                    LedgerRepository.create(database).recordPayment(positionId, number, installment.amount, LocalDate.now())
                }
                NotificationManagerCompat.from(context).cancel(Notifier.notificationId(positionId, number))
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
