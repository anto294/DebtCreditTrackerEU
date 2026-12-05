package com.drsprojects.monitoraggiocreditidebiti.domain

enum class UnitaDurata(val etichetta: String) {
    MESI("Mesi"),
    ANNI("Anni"),
}

/** Conversione tra la durata digitata (valore + unità) e i mesi memorizzati. */
object Durata {

    /** 50 anni: oltre non ha senso e il piano diventerebbe troppo grande. */
    const val MASSIMO_MESI = 600

    fun inMesi(valore: Int, unita: UnitaDurata): Int =
        if (unita == UnitaDurata.ANNI) valore * 12 else valore

    /** Mesi corrispondenti se la durata è tra 1 e [MASSIMO_MESI], altrimenti null. */
    fun mesiValidi(valore: Int, unita: UnitaDurata): Int? {
        // Confronto prima della moltiplicazione, per evitare overflow.
        val massimo = if (unita == UnitaDurata.ANNI) MASSIMO_MESI / 12 else MASSIMO_MESI
        return if (valore in 1..massimo) inMesi(valore, unita) else null
    }

    /** Mostra in anni solo le durate che sono multiple esatte di 12 mesi. */
    fun daMesi(mesi: Int): Pair<Int, UnitaDurata> =
        if (mesi > 0 && mesi % 12 == 0) mesi / 12 to UnitaDurata.ANNI else mesi to UnitaDurata.MESI
}
