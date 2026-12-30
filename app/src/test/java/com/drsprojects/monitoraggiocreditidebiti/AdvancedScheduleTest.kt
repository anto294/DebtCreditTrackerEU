package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Converters
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.data.Prepayment
import com.drsprojects.monitoraggiocreditidebiti.data.PrepaymentEffect
import com.drsprojects.monitoraggiocreditidebiti.data.RateChange
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import com.drsprojects.monitoraggiocreditidebiti.domain.PositionSummary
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

    /** The installments, of 1,000 each, are due from 1 February: on this day three are due. */
    private val midApril = LocalDate.of(2025, 4, 15)

    private fun payment(number: Int, amount: Double = 1000.0) =
        Payment(positionId = 0, installmentNumber = number, paidOn = midApril, amount = amount, partial = amount < 1000.0)

    /** The position after an extra payment on [date]: of [amount], or else of all that can be repaid. */
    private fun repaid(
        payments: List<Payment>,
        date: LocalDate,
        effect: PrepaymentEffect = PrepaymentEffect.REDUCE_TERM,
        amount: Double? = null,
    ): PositionSummary {
        val repayable = Amortization.repayable(base, payments, date)
        val extra = Prepayment(date, amount ?: repayable.amount, effect, repayable.fromInstallment)
        return Amortization.summarize(base.copy(prepayments = listOf(extra)), payments, date)
    }

    @Test
    fun repayingInFullLeavesOnlyTheInstallmentsAlreadyDue() {
        val payments = listOf(payment(1), payment(2), payment(3, amount = 400.0)) // the third is late, paid in part
        assertEquals(9000.0, Amortization.repayable(base, payments, midApril).amount, 1e-9)

        val after = repaid(payments, midApril)
        assertEquals(3, after.nextInstallment?.number)
        assertEquals(3, after.totalCount)
        assertEquals(600.0, after.balance, 1e-9) // what the third still needs, and nothing else
    }

    @Test
    fun repayingInFullClosesAPositionWithNothingLate() {
        assertTrue(repaid((1..3).map { payment(it) }, midApril).isClosed)
        // With the fourth paid in advance, eight are left.
        val inAdvance = (1..4).map { payment(it) }
        assertEquals(8000.0, Amortization.repayable(base, inAdvance, midApril).amount, 1e-9)
        assertTrue(repaid(inAdvance, midApril).isClosed)
    }

    @Test
    fun anInstallmentPaidInAdvanceIsNotChangedByAnExtraPayment() {
        val inAdvance = (1..4).map { payment(it) } // the fourth is due on 1 May

        val after = repaid(inAdvance, midApril, PrepaymentEffect.REDUCE_PAYMENT, amount = 4000.0)

        assertEquals(4000.0, after.balance, 1e-9)
        assertEquals(500.0, after.currentInstallment, 1e-9) // over the eight installments left
    }

    @Test
    fun anExtraPaymentRecordedLateChangesTheInstallmentsPaidAfterIt() {
        // Made on 20 February, when only the first was paid: the bank has already lowered the second and the third.
        val payments = listOf(payment(1).copy(paidOn = LocalDate.of(2025, 2, 1)), payment(2), payment(3))
        assertEquals(2, Amortization.repayable(base, payments, LocalDate.of(2025, 2, 20)).fromInstallment)
    }

    @Test
    fun afterTheLastDueDateThereIsNothingToRepayEarly() {
        val payments = (1..11).map { payment(it) }
        assertEquals(0.0, Amortization.repayable(base, payments, LocalDate.of(2026, 3, 1)).amount, 1e-9)
    }

    @Test
    fun aLoanRepaidBeforeItsFirstInstallmentIsComplete() {
        val summary = repaid(emptyList(), LocalDate.of(2025, 1, 15))
        assertEquals(0, summary.totalCount)
        assertTrue(summary.isClosed)
        assertEquals(1f, summary.progress, 0f)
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

    /** The search for the rate stopped just below zero, which was shown as "-0.00%". */
    @Test
    fun theAprcOfALoanWithoutInterestAndFeesIsZero() {
        listOf(
            base,
            base.copy(principal = 1_000.0, termMonths = 3),
            base.copy(principal = 599.99, termMonths = 7),
            // All repaid on the day it is received: any rate would do.
            base.copy(termMonths = 1, firstDueDate = base.startDate),
        ).forEach {
            val aprc = Amortization.aprc(it)!!
            assertTrue("${it.principal} in ${it.termMonths} installments: $aprc", aprc in 0.0..1e-6)
        }
    }

    @Test
    fun listsAreStoredAndReadBack() {
        val converters = Converters()
        val rateChanges = listOf(RateChange(13, 3.5), RateChange(25, 4.25))
        val prepayments = listOf(prepayment(500.5, PrepaymentEffect.REDUCE_PAYMENT))
        assertEquals(rateChanges, converters.textToRateChanges(converters.rateChangesToText(rateChanges)))
        assertEquals(prepayments, converters.textToPrepayments(converters.prepaymentsToText(prepayments)))
        val fromTheFifth = prepayments.map { it.copy(fromInstallment = 5) }
        assertEquals(fromTheFifth, converters.textToPrepayments(converters.prepaymentsToText(fromTheFifth)))
        // Up to version 1.6.0 the installment was not saved.
        assertEquals(prepayments, converters.textToPrepayments("${prepayments[0].date.toEpochDay()}:500.5:REDUCE_PAYMENT"))
        assertTrue(converters.textToRateChanges("").isEmpty())
    }
}
