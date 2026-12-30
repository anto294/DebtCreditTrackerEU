package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Pending
import com.drsprojects.monitoraggiocreditidebiti.domain.Reminders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RemindersTest {

    private val position = Position(
        id = 1,
        type = PositionType.DEBT,
        name = "Loan",
        counterparty = "Bank",
        principal = 1200.0,
        annualRate = 0.0,
        termMonths = 12,
        startDate = LocalDate.of(2025, 1, 10), // due on the 10th from February
    )

    private fun paid(number: Int) = Payment(
        positionId = 1, installmentNumber = number, paidOn = LocalDate.of(2025, 2, 10), amount = 100.0,
    )

    private fun keys(
        today: LocalDate,
        payments: List<Payment> = emptyList(),
        leadDays: Int = 3,
        overdueEvery: Int = 1,
    ) = Reminders.due(listOf(position), payments, today, leadDays, overdueEvery).map { it.key }

    @Test
    fun remindsInAdvanceOnTheDayAndWhenOverdue() {
        assertEquals(listOf("1-1-upcoming-3"), keys(LocalDate.of(2025, 2, 7)))
        assertEquals(listOf("1-1-today"), keys(LocalDate.of(2025, 2, 10)))
        assertEquals(listOf("1-1-overdue-1"), keys(LocalDate.of(2025, 2, 12)))
    }

    @Test
    fun aPartlyPaidInstallmentIsRemindedForWhatIsLeft() {
        val part = paid(1).copy(amount = 40.0, partial = true)
        val reminder = Reminders.due(listOf(position), listOf(part), LocalDate.of(2025, 2, 10), leadDays = 3).single()
        assertEquals(60.0, reminder.remaining, 1e-9)
        assertEquals(100.0, reminder.installment.amount, 1e-9)
    }

    @Test
    fun aReminderStaysTrueUntilItsInstallmentIsSettled() {
        fun open(today: LocalDate, payments: List<Payment> = emptyList(), of: Position = position) =
            Reminders.toSettle(listOf(of), payments, today).map { it.installment.number }
        // Late, with the repetitions off: nothing new to notify, but the notification of the due date is still true.
        assertTrue(keys(LocalDate.of(2025, 2, 12), overdueEvery = 0).isEmpty())
        assertEquals(listOf(1), open(LocalDate.of(2025, 2, 12)))
        assertTrue(open(LocalDate.of(2025, 2, 12), listOf(paid(1))).isEmpty())
        assertEquals(listOf(1, 2), open(LocalDate.of(2025, 3, 3))) // the second one is due in 7 days
        assertTrue(open(LocalDate.of(2025, 2, 12), of = position.copy(archived = true)).isEmpty())
        assertTrue(open(LocalDate.of(2025, 2, 12), of = position.copy(reminderMask = 0)).isEmpty())
    }

    @Test
    fun nothingOutsideTheWindowOrWhenPaid() {
        assertTrue(keys(LocalDate.of(2025, 2, 6)).isEmpty())
        assertTrue(keys(LocalDate.of(2025, 2, 10), listOf(paid(1))).isEmpty())
    }

    @Test
    fun overdueInstallmentsAreRepeatedUntilSettled() {
        // Daily: a new key every day, however late.
        assertEquals(listOf("1-1-overdue-18"), keys(LocalDate.of(2025, 3, 1)).filter { it.startsWith("1-1-") })
        assertTrue(keys(LocalDate.of(2025, 2, 20), listOf(paid(1))).isEmpty())
    }

    @Test
    fun theRepeatIntervalIsConfigurable() {
        // Every 3 days: same key on days 1-3 late, a new one on day 4.
        assertEquals(keys(LocalDate.of(2025, 2, 11), overdueEvery = 3), keys(LocalDate.of(2025, 2, 13), overdueEvery = 3))
        assertEquals(listOf("1-1-overdue-0"), keys(LocalDate.of(2025, 2, 11), overdueEvery = 3))
        assertEquals(listOf("1-1-overdue-1"), keys(LocalDate.of(2025, 2, 14), overdueEvery = 3))
    }

    @Test
    fun overdueRemindersCanBeSwitchedOff() {
        assertTrue(keys(LocalDate.of(2025, 2, 12), overdueEvery = 0).isEmpty())
        // The due date itself is still notified.
        assertEquals(listOf("1-1-today"), keys(LocalDate.of(2025, 2, 10), overdueEvery = 0))
    }

    @Test
    fun theLeadTimeIsConfigurable() {
        assertEquals(listOf("1-1-upcoming-7"), keys(LocalDate.of(2025, 2, 3), leadDays = 7))
    }

    @Test
    fun aLoanCanHaveItsOwnLeadTimeOrNoReminders() {
        val day = LocalDate.of(2025, 2, 3) // 7 days before the first installment
        fun keysOf(p: Position) = Reminders.due(listOf(p), emptyList(), day, 3).map { it.key }
        assertTrue(keysOf(position).isEmpty())
        assertEquals(listOf("1-1-upcoming-7"), keysOf(position.copy(reminderMask = Position.maskOf(listOf(7)))))
        assertTrue(keysOf(position.copy(reminderMask = Position.maskOf(emptyList()))).isEmpty())
        // Off means nothing at all, not even once overdue or for the icon dot.
        val late = LocalDate.of(2025, 3, 1)
        val off = position.copy(reminderMask = Position.maskOf(emptyList()))
        assertTrue(Reminders.due(listOf(off), emptyList(), late, 3).isEmpty())
        assertTrue(Pending.summarize(listOf(off), emptyList(), late).isEmpty)
    }

    @Test
    fun aLoanCanBeNotifiedAtSeveralLeadTimes() {
        val several = position.copy(reminderMask = Position.maskOf(listOf(1, 3, 7)))
        // First installment on 10 February: one notice for each window entered.
        fun keysOn(day: Int) = Reminders.due(listOf(several), emptyList(), LocalDate.of(2025, 2, day), 3).map { it.key }
        assertEquals(listOf("1-1-upcoming-7"), keysOn(3))
        assertEquals(keysOn(3), keysOn(6))
        assertEquals(listOf("1-1-upcoming-3"), keysOn(7))
        assertEquals(listOf("1-1-upcoming-1"), keysOn(9))
        assertEquals(listOf("1-1-today"), keysOn(10))
        assertTrue(keysOn(2).isEmpty())
    }

    @Test
    fun pendingCountsWhatIsDueOrLate() {
        assertTrue(Pending.summarize(listOf(position), emptyList(), LocalDate.of(2025, 2, 9)).isEmpty)
        val today = Pending.summarize(listOf(position), emptyList(), LocalDate.of(2025, 2, 10))
        assertEquals(1, today.count)
        assertEquals(0, today.overdueCount)
        // On 12 March installments 1 (30 days late) and 2 (2 days late) are open.
        val late = Pending.summarize(listOf(position), emptyList(), LocalDate.of(2025, 3, 12))
        assertEquals(2, late.count)
        assertEquals(2, late.overdueCount)
        assertEquals(30, late.oldestDaysLate)
    }

    @Test
    fun theIndicatorGetsRedderWithDelay() {
        fun red(color: Int) = (color shr 16) and 0xFF
        fun green(color: Int) = (color shr 8) and 0xFF
        assertTrue(green(Pending.color(0)) > green(Pending.color(7)))
        assertTrue(green(Pending.color(7)) > green(Pending.color(14)))
        assertTrue(red(Pending.color(0)) > red(Pending.color(14)))
        // Capped: no change after the full red.
        assertEquals(Pending.color(14), Pending.color(90))
        assertEquals(Pending.color(0), Pending.color(-5))
    }
}
