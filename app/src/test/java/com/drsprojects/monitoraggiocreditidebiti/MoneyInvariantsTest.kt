package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.data.Prepayment
import com.drsprojects.monitoraggiocreditidebiti.data.PrepaymentEffect
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

/**
 * Amounts are doubles, rounded to the cent at every step. These checks run many random loans and make sure
 * that no cent is gained or lost along the way: they are the safety net of that choice.
 */
class MoneyInvariantsTest {

    private fun cents(value: Double) = Math.round(value * 100)

    private fun randomPosition(random: Random) = Position(
        type = PositionType.DEBT,
        name = "random",
        counterparty = "",
        principal = random.nextInt(1_00, 500_000_00) / 100.0,
        annualRate = random.nextInt(0, 2500) / 100.0,
        termMonths = random.nextInt(1, 361),
        startDate = LocalDate.of(2025, 1, 1),
        installmentFee = if (random.nextBoolean()) random.nextInt(0, 50_00) / 100.0 else 0.0,
    )

    @Test
    fun thePrincipalPartsAddUpToTheLoanAndTheBalanceEndsAtZero() {
        val random = Random(20261207)
        repeat(500) {
            val position = randomPosition(random)
            val schedule = Amortization.schedule(position)

            assertEquals("$position", cents(position.principal), schedule.sumOf { cents(it.principalPart) })
            assertEquals("$position", 0L, cents(schedule.last().balanceAfter))
        }
    }

    @Test
    fun everyInstallmentIsItsPartsAndEveryAmountIsInWholeCents() {
        val random = Random(7)
        repeat(300) {
            val position = randomPosition(random)
            Amortization.schedule(position).forEach {
                assertEquals(
                    "installment ${it.number} of $position",
                    cents(it.principalPart) + cents(it.interestPart) + cents(it.fee),
                    cents(it.amount),
                )
                listOf(it.amount, it.principalPart, it.interestPart, it.balanceAfter).forEach { value ->
                    assertTrue("$value is not in whole cents", Math.abs(value * 100 - cents(value)) < 1e-6)
                }
            }
        }
    }

    @Test
    fun theBalanceNeverGrowsAndNeverGoesNegative() {
        val random = Random(99)
        repeat(300) {
            val schedule = Amortization.schedule(randomPosition(random))
            var previous = Double.MAX_VALUE
            schedule.forEach {
                assertTrue(it.balanceAfter >= 0.0)
                assertTrue(it.balanceAfter <= previous + 1e-9)
                previous = it.balanceAfter
            }
        }
    }

    @Test
    fun anExtraPaymentLowersTheBalanceByItsAmount() {
        val random = Random(20261226)
        repeat(500) {
            val position = randomPosition(random)
            val schedule = Amortization.schedule(position)
            // On any day, with the installments paid up to any of them: some are late, or some are paid in advance.
            val date = position.startDate.plusDays(random.nextLong(position.termMonths * 31L))
            val payments = schedule.take(random.nextInt(schedule.size)).map {
                Payment(positionId = 0, installmentNumber = it.number, paidOn = minOf(it.dueDate, date), amount = it.amount)
            }
            val repayable = Amortization.repayable(position, payments, date)
            if (repayable.amount == 0.0) return@repeat
            val amount = random.nextLong(1, cents(repayable.amount) + 1) / 100.0
            val extra = Prepayment(date, amount, PrepaymentEffect.entries.random(random), repayable.fromInstallment)

            val before = Amortization.summarize(position, payments, date).balance
            val after = Amortization.summarize(position.copy(prepayments = listOf(extra)), payments, date).balance
            assertEquals("$extra with ${payments.size} paid of $position", cents(before) - cents(extra.amount), cents(after))
        }
    }
}
