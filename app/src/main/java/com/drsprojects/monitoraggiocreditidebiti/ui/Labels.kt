package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.annotation.StringRes
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Category
import com.drsprojects.monitoraggiocreditidebiti.data.PrepaymentEffect
import com.drsprojects.monitoraggiocreditidebiti.domain.TermUnit

/** Translated labels of the enums: translation happens only in the UI layer. */

val Category.labelRes: Int
    @StringRes get() = when (this) {
        Category.MORTGAGE -> R.string.cat_mutuo
        Category.PERSONAL_LOAN -> R.string.cat_prestito_personale
        Category.INSTALLMENT_PURCHASE -> R.string.cat_acquisto_rateale
        Category.FAMILY_LOAN -> R.string.cat_prestito_familiare
        Category.OTHER -> R.string.cat_altro
    }

val PrepaymentEffect.labelRes: Int
    @StringRes get() = when (this) {
        PrepaymentEffect.REDUCE_TERM -> R.string.riduci_durata
        PrepaymentEffect.REDUCE_PAYMENT -> R.string.riduci_rata
    }

val TermUnit.labelRes: Int
    @StringRes get() = when (this) {
        TermUnit.MONTHS -> R.string.mesi
        TermUnit.YEARS -> R.string.anni
    }

val ThemeMode.labelRes: Int
    @StringRes get() = when (this) {
        ThemeMode.SYSTEM -> R.string.sistema
        ThemeMode.LIGHT -> R.string.chiaro
        ThemeMode.DARK -> R.string.scuro
    }

val ColorPalette.labelRes: Int
    @StringRes get() = when (this) {
        ColorPalette.GREEN -> R.string.verde
        ColorPalette.BLUE -> R.string.blu
        ColorPalette.PURPLE -> R.string.viola
        ColorPalette.ORANGE -> R.string.arancio
        ColorPalette.DYNAMIC -> R.string.dinamico
    }
