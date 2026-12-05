package com.drsprojects.monitoraggiocreditidebiti.domain

enum class TermUnit { MONTHS, YEARS }

/** Conversion between the typed term (value and unit) and the stored months. */
object Term {

    /** 50 years: longer terms make no sense and would produce huge schedules. */
    const val MAX_MONTHS = 600

    fun toMonths(value: Int, unit: TermUnit): Int = if (unit == TermUnit.YEARS) value * 12 else value

    /** Months if the term is between 1 and [MAX_MONTHS], otherwise null. */
    fun validMonths(value: Int, unit: TermUnit): Int? {
        // Compare before multiplying, to avoid overflow.
        val max = if (unit == TermUnit.YEARS) MAX_MONTHS / 12 else MAX_MONTHS
        return if (value in 1..max) toMonths(value, unit) else null
    }

    /** Only exact multiples of 12 months are shown in years. */
    fun fromMonths(months: Int): Pair<Int, TermUnit> =
        if (months > 0 && months % 12 == 0) months / 12 to TermUnit.YEARS else months to TermUnit.MONTHS
}
