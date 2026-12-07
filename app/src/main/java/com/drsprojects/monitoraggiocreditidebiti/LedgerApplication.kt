package com.drsprojects.monitoraggiocreditidebiti

import android.app.Application
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderWorker
import com.drsprojects.monitoraggiocreditidebiti.ui.CurrencyPreferences
import com.drsprojects.monitoraggiocreditidebiti.ui.Format

class LedgerApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        // Amounts are formatted by the screens, but also by the reminder worker and the widget, which can
        // start the process without any screen: the currency is set before any of them runs.
        Format.currencyCode = CurrencyPreferences(this).code
        ReminderWorker.ensureScheduled(this)
    }
}
