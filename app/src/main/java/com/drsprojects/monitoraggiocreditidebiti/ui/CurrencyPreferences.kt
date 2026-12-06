package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context
import com.drsprojects.monitoraggiocreditidebiti.data.Backup
import java.util.Currency

/**
 * Currencies offered in the settings: the ones of the European countries. Amounts are never converted between
 * them: the choice only decides the symbol and the format, so it is one currency for the whole ledger.
 */
object Currencies {
    val offered = listOf(
        "EUR", "CHF", "GBP", "SEK", "NOK", "DKK", "PLN", "CZK", "HUF", "RON", "BGN", "ISK",
    )

    fun isValid(code: String): Boolean = runCatching { Currency.getInstance(code) }.isSuccess
}

class CurrencyPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var code: String
        get() = prefs.getString(KEY, null)?.takeIf(Currencies::isValid) ?: Backup.DEFAULT_CURRENCY
        set(value) {
            prefs.edit().putString(KEY, value).apply()
        }

    private companion object {
        const val KEY = "currency"
    }
}
