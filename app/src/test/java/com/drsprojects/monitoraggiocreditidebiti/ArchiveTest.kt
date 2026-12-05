package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Backup
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import com.drsprojects.monitoraggiocreditidebiti.domain.Analytics
import com.drsprojects.monitoraggiocreditidebiti.domain.Reminders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ArchiveTest {

    private val archived = Position(
        id = 1,
        type = PositionType.DEBT,
        name = "Old loan",
        counterparty = "Bank",
        principal = 1200.0,
        annualRate = 0.0,
        termMonths = 12,
        startDate = LocalDate.of(2025, 1, 1),
        autoPay = true,
        archived = true,
    )
    private val today = LocalDate.of(2025, 3, 1)

    @Test
    fun archivedPositionsAreNotCountedNotifiedOrPaid() {
        val overview = Analytics.overview(listOf(archived), emptyList(), today)
        assertEquals(0.0, overview.outstandingDebts, 0.0)
        assertTrue(overview.upcoming.isEmpty())
        assertTrue(Reminders.due(listOf(archived), emptyList(), today, 3).isEmpty())
        assertTrue(Amortization.automaticPayments(archived, emptyList(), today).isEmpty())
    }

    @Test
    fun backupKeepsTheArchive() {
        val content = Backup.import(Backup.export(listOf(archived), emptyList()))
        assertTrue(content.positions.single().archived)
    }
}
