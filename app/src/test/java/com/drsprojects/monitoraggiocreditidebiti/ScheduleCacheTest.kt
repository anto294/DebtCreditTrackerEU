package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.time.LocalDate

class ScheduleCacheTest {

    private val position = Position(
        id = 1,
        type = PositionType.DEBT,
        name = "Loan",
        counterparty = "Bank",
        principal = 10_000.0,
        annualRate = 4.0,
        termMonths = 60,
        startDate = LocalDate.of(2025, 1, 1),
    )

    @Test
    fun theSameDataGivesTheSameScheduleWithoutComputingItAgain() {
        assertSame(Amortization.schedule(position), Amortization.schedule(position.copy()))
    }

    @Test
    fun anyChangeToTheDataGivesANewSchedule() {
        val before = Amortization.schedule(position)
        val after = Amortization.schedule(position.copy(annualRate = 5.0))

        assertNotEquals(before.first().amount, after.first().amount)
        assertEquals(before, Amortization.schedule(position))
    }

    @Test
    fun theCacheDoesNotGrowWithoutLimit() {
        repeat(500) { Amortization.schedule(position.copy(principal = 1_000.0 + it)) }

        assertEquals(60, Amortization.schedule(position).size)
    }
}
