package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import com.drsprojects.monitoraggiocreditidebiti.domain.Promemoria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PromemoriaTest {

    private val posizione = Posizione(
        id = 1,
        tipo = TipoPosizione.DEBITO,
        nome = "Prestito",
        controparte = "Banca",
        capitale = 1200.0,
        tassoAnnuo = 0.0,
        durataMesi = 12,
        dataInizio = LocalDate.of(2025, 1, 10), // scadenze il 10 da febbraio
    )

    private fun pagata(numero: Int) = Pagamento(
        posizioneId = 1, numeroRata = numero, dataPagamento = LocalDate.of(2025, 2, 10), importo = 100.0,
    )

    private fun chiavi(oggi: LocalDate, pagamenti: List<Pagamento> = emptyList(), preavviso: Int = 3) =
        Promemoria.daAvvisare(listOf(posizione), pagamenti, oggi, preavviso).map { it.chiave }

    @Test
    fun avvisaInPreavvisoIlGiornoStessoEInRitardo() {
        assertEquals(listOf("1-1-preavviso"), chiavi(LocalDate.of(2025, 2, 7)))
        assertEquals(listOf("1-1-oggi"), chiavi(LocalDate.of(2025, 2, 10)))
        assertEquals(listOf("1-1-arretrata"), chiavi(LocalDate.of(2025, 2, 12)))
    }

    @Test
    fun nienteFuoriFinestraOSeGiaPagata() {
        assertTrue(chiavi(LocalDate.of(2025, 2, 6)).isEmpty())
        assertTrue(chiavi(LocalDate.of(2025, 2, 20)).isEmpty())
        assertTrue(chiavi(LocalDate.of(2025, 2, 10), listOf(pagata(1))).isEmpty())
    }

    @Test
    fun ilPreavvisoEConfigurabile() {
        assertEquals(listOf("1-1-preavviso"), chiavi(LocalDate.of(2025, 2, 3), preavviso = 7))
    }
}
