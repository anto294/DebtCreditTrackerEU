package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import com.drsprojects.monitoraggiocreditidebiti.domain.Ammortamento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class AmmortamentoTest {

    private fun posizione(
        capitale: Double = 1200.0,
        tan: Double = 0.0,
        mesi: Int = 12,
        automatico: Boolean = false,
    ) = Posizione(
        id = 1,
        tipo = TipoPosizione.DEBITO,
        nome = "test",
        controparte = "banca",
        capitale = capitale,
        tassoAnnuo = tan,
        durataMesi = mesi,
        dataInizio = LocalDate.of(2025, 1, 1),
        pagamentoAutomatico = automatico,
    )

    private fun pagamento(numero: Int, importo: Double = 100.0) = Pagamento(
        posizioneId = 1,
        numeroRata = numero,
        dataPagamento = LocalDate.of(2025, 1, 1),
        importo = importo,
    )

    // ---- Calcolo rata e piano ----

    @Test
    fun tassoZeroDaRateUguali() {
        assertEquals(100.0, Ammortamento.rataMensile(1200.0, 0.0, 12), 1e-9)
    }

    @Test
    fun pianoAzzeraIlCapitale() {
        val piano = Ammortamento.piano(posizione(capitale = 100_000.0, tan = 3.5, mesi = 240))
        assertEquals(240, piano.size)
        assertEquals(100_000.0, piano.sumOf { it.quotaCapitale }, 0.01)
        assertEquals(0.0, piano.last().residuoDopo, 0.01)
    }

    @Test
    fun rataCostanteNelPiano() {
        val p = posizione(capitale = 50_000.0, tan = 4.0, mesi = 60)
        val rata = Ammortamento.rataMensile(p.capitale, p.tassoAnnuo, p.durataMesi)
        // Tutte le rate tranne l'ultima valgono la rata costante.
        Ammortamento.piano(p).dropLast(1).forEach { assertEquals(rata, it.importo, 1e-6) }
    }

    @Test
    fun ogniImportoDelPianoEArrotondatoAiCentesimi() {
        val piano = Ammortamento.piano(posizione(capitale = 10_000.0, tan = 5.0, mesi = 36))
        piano.forEach {
            assertEquals(Ammortamento.centesimi(it.importo), it.importo, 0.0)
            assertEquals(Ammortamento.centesimi(it.quotaCapitale), it.quotaCapitale, 0.0)
        }
        assertEquals(299.71, piano.first().importo, 0.0)
        assertEquals(10_000.0, piano.sumOf { it.quotaCapitale }, 0.001)
    }

    @Test
    fun scadenzaPrimaRataUnMeseDopoErogazione() {
        val piano = Ammortamento.piano(posizione(mesi = 3))
        assertEquals(LocalDate.of(2025, 2, 1), piano.first().scadenza)
        assertEquals(LocalDate.of(2025, 4, 1), piano.last().scadenza)
    }

    // ---- Pagamenti automatici ----

    @Test
    fun automaticoDisattivatoNonRegistraNulla() {
        val p = posizione(automatico = false)
        assertTrue(Ammortamento.pagamentiAutomatici(p, emptyList(), LocalDate.of(2026, 1, 1)).isEmpty())
    }

    @Test
    fun automaticoRegistraSoleRateScaduteAllaDataDiScadenza() {
        val p = posizione(automatico = true) // scadenze: 1 feb, 1 mar, 1 apr, ...
        val oggi = LocalDate.of(2025, 3, 15)
        val nuovi = Ammortamento.pagamentiAutomatici(p, emptyList(), oggi)

        assertEquals(listOf(1, 2), nuovi.map { it.numeroRata })
        assertEquals(LocalDate.of(2025, 2, 1), nuovi[0].dataPagamento)
        assertEquals(LocalDate.of(2025, 3, 1), nuovi[1].dataPagamento)
        assertEquals(100.0, nuovi[0].importo, 1e-9)
        assertTrue(nuovi.all { it.posizioneId == 1L })
    }

    @Test
    fun rataConScadenzaOggiVieneRegistrata() {
        val p = posizione(automatico = true)
        val nuovi = Ammortamento.pagamentiAutomatici(p, emptyList(), LocalDate.of(2025, 2, 1))
        assertEquals(listOf(1), nuovi.map { it.numeroRata })
    }

    @Test
    fun automaticoNonSovrascriveRateGiaPagateManualmente() {
        val p = posizione(automatico = true)
        // Rata 1 già pagata manualmente con importo diverso: non deve essere toccata.
        val esistenti = listOf(pagamento(1, importo = 250.0))
        val nuovi = Ammortamento.pagamentiAutomatici(p, esistenti, LocalDate.of(2025, 3, 15))
        assertEquals(listOf(2), nuovi.map { it.numeroRata })
    }

    @Test
    fun automaticoEIdempotente() {
        val p = posizione(automatico = true)
        val oggi = LocalDate.of(2025, 6, 1)
        val primi = Ammortamento.pagamentiAutomatici(p, emptyList(), oggi)
        val secondi = Ammortamento.pagamentiAutomatici(p, primi, oggi)
        assertTrue(secondi.isEmpty())
    }

    @Test
    fun nessunaRataFuturaViene() {
        val p = posizione(automatico = true)
        val nuovi = Ammortamento.pagamentiAutomatici(p, emptyList(), LocalDate.of(2024, 12, 31))
        assertTrue(nuovi.isEmpty())
    }

    // ---- Riepilogo ----

    @Test
    fun riepilogoConteggiaRateScaduteEResiduo() {
        val p = posizione() // rata da 100 €, scadenze dal 1 feb 2025
        val pagamenti = listOf(pagamento(1))
        val r = Ammortamento.riepilogo(p, pagamenti, LocalDate.of(2025, 4, 15))

        assertEquals(1, r.pagate)
        assertEquals(12, r.totale)
        assertEquals(1100.0, r.residuo, 0.01)
        // Rate 2 e 3 (1 mar, 1 apr) sono scadute, la 4 (1 mag) no.
        assertEquals(2, r.rateScadute)
        assertEquals(2, r.prossimaRata!!.numero)
    }

    @Test
    fun unAccontoLasciaLaRataApertaERiduceSoloIlCapitaleVersato() {
        val p = posizione() // rata da 100, tasso zero
        val acconto = pagamento(1, importo = 1.0).copy(parziale = true)
        val r = Ammortamento.riepilogo(p, listOf(acconto), LocalDate.of(2025, 2, 10))
        assertEquals(0, r.pagate)
        assertEquals(1, r.prossimaRata!!.numero)
        assertEquals(1, r.rateScadute)
        assertEquals(1199.0, r.residuo, 1e-9)
    }

    @Test
    fun unaRataAnnullataNonContaENonVieneRiRegistrata() {
        val p = posizione(automatico = true)
        val annullata = pagamento(1, importo = 0.0).copy(annullato = true)
        val oggi = LocalDate.of(2025, 3, 15)
        assertEquals(listOf(2), Ammortamento.pagamentiAutomatici(p, listOf(annullata), oggi).map { it.numeroRata })
        assertEquals(0, Ammortamento.riepilogo(p, listOf(annullata), oggi).pagate)
    }

    @Test
    fun cambiareIlPianoRiallineaSoloIPagamentiAutomatici() {
        val prima = posizione(automatico = true)
        val automatici = Ammortamento.pagamentiAutomatici(prima, emptyList(), LocalDate.of(2025, 4, 15))
        val manuale = pagamento(4, importo = 100.0)
        val dopo = prima.copy(capitale = 2400.0, dataInizio = LocalDate.of(2025, 2, 1))

        val esito = Ammortamento.riconcilia(dopo, automatici + manuale, LocalDate.of(2025, 4, 15))

        // Le nuove scadenze sono 1 mar e 1 apr: la terza rata non è più scaduta.
        assertEquals(listOf(3), esito.daEliminare)
        assertEquals(listOf(1, 2), esito.daAggiornare.map { it.numeroRata })
        assertTrue(esito.daAggiornare.all { it.importo == 200.0 })
        assertTrue(Ammortamento.pianoCambiato(prima, dopo))
    }

    @Test
    fun tuttePagateNonHannoProssimaRata() {
        val p = posizione(mesi = 2)
        val pagamenti = (1..2).map { pagamento(it) }
        val r = Ammortamento.riepilogo(p, pagamenti, LocalDate.of(2025, 6, 1))
        assertEquals(2, r.pagate)
        assertNull(r.prossimaRata)
        assertEquals(0, r.rateScadute)
        assertEquals(0.0, r.residuo, 1e-9)
    }
}
