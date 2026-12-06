package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Backup
import com.drsprojects.monitoraggiocreditidebiti.data.BillingUnit
import com.drsprojects.monitoraggiocreditidebiti.data.Subscription
import com.drsprojects.monitoraggiocreditidebiti.domain.Subscriptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SubscriptionsTest {

    private fun subscription(
        count: Int,
        unit: BillingUnit,
        renewal: LocalDate,
        amount: Double = 10.0,
        id: Long = 1,
    ) = Subscription(id, "Test", amount, count, unit, renewal, "")

    private val today = LocalDate.of(2026, 12, 6)

    @Test
    fun aFutureRenewalDateIsTheNextRenewal() {
        val s = subscription(1, BillingUnit.MONTH, LocalDate.of(2027, 1, 15))
        assertEquals(LocalDate.of(2027, 1, 15), Subscriptions.nextRenewal(s, today))
    }

    @Test
    fun renewalOnTodayIsNotSkipped() {
        val s = subscription(1, BillingUnit.MONTH, today)
        assertEquals(today, Subscriptions.nextRenewal(s, today))
        assertEquals(0, Subscriptions.daysUntilRenewal(s, today))
    }

    @Test
    fun aPastMonthlyDateRollsForwardToTheNextMonth() {
        val s = subscription(1, BillingUnit.MONTH, LocalDate.of(2025, 3, 20))
        assertEquals(LocalDate.of(2026, 12, 20), Subscriptions.nextRenewal(s, today))
    }

    @Test
    fun everyThreeMonthsKeepsTheCycleFromTheStartDate() {
        // 15 Jan, 15 Apr, 15 Jul, 15 Oct, 15 Jan...
        val s = subscription(3, BillingUnit.MONTH, LocalDate.of(2026, 1, 15))
        assertEquals(LocalDate.of(2027, 1, 15), Subscriptions.nextRenewal(s, today))
    }

    @Test
    fun yearlyRenewalRollsToNextYear() {
        val s = subscription(1, BillingUnit.YEAR, LocalDate.of(2024, 3, 1))
        assertEquals(LocalDate.of(2027, 3, 1), Subscriptions.nextRenewal(s, today))
    }

    @Test
    fun weeklyRenewalFollowsTheWeekday() {
        val s = subscription(2, BillingUnit.WEEK, LocalDate.of(2026, 11, 1)) // every 2 weeks from a Sunday
        val next = Subscriptions.nextRenewal(s, today)
        assertEquals(LocalDate.of(2026, 12, 13), next)
        assertEquals(LocalDate.of(2026, 11, 1).dayOfWeek, next.dayOfWeek)
    }

    @Test
    fun monthEndDatesDoNotDriftAfterShortMonths() {
        // Renews on the 31st: Feb is the 28th, but March goes back to the 31st.
        val s = subscription(1, BillingUnit.MONTH, LocalDate.of(2026, 1, 31))
        assertEquals(LocalDate.of(2026, 2, 28), Subscriptions.nextRenewal(s, LocalDate.of(2026, 2, 10)))
        assertEquals(LocalDate.of(2026, 3, 31), Subscriptions.nextRenewal(s, LocalDate.of(2026, 3, 1)))
    }

    @Test
    fun leapDayYearlyRenewalFallsOnFebruary28InOrdinaryYears() {
        val s = subscription(1, BillingUnit.YEAR, LocalDate.of(2024, 2, 29))
        assertEquals(LocalDate.of(2027, 2, 28), Subscriptions.nextRenewal(s, today))
        assertEquals(LocalDate.of(2028, 2, 29), Subscriptions.nextRenewal(s, LocalDate.of(2027, 3, 1)))
    }

    @Test
    fun costsAreComparableAcrossPeriods() {
        assertEquals(10.0, Subscriptions.monthlyCost(subscription(1, BillingUnit.MONTH, today)), 1e-9)
        assertEquals(10.0, Subscriptions.monthlyCost(subscription(3, BillingUnit.MONTH, today, amount = 30.0)), 1e-9)
        assertEquals(10.0, Subscriptions.monthlyCost(subscription(1, BillingUnit.YEAR, today, amount = 120.0)), 1e-9)
        assertEquals(120.0, Subscriptions.yearlyCost(subscription(1, BillingUnit.MONTH, today)), 1e-9)
        // 52 weekly payments of 3 a year = 156 a year = 13 a month
        assertEquals(13.0, Subscriptions.monthlyCost(subscription(1, BillingUnit.WEEK, today, amount = 3.0)), 1e-9)
    }

    @Test
    fun sortedByNextRenewalThenName() {
        val late = subscription(1, BillingUnit.MONTH, LocalDate.of(2026, 12, 28), id = 1).copy(name = "A")
        val soon = subscription(1, BillingUnit.MONTH, LocalDate.of(2026, 12, 9), id = 2).copy(name = "B")
        assertEquals(listOf(soon, late), Subscriptions.sorted(listOf(late, soon), today))
    }

    @Test
    fun remindersCoverTheLeadPeriodOnly() {
        val soon = subscription(1, BillingUnit.MONTH, LocalDate.of(2026, 12, 8), id = 1)
        val far = subscription(1, BillingUnit.MONTH, LocalDate.of(2026, 12, 25), id = 2)
        val reminders = Subscriptions.reminders(listOf(soon, far), today, leadDays = 3)
        assertEquals(1, reminders.size)
        assertEquals("sub-1-2026-12-08", reminders[0].key)
        assertEquals(2, reminders[0].daysLeft)
    }

    @Test
    fun backupRoundTripKeepsSubscriptions() {
        val s = subscription(6, BillingUnit.MONTH, LocalDate.of(2026, 2, 1), amount = 59.9, id = 0)
        val content = Backup.import(Backup.export(emptyList(), emptyList(), subscriptions = listOf(s)))
        assertEquals(listOf(s), content.subscriptions)
    }

    @Test
    fun oldBackupsWithoutSubscriptionsStillImport() {
        val old = """{"version":1,"positions":[],"payments":[]}"""
        assertTrue(Backup.import(old).subscriptions.isEmpty())
    }

    @Test
    fun backupWithInvalidSubscriptionIsRejected() {
        val bad = """{"version":1,"positions":[],"payments":[],"subscriptions":[
            {"name":"x","amount":5,"periodCount":0,"periodUnit":"MONTH","renewalDate":"2026-01-01"}]}"""
        val error = runCatching { Backup.import(bad) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }
}
