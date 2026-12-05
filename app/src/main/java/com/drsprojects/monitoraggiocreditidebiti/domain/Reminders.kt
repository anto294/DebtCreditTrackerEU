package com.drsprojects.monitoraggiocreditidebiti.domain

import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** An installment to notify. [key] identifies the reminder, so it is not repeated. */
data class Reminder(
    val key: String,
    val position: Position,
    val installment: Installment,
    val daysLeft: Int,
)

object Reminders {

    /** For how many days after the due date an unpaid installment is still notified. */
    private const val OVERDUE_DAYS = 3

    /**
     * At most one reminder per stage of each open installment: during the lead period,
     * on the due date and in the first days of delay.
     */
    fun due(positions: List<Position>, payments: List<Payment>, today: LocalDate, leadDays: Int): List<Reminder> {
        val byPosition = payments.groupBy { it.positionId }
        return positions.filterNot { it.archived }.flatMap { position ->
            Analytics.openInstallments(position, byPosition[position.id].orEmpty()).mapNotNull { installment ->
                val days = ChronoUnit.DAYS.between(today, installment.dueDate).toInt()
                val stage = when {
                    days == 0 -> "today"
                    days in 1..leadDays -> "upcoming"
                    days in -OVERDUE_DAYS..-1 -> "overdue"
                    else -> null
                }
                stage?.let { Reminder("${position.id}-${installment.number}-$it", position, installment, days) }
            }
        }
    }
}
