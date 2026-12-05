package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.annotation.StringRes
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.CategoriaPosizione
import com.drsprojects.monitoraggiocreditidebiti.data.EffettoVersamento
import com.drsprojects.monitoraggiocreditidebiti.domain.UnitaDurata

/** Testi tradotti degli enum. */

val CategoriaPosizione.testo: Int
    @StringRes get() = when (this) {
        CategoriaPosizione.MUTUO -> R.string.cat_mutuo
        CategoriaPosizione.PRESTITO_PERSONALE -> R.string.cat_prestito_personale
        CategoriaPosizione.ACQUISTO_RATEALE -> R.string.cat_acquisto_rateale
        CategoriaPosizione.PRESTITO_FAMILIARE -> R.string.cat_prestito_familiare
        CategoriaPosizione.ALTRO -> R.string.cat_altro
    }

val EffettoVersamento.testo: Int
    @StringRes get() = when (this) {
        EffettoVersamento.RIDUCI_DURATA -> R.string.riduci_durata
        EffettoVersamento.RIDUCI_RATA -> R.string.riduci_rata
    }

val UnitaDurata.testo: Int
    @StringRes get() = when (this) {
        UnitaDurata.MESI -> R.string.mesi
        UnitaDurata.ANNI -> R.string.anni
    }

val ModalitaTema.testo: Int
    @StringRes get() = when (this) {
        ModalitaTema.SISTEMA -> R.string.sistema
        ModalitaTema.CHIARO -> R.string.chiaro
        ModalitaTema.SCURO -> R.string.scuro
    }

val PaletteColore.testo: Int
    @StringRes get() = when (this) {
        PaletteColore.VERDE -> R.string.verde
        PaletteColore.BLU -> R.string.blu
        PaletteColore.VIOLA -> R.string.viola
        PaletteColore.ARANCIO -> R.string.arancio
        PaletteColore.DINAMICO -> R.string.dinamico
    }
