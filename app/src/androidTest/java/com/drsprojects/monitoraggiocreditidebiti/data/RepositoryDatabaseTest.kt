package com.drsprojects.monitoraggiocreditidebiti.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Test del database Room e del repository su database in-memory. */
@RunWith(AndroidJUnit4::class)
class RepositoryDatabaseTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: LedgerRepository

    @Before
    fun crea() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).build()
        repo = LedgerRepository(db.dao())
    }

    @After
    fun chiudi() {
        db.close()
    }

    private fun posizione(automatico: Boolean, startDate: LocalDate = LocalDate.of(2025, 1, 1)) = Position(
        type = PositionType.DEBT,
        name = "Prestito",
        counterparty = "Banca",
        principal = 1200.0,
        annualRate = 0.0,
        termMonths = 12,
        startDate = startDate,
        autoPay = automatico,
    )

    @Test
    fun salvaEOsservaLaPosizione() = runBlocking {
        val id = db.dao().save(posizione(automatico = false))
        val letta = db.dao().observePosition(id).first()
        assertEquals("Prestito", letta?.name)
        assertEquals(LocalDate.of(2025, 1, 1), letta?.startDate)
        assertEquals(false, letta?.autoPay)
    }

    @Test
    fun automaticoRegistraLeRateScaduteUnaSolaVolta() = runBlocking {
        repo.save(posizione(automatico = true), today = LocalDate.of(2025, 4, 15))
        // Scadenze 1 feb, 1 mar, 1 apr -> 3 pagamenti automatici.
        val payments = db.dao().paymentsOnce()
        assertEquals(listOf(1, 2, 3), payments.map { it.installmentNumber }.sorted())

        // Seconda sincronizzazione: nessun duplicato.
        assertEquals(0, repo.syncDueDates(LocalDate.of(2025, 4, 15)))
        assertEquals(3, db.dao().paymentsOnce().size)
    }

    @Test
    fun nuovaPosizioneConDataPassataHaLeRateScadutePagate() = runBlocking {
        repo.save(posizione(automatico = false), today = LocalDate.of(2025, 4, 15))
        assertEquals(listOf(1, 2, 3), db.dao().paymentsOnce().map { it.installmentNumber }.sorted())
    }

    @Test
    fun sincronizzazioneRispettaIlPagamentoManuale() = runBlocking {
        val id = db.dao().save(posizione(automatico = true))
        // Rata 1 pagata a mano con importo e data diversi.
        repo.recordPayment(id, 1, amount = 90.0, date = LocalDate.of(2025, 1, 20))

        // Al 5 marzo sono scadute la rata 1 (già manuale) e la rata 2 (automatica).
        repo.syncDueDates(LocalDate.of(2025, 3, 5))

        val rata1 = db.dao().paymentsOnce().single { it.installmentNumber == 1 }
        assertEquals(90.0, rata1.amount, 1e-9)
        assertEquals(LocalDate.of(2025, 1, 20), rata1.paidOn)
        assertEquals(2, db.dao().paymentsOnce().size) // rata 1 manuale + rata 2 automatica
    }

    @Test
    fun registrazioneManualeSostituisceLaRataEsistente() = runBlocking {
        val id = db.dao().save(posizione(automatico = false))
        repo.recordPayment(id, 1, amount = 100.0, date = LocalDate.of(2025, 1, 31))
        repo.recordPayment(id, 1, amount = 120.0, date = LocalDate.of(2025, 2, 1))

        val payments = db.dao().paymentsOnce()
        assertEquals(1, payments.size)
        assertEquals(120.0, payments.single().amount, 1e-9)
    }

    @Test
    fun annullaPagamentoRimuoveSoloQuellaRata() = runBlocking {
        val id = db.dao().save(posizione(automatico = false))
        repo.recordPayment(id, 1, 100.0, LocalDate.of(2025, 1, 31))
        repo.recordPayment(id, 2, 100.0, LocalDate.of(2025, 2, 28))

        repo.voidPayment(id, 1)

        assertEquals(listOf(2), repo.payments.first().map { it.installmentNumber })
    }

    @Test
    fun unaRataAnnullataNonTornaPagataAllaSincronizzazione() = runBlocking {
        repo.save(posizione(automatico = true), today = LocalDate.of(2025, 4, 15))
        val id = db.dao().positionsOnce().single().id

        repo.voidPayment(id, 2)
        repo.syncDueDates(LocalDate.of(2025, 4, 15))

        assertEquals(listOf(1, 3), repo.payments.first().map { it.installmentNumber }.sorted())
    }

    @Test
    fun modificareIlCapitaleAggiornaIPagamentiAutomatici() = runBlocking {
        val today = LocalDate.of(2025, 4, 15)
        repo.save(posizione(automatico = true), today = today)
        val p = db.dao().positionsOnce().single()

        repo.save(p.copy(principal = 2400.0), today = today)

        val payments = repo.payments.first()
        assertEquals(3, payments.size)
        assertTrue(payments.all { it.amount == 200.0 })
    }

    @Test
    fun unImportoInferioreAllaRataEUnAcconto() = runBlocking {
        val id = db.dao().save(posizione(automatico = false))
        repo.recordPayment(id, 1, 1.0, LocalDate.of(2025, 2, 1))
        assertTrue(repo.payments.first().single().partial)
    }

    @Test
    fun eliminaPosizioneRimuoveAncheIPagamenti() = runBlocking {
        repo.save(posizione(automatico = true), today = LocalDate.of(2025, 4, 15))
        val p = db.dao().positionsOnce().single()

        repo.archive(p)
        repo.delete(p)

        assertTrue(db.dao().positionsOnce().isEmpty())
        assertTrue(db.dao().paymentsOnce().isEmpty())
    }
}
