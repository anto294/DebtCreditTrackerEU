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
    /** What is left of the installment after a partial payment: the amount to show. */
    val remaining: Double = installment.amount,
)

object Reminders {

    /**
     * The installments a reminder can be about: open, of a loan with reminders on, and due within the longest lead
     * time. Unlike [due] it does not depend on the day: a reminder already shown stays true while it is in here.
     */
    fun toSettle(positions: List<Position>, payments: List<Payment>, today: LocalDate): List<DueItem> {
        val byPosition = payments.groupBy { it.positionId }
        val limit = today.plusDays(Position.REMINDER_LEADS.max().toLong())
        return positions.filter { !it.archived && !it.remindersOff }.flatMap { position ->
            Analytics.openInstallments(position, byPosition[position.id].orEmpty())
                .takeWhile { !it.dueDate.isAfter(limit) }
                .map { DueItem(position, it) }
        }
    }

    /**
     * At most one reminder per stage of each open installment: during the lead period, on the due date and,
     * once overdue, every [overdueEvery] days (0 = never) until it is settled.
     */
    fun due(
        positions: List<Position>,
        payments: List<Payment>,
        today: LocalDate,
        leadDays: Int,
        overdueEvery: Int = 1,
    ): List<Reminder> {
        val byPosition = payments.groupBy { it.positionId }
        return positions.filter { !it.archived && !it.remindersOff }.flatMap { position ->
            // A loan can have its own lead times, each one notified once.
            val leads = (position.reminderLeads ?: listOf(leadDays)).sorted()
            val own = byPosition[position.id].orEmpty()
            Analytics.openInstallments(position, own).mapNotNull { installment ->
                val days = ChronoUnit.DAYS.between(today, installment.dueDate).toInt()
                val stage = when {
                    days == 0 -> "today"
                    // The smallest lead time that includes this day: one notice each time a window is entered.
                    days > 0 -> leads.firstOrNull { it >= days }?.let { "upcoming-$it" }
                    // The period index changes every [overdueEvery] days: the first day late is always notified.
                    overdueEvery > 0 -> "overdue-${(-days - 1) / overdueEvery}"
                    else -> null
                }
                stage?.let {
                    val key = "${position.id}-${installment.number}-$it"
                    Reminder(key, position, installment, days, Analytics.remaining(installment, own))
                }
            }
        }
    }
}

/** What is waiting for the user today: installments due today or already late. */
data class PendingSummary(val count: Int, val overdueCount: Int, val oldestDaysLate: Int) {
    val isEmpty get() = count == 0
}

object Pending {

    /** Days late at which the indicator reaches its darkest red. */
    const val FULL_RED_DAYS = 14

    private const val AMBER = 0xFFFFB300.toInt()
    private const val DEEP_RED = 0xFFB71C1C.toInt()

    fun summarize(positions: List<Position>, payments: List<Payment>, today: LocalDate): PendingSummary {
        val byPosition = payments.groupBy { it.positionId }
        val late = positions.filter { !it.archived && !it.remindersOff }.flatMap { position ->
            Analytics.openInstallments(position, byPosition[position.id].orEmpty())
                .map { ChronoUnit.DAYS.between(it.dueDate, today).toInt() }
                .filter { it >= 0 }
        }
        return PendingSummary(
            count = late.size,
            overdueCount = late.count { it > 0 },
            oldestDaysLate = late.maxOrNull() ?: 0,
        )
    }

    /** ARGB color: amber when due today, going linearly to deep red after [FULL_RED_DAYS] days late. */
    fun color(daysLate: Int): Int {
        val t = (daysLate.coerceIn(0, FULL_RED_DAYS)).toFloat() / FULL_RED_DAYS
        fun channel(shift: Int): Int {
            val from = (AMBER shr shift) and 0xFF
            val to = (DEEP_RED shr shift) and 0xFF
            return (from + (to - from) * t).toInt()
        }
        return (0xFF shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }
}
