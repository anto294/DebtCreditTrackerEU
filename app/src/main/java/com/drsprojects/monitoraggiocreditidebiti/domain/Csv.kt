package com.drsprojects.monitoraggiocreditidebiti.domain

import java.util.Locale

/** Piano di ammortamento in CSV, con separatore ';' e virgola decimale (fogli di calcolo europei). */
object Csv {

    fun piano(rate: List<Rata>): String = buildString {
        appendLine("Rata;Scadenza;Importo;Capitale;Interessi;Spese;Residuo;TAN")
        rate.forEach {
            appendLine(
                listOf(
                    it.numero.toString(),
                    it.scadenza.toString(),
                    numero(it.importo),
                    numero(it.quotaCapitale),
                    numero(it.quotaInteressi),
                    numero(it.spese),
                    numero(it.residuoDopo),
                    numero(it.tasso),
                ).joinToString(";"),
            )
        }
    }

    private fun numero(valore: Double): String = String.format(Locale.ITALY, "%.2f", valore)
}
