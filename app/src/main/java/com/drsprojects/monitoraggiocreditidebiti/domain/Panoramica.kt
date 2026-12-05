package com.drsprojects.monitoraggiocreditidebiti.domain

import com.drsprojects.monitoraggiocreditidebiti.data.CategoriaPosizione
import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import java.text.Normalizer
import java.time.LocalDate
import java.time.YearMonth

/** Una rata aperta, con la posizione a cui appartiene. */
data class Scadenza(val posizione: Posizione, val rata: Rata)

data class Panoramica(
    val debitiResidui: Double,
    val creditiResidui: Double,
    /** Rate ancora aperte in scadenza nel mese corrente, comprese le arretrate. */
    val daPagareNelMese: Double,
    val daIncassareNelMese: Double,
    val prossime: List<Scadenza>,
) {
    /** Positivo se i crediti superano i debiti. */
    val saldo: Double get() = creditiResidui - debitiResidui
}

object Analisi {

    fun panoramica(
        posizioni: List<Posizione>,
        pagamenti: List<Pagamento>,
        oggi: LocalDate,
        quanteProssime: Int = 10,
    ): Panoramica {
        val perPosizione = pagamenti.groupBy { it.posizioneId }
        val attive = posizioni.filterNot { it.archiviata }
        val riepiloghi = attive.map { it to Ammortamento.riepilogo(it, perPosizione[it.id].orEmpty(), oggi) }
        val aperte = attive.flatMap { p -> rateAperte(p, perPosizione[p.id].orEmpty()).map { Scadenza(p, it) } }
        val fineMese = YearMonth.from(oggi).atEndOfMonth()

        fun residuo(tipo: TipoPosizione) =
            riepiloghi.filter { it.first.tipo == tipo && !it.second.chiusa }.sumOf { it.second.residuo }

        fun nelMese(tipo: TipoPosizione) = aperte
            .filter { it.posizione.tipo == tipo && !it.rata.scadenza.isAfter(fineMese) }
            .sumOf { daVersare(it.rata, perPosizione[it.posizione.id].orEmpty()) }

        return Panoramica(
            debitiResidui = residuo(TipoPosizione.DEBITO),
            creditiResidui = residuo(TipoPosizione.CREDITO),
            daPagareNelMese = nelMese(TipoPosizione.DEBITO),
            daIncassareNelMese = nelMese(TipoPosizione.CREDITO),
            prossime = aperte.sortedBy { it.rata.scadenza }.take(quanteProssime),
        )
    }

    /** Rate senza un pagamento completo. */
    fun rateAperte(p: Posizione, pagamenti: List<Pagamento>): List<Rata> {
        val saldate = pagamenti.filter { !it.annullato && !it.parziale }.map { it.numeroRata }.toSet()
        return Ammortamento.piano(p).filter { it.numero !in saldate }
    }

    /** Quanto manca per saldare la rata, tolto l'eventuale acconto. */
    private fun daVersare(rata: Rata, pagamenti: List<Pagamento>): Double {
        val acconto = pagamenti.firstOrNull { it.numeroRata == rata.numero && !it.annullato && it.parziale }
        return (rata.importo - (acconto?.importo ?: 0.0)).coerceAtLeast(0.0)
    }

    /** Filtra per testo (nome o controparte, senza accenti) e categoria. */
    fun filtra(posizioni: List<Posizione>, testo: String, categoria: CategoriaPosizione?): List<Posizione> {
        val query = normalizza(testo)
        return posizioni.filter {
            (categoria == null || it.categoria == categoria) &&
                (query.isEmpty() || normalizza(it.nome).contains(query) || normalizza(it.controparte).contains(query))
        }
    }

    private fun normalizza(testo: String): String =
        Normalizer.normalize(testo.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()
}
