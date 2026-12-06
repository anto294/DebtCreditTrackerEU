package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Income
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Digest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class DigestTest {

    private val today = LocalDate.of(2026, 3, 1)

    private val debt = Position(
        id = 1,
        type = PositionType.DEBT,
        name = "car loan",
        counterparty = "bank",
        principal = 1200.0,
        annualRate = 0.0,
        termMonths = 12,
        startDate = LocalDate.of(2026, 2, 1),
    )

    @Test
    fun summarizesWhatIsDueThisMonth() {
        val digest = Digest.monthly(listOf(debt), emptyList(), emptyList(), today)
        assertEquals(YearMonth.of(2026, 3), digest.month)
        assertTrue(digest.toPay > 0)
        assertEquals(0.0, digest.toReceive, 1e-9)
        assertNull(digest.loadPercent)
        assertFalse(digest.isEmpty)
    }

    @Test
    fun flagsHeavyInstallmentsOnlyAboveTheThreshold() {
        val incomes = listOf(Income(name = "salary", monthlyAmount = 250.0))
        val digest = Digest.monthly(listOf(debt), emptyList(), incomes, today)
        assertEquals(40.0, digest.loadPercent!!, 1e-6)
        assertTrue(digest.isHeavy(35.0))
        assertFalse(digest.isHeavy(45.0))
    }

    @Test
    fun noPositionsMeansEmpty() {
        assertTrue(Digest.monthly(emptyList(), emptyList(), emptyList(), today).isEmpty)
    }
}
