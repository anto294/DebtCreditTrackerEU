package com.drsprojects.monitoraggiocreditidebiti.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorRes
import com.drsprojects.monitoraggiocreditidebiti.MainActivity
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.container
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Analytics
import com.drsprojects.monitoraggiocreditidebiti.security.LockPreferences
import com.drsprojects.monitoraggiocreditidebiti.ui.Format
import com.drsprojects.monitoraggiocreditidebiti.ui.inAppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Home screen widget with the next installments to pay or receive. */
class NextDueWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        // Reading the database must not block the main thread: finish the broadcast when done.
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NextDueWidget.render(context, manager, appWidgetIds)
            } catch (_: Exception) {
                // A widget refresh is cosmetic: it must never crash the app.
            } finally {
                pending.finish()
            }
        }
    }
}

object NextDueWidget {

    private const val ROWS = 3
    private val rowIds = intArrayOf(R.id.widget_row_1, R.id.widget_row_2, R.id.widget_row_3)
    private val nameIds = intArrayOf(R.id.widget_name_1, R.id.widget_name_2, R.id.widget_name_3)
    private val dateIds = intArrayOf(R.id.widget_date_1, R.id.widget_date_2, R.id.widget_date_3)
    private val amountIds = intArrayOf(R.id.widget_amount_1, R.id.widget_amount_2, R.id.widget_amount_3)

    /** Refreshes every placed widget: call it when data changes or the app is left. */
    fun update(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, NextDueWidgetProvider::class.java))
        if (ids.isEmpty()) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                render(context, manager, ids)
            } catch (_: Exception) {
                // Same as above.
            }
        }
    }

    suspend fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = views(context)
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    /** What the widget shows now. */
    internal suspend fun views(context: Context): RemoteViews {
        val app = context.applicationContext
        val texts = app.inAppLanguage()
        val views = RemoteViews(app.packageName, R.layout.widget_next_due)
        // Also the title: the launcher reads the text of the layout in the language of the phone.
        views.setTextViewText(R.id.widget_title, texts.getString(R.string.widget_title))
        views.setOnClickPendingIntent(
            R.id.widget_root,
            PendingIntent.getActivity(
                app, 0, MainActivity.openIntent(app),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ),
        )
        rowIds.forEach { views.setViewVisibility(it, View.GONE) }
        views.setViewVisibility(R.id.widget_message, View.GONE)

        if (LockPreferences(app).enabled) {
            // With the app lock on, amounts must not be readable from the home screen.
            showMessage(views, texts.getString(R.string.widget_locked))
        } else {
            val dao = app.container.dao
            val today = LocalDate.now()
            // Without it an installment recorded automatically looked overdue here until the app was opened.
            app.container.repository.syncDueDates(today)
            val upcoming = Analytics.overview(dao.positionsOnce(), dao.paymentsOnce(), today, ROWS).upcoming
            if (upcoming.isEmpty()) {
                showMessage(views, texts.getString(R.string.widget_empty))
            } else {
                upcoming.forEachIndexed { i, item ->
                    val debt = item.position.type == PositionType.DEBT
                    val overdue = item.installment.dueDate.isBefore(today)
                    views.setViewVisibility(rowIds[i], View.VISIBLE)
                    views.setTextViewText(nameIds[i], item.position.name)
                    val date = Format.date(item.installment.dueDate)
                    views.setTextViewText(
                        dateIds[i],
                        if (overdue) texts.getString(R.string.widget_overdue, date) else date,
                    )
                    views.setTextViewText(amountIds[i], Format.money(item.remaining))
                    views.setAmountColor(app, amountIds[i], if (debt) R.color.widget_debt else R.color.widget_credit)
                }
            }
        }
        return views
    }

    /**
     * From Android 12 the launcher picks the color itself, light or dark: a color already resolved stayed the one of
     * the old theme, hard to read on the new background, until the next refresh.
     */
    private fun RemoteViews.setAmountColor(context: Context, viewId: Int, @ColorRes color: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setColor(viewId, "setTextColor", color)
        } else {
            setTextColor(viewId, context.getColor(color))
        }
    }

    private fun showMessage(views: RemoteViews, text: String) {
        views.setTextViewText(R.id.widget_message, text)
        views.setViewVisibility(R.id.widget_message, View.VISIBLE)
    }
}
