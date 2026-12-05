package com.drsprojects.monitoraggiocreditidebiti.domain

import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Una rata per cui mostrare una notifica. [chiave] identifica l'avviso, per non ripeterlo. */
data class Avviso(
    val chiave: String,
    val posizione: Posizione,
    val rata: Rata,
    val giorniMancanti: Int,
)

object Promemoria {

    /** Per quanti giorni dopo la scadenza si avvisa ancora di una rata arretrata. */
    private const val GIORNI_ARRETRATO = 3

    /**
     * Al massimo un avviso per fase di ogni rata aperta: nel periodo di preavviso,
     * il giorno della scadenza e nei primi giorni di ritardo.
     */
    fun daAvvisare(
        posizioni: List<Posizione>,
        pagamenti: List<Pagamento>,
        oggi: LocalDate,
        preavviso: Int,
    ): List<Avviso> {
        val perPosizione = pagamenti.groupBy { it.posizioneId }
        return posizioni.filterNot { it.archiviata }.flatMap { p ->
            Analisi.rateAperte(p, perPosizione[p.id].orEmpty()).mapNotNull { rata ->
                val giorni = ChronoUnit.DAYS.between(oggi, rata.scadenza).toInt()
                val fase = when {
                    giorni == 0 -> "oggi"
                    giorni in 1..preavviso -> "preavviso"
                    giorni in -GIORNI_ARRETRATO..-1 -> "arretrata"
                    else -> null
                }
                fase?.let { Avviso("${p.id}-${rata.numero}-$it", p, rata, giorni) }
            }
        }
    }
}
