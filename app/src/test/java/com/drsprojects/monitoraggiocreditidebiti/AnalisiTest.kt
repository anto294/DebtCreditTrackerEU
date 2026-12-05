package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.CategoriaPosizione
import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import com.drsprojects.monitoraggiocreditidebiti.domain.Analisi
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class AnalisiTest {

    private fun posizione(id: Long, tipo: TipoPosizione, nome: String, capitale: Double) = Posizione(
        id = id,
        tipo = tipo,
        nome = nome,
        controparte = "Crédit Agricole",
        capitale = capitale,
        tassoAnnuo = 0.0,
        durataMesi = 12,
        dataInizio = LocalDate.of(2025, 1, 10),
    )

    private val debito = posizione(1, TipoPosizione.DEBITO, "Mutuo", 1200.0)
    private val credito = posizione(2, TipoPosizione.CREDITO, "Prestito a Marco", 600.0)

    @Test
    fun saldoERateDelMeseContanoArretratiEAcconti() {
        val acconto = Pagamento(
            posizioneId = 1, numeroRata = 1, dataPagamento = LocalDate.of(2025, 2, 1),
            importo = 30.0, parziale = true,
        )
        val p = Analisi.panoramica(listOf(debito, credito), listOf(acconto), LocalDate.of(2025, 3, 1))

        assertEquals(1170.0, p.debitiResidui, 1e-9)
        assertEquals(600.0, p.creditiResidui, 1e-9)
        assertEquals(-570.0, p.saldo, 1e-9)
        // Rate di febbraio (100 - 30 di acconto) e marzo (100).
        assertEquals(170.0, p.daPagareNelMese, 1e-9)
        assertEquals(100.0, p.daIncassareNelMese, 1e-9)
        assertEquals(LocalDate.of(2025, 2, 10), p.prossime.first().rata.scadenza)
        assertEquals(10, p.prossime.size)
    }

    @Test
    fun filtraPerTestoSenzaAccentiEPerCategoria() {
        val mutuo = debito.copy(categoria = CategoriaPosizione.MUTUO)
        val tutte = listOf(mutuo, credito)
        assertEquals(2, Analisi.filtra(tutte, "credit", null).size)
        assertEquals(listOf(credito), Analisi.filtra(tutte, "marco", null))
        assertEquals(listOf(mutuo), Analisi.filtra(tutte, "", CategoriaPosizione.MUTUO))
    }
}
