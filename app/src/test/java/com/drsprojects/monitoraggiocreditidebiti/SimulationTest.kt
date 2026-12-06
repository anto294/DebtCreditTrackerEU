package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.data.Prepayment
import com.drsprojects.monitoraggiocreditidebiti.data.PrepaymentEffect
import com.drsprojects.monitoraggiocreditidebiti.domain.Simulation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SimulationTest {

    private val loan = Position(
        type = PositionType.DEBT,
        name = "loan",
        counterparty = "bank",
        principal = 12_000.0,
        annualRate = 6.0,
        termMonths = 12,
        startDate = LocalDate.of(2025, 1, 1),
    )

    private fun extra(effect: PrepaymentEffect) = Prepayment(LocalDate.of(2025, 3, 15), 4000.0, effect)

    @Test
    fun shorteningTheTermSavesInstallmentsAndInterest() {
        val outcome = Simulation.prepayment(loan, extra(PrepaymentEffect.REDUCE_TERM))
        assertTrue(outcome.installmentsSaved > 0)
        assertTrue(outcome.interestSaved > 0)
        assertTrue(outcome.newEndDate!!.isBefore(outcome.oldEndDate!!))
    }

    @Test
    fun loweringTheInstallmentKeepsTheTerm() {
        val outcome = Simulation.prepayment(loan, extra(PrepaymentEffect.REDUCE_PAYMENT))
        assertEquals(0, outcome.installmentsSaved)
        assertEquals(outcome.oldEndDate, outcome.newEndDate)
        assertNotNull(outcome.newInstallment)
        assertTrue(outcome.interestSaved > 0)
    }

    @Test
    fun withoutInterestNothingIsSaved() {
        val outcome = Simulation.prepayment(loan.copy(annualRate = 0.0), extra(PrepaymentEffect.REDUCE_TERM))
        assertEquals(0.0, outcome.interestSaved, 1e-9)
    }
}
