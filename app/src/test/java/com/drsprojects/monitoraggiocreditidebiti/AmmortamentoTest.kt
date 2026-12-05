package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import com.drsprojects.monitoraggiocreditidebiti.domain.Ammortamento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AmmortamentoTest {

    private fun posizione(capitale: Double, tan: Double, mesi: Int) = Posizione(
        tipo = TipoPosizione.DEBITO,
        nome = "test",
        controparte = "banca",
        capitale = capitale,
        tassoAnnuo = tan,
        durataMesi = mesi,
        dataInizio = LocalDate.of(2025, 1, 1),
    )

    @Test
    fun tassoZeroDaRateUguali() {
        assertEquals(100.0, Ammortamento.rataMensile(1200.0, 0.0, 12), 1e-9)
    }

    @Test
    fun pianoAzzeraIlCapitale() {
        val piano = Ammortamento.piano(posizione(100_000.0, 3.5, 240))
        assertEquals(240, piano.size)
        assertEquals(100_000.0, piano.sumOf { it.quotaCapitale }, 0.01)
        assertEquals(0.0, piano.last().residuoDopo, 0.01)
    }

    @Test
    fun rataCostanteNelPiano() {
        val p = posizione(50_000.0, 4.0, 60)
        val rata = Ammortamento.rataMensile(p.capitale, p.tassoAnnuo, p.durataMesi)
        val piano = Ammortamento.piano(p)
        // Tutte le rate tranne l'ultima devono valere la rata costante.
        piano.dropLast(1).forEach { assertEquals(rata, it.importo, 1e-6) }
    }

    @Test
    fun scadenzaPrimaRataUnMeseDopoErogazione() {
        val piano = Ammortamento.piano(posizione(1000.0, 0.0, 3))
        assertEquals(LocalDate.of(2025, 2, 1), piano.first().scadenza)
        assertEquals(LocalDate.of(2025, 4, 1), piano.last().scadenza)
    }

    @Test
    fun riepilogoConteggiaRateScaduteEResiduo() {
        val p = posizione(1200.0, 0.0, 12) // rata da 100 €
        val pagamenti = listOf(
            Pagamento(posizioneId = 0, numeroRata = 1, dataPagamento = LocalDate.of(2025, 2, 1), importo = 100.0),
        )
        val oggi = LocalDate.of(2025, 4, 15)
        val r = Ammortamento.riepilogo(p, pagamenti, oggi)
        assertEquals(1, r.pagate)
        assertEquals(12, r.totale)
        assertEquals(1100.0, r.residuo, 0.01)
        // Rate 2 e 3 (scadenze 1 mar e 1 apr) sono scadute, la 4 (1 mag) no.
        assertEquals(2, r.rateScadute)
        assertTrue(r.prossimaRata != null && r.prossimaRata!!.numero == 2)
    }
}
