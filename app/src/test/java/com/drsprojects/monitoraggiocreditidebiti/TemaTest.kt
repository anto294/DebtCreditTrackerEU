package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.ui.ImpostazioniTema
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
    fun loSchemaChiaroEScuroSonoDiversi() {
        PaletteColore.entries.filter { !it.dinamico }.forEach { p ->
            assertNotEquals(p.schemaFisso(scuro = false).primary, p.schemaFisso(scuro = true).primary)
        }
    }
}
