package com.drsprojects.monitoraggiocreditidebiti.domain

import com.drsprojects.monitoraggiocreditidebiti.data.Category
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import java.text.Normalizer
import java.time.LocalDate
import java.time.YearMonth

/** An open installment together with its position. */
data class DueItem(val position: Position, val installment: Installment)

data class Overview(
    val outstandingDebts: Double,
    val outstandingCredits: Double,
    /** Open installments due this month, arrears included. */
    val toPayThisMonth: Double,
    val toReceiveThisMonth: Double,
    val upcoming: List<DueItem>,
) {
    /** Positive if credits exceed debts. */
    val netBalance: Double get() = outstandingCredits - outstandingDebts
}

object Analytics {

    fun overview(
        positions: List<Position>,
        payments: List<Payment>,
        today: LocalDate,
        upcomingCount: Int = 10,
    ): Overview {
        val byPosition = payments.groupBy { it.positionId }
        val active = positions.filterNot { it.archived }
        val summaries = active.map { it to Amortization.summarize(it, byPosition[it.id].orEmpty(), today) }
        val open = active.flatMap { p -> openInstallments(p, byPosition[p.id].orEmpty()).map { DueItem(p, it) } }
        val monthEnd = YearMonth.from(today).atEndOfMonth()

        fun outstanding(type: PositionType) =
            summaries.filter { it.first.type == type && !it.second.isClosed }.sumOf { it.second.balance }

        fun dueThisMonth(type: PositionType) = open
            .filter { it.position.type == type && !it.installment.dueDate.isAfter(monthEnd) }
            .sumOf { remaining(it.installment, byPosition[it.position.id].orEmpty()) }

        return Overview(
            outstandingDebts = outstanding(PositionType.DEBT),
            outstandingCredits = outstanding(PositionType.CREDIT),
            toPayThisMonth = dueThisMonth(PositionType.DEBT),
            toReceiveThisMonth = dueThisMonth(PositionType.CREDIT),
            upcoming = open.sortedBy { it.installment.dueDate }.take(upcomingCount),
        )
    }

    /** Installments without a full payment. */
    fun openInstallments(position: Position, payments: List<Payment>): List<Installment> {
        val settled = payments.filter { !it.voided && !it.partial }.map { it.installmentNumber }.toSet()
        return Amortization.schedule(position).filter { it.number !in settled }
    }

    /** What is left to settle an installment, after any partial payment. */
    private fun remaining(installment: Installment, payments: List<Payment>): Double {
        val partial = payments.firstOrNull { it.installmentNumber == installment.number && !it.voided && it.partial }
        return (installment.amount - (partial?.amount ?: 0.0)).coerceAtLeast(0.0)
    }

    /** Filters by text (name or counterparty, accent-insensitive) and category. */
    fun filter(positions: List<Position>, text: String, category: Category?): List<Position> {
        val query = normalize(text)
        return positions.filter {
            (category == null || it.category == category) &&
                (query.isEmpty() || normalize(it.name).contains(query) || normalize(it.counterparty).contains(query))
        }
    }

    private fun normalize(text: String): String =
        Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()
}
