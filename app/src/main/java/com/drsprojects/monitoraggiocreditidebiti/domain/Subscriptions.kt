package com.drsprojects.monitoraggiocreditidebiti.domain

import com.drsprojects.monitoraggiocreditidebiti.data.BillingUnit
import com.drsprojects.monitoraggiocreditidebiti.data.Subscription
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** A renewal to notify. [key] identifies it, so it is not notified twice. */
data class SubscriptionReminder(val key: String, val subscription: Subscription, val date: LocalDate, val daysLeft: Int)

/** Renewal dates and costs of recurring subscriptions. Pure functions, no Android. */
object Subscriptions {

    private const val WEEKS_PER_YEAR = 52.0
    private const val MONTHS_PER_YEAR = 12

    /** The [k]-th renewal after [Subscription.renewalDate], always counted from it (31 Jan, 28 Feb, 31 Mar...). */
    private fun occurrence(subscription: Subscription, k: Long): LocalDate {
        val steps = k * subscription.periodCount.coerceAtLeast(1)
        return when (subscription.periodUnit) {
            BillingUnit.WEEK -> subscription.renewalDate.plusWeeks(steps)
            BillingUnit.MONTH -> subscription.renewalDate.plusMonths(steps)
            BillingUnit.YEAR -> subscription.renewalDate.plusYears(steps)
        }
    }

    /** First renewal on or after [today]. */
    fun nextRenewal(subscription: Subscription, today: LocalDate): LocalDate {
        if (!subscription.renewalDate.isBefore(today)) return subscription.renewalDate
        val unit = when (subscription.periodUnit) {
            BillingUnit.WEEK -> ChronoUnit.WEEKS
            BillingUnit.MONTH -> ChronoUnit.MONTHS
            BillingUnit.YEAR -> ChronoUnit.YEARS
        }
        // The estimate never overshoots; the loop absorbs the rounding.
        var k = unit.between(subscription.renewalDate, today) / subscription.periodCount.coerceAtLeast(1)
        while (occurrence(subscription, k).isBefore(today)) k++
        return occurrence(subscription, k)
    }

    fun daysUntilRenewal(subscription: Subscription, today: LocalDate): Int =
        ChronoUnit.DAYS.between(today, nextRenewal(subscription, today)).toInt()

    /** Cost spread over a month, to compare subscriptions with different periods. */
    fun monthlyCost(subscription: Subscription): Double {
        val count = subscription.periodCount.coerceAtLeast(1)
        return when (subscription.periodUnit) {
            BillingUnit.WEEK -> subscription.amount * WEEKS_PER_YEAR / MONTHS_PER_YEAR / count
            BillingUnit.MONTH -> subscription.amount / count
            BillingUnit.YEAR -> subscription.amount / (MONTHS_PER_YEAR * count)
        }
    }

    fun yearlyCost(subscription: Subscription): Double = monthlyCost(subscription) * MONTHS_PER_YEAR

    /** Subscriptions ordered by next renewal. */
    fun sorted(subscriptions: List<Subscription>, today: LocalDate): List<Subscription> =
        subscriptions.sortedWith(compareBy({ nextRenewal(it, today) }, { it.name.lowercase() }))

    /** Renewals falling today or within [leadDays] days. */
    fun reminders(subscriptions: List<Subscription>, today: LocalDate, leadDays: Int): List<SubscriptionReminder> =
        subscriptions.mapNotNull { subscription ->
            val date = nextRenewal(subscription, today)
            val days = ChronoUnit.DAYS.between(today, date).toInt()
            if (days in 0..leadDays) SubscriptionReminder("sub-${subscription.id}-$date", subscription, date, days) else null
        }
}
