package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderWorker
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime

class ReminderScheduleTest {

    private fun delay(hour: Int, minute: Int = 0) =
        ReminderWorker.delayUntilMorning(LocalDateTime.of(2026, 12, 6, hour, minute))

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
}
