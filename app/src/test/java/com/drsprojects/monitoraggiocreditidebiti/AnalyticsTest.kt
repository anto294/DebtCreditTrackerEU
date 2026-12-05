package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Category
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Analytics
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
