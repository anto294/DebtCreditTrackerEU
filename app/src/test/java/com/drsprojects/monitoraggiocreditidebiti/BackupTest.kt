package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Backup
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.data.Prepayment
import com.drsprojects.monitoraggiocreditidebiti.data.PrepaymentEffect
import com.drsprojects.monitoraggiocreditidebiti.data.RateChange
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import com.drsprojects.monitoraggiocreditidebiti.domain.Csv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

class BackupTest {

    private val position = Position(
        id = 7,
        type = PositionType.CREDIT,
        name = "Prestito \"a\" Marco; extra",
        counterparty = "Marco",
        principal = 1200.0,
        annualRate = 2.5,
        termMonths = 12,
        startDate = LocalDate.of(2025, 1, 1),
        firstDueDate = LocalDate.of(2025, 3, 5),
        installmentFee = 1.5,
        rateChanges = listOf(RateChange(4, 3.0)),
        prepayments = listOf(Prepayment(LocalDate.of(2025, 6, 1), 100.0, PrepaymentEffect.REDUCE_PAYMENT)),
    )
    private val payment = Payment(
        positionId = 7, installmentNumber = 1, paidOn = LocalDate.of(2025, 3, 5),
        amount = 50.0, partial = true,
    )

    @Test
    fun exportAndImportWithoutLosingData() {
        val restored = Backup.import(Backup.export(listOf(position), listOf(payment)))
        assertEquals(listOf(position), restored.positions)
        assertEquals(listOf(payment), restored.payments)
    }

    @Test
    fun rejectsInvalidBackups() {
        assertThrows(IllegalArgumentException::class.java) { Backup.import("ciao") }
        assertThrows(IllegalArgumentException::class.java) { Backup.import("{\"version\":99}") }
        val orphanedPayment = Backup.export(emptyList(), listOf(payment))
        assertThrows(IllegalArgumentException::class.java) { Backup.import(orphanedPayment) }
        val excessiveTerm = Backup.export(listOf(position.copy(termMonths = 100_000)), emptyList())
        assertThrows(IllegalArgumentException::class.java) { Backup.import(excessiveTerm) }
    }

    @Test
    fun csvHasOneRowPerInstallment() {
        val schedule = Amortization.schedule(position.copy(prepayments = emptyList()))
        val rows = Csv.schedule(schedule).trim().lines()
        assertEquals(schedule.size + 1, rows.size)
        assertEquals(8, rows[1].split(';').size)
        assertEquals("2025-03-05", rows[1].split(';')[1])
    }
}
