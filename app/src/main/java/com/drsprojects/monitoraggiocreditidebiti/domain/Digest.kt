package com.drsprojects.monitoraggiocreditidebiti.domain

import com.drsprojects.monitoraggiocreditidebiti.data.Income
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import java.time.LocalDate
import java.time.YearMonth

/** Month at a glance, shown once a month as a notification. */
data class MonthlyDigest(
    val month: YearMonth,
    val toPay: Double,
    val toReceive: Double,
    /** Share of income going to installments; null without income. */
    val loadPercent: Double?,
) {
    val isEmpty: Boolean get() = toPay <= 0 && toReceive <= 0

    /** True when installments take more of the income than [threshold] percent. */
    fun isHeavy(threshold: Double): Boolean = loadPercent?.let { it > threshold } == true
}

object Digest {

    fun monthly(
        positions: List<Position>,
        payments: List<Payment>,
        incomes: List<Income>,
        today: LocalDate,
    ): MonthlyDigest {
        val overview = Analytics.overview(positions, payments, today)
        return MonthlyDigest(
            month = YearMonth.from(today),
            toPay = overview.toPayThisMonth,
            toReceive = overview.toReceiveThisMonth,
            loadPercent = Analytics.incomeLoad(positions, payments, incomes, today).percent,
        )
    }
}
