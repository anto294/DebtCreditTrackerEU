package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.domain.Durata
import com.drsprojects.monitoraggiocreditidebiti.domain.UnitaDurata
import org.junit.Assert.assertEquals
import org.junit.Test

class DurataTest {

    @Test
    fun anniVengonoConvertitiInMesi() {
        assertEquals(240, Durata.inMesi(20, UnitaDurata.ANNI))
    }

    @Test
    fun mesiRestanoInvariati() {
        assertEquals(18, Durata.inMesi(18, UnitaDurata.MESI))
    }

    @Test
    fun multipliDi12MesiSiMostranoInAnni() {
        assertEquals(20 to UnitaDurata.ANNI, Durata.daMesi(240))
    }

    @Test
    fun altriValoriSiMostranoInMesi() {
        assertEquals(18 to UnitaDurata.MESI, Durata.daMesi(18))
        assertEquals(0 to UnitaDurata.MESI, Durata.daMesi(0))
    }

    @Test
    fun conversioneRoundTrip() {
        listOf(6, 12, 60, 240, 7).forEach { mesi ->
            val (valore, unita) = Durata.daMesi(mesi)
            assertEquals(mesi, Durata.inMesi(valore, unita))
        }
    }
}
