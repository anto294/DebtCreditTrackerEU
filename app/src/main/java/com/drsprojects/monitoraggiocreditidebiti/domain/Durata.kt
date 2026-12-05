package com.drsprojects.monitoraggiocreditidebiti.domain

enum class UnitaDurata(val etichetta: String) {
    MESI("Mesi"),
    ANNI("Anni"),
}

/** Conversione tra la durata digitata (valore + unità) e i mesi memorizzati. */
object Durata {

    fun inMesi(valore: Int, unita: UnitaDurata): Int =
        if (unita == UnitaDurata.ANNI) valore * 12 else valore

    /** Mostra in anni solo le durate che sono multiple esatte di 12 mesi. */
    fun daMesi(mesi: Int): Pair<Int, UnitaDurata> =
        if (mesi > 0 && mesi % 12 == 0) mesi / 12 to UnitaDurata.ANNI else mesi to UnitaDurata.MESI
}
