package com.drsprojects.monitoraggiocreditidebiti

import androidx.compose.ui.graphics.luminance
import com.drsprojects.monitoraggiocreditidebiti.ui.ImpostazioniTema
import org.junit.Assert.assertTrue
import com.drsprojects.monitoraggiocreditidebiti.ui.ModalitaTema
import com.drsprojects.monitoraggiocreditidebiti.ui.PaletteColore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TemaTest {

    @Test
    fun modalitaSistemaSegueIlSistema() {
        assertEquals(true, ModalitaTema.SISTEMA.scuro(sistemaScuro = true))
        assertEquals(false, ModalitaTema.SISTEMA.scuro(sistemaScuro = false))
    }

    @Test
    fun modalitaChiaroESuraSonoFisse() {
        assertEquals(false, ModalitaTema.CHIARO.scuro(sistemaScuro = true))
        assertEquals(true, ModalitaTema.SCURO.scuro(sistemaScuro = false))
    }

    @Test
    fun ogniPaletteHaUnColoreDiversoNelSelettore() {
        val colori = PaletteColore.entries.filter { !it.dinamico }.map { it.coloreAnteprima() }
        assertEquals(colori.size, colori.toSet().size)
    }

    @Test
    fun impostazioniDefaultSonoSistemaEVerde() {
        val defaults = ImpostazioniTema()
        assertEquals(ModalitaTema.SISTEMA, defaults.modalita)
        assertEquals(PaletteColore.VERDE, defaults.palette)
    }

    @Test
    fun ilTestoSulGradienteHaContrastoSufficiente() {
        PaletteColore.entries.filter { !it.dinamico }.forEach { p ->
            listOf(false, true).forEach { scuro ->
                val s = p.schemaFisso(scuro)
                listOf(s.primary, s.tertiary).forEach { sfondo ->
                    val a = s.onPrimary.luminance() + 0.05f
                    val b = sfondo.luminance() + 0.05f
                    val contrasto = maxOf(a, b) / minOf(a, b)
                    assertTrue("$p scuro=$scuro: $contrasto", contrasto >= 4f)
                }
            }
        }
    }

    @Test
    fun loSchemaChiaroEScuroSonoDiversi() {
        PaletteColore.entries.filter { !it.dinamico }.forEach { p ->
            assertNotEquals(p.schemaFisso(scuro = false).primary, p.schemaFisso(scuro = true).primary)
        }
    }
}
