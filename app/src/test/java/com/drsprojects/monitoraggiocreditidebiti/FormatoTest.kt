package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.ui.Formato
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatoTest {

    @Test
    fun ilPuntoDelleMigliaiaNonRiduceLImporto() {
        assertEquals(1500.0, Formato.parseImporto("1.500")!!, 1e-9)
        assertEquals(1500.5, Formato.parseImporto("1.500,50")!!, 1e-9)
        assertEquals(1_250_000.0, Formato.parseImporto("1.250.000 €")!!, 1e-9)
    }

    @Test
    fun accettaDecimaliConVirgolaOPunto() {
        assertEquals(1500.5, Formato.parseImporto("1500,5")!!, 1e-9)
        assertEquals(421.55, Formato.parseImporto("421.55")!!, 1e-9)
    }

    @Test
    fun rifiutaImportiAmbiguiONonValidi() {
        listOf("", "abc", "-5", "Infinity", "NaN", "0.500", "1,500.50", "1.50.0", "1e5", "9".repeat(400))
            .forEach { assertNull(it, Formato.parseImporto(it)) }
    }

    @Test
    fun nelTassoIlPuntoEDecimale() {
        assertEquals(3.125, Formato.parseTasso("3.125")!!, 1e-9)
        assertEquals(3.5, Formato.parseTasso("3,5")!!, 1e-9)
        assertNull(Formato.parseTasso("Infinity"))
    }

    @Test
    fun rifiutaLeDateImpossibili() {
        assertNull(Formato.parseData("31/02/2026"))
        assertNull(Formato.parseData("31/4/2026"))
        assertNull(Formato.parseData("29/02/2025"))
        assertEquals(java.time.LocalDate.of(2024, 2, 29), Formato.parseData("29/02/2024"))
    }

    @Test
    fun iCampiPrecompilatiSiRileggonoUguali() {
        assertEquals("410", Formato.importoInput(410.0))
        assertEquals("299,71", Formato.importoInput(299.708971))
        assertEquals(100000.0, Formato.parseImporto(Formato.importoInput(100000.0))!!, 1e-9)
        assertEquals(3.125, Formato.parseTasso(Formato.numeroInput(3.125))!!, 1e-9)
    }
}
