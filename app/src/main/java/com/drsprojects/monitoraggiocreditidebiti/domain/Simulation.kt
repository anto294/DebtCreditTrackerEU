package com.drsprojects.monitoraggiocreditidebiti.domain

import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.Prepayment
import java.time.LocalDate

/** Result of an extra repayment compared with leaving the schedule as it is. */
data class PrepaymentOutcome(
    /** Interest not paid thanks to the extra repayment (never negative). */
    val interestSaved: Double,
    /** Installments no longer due (zero when the term is kept and the installment shrinks). */
    val installmentsSaved: Int,
    /** Installment amount right after the extra repayment. */
    val newInstallment: Double?,
    val newEndDate: LocalDate?,
    val oldEndDate: LocalDate?,
)

object Simulation {

    /** What-if: the schedule of [position] with [prepayment] added, compared with the current one. */
    fun prepayment(position: Position, prepayment: Prepayment): PrepaymentOutcome {
        val before = Amortization.schedule(position)
        val after = Amortization.schedule(position.copy(prepayments = position.prepayments + prepayment))
        val following = after.firstOrNull { prepayment.changes(it.number, it.dueDate) }
        return PrepaymentOutcome(
            interestSaved = (before.sumOf { it.interestPart } - after.sumOf { it.interestPart }).coerceAtLeast(0.0),
            installmentsSaved = (before.size - after.size).coerceAtLeast(0),
            newInstallment = following?.amount,
            newEndDate = after.lastOrNull()?.dueDate,
            oldEndDate = before.lastOrNull()?.dueDate,
        )
    }
}
