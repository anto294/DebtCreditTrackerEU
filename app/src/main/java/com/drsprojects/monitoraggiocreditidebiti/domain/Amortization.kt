package com.drsprojects.monitoraggiocreditidebiti.domain

import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PrepaymentEffect
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.pow

/** A single installment of the amortization schedule. */
data class Installment(
    val number: Int,
    val dueDate: LocalDate,
    /** Total to pay: principal, interest and fee. */
    val amount: Double,
    val principalPart: Double,
    val interestPart: Double,
    val balanceAfter: Double,
    val annualRate: Double = 0.0,
    val fee: Double = 0.0,
)

data class PositionSummary(
    /** Amount of the next open installment (or of the last one, if all is settled). */
    val currentInstallment: Double,
    val paidCount: Int,
    val totalCount: Int,
    /** Principal still to be paid back (debt) or received (credit). */
    val balance: Double,
    val totalInterest: Double,
    val nextInstallment: Installment?,
    val overdueCount: Int,
    /** Due date of the last installment: the day this position is over. */
    val endDate: LocalDate? = null,
) {
    /** No installments left to settle. */
    val isClosed: Boolean get() = nextInstallment == null

    /** Share of the installments settled, from 0 to 1. Repaid in full before the first one, there are none: all done. */
    val progress: Float get() = if (totalCount == 0) 1f else paidCount.toFloat() / totalCount
}

/** The most an extra payment can repay on a given day, and the first installment it changes. */
data class Repayable(val amount: Double, val fromInstallment: Int)

/** Changes needed to the payments after the schedule changes. */
data class Reconciliation(
    val toUpdate: List<Payment>,
    val toDelete: List<Int>,
)

/**
 * Annuity amortization: constant installment, interest on the outstanding balance.
 * Supports rate changes, extra repayments, a custom first due date and fees.
 */
object Amortization {

    fun toCents(value: Double): Double =
        BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()

    /** Principal plus interest of a constant installment (fees excluded). */
    fun monthlyPayment(principal: Double, annualRate: Double, months: Int): Double {
        if (months <= 0 || principal <= 0.0) return 0.0
        val rate = annualRate / 100.0 / 12.0
        val exact = if (rate == 0.0) principal / months else principal * rate / (1 - (1 + rate).pow(-months))
        return toCents(exact)
    }

    fun dueDate(position: Position, number: Int): LocalDate =
        position.firstDueDate?.plusMonths(number - 1L) ?: position.startDate.plusMonths(number.toLong())

    /**
     * The schedule is a pure function of the position, and the screens ask for it many times per frame
     * (list, summary, overview, reminders): the latest ones are remembered.
     */
    fun schedule(position: Position): List<Installment> =
        synchronized(cache) { cache[position] } ?: compute(position).also { synchronized(cache) { cache[position] = it } }

    private const val CACHE_SIZE = 64

