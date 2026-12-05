package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Backup
import com.drsprojects.monitoraggiocreditidebiti.data.EffettoVersamento
import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import com.drsprojects.monitoraggiocreditidebiti.data.VariazioneTasso
import com.drsprojects.monitoraggiocreditidebiti.data.VersamentoExtra
import com.drsprojects.monitoraggiocreditidebiti.domain.Ammortamento
import com.drsprojects.monitoraggiocreditidebiti.domain.Csv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

class BackupTest {

    private val posizione = Posizione(
        id = 7,
        tipo = TipoPosizione.CREDITO,
        nome = "Prestito \"a\" Marco; extra",
        controparte = "Marco",
        capitale = 1200.0,
        tassoAnnuo = 2.5,
        durataMesi = 12,
        dataInizio = LocalDate.of(2025, 1, 1),
        dataPrimaRata = LocalDate.of(2025, 3, 5),
        speseRata = 1.5,
        variazioni = listOf(VariazioneTasso(4, 3.0)),
        versamenti = listOf(VersamentoExtra(LocalDate.of(2025, 6, 1), 100.0, EffettoVersamento.RIDUCI_RATA)),
    )
    private val pagamento = Pagamento(
        posizioneId = 7, numeroRata = 1, dataPagamento = LocalDate.of(2025, 3, 5),
        importo = 50.0, parziale = true,
    )

    @Test
    fun esportaEImportaSenzaPerdite() {
        val letto = Backup.importa(Backup.esporta(listOf(posizione), listOf(pagamento)))
        assertEquals(listOf(posizione), letto.posizioni)
        assertEquals(listOf(pagamento), letto.pagamenti)
    }

    @Test
    fun rifiutaFileNonValidi() {
        assertThrows(IllegalArgumentException::class.java) { Backup.importa("ciao") }
        assertThrows(IllegalArgumentException::class.java) { Backup.importa("{\"versione\":99}") }
        val orfano = Backup.esporta(emptyList(), listOf(pagamento))
        assertThrows(IllegalArgumentException::class.java) { Backup.importa(orfano) }
        val enorme = Backup.esporta(listOf(posizione.copy(durataMesi = 100_000)), emptyList())
        assertThrows(IllegalArgumentException::class.java) { Backup.importa(enorme) }
    }

    @Test
    fun ilCsvHaUnaRigaPerRataEVirgolaDecimale() {
        val rate = Ammortamento.piano(posizione.copy(versamenti = emptyList()))
        val righe = Csv.piano(rate).trim().lines()
        assertEquals(rate.size + 1, righe.size)
        assertEquals(8, righe[1].split(';').size)
        assertEquals("2025-03-05", righe[1].split(';')[1])
    }
}
