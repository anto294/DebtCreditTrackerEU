package com.drsprojects.monitoraggiocreditidebiti.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.drsprojects.monitoraggiocreditidebiti.MainActivity
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Reminder
import com.drsprojects.monitoraggiocreditidebiti.ui.Format

object Notifier {

    private const val CHANNEL = "scadenze"

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun notificationId(positionId: Long, installmentNumber: Int): Int = "$positionId-$installmentNumber".hashCode()

    @SuppressLint("MissingPermission")
    fun show(context: Context, reminder: Reminder) {
        if (!hasPermission(context)) return
        createChannel(context)
        val position = reminder.position
        val number = reminder.installment.number
        val days = reminder.daysLeft
        val text = when {
            days == 0 -> context.getString(R.string.scade_oggi, number)
            days > 0 -> context.resources.getQuantityString(R.plurals.scade_tra, days, days, number)
            else -> context.getString(R.string.scaduta_il, number, Format.date(reminder.installment.dueDate))
        }
        val id = notificationId(position.id, number)
        val open = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val settle = PendingIntent.getBroadcast(
            context,
            id,
            Intent(context, MarkPaidReceiver::class.java)
                .putExtra(MarkPaidReceiver.POSITION_ID, position.id)
                .putExtra(MarkPaidReceiver.INSTALLMENT, number),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val action = if (position.type == PositionType.DEBT) R.string.segna_pagata else R.string.segna_incassata
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notifica)
            .setContentTitle("${position.name}: ${Format.money(reminder.installment.amount)}")
            .setContentText(text)
            .setContentIntent(open)
            // Names and amounts are hidden on the lock screen.
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .addAction(0, context.getString(action), settle)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    CHANNEL,
                    context.getString(R.string.canale_scadenze),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }
    }
}
