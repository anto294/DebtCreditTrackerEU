package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.sicurezza.Blocco
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BloccoTest {

    @Test
    fun bloccaSoloDopoIlPeriodoDiGrazia() {
        assertFalse(Blocco.deveBloccare(attivo = true, uscitaMs = 1000, oraMs = 1000 + Blocco.GRAZIA_MS))
        assertTrue(Blocco.deveBloccare(attivo = true, uscitaMs = 1000, oraMs = 1001 + Blocco.GRAZIA_MS))
    }

    @Test
    fun nonBloccaSeDisattivatoOSenzaUscita() {
        assertFalse(Blocco.deveBloccare(attivo = false, uscitaMs = 0, oraMs = 1_000_000))
        assertFalse(Blocco.deveBloccare(attivo = true, uscitaMs = null, oraMs = 1_000_000))
    }
}
