package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Backup
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import com.drsprojects.monitoraggiocreditidebiti.domain.Ammortamento
import com.drsprojects.monitoraggiocreditidebiti.domain.Analisi
import com.drsprojects.monitoraggiocreditidebiti.domain.Promemoria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ArchivioTest {

    private val archiviata = Posizione(
        id = 1,
        tipo = TipoPosizione.DEBITO,
        nome = "Vecchio prestito",
        controparte = "Banca",
        capitale = 1200.0,
        tassoAnnuo = 0.0,
        durataMesi = 12,
        dataInizio = LocalDate.of(2025, 1, 1),
        pagamentoAutomatico = true,
        archiviata = true,
    )
    private val oggi = LocalDate.of(2025, 3, 1)

    @Test
    fun leArchiviateNonContanoNeAvvisanoNeSiPaganoDaSole() {
        val panoramica = Analisi.panoramica(listOf(archiviata), emptyList(), oggi)
        assertEquals(0.0, panoramica.debitiResidui, 0.0)
        assertTrue(panoramica.prossime.isEmpty())
        assertTrue(Promemoria.daAvvisare(listOf(archiviata), emptyList(), oggi, 3).isEmpty())
        assertTrue(Ammortamento.pagamentiAutomatici(archiviata, emptyList(), oggi).isEmpty())
    }

    @Test
    fun ilBackupConservaLArchivio() {
        val letto = Backup.importa(Backup.esporta(listOf(archiviata), emptyList()))
        assertTrue(letto.posizioni.single().archiviata)
    }
}
