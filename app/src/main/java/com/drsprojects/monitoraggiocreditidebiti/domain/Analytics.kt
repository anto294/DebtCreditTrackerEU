package com.drsprojects.monitoraggiocreditidebiti.domain

import com.drsprojects.monitoraggiocreditidebiti.data.Category
import com.drsprojects.monitoraggiocreditidebiti.data.Income
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import java.text.Normalizer
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** An open installment together with its position and with what is left of it after a partial payment. */
data class DueItem(val position: Position, val installment: Installment, val remaining: Double = installment.amount)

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

/** Weight of the monthly installments on the user's monthly income. */
data class IncomeLoad(
    val monthlyIncome: Double,
    val monthlyInstallments: Double,
    /** Open debts with their monthly installment, largest first. */
    val debts: List<Pair<Position, Double>>,
) {
    /** Percentage of income absorbed by installments; null without income. */
    val percent: Double? get() = if (monthlyIncome > 0) monthlyInstallments / monthlyIncome * 100 else null

    /** Percentage of income absorbed by a single installment; null without income. */
    fun percentOf(installment: Double): Double? =
        if (monthlyIncome > 0) installment / monthlyIncome * 100 else null
}

/** Installments falling in one month: what to pay and what to receive. */
data class MonthFlow(val month: YearMonth, val toPay: Double, val toReceive: Double)

/** Sort orders of the positions list. */
enum class PositionOrder { NEXT_DUE, BALANCE, NAME }

object Analytics {

    /** Current monthly installments of the open, non-archived debts compared with the income. */
    fun incomeLoad(
        positions: List<Position>,
        payments: List<Payment>,
        incomes: List<Income>,
        today: LocalDate,
    ): IncomeLoad {
        val byPosition = payments.groupBy { it.positionId }
        val debts = positions
            .filter { it.type == PositionType.DEBT && !it.archived }
            .map { it to Amortization.summarize(it, byPosition[it.id].orEmpty(), today) }
            .filter { !it.second.isClosed }
            .map { it.first to it.second.currentInstallment }
            .sortedByDescending { it.second }
        return IncomeLoad(
            monthlyIncome = incomes.sumOf { it.monthlyAmount },
            monthlyInstallments = debts.sumOf { it.second },
            debts = debts,
        )
    }

    /**
     * The day the last open position is over (the date of its last installment), or null if none is open.
     * Never before [today]: while installments are overdue, the money is still owed.
     */
    fun freeOn(summaries: Collection<PositionSummary>, today: LocalDate): LocalDate? =
        summaries.filterNot { it.isClosed }.mapNotNull { it.endDate }.maxOrNull()?.let { maxOf(it, today) }

    fun overview(
        positions: List<Position>,
        payments: List<Payment>,
        today: LocalDate,
        upcomingCount: Int = 10,
    ): Overview {
        val byPosition = payments.groupBy { it.positionId }
        val active = positions.filterNot { it.archived }
        val summaries = active.map { it to Amortization.summarize(it, byPosition[it.id].orEmpty(), today) }
        val open = active.flatMap { p ->
            val own = byPosition[p.id].orEmpty()
            openInstallments(p, own).map { DueItem(p, it, remaining(it, own)) }
        }
        val monthEnd = YearMonth.from(today).atEndOfMonth()

        fun outstanding(type: PositionType) =
            summaries.filter { it.first.type == type && !it.second.isClosed }.sumOf { it.second.balance }

        fun dueThisMonth(type: PositionType) = open
            .filter { it.position.type == type && !it.installment.dueDate.isAfter(monthEnd) }
            .sumOf { it.remaining }

        return Overview(
            outstandingDebts = outstanding(PositionType.DEBT),
            outstandingCredits = outstanding(PositionType.CREDIT),
            toPayThisMonth = dueThisMonth(PositionType.DEBT),
            toReceiveThisMonth = dueThisMonth(PositionType.CREDIT),
            upcoming = open.sortedBy { it.installment.dueDate }.take(upcomingCount),
        )
    }

    /**
     * Open installments month by month, starting from the current one: arrears are counted in the current
     * month, installments beyond [months] months are left out.
     */
    fun monthlyFlow(
        positions: List<Position>,
        payments: List<Payment>,
        today: LocalDate,
        months: Int = 12,
    ): List<MonthFlow> {
        val byPosition = payments.groupBy { it.positionId }
        val first = YearMonth.from(today)
        val pay = DoubleArray(months)
        val receive = DoubleArray(months)
        for (position in positions.filterNot { it.archived }) {
            val own = byPosition[position.id].orEmpty()
            for (installment in openInstallments(position, own)) {
                // Months between the current one and the due month, never before the current one.
                val index = ChronoUnit.MONTHS.between(first, YearMonth.from(installment.dueDate))
                    .toInt().coerceAtLeast(0)
                if (index >= months) break
                val amount = remaining(installment, own)
                if (position.type == PositionType.DEBT) pay[index] += amount else receive[index] += amount
            }
        }
        return List(months) { MonthFlow(first.plusMonths(it.toLong()), pay[it], receive[it]) }
    }

    /** Installments still to settle, in part or in full. */
    fun openInstallments(position: Position, payments: List<Payment>): List<Installment> {
        val recorded = payments.associateBy { it.installmentNumber }
        return Amortization.schedule(position).filterNot { Amortization.isSettled(it, recorded[it.number]) }
    }

    /** What is left to settle an installment, after any partial payment. */
    fun remaining(installment: Installment, payments: List<Payment>): Double {
        val partial = payments.firstOrNull { it.installmentNumber == installment.number && !it.voided && it.partial }
        return Amortization.toCents((installment.amount - (partial?.amount ?: 0.0)).coerceAtLeast(0.0))
    }

    /** Filters by text (name or counterparty, accent-insensitive) and category. */
    fun filter(positions: List<Position>, text: String, category: Category?): List<Position> {
        val query = normalize(text)
        return positions.filter {
            (category == null || it.category == category) &&
                (query.isEmpty() || normalize(it.name).contains(query) || normalize(it.counterparty).contains(query))
        }
    }

    /** Orders positions for the list; closed ones (no next due date) come last by due date. */
    fun sort(
        positions: List<Position>,
        summaries: Map<Position, PositionSummary>,
        order: PositionOrder,
    ): List<Position> = when (order) {
        PositionOrder.NEXT_DUE -> positions.sortedWith(
            compareBy(nullsLast()) { summaries[it]?.nextInstallment?.dueDate },
        )
        PositionOrder.BALANCE -> positions.sortedByDescending { summaries[it]?.balance ?: 0.0 }
        PositionOrder.NAME -> positions.sortedBy { normalize(it.name) }
    }

    /** Compiled once: it runs for every position at every key typed in the search field. */
    private val diacritics = Regex("\\p{Mn}+")

    private fun normalize(text: String): String =
        Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
            .replace(diacritics, "")
            .lowercase()
}
