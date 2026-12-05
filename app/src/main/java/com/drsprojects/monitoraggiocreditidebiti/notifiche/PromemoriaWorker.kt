package com.drsprojects.monitoraggiocreditidebiti.notifiche

import android.content.Context
import androidx.annotation.Keep
import androidx.work.WorkerParameters
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderWorker

/** WorkManager persists the old class name for reminders scheduled before the rename. */
@Keep
class PromemoriaWorker(context: Context, parameters: WorkerParameters) : ReminderWorker(context, parameters)
