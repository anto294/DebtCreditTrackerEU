package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Converters
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.data.Prepayment
import com.drsprojects.monitoraggiocreditidebiti.data.PrepaymentEffect
import com.drsprojects.monitoraggiocreditidebiti.data.RateChange
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AdvancedScheduleTest {

    private val base = Position(
        type = PositionType.DEBT,
        name = "test",
        counterparty = "bank",
        principal = 12_000.0,
        annualRate = 0.0,
        termMonths = 12,
        startDate = LocalDate.of(2025, 1, 1),
    )

    private fun prepayment(amount: Double, effect: PrepaymentEffect) =
        Prepayment(LocalDate.of(2025, 3, 15), amount, effect)

    @Test
    fun theFirstInstallmentCanHaveItsOwnDate() {
        val schedule = Amortization.schedule(base.copy(firstDueDate = LocalDate.of(2025, 3, 31)))
        assertEquals(LocalDate.of(2025, 3, 31), schedule[0].dueDate)
        assertEquals(LocalDate.of(2025, 4, 30), schedule[1].dueDate)
        assertEquals(LocalDate.of(2025, 5, 31), schedule[2].dueDate)
    }

    @Test
    fun theFirstInstallmentCanFallOnTheDisbursementDate() {
        val position = base.copy(firstDueDate = base.startDate)
        val schedule = Amortization.schedule(position)
        assertEquals(base.startDate, schedule[0].dueDate)
        assertEquals(base.termMonths, schedule.size)
        assertEquals(base.principal, schedule.sumOf { it.principalPart }, 0.001)
        assertNotNull(Amortization.aprc(position))
    }

    @Test
    fun installmentFeesAddToTheAmountButNotToThePrincipal() {
        val schedule = Amortization.schedule(base.copy(installmentFee = 5.0))
        assertEquals(1005.0, schedule[0].amount, 1e-9)
        assertEquals(1000.0, schedule[0].principalPart, 1e-9)
    }

    @Test
    fun prepaymentThatShortensTheTerm() {
        // After 2 installments (balance 10,000) 4,000 are repaid: 6 installments of 1,000 remain.
        val p = base.copy(prepayments = listOf(prepayment(4000.0, PrepaymentEffect.REDUCE_TERM)))
        val schedule = Amortization.schedule(p)
        assertEquals(8, schedule.size)
        assertEquals(1000.0, schedule.last().amount, 1e-9)
        assertEquals(0.0, schedule.last().balanceAfter, 1e-9)
    }

    @Test
    fun prepaymentThatLowersTheInstallment() {
        val p = base.copy(prepayments = listOf(prepayment(4000.0, PrepaymentEffect.REDUCE_PAYMENT)))
        val schedule = Amortization.schedule(p)
        assertEquals(12, schedule.size)
        assertEquals(600.0, schedule[2].amount, 1e-9)
        assertEquals(8000.0, schedule.sumOf { it.principalPart }, 1e-9)
    }

    @Test
    fun fullEarlyRepaymentClosesTheSchedule() {
        val p = base.copy(prepayments = listOf(prepayment(10_000.0, PrepaymentEffect.REDUCE_TERM)))
        val payments = Amortization.assumedPastPayments(p, emptyList(), LocalDate.of(2025, 4, 1))
        val summary = Amortization.summarize(p, payments, LocalDate.of(2025, 4, 1))
        assertEquals(2, summary.totalCount)
        assertEquals(0.0, summary.balance, 1e-9)
        assertTrue(summary.isClosed)
    }

    @Test
    fun aRateChangeRecalculatesThePaymentFromThatPoint() {
        val p = base.copy(rateChanges = listOf(RateChange(fromInstallment = 7, annualRate = 12.0)))
        val schedule = Amortization.schedule(p)
        assertEquals(1000.0, schedule[5].amount, 1e-9)
        assertEquals(Amortization.monthlyPayment(6000.0, 12.0, 6), schedule[6].amount, 1e-9)
        assertEquals(60.0, schedule[6].interestPart, 1e-9)
        assertEquals(12, schedule.size)
        assertEquals(0.0, schedule.last().balanceAfter, 1e-9)
    }

    @Test
    fun aprcWithoutFeesMatchesTheEffectiveRate() {
        // 12% nominal compounded monthly: 12.68% effective annual rate.
        assertEquals(12.68, Amortization.aprc(base.copy(annualRate = 12.0))!!, 0.1)
    }

    @Test
    fun feesRaiseTheAprc() {
        val without = Amortization.aprc(base.copy(annualRate = 5.0))!!
        val with = Amortization.aprc(base.copy(annualRate = 5.0, upfrontFees = 200.0, installmentFee = 3.0))!!
        assertTrue(with > without + 1.0)
    }

    @Test
    fun listsAreStoredAndReadBack() {
        val converters = Converters()
        val rateChanges = listOf(RateChange(13, 3.5), RateChange(25, 4.25))
        val prepayments = listOf(prepayment(500.5, PrepaymentEffect.REDUCE_PAYMENT))
        assertEquals(rateChanges, converters.textToRateChanges(converters.rateChangesToText(rateChanges)))
        assertEquals(prepayments, converters.textToPrepayments(converters.prepaymentsToText(prepayments)))
        assertTrue(converters.textToRateChanges("").isEmpty())
    }
}
