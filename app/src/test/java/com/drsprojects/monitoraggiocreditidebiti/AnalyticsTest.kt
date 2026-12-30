package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Category
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import com.drsprojects.monitoraggiocreditidebiti.domain.Analytics
import com.drsprojects.monitoraggiocreditidebiti.domain.PositionOrder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class AnalyticsTest {

    private fun position(id: Long, type: PositionType, name: String, principal: Double) = Position(
        id = id,
        type = type,
        name = name,
        counterparty = "Crédit Agricole",
        principal = principal,
        annualRate = 0.0,
        termMonths = 12,
        startDate = LocalDate.of(2025, 1, 10),
    )

    private val debt = position(1, PositionType.DEBT, "Mortgage", 1200.0)
    private val credit = position(2, PositionType.CREDIT, "Loan to Marco", 600.0)

    @Test
    fun overviewCountsArrearsAndPartialPayments() {
        val partial = Payment(
            positionId = 1, installmentNumber = 1, paidOn = LocalDate.of(2025, 2, 1),
            amount = 30.0, partial = true,
        )
        val overview = Analytics.overview(listOf(debt, credit), listOf(partial), LocalDate.of(2025, 3, 1))

        assertEquals(1170.0, overview.outstandingDebts, 1e-9)
        assertEquals(600.0, overview.outstandingCredits, 1e-9)
        assertEquals(-570.0, overview.netBalance, 1e-9)
        // February installment (100 - 30 already paid) and March (100).
        assertEquals(170.0, overview.toPayThisMonth, 1e-9)
        assertEquals(100.0, overview.toReceiveThisMonth, 1e-9)
        assertEquals(LocalDate.of(2025, 2, 10), overview.upcoming.first().installment.dueDate)
        assertEquals(10, overview.upcoming.size)
        // The list says the same as the total: only what is left of the February installment.
        assertEquals(70.0, overview.upcoming.first().remaining, 1e-9)
    }

    @Test
    fun freeOnIsTheLastInstallmentOfTheLastOpenPosition() {
        val longer = debt.copy(id = 3, termMonths = 24)
        val today = LocalDate.of(2025, 3, 1)
        val summaries = listOf(debt, longer).map { Amortization.summarize(it, emptyList(), today) }

        assertEquals(LocalDate.of(2026, 1, 10), summaries[0].endDate)
        assertEquals(LocalDate.of(2027, 1, 10), Analytics.freeOn(summaries, today))
    }

    @Test
    fun freeOnIsNeverInThePastWhileTheScheduleIsOverdue() {
        val today = LocalDate.of(2027, 6, 15)
        val overdue = Amortization.summarize(debt, emptyList(), today)

        assertEquals(LocalDate.of(2026, 1, 10), overdue.endDate)
        assertEquals(today, Analytics.freeOn(listOf(overdue), today))
    }

    @Test
    fun freeOnIgnoresClosedPositionsAndIsNullWhenNothingIsOpen() {
        val paid = (1..12).map {
            Payment(positionId = 1, installmentNumber = it, paidOn = LocalDate.of(2025, 1, 1), amount = 100.0)
        }
        val closed = Amortization.summarize(debt, paid, LocalDate.of(2026, 2, 1))
        val open = Amortization.summarize(credit, emptyList(), LocalDate.of(2026, 2, 1))

        val today = LocalDate.of(2025, 6, 1)
        assertEquals(null, Analytics.freeOn(listOf(closed), today))
        assertEquals(open.endDate, Analytics.freeOn(listOf(closed, open), today))
        assertEquals(null, Analytics.freeOn(emptyList(), today))
    }

    @Test
    fun monthlyFlowGroupsOpenInstallmentsByMonthAndCountsArrearsInTheCurrentOne() {
        val flow = Analytics.monthlyFlow(listOf(debt, credit), emptyList(), LocalDate.of(2025, 3, 1), months = 3)

        assertEquals(3, flow.size)
        assertEquals(java.time.YearMonth.of(2025, 3), flow.first().month)
        // February and March installments of the debt are both counted in March; the credit is 50 per month.
        assertEquals(200.0, flow[0].toPay, 1e-9)
        assertEquals(100.0, flow[1].toPay, 1e-9)
        assertEquals(100.0, flow[0].toReceive, 1e-9)
        assertEquals(50.0, flow[2].toReceive, 1e-9)
    }

    @Test
    fun sortsByNextDueDateBalanceAndName() {
        val today = LocalDate.of(2025, 3, 1)
        // Starts earlier, so its next due date comes first; the credit has the smaller balance.
        val early = debt.copy(startDate = LocalDate.of(2025, 2, 1), name = "Zeta")
        val late = credit.copy(startDate = LocalDate.of(2025, 2, 25), name = "Alfa")
        val summaries = listOf(early, late).associateWith { Amortization.summarize(it, emptyList(), today) }

        assertEquals(listOf(early, late), Analytics.sort(listOf(late, early), summaries, PositionOrder.NEXT_DUE))
        assertEquals(listOf(early, late), Analytics.sort(listOf(late, early), summaries, PositionOrder.BALANCE))
        assertEquals(listOf(late, early), Analytics.sort(listOf(early, late), summaries, PositionOrder.NAME))
    }

    @Test
    fun filtersByTextIgnoringAccentsAndByCategory() {
        val mortgage = debt.copy(category = Category.MORTGAGE)
        val all = listOf(mortgage, credit)
        assertEquals(2, Analytics.filter(all, "credit", null).size)
        assertEquals(listOf(credit), Analytics.filter(all, "marco", null))
        assertEquals(listOf(mortgage), Analytics.filter(all, "", Category.MORTGAGE))
    }
}
