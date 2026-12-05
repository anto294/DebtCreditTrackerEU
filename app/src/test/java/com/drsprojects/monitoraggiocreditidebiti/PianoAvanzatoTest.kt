package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Convertitori
import com.drsprojects.monitoraggiocreditidebiti.data.EffettoVersamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import com.drsprojects.monitoraggiocreditidebiti.data.VariazioneTasso
import com.drsprojects.monitoraggiocreditidebiti.data.VersamentoExtra
import com.drsprojects.monitoraggiocreditidebiti.domain.Ammortamento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PianoAvanzatoTest {

    private val base = Posizione(
        tipo = TipoPosizione.DEBITO,
        nome = "test",
        controparte = "banca",
        capitale = 12_000.0,
        tassoAnnuo = 0.0,
        durataMesi = 12,
        dataInizio = LocalDate.of(2025, 1, 1),
    )

    private fun versamento(importo: Double, effetto: EffettoVersamento) =
        VersamentoExtra(LocalDate.of(2025, 3, 15), importo, effetto)

    @Test
    fun laPrimaRataPuoAvereUnaDataPropria() {
        val piano = Ammortamento.piano(base.copy(dataPrimaRata = LocalDate.of(2025, 3, 31)))
        assertEquals(LocalDate.of(2025, 3, 31), piano[0].scadenza)
        assertEquals(LocalDate.of(2025, 4, 30), piano[1].scadenza)
        assertEquals(LocalDate.of(2025, 5, 31), piano[2].scadenza)
    }

    @Test
    fun leSpesePerRataSiSommanoAllImportoMaNonAlCapitale() {
        val piano = Ammortamento.piano(base.copy(speseRata = 5.0))
        assertEquals(1005.0, piano[0].importo, 1e-9)
        assertEquals(1000.0, piano[0].quotaCapitale, 1e-9)
    }

    @Test
    fun versamentoCheRiduceLaDurata() {
        // Dopo 2 rate (residuo 10.000) si versano 4.000: restano 6 rate da 1.000.
        val p = base.copy(versamenti = listOf(versamento(4000.0, EffettoVersamento.RIDUCI_DURATA)))
        val piano = Ammortamento.piano(p)
        assertEquals(8, piano.size)
        assertEquals(1000.0, piano.last().importo, 1e-9)
        assertEquals(0.0, piano.last().residuoDopo, 1e-9)
    }

    @Test
    fun versamentoCheRiduceLaRata() {
        val p = base.copy(versamenti = listOf(versamento(4000.0, EffettoVersamento.RIDUCI_RATA)))
        val piano = Ammortamento.piano(p)
        assertEquals(12, piano.size)
        assertEquals(600.0, piano[2].importo, 1e-9)
        assertEquals(8000.0, piano.sumOf { it.quotaCapitale }, 1e-9)
    }

    @Test
    fun estinzioneAnticipataChiudeIlPiano() {
        val p = base.copy(versamenti = listOf(versamento(10_000.0, EffettoVersamento.RIDUCI_DURATA)))
        val pagamenti = Ammortamento.pagamentiPregressi(p, emptyList(), LocalDate.of(2025, 4, 1))
        val r = Ammortamento.riepilogo(p, pagamenti, LocalDate.of(2025, 4, 1))
        assertEquals(2, r.totale)
        assertEquals(0.0, r.residuo, 1e-9)
        assertTrue(r.chiusa)
    }

    @Test
    fun ilCambioDiTassoRicalcolaLaRataDaQuelPunto() {
        val p = base.copy(variazioni = listOf(VariazioneTasso(daRata = 7, tasso = 12.0)))
        val piano = Ammortamento.piano(p)
        assertEquals(1000.0, piano[5].importo, 1e-9)
        assertEquals(Ammortamento.rataMensile(6000.0, 12.0, 6), piano[6].importo, 1e-9)
        assertEquals(60.0, piano[6].quotaInteressi, 1e-9)
        assertEquals(12, piano.size)
        assertEquals(0.0, piano.last().residuoDopo, 1e-9)
    }

    @Test
    fun taegSenzaSpeseCorrispondeAlTassoEffettivo() {
        // TAN 12% mensile composto: tasso effettivo annuo 12,68%.
        val taeg = Ammortamento.taeg(base.copy(tassoAnnuo = 12.0))!!
        assertEquals(12.68, taeg, 0.1)
    }

    @Test
    fun leSpeseAumentanoIlTaeg() {
        val senza = Ammortamento.taeg(base.copy(tassoAnnuo = 5.0))!!
        val con = Ammortamento.taeg(base.copy(tassoAnnuo = 5.0, speseIniziali = 200.0, speseRata = 3.0))!!
        assertTrue(con > senza + 1.0)
    }

    @Test
    fun leListeSiSalvanoESiRileggono() {
        val c = Convertitori()
        val variazioni = listOf(VariazioneTasso(13, 3.5), VariazioneTasso(25, 4.25))
        val versamenti = listOf(versamento(500.5, EffettoVersamento.RIDUCI_RATA))
        assertEquals(variazioni, c.daTestoVariazioni(c.aTestoVariazioni(variazioni)))
        assertEquals(versamenti, c.daTestoVersamenti(c.aTestoVersamenti(versamenti)))
        assertTrue(c.daTestoVariazioni("").isEmpty())
    }
}
