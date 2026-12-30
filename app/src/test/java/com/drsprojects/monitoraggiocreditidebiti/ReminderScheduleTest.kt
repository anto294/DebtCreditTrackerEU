package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderWorker
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderScheduleTest {

    private val rome = ZoneId.of("Europe/Rome")

    private fun next(now: LocalDateTime): ZonedDateTime = ReminderWorker.nextMorning(now.atZone(rome))

    private fun delay(hour: Int, minute: Int = 0): Duration {
        val now = LocalDateTime.of(2026, 12, 6, hour, minute)
        return Duration.between(now.atZone(rome), next(now))
    }

    @Test
    fun beforeNineTheCheckRunsTheSameMorning() {
        assertEquals(Duration.ofHours(1), delay(8))
        assertEquals(Duration.ofMinutes(30), delay(8, 30))
    }

    @Test
    fun afterNineItWaitsForTomorrow() {
        assertEquals(Duration.ofHours(23), delay(10))
        assertEquals(Duration.ofHours(9 + 24 - 23), delay(23))
    }

    @Test
    fun atNineExactlyItWaitsAFullDay() {
        assertEquals(Duration.ofHours(24), delay(9))
    }

    @Test
    fun theHourIsTheOneOnTheWallWhenTheClockChanges() {
        // Italy moved to summer time on the night of 29 March 2026 and back on the night of 25 October.
        listOf(LocalDate.of(2026, 3, 28), LocalDate.of(2026, 10, 24)).forEach { eve ->
            val next = next(eve.atTime(14, 0))
            assertEquals(eve.plusDays(1).atTime(9, 0), next.toLocalDateTime())
        }
    }
}
