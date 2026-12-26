package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AmortizationTest {

    private fun position(
        principal: Double = 1200.0,
        rate: Double = 0.0,
        months: Int = 12,
        autoPay: Boolean = false,
    ) = Position(
        id = 1,
        type = PositionType.DEBT,
        name = "test",
        counterparty = "bank",
        principal = principal,
        annualRate = rate,
        termMonths = months,
        startDate = LocalDate.of(2025, 1, 1),
        autoPay = autoPay,
    )

    private fun payment(number: Int, amount: Double = 100.0) = Payment(
        positionId = 1,
        installmentNumber = number,
        paidOn = LocalDate.of(2025, 1, 1),
        amount = amount,
    )

    // Payment and schedule

    @Test
    fun zeroRateGivesEqualInstallments() {
        assertEquals(100.0, Amortization.monthlyPayment(1200.0, 0.0, 12), 1e-9)
    }

    @Test
    fun scheduleRepaysTheWholePrincipal() {
        val schedule = Amortization.schedule(position(principal = 100_000.0, rate = 3.5, months = 240))
        assertEquals(240, schedule.size)
        assertEquals(100_000.0, schedule.sumOf { it.principalPart }, 0.01)
        assertEquals(0.0, schedule.last().balanceAfter, 0.01)
    }

    @Test
    fun paymentIsConstant() {
        val p = position(principal = 50_000.0, rate = 4.0, months = 60)
        val payment = Amortization.monthlyPayment(p.principal, p.annualRate, p.termMonths)
        // Every installment but the last one equals the constant payment.
        Amortization.schedule(p).dropLast(1).forEach { assertEquals(payment, it.amount, 1e-6) }
    }

    @Test
    fun everyAmountIsRoundedToCents() {
        val schedule = Amortization.schedule(position(principal = 10_000.0, rate = 5.0, months = 36))
        schedule.forEach {
            assertEquals(Amortization.toCents(it.amount), it.amount, 0.0)
            assertEquals(Amortization.toCents(it.principalPart), it.principalPart, 0.0)
        }
        assertEquals(299.71, schedule.first().amount, 0.0)
        assertEquals(10_000.0, schedule.sumOf { it.principalPart }, 0.001)
    }

    @Test
    fun firstDueDateIsOneMonthAfterTheStart() {
        val schedule = Amortization.schedule(position(months = 3))
        assertEquals(LocalDate.of(2025, 2, 1), schedule.first().dueDate)
        assertEquals(LocalDate.of(2025, 4, 1), schedule.last().dueDate)
    }

    // Automatic payments

    @Test
    fun nothingIsRecordedWithoutAutoPay() {
        val p = position(autoPay = false)
        assertTrue(Amortization.automaticPayments(p, emptyList(), LocalDate.of(2026, 1, 1)).isEmpty())
    }

    @Test
    fun onlyDueInstallmentsAreRecordedOnTheirDueDate() {
        val p = position(autoPay = true) // due: 1 Feb, 1 Mar, 1 Apr, ...
        val created = Amortization.automaticPayments(p, emptyList(), LocalDate.of(2025, 3, 15))

        assertEquals(listOf(1, 2), created.map { it.installmentNumber })
        assertEquals(LocalDate.of(2025, 2, 1), created[0].paidOn)
        assertEquals(LocalDate.of(2025, 3, 1), created[1].paidOn)
        assertEquals(100.0, created[0].amount, 1e-9)
        assertTrue(created.all { it.positionId == 1L })
    }

    @Test
    fun anInstallmentDueTodayIsRecorded() {
        val p = position(autoPay = true)
        val created = Amortization.automaticPayments(p, emptyList(), LocalDate.of(2025, 2, 1))
        assertEquals(listOf(1), created.map { it.installmentNumber })
    }

    @Test
    fun manualPaymentsAreNotOverwritten() {
        val p = position(autoPay = true)
        // Installment 1 already paid manually with a different amount: it must be left alone.
        val existing = listOf(payment(1, amount = 250.0))
        val created = Amortization.automaticPayments(p, existing, LocalDate.of(2025, 3, 15))
        assertEquals(listOf(2), created.map { it.installmentNumber })
    }

    @Test
    fun automaticRecordingIsIdempotent() {
        val p = position(autoPay = true)
        val today = LocalDate.of(2025, 6, 1)
        val first = Amortization.automaticPayments(p, emptyList(), today)
        assertTrue(Amortization.automaticPayments(p, first, today).isEmpty())
    }

    @Test
    fun noFutureInstallmentIsRecorded() {
        val p = position(autoPay = true)
        assertTrue(Amortization.automaticPayments(p, emptyList(), LocalDate.of(2024, 12, 31)).isEmpty())
    }

    // Summary

    @Test
    fun summaryCountsOverdueInstallmentsAndBalance() {
        val p = position() // 100 € installments, due from 1 Feb 2025
        val summary = Amortization.summarize(p, listOf(payment(1)), LocalDate.of(2025, 4, 15))

        assertEquals(1, summary.paidCount)
        assertEquals(12, summary.totalCount)
        assertEquals(1100.0, summary.balance, 0.01)
        // Installments 2 and 3 (1 Mar, 1 Apr) are overdue, 4 (1 May) is not.
        assertEquals(2, summary.overdueCount)
        assertEquals(2, summary.nextInstallment!!.number)
    }

    @Test
    fun aPartialPaymentKeepsTheInstallmentOpen() {
        val p = position() // 100 € installments, zero rate
        val partial = payment(1, amount = 1.0).copy(partial = true)
        val summary = Amortization.summarize(p, listOf(partial), LocalDate.of(2025, 2, 10))
        assertEquals(0, summary.paidCount)
        assertEquals(1, summary.nextInstallment!!.number)
        assertEquals(1, summary.overdueCount)
        assertEquals(1199.0, summary.balance, 1e-9)
    }

    @Test
    fun aVoidedInstallmentDoesNotCountAndIsNotRecordedAgain() {
        val p = position(autoPay = true)
        val voided = payment(1, amount = 0.0).copy(voided = true)
        val today = LocalDate.of(2025, 3, 15)
        assertEquals(listOf(2), Amortization.automaticPayments(p, listOf(voided), today).map { it.installmentNumber })
        assertEquals(0, Amortization.summarize(p, listOf(voided), today).paidCount)
    }

    @Test
    fun changingTheScheduleRealignsOnlyAutomaticPayments() {
        val before = position(autoPay = true)
        val automatic = Amortization.automaticPayments(before, emptyList(), LocalDate.of(2025, 4, 15))
        val manual = payment(4, amount = 100.0)
        val after = before.copy(principal = 2400.0, startDate = LocalDate.of(2025, 2, 1))

        val result = Amortization.reconcile(after, automatic + manual, LocalDate.of(2025, 4, 15))

        // The new due dates are 1 Mar and 1 Apr: the third installment is no longer due.
        assertEquals(listOf(3), result.toDelete)
        assertEquals(listOf(1, 2), result.toUpdate.map { it.installmentNumber })
        assertTrue(result.toUpdate.all { it.amount == 200.0 })
        assertTrue(Amortization.scheduleChanged(before, after))
    }

    @Test
    fun aPartialPaymentSettlesTheInstallmentAsLongAsItCoversIt() {
        val enough = payment(1, amount = 60.0).copy(partial = true)
        val notEnough = payment(2, amount = 40.0).copy(partial = true)
        val today = LocalDate.of(2025, 4, 15)
        val lowered = position(principal = 600.0) // installments of 50 instead of 100

        val summary = Amortization.summarize(lowered, listOf(enough, notEnough), today)
        assertEquals(1, summary.paidCount)
        assertEquals(2, summary.nextInstallment!!.number)

        // The records stay as they are, so undoing the change opens the installment again.
        assertTrue(Amortization.reconcile(lowered, listOf(enough, notEnough), today).toUpdate.isEmpty())
        assertEquals(0, Amortization.summarize(position(), listOf(enough, notEnough), today).paidCount)
    }

    @Test
    fun aFullyPaidPositionHasNoNextInstallment() {
        val p = position(months = 2)
        val summary = Amortization.summarize(p, (1..2).map { payment(it) }, LocalDate.of(2025, 6, 1))
        assertEquals(2, summary.paidCount)
        assertNull(summary.nextInstallment)
        assertEquals(0, summary.overdueCount)
        assertEquals(0.0, summary.balance, 1e-9)
    }
}
