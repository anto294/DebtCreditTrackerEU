package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context
import com.drsprojects.monitoraggiocreditidebiti.domain.Counterparties

/**
 * Names the user removed from the counterparty suggestions.
 * Positions keep their counterparty; the name just stops being suggested until it is entered again.
 */
class CounterpartyPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("counterparties", Context.MODE_PRIVATE)

    fun hidden(): Set<String> = prefs.getStringSet(KEY_HIDDEN, emptySet()).orEmpty().toSet()

    fun hide(name: String) = update { it + Counterparties.key(name) }

    fun unhide(name: String) = update { it - Counterparties.key(name) }

    private fun update(change: (Set<String>) -> Set<String>) {
        prefs.edit().putStringSet(KEY_HIDDEN, change(hidden())).apply()
    }

    private companion object {
        const val KEY_HIDDEN = "hidden"
    }
}
