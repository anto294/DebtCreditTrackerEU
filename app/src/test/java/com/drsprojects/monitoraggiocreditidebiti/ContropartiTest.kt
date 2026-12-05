package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.domain.Controparti
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContropartiTest {

    @Test
    fun testoVuotoMostraIPrimiSuggerimenti() {
        assertEquals(6, Controparti.suggerisci("").size)
        assertEquals(Controparti.suggerite.take(6), Controparti.suggerisci(""))
    }

    @Test
    fun filtraPerTestoIgnorandoMaiuscole() {
        val risultati = Controparti.suggerisci("INTESA")
        assertEquals(listOf("Intesa Sanpaolo"), risultati)
    }

    @Test
    fun ignoraGliAccenti() {
        // "credit" trova "Crédit Agricole" anche senza accento.
        assertTrue(Controparti.suggerisci("credit").contains("Crédit Agricole"))
    }

    @Test
    fun nonProponeIlTestoGiaScritto() {
        assertFalse(Controparti.suggerisci("Santander").contains("Santander"))
    }

    @Test
    fun unaPersonaNonTrovaSuggerimenti() {
        assertTrue(Controparti.suggerisci("Mario Rossi").isEmpty())
    }
}