    private val cache = object : LinkedHashMap<Position, List<Installment>>(CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Position, List<Installment>>) =
            size > CACHE_SIZE
    }

    private fun compute(position: Position): List<Installment> {
        // The limit also protects against positions saved with absurd terms.
        if (position.termMonths !in 1..Term.MAX_MONTHS || position.principal <= 0.0) return emptyList()
        var balance = toCents(position.principal)
        var rate = position.annualRate
        var lastNumber = position.termMonths
        var payment = monthlyPayment(balance, rate, lastNumber)
        val prepayments = position.prepayments.sortedBy { it.date }
        var nextPrepayment = 0
        val result = mutableListOf<Installment>()
        var number = 1

        while (number <= lastNumber && balance > 0.0) {
            val date = dueDate(position, number)
            // Extra repayments made before this due date.
            while (nextPrepayment < prepayments.size && prepayments[nextPrepayment].changes(number, date)) {
                val prepayment = prepayments[nextPrepayment++]
                balance = toCents((balance - prepayment.amount).coerceAtLeast(0.0))
                if (balance <= 0.0) break
                if (prepayment.effect == PrepaymentEffect.REDUCE_PAYMENT) {
                    payment = monthlyPayment(balance, rate, lastNumber - number + 1)
                } else {
                    lastNumber = minOf(lastNumber, number - 1 + monthsNeeded(balance, rate, payment))
                }
            }
            if (balance <= 0.0) break

            position.rateChanges.lastOrNull { it.fromInstallment == number }?.let {
                rate = it.annualRate
                payment = monthlyPayment(balance, rate, lastNumber - number + 1)
            }

            val interest = toCents(balance * rate / 1200.0)
            // The last installment clears the balance, absorbing rounding differences.
            val principalPart = if (number >= lastNumber) {
                balance
            } else {
                toCents((payment - interest).coerceIn(0.0, balance))
            }
            balance = toCents(balance - principalPart)
            result += Installment(
                number = number,
                dueDate = date,
                amount = toCents(interest + principalPart + position.installmentFee),
                principalPart = principalPart,
                interestPart = interest,
                balanceAfter = balance,
                annualRate = rate,
                fee = position.installmentFee,
            )
            number++
        }
        return result
    }

    /** Installments needed to clear [balance] paying [payment] each month. */
    private fun monthsNeeded(balance: Double, annualRate: Double, payment: Double): Int {
        val rate = annualRate / 1200.0
        if (payment <= balance * rate || payment <= 0.0) return Term.MAX_MONTHS
        val months = if (rate == 0.0) balance / payment else -ln(1 - balance * rate / payment) / ln(1 + rate)
        return ceil(months - 1e-3).toInt().coerceAtLeast(1)
    }

    /**
     * APRC in percent: the annual rate equating the net amount received to the present value of
     * the installments including fees (EU consumer credit formula, 365-day year).
     * Extra repayments are ignored. Null if it cannot be computed.
     */
    fun aprc(position: Position): Double? {
        val net = position.principal - position.upfrontFees
        val installments = schedule(position.copy(prepayments = emptyList()))
        if (net <= 0.0 || installments.isEmpty()) return null
        val flows = installments.map { ChronoUnit.DAYS.between(position.startDate, it.dueDate) / 365.0 to it.amount }
        fun difference(i: Double) = flows.sumOf { (years, amount) -> amount / (1 + i).pow(years) } - net
        var low = -0.5
        var high = 10.0
        if (difference(low) < 0 || difference(high) > 0) return null
        repeat(100) {
            val middle = (low + high) / 2
            if (difference(middle) > 0) low = middle else high = middle
        }
        // Never negative, as rates and fees are not: without them the search stops just below zero.
        return ((low + high) / 2 * 100).coerceAtLeast(0.0)
    }

    /**
     * Payments to record automatically: installments due no later than [today] and not yet
     * recorded. Empty unless the position is active and has automatic payment.
     */
    fun automaticPayments(position: Position, existing: List<Payment>, today: LocalDate): List<Payment> =
        if (position.autoPay && !position.archived) dueUnrecorded(position, existing, today) else emptyList()

    /**
     * Installments assumed already paid when a past date is entered: those due up to [today].
     * When editing a position ([previous]) only those that a change of the due dates moves into the past count,
     * so installments already in arrears stay so, and a longer term alone settles nothing.
     */
    fun assumedPastPayments(
        position: Position,
        existing: List<Payment>,
        today: LocalDate,
        previous: Position? = null,
    ): List<Payment> {
        if (previous != null && dueDate(previous, 1) == dueDate(position, 1)) return emptyList()
        val dueBefore = previous?.let { dueCount(it, today) } ?: 0
        return dueUnrecorded(position, existing, today).filter { it.installmentNumber > dueBefore }
    }

    /** Number of installments due no later than [today]. */
    fun dueCount(position: Position, today: LocalDate): Int =
        schedule(position).count { !it.dueDate.isAfter(today) }

    private fun dueUnrecorded(position: Position, existing: List<Payment>, today: LocalDate): List<Payment> {
        val recorded = existing.map { it.installmentNumber }.toSet()
        return schedule(position)
            .filter { it.number !in recorded && !it.dueDate.isAfter(today) }
            .map {
                Payment(
                    positionId = position.id,
                    installmentNumber = it.number,
                    paidOn = it.dueDate,
                    amount = it.amount,
                    automatic = true,
                )
            }
    }

    /** True if the amount does not cover the installment. */
    fun isPartial(amount: Double, installment: Installment): Boolean = toCents(amount) < installment.amount

    /**
     * True if the [record] settles the installment: paid in full, or in part with an amount that covers it now, because
     * a new rate or an extra payment has lowered it. Never stored: the installment opens again if that change is undone.
     */
    fun isSettled(installment: Installment, record: Payment?): Boolean =
        record != null && !record.voided && !(record.partial && isPartial(record.amount, installment))

    /** True if data affecting amounts or due dates changed. */
    fun scheduleChanged(before: Position, after: Position): Boolean =
        before.principal != after.principal ||
            before.annualRate != after.annualRate ||
            before.termMonths != after.termMonths ||
            before.startDate != after.startDate ||
            before.firstDueDate != after.firstDueDate ||
            before.installmentFee != after.installmentFee ||
            before.rateChanges != after.rateChanges ||
            before.prepayments != after.prepayments

    /**
     * Realigns only automatic payments to the new schedule: updates amount and date, deletes those
     * no longer due or beyond the term. User payments and voided installments are left unchanged.
     */
    fun reconcile(position: Position, existing: List<Payment>, today: LocalDate): Reconciliation {
        val installments = schedule(position).associateBy { it.number }
        val toUpdate = mutableListOf<Payment>()
        val toDelete = mutableListOf<Int>()
        for (payment in existing.filter { it.automatic && !it.voided }) {
            val installment = installments[payment.installmentNumber]
            if (installment == null || installment.dueDate.isAfter(today)) {
                toDelete += payment.installmentNumber
            } else {
                val updated = payment.copy(amount = installment.amount, paidOn = installment.dueDate)
                if (updated != payment) toUpdate += updated
            }
        }
        return Reconciliation(toUpdate, toDelete)
    }

    fun summarize(position: Position, payments: List<Payment>, today: LocalDate): PositionSummary {
        val installments = schedule(position)
        val recorded = payments.filterNot { it.voided }.associateBy { it.installmentNumber }
        val (paid, open) = installments.partition { isSettled(it, recorded[it.number]) }
        return PositionSummary(
            currentInstallment = (open.firstOrNull() ?: installments.lastOrNull())?.amount ?: 0.0,
            paidCount = paid.size,
            totalCount = installments.size,
            balance = principalLeft(open, recorded),
            totalInterest = installments.sumOf { it.interestPart },
            nextInstallment = open.firstOrNull(),
            overdueCount = open.count { it.dueDate.isBefore(today) },
            endDate = installments.lastOrNull()?.dueDate,
        )
    }

    /** Principal still to settle in the [open] installments: a partial payment goes to the fee and the interest first. */
    private fun principalLeft(open: List<Installment>, recorded: Map<Int, Payment>): Double = toCents(
        open.sumOf {
            val partial = recorded[it.number]?.amount ?: 0.0
            it.principalPart - (partial - it.interestPart - it.fee).coerceIn(0.0, it.principalPart)
        },
    )

    /**
     * What an extra payment made on [date] can repay. The installments already due that day are left out: they stay to
     * be paid as they are, and repaying them here too would count them twice. The ones paid ahead of their due date
     * are not changed either.
     */
    fun repayable(position: Position, payments: List<Payment>, date: LocalDate): Repayable {
        val recorded = payments.filterNot { it.voided }.associateBy { it.installmentNumber }
        val (settled, open) = schedule(position).partition { isSettled(it, recorded[it.number]) }
        val paidByThen = settled.lastOrNull { !recorded.getValue(it.number).paidOn.isAfter(date) }?.number ?: 0
        fun changes(installment: Installment) = installment.dueDate.isAfter(date) && installment.number > paidByThen
        return Repayable(
            amount = principalLeft(open.filter(::changes), recorded),
            fromInstallment = schedule(position).firstOrNull(::changes)?.number ?: 1,
        )
    }
}
