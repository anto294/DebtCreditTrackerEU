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
import com.drsprojects.monitoraggiocreditidebiti.domain.Pending
import com.drsprojects.monitoraggiocreditidebiti.domain.PendingSummary
import com.drsprojects.monitoraggiocreditidebiti.domain.Reminder
import com.drsprojects.monitoraggiocreditidebiti.security.LockPreferences
import com.drsprojects.monitoraggiocreditidebiti.ui.Format

/** Posts the notifications of the app, with the texts of the context it is given (see `inAppLanguage`). */
object Notifier {

    /** Installments and subscription renewals. */
    private const val CHANNEL = "due_dates"

    /** Monthly summary and income load warning: the user can silence them without losing the reminders. */
    private const val SUMMARIES_CHANNEL = "summaries"

    /** The icon dot: no sound, no pop-up. */
    private const val PENDING_CHANNEL = "pending"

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
            days == 0 -> context.getString(R.string.due_today, number)
            days > 0 -> context.resources.getQuantityString(R.plurals.due_in, days, days, number)
            else -> context.getString(R.string.overdue_on, number, Format.date(reminder.installment.dueDate))
        }
        val id = notificationId(position.id, number)
        val locked = LockPreferences(context).enabled
        val open = PendingIntent.getActivity(
            context,
            id,
            MainActivity.openIntent(context),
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
        val action = if (position.type == PositionType.DEBT) R.string.mark_paid else R.string.mark_received
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            // With the app lock on, names and amounts stay out of the notification shade too: the
            // lock screen visibility alone does not hide them once the phone is unlocked.
            .setContentTitle(
                if (locked) context.getString(R.string.app_name)
                else "${position.name}: ${Format.money(reminder.remaining)}",
            )
            .setContentText(if (locked) context.getString(R.string.notification_locked_text) else text)
            .setContentIntent(open)
            // Names and amounts are hidden on the lock screen.
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
        // With the app lock on, the data cannot be changed without authenticating: the action would skip it.
        if (!locked) builder.addAction(0, context.getString(action), settle)
        val notification = builder.build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    /** A plain informational notification that opens the app. */
    @SuppressLint("MissingPermission")
    fun showSummary(context: Context, id: Int, title: String, text: String, monthly: Boolean = true) {
        if (!hasPermission(context)) return
        createChannel(context)
        val open = PendingIntent.getActivity(
            context,
            id,
            MainActivity.openIntent(context),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        // Summaries carry names and amounts: with the app lock on they say nothing (see [show]).
        val locked = LockPreferences(context).enabled
        val notification = NotificationCompat.Builder(context, if (monthly) SUMMARIES_CHANNEL else CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (locked) context.getString(R.string.app_name) else title)
            .setContentText(if (locked) context.getString(R.string.notification_locked_text) else text)
            .setContentIntent(open)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    const val DIGEST_ID = 9001
    const val LOAD_ALERT_ID = 9002
    internal const val PENDING_ID = 9003
    private val SUMMARY_IDS = setOf(DIGEST_ID, LOAD_ALERT_ID, PENDING_ID)

    /**
     * Quiet notification that keeps the dot on the app icon. Its color goes from amber to deep red as the
     * oldest installment gets later; whether the launcher uses it for the dot is up to the launcher.
     */
    @SuppressLint("MissingPermission")
    fun showPending(context: Context, pending: PendingSummary) {
        if (!hasPermission(context)) return
        createChannel(context)
        val open = PendingIntent.getActivity(
            context,
            PENDING_ID,
            MainActivity.openIntent(context),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val text = if (pending.oldestDaysLate == 0) {
            context.getString(R.string.pending_due_today)
        } else {
            context.resources.getQuantityString(
                R.plurals.pending_days_late, pending.oldestDaysLate, pending.oldestDaysLate,
            )
        }
        val notification = NotificationCompat.Builder(context, PENDING_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(
                context.resources.getQuantityString(R.plurals.pending_title, pending.count, pending.count),
            )
            .setContentText(text)
            .setColor(Pending.color(pending.oldestDaysLate))
            .setNumber(pending.count)
            .setBadgeIconType(NotificationCompat.BADGE_ICON_SMALL)
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            // Amounts and names are not shown: only the count, and not on the lock screen.
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        NotificationManagerCompat.from(context).notify(PENDING_ID, notification)
    }

    fun clearPending(context: Context) {
        NotificationManagerCompat.from(context).cancel(PENDING_ID)
    }

    /**
     * Removes the reminders that are no longer true: the installment was paid from the app, the loan was archived
     * or deleted, the subscription has renewed. [current] holds the IDs of the ones to keep.
     */
    fun removeOutdated(context: Context, current: Set<Int>) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.activeNotifications
            // One with a tag is not ours: the system adds it to group the notifications of the app.
            .filter { it.tag == null && it.id !in current && it.id !in SUMMARY_IDS }
            .forEach { manager.cancel(it.id) }
    }

    /**
     * The channels are created once per process, and again only to rename them when the language of the app
     * changes: their names are in the system settings.
     */
    @Volatile
    private var channelsLanguage: String? = null

    private fun createChannel(context: Context) {
        val language = context.resources.configuration.locales[0].toLanguageTag()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && channelsLanguage != language) {
            channelsLanguage = language
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL,
                    context.getString(R.string.due_dates_channel),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    SUMMARIES_CHANNEL,
                    context.getString(R.string.summaries_channel),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    PENDING_CHANNEL,
                    context.getString(R.string.pending_channel),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply { setShowBadge(true) },
            )
        }
    }
}
