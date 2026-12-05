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
    private lateinit var repo: MonitoraggioRepository

    @Before
    fun crea() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).build()
        repo = MonitoraggioRepository(db.dao())
    }

    @After
    fun chiudi() {
        db.close()
    }

    private fun posizione(automatico: Boolean, dataInizio: LocalDate = LocalDate.of(2025, 1, 1)) = Posizione(
        tipo = TipoPosizione.DEBITO,
        nome = "Prestito",
        controparte = "Banca",
        capitale = 1200.0,
        tassoAnnuo = 0.0,
        durataMesi = 12,
        dataInizio = dataInizio,
        pagamentoAutomatico = automatico,
    )

    @Test
    fun salvaEOsservaLaPosizione() = runBlocking {
        val id = db.dao().salva(posizione(automatico = false))
        val letta = db.dao().osservaPosizione(id).first()
        assertEquals("Prestito", letta?.nome)
        assertEquals(LocalDate.of(2025, 1, 1), letta?.dataInizio)
        assertEquals(false, letta?.pagamentoAutomatico)
    }

    @Test
    fun automaticoRegistraLeRateScaduteUnaSolaVolta() = runBlocking {
        repo.salva(posizione(automatico = true), oggi = LocalDate.of(2025, 4, 15))
        // Scadenze 1 feb, 1 mar, 1 apr -> 3 pagamenti automatici.
        val pagamenti = db.dao().pagamentiOnce()
        assertEquals(listOf(1, 2, 3), pagamenti.map { it.numeroRata }.sorted())

        // Seconda sincronizzazione: nessun duplicato.
        assertEquals(0, repo.sincronizzaScadenze(LocalDate.of(2025, 4, 15)))
        assertEquals(3, db.dao().pagamentiOnce().size)
    }

    @Test
    fun nuovaPosizioneConDataPassataHaLeRateScadutePagate() = runBlocking {
        repo.salva(posizione(automatico = false), oggi = LocalDate.of(2025, 4, 15))
        assertEquals(listOf(1, 2, 3), db.dao().pagamentiOnce().map { it.numeroRata }.sorted())
    }

    @Test
    fun sincronizzazioneRispettaIlPagamentoManuale() = runBlocking {
        val id = db.dao().salva(posizione(automatico = true))
        // Rata 1 pagata a mano con importo e data diversi.
        repo.registraPagamento(id, 1, importo = 90.0, data = LocalDate.of(2025, 1, 20))

        // Al 5 marzo sono scadute la rata 1 (già manuale) e la rata 2 (automatica).
        repo.sincronizzaScadenze(LocalDate.of(2025, 3, 5))

        val rata1 = db.dao().pagamentiOnce().single { it.numeroRata == 1 }
        assertEquals(90.0, rata1.importo, 1e-9)
        assertEquals(LocalDate.of(2025, 1, 20), rata1.dataPagamento)
        assertEquals(2, db.dao().pagamentiOnce().size) // rata 1 manuale + rata 2 automatica
    }

    @Test
    fun registrazioneManualeSostituisceLaRataEsistente() = runBlocking {
        val id = db.dao().salva(posizione(automatico = false))
        repo.registraPagamento(id, 1, importo = 100.0, data = LocalDate.of(2025, 1, 31))
        repo.registraPagamento(id, 1, importo = 120.0, data = LocalDate.of(2025, 2, 1))

        val pagamenti = db.dao().pagamentiOnce()
        assertEquals(1, pagamenti.size)
        assertEquals(120.0, pagamenti.single().importo, 1e-9)
    }

    @Test
    fun annullaPagamentoRimuoveSoloQuellaRata() = runBlocking {
        val id = db.dao().salva(posizione(automatico = false))
        repo.registraPagamento(id, 1, 100.0, LocalDate.of(2025, 1, 31))
        repo.registraPagamento(id, 2, 100.0, LocalDate.of(2025, 2, 28))

        repo.annullaPagamento(id, 1)

        assertEquals(listOf(2), repo.pagamenti.first().map { it.numeroRata })
    }

    @Test
    fun unaRataAnnullataNonTornaPagataAllaSincronizzazione() = runBlocking {
        repo.salva(posizione(automatico = true), oggi = LocalDate.of(2025, 4, 15))
        val id = db.dao().posizioniOnce().single().id

        repo.annullaPagamento(id, 2)
        repo.sincronizzaScadenze(LocalDate.of(2025, 4, 15))

        assertEquals(listOf(1, 3), repo.pagamenti.first().map { it.numeroRata }.sorted())
    }

    @Test
    fun modificareIlCapitaleAggiornaIPagamentiAutomatici() = runBlocking {
        val oggi = LocalDate.of(2025, 4, 15)
        repo.salva(posizione(automatico = true), oggi = oggi)
        val p = db.dao().posizioniOnce().single()

        repo.salva(p.copy(capitale = 2400.0), oggi = oggi)

        val pagamenti = repo.pagamenti.first()
        assertEquals(3, pagamenti.size)
        assertTrue(pagamenti.all { it.importo == 200.0 })
    }

    @Test
    fun unImportoInferioreAllaRataEUnAcconto() = runBlocking {
        val id = db.dao().salva(posizione(automatico = false))
        repo.registraPagamento(id, 1, 1.0, LocalDate.of(2025, 2, 1))
        assertTrue(repo.pagamenti.first().single().parziale)
    }

    @Test
    fun eliminaPosizioneRimuoveAncheIPagamenti() = runBlocking {
        repo.salva(posizione(automatico = true), oggi = LocalDate.of(2025, 4, 15))
        val p = db.dao().posizioniOnce().single()

        repo.archivia(p)
        repo.elimina(p)

        assertTrue(db.dao().posizioniOnce().isEmpty())
        assertTrue(db.dao().pagamentiOnce().isEmpty())
    }
}
