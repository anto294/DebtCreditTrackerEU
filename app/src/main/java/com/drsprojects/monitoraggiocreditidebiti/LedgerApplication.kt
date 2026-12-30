package com.drsprojects.monitoraggiocreditidebiti

import android.app.Application
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderWorker
import com.drsprojects.monitoraggiocreditidebiti.ui.CurrencyPreferences
import com.drsprojects.monitoraggiocreditidebiti.ui.Format
import com.drsprojects.monitoraggiocreditidebiti.ui.applyLanguageToFormats

class LedgerApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        // Amounts are formatted by the screens, but also by the reminder worker and the widget, which can
        // start the process without any screen: the currency and the language are set before any of them runs.
        Format.currencyCode = CurrencyPreferences(this).code
        applyLanguageToFormats(this)
        ReminderWorker.ensureScheduled(this)
    }
}
