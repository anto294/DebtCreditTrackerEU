package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context

/** Stores the share of income, in percent, above which installments are flagged as heavy. */
class LoadPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun threshold(): Double = prefs.getFloat(KEY_THRESHOLD, DEFAULT_THRESHOLD.toFloat()).toDouble()

    fun setThreshold(percent: Double) {
        prefs.edit().putFloat(KEY_THRESHOLD, percent.coerceIn(MIN_THRESHOLD, MAX_THRESHOLD).toFloat()).apply()
    }

    companion object {
        const val DEFAULT_THRESHOLD = 35.0
        const val MIN_THRESHOLD = 1.0
        const val MAX_THRESHOLD = 100.0
        private const val KEY_THRESHOLD = "load_threshold"
    }
}
