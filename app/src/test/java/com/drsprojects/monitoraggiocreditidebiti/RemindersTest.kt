package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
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

    private fun keys(today: LocalDate, payments: List<Payment> = emptyList(), leadDays: Int = 3) =
        Reminders.due(listOf(position), payments, today, leadDays).map { it.key }

    @Test
    fun remindsInAdvanceOnTheDayAndWhenOverdue() {
        assertEquals(listOf("1-1-upcoming"), keys(LocalDate.of(2025, 2, 7)))
        assertEquals(listOf("1-1-today"), keys(LocalDate.of(2025, 2, 10)))
        assertEquals(listOf("1-1-overdue"), keys(LocalDate.of(2025, 2, 12)))
    }

    @Test
    fun nothingOutsideTheWindowOrWhenPaid() {
        assertTrue(keys(LocalDate.of(2025, 2, 6)).isEmpty())
        assertTrue(keys(LocalDate.of(2025, 2, 20)).isEmpty())
        assertTrue(keys(LocalDate.of(2025, 2, 10), listOf(paid(1))).isEmpty())
    }

    @Test
    fun theLeadTimeIsConfigurable() {
        assertEquals(listOf("1-1-upcoming"), keys(LocalDate.of(2025, 2, 3), leadDays = 7))
    }
}
