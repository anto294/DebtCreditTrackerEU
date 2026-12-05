package com.drsprojects.monitoraggiocreditidebiti.domain

import com.drsprojects.monitoraggiocreditidebiti.data.EffettoVersamento
import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.pow

/** Una singola rata del piano di ammortamento. */
data class Rata(
    val numero: Int,
    val scadenza: LocalDate,
    /** Totale da versare: capitale, interessi e spese. */
    val importo: Double,
    val quotaCapitale: Double,
    val quotaInteressi: Double,
    val residuoDopo: Double,
    val tasso: Double = 0.0,
    val spese: Double = 0.0,
)

data class RiepilogoPosizione(
    /** Importo della prossima rata aperta (o dell'ultima, se è tutto saldato). */
    val rataMensile: Double,
    val pagate: Int,
    val totale: Int,
    /** Capitale ancora da restituire (debito) o da incassare (credito). */
    val residuo: Double,
    val interessiTotali: Double,
    val prossimaRata: Rata?,
    val rateScadute: Int,
) {
    /** Non ci sono più rate da saldare. */
    val chiusa: Boolean get() = prossimaRata == null
}

/** Modifiche ai pagamenti necessarie dopo un cambio del piano. */
data class Riconciliazione(
    val daAggiornare: List<Pagamento>,
    val daEliminare: List<Int>,
)

/**
 * Ammortamento alla francese: rata costante, interessi calcolati sul debito residuo.
 * Supporta variazioni di tasso, versamenti extra, data della prima rata e spese.
 */
object Ammortamento {

    /** Arrotonda un importo ai centesimi. */
    fun centesimi(valore: Double): Double =
        BigDecimal.valueOf(valore).setScale(2, RoundingMode.HALF_UP).toDouble()

    /** Quota capitale + interessi di una rata costante (spese escluse). */
    fun rataMensile(capitale: Double, tassoAnnuo: Double, mesi: Int): Double {
        if (mesi <= 0 || capitale <= 0.0) return 0.0
        val tasso = tassoAnnuo / 100.0 / 12.0
        val esatta = if (tasso == 0.0) {
            capitale / mesi
        } else {
            capitale * tasso / (1 - (1 + tasso).pow(-mesi))
        }
        return centesimi(esatta)
    }

    fun scadenza(p: Posizione, numero: Int): LocalDate =
        p.dataPrimaRata?.plusMonths(numero - 1L) ?: p.dataInizio.plusMonths(numero.toLong())

    fun piano(p: Posizione): List<Rata> {
        // Il limite protegge anche da posizioni già salvate con durate assurde.
        if (p.durataMesi !in 1..Durata.MASSIMO_MESI || p.capitale <= 0.0) return emptyList()
        var residuo = centesimi(p.capitale)
        var tasso = p.tassoAnnuo
        var termine = p.durataMesi
        var rata = rataMensile(residuo, tasso, termine)
        val versamenti = p.versamenti.sortedBy { it.data }
        var prossimoVersamento = 0
        val risultato = mutableListOf<Rata>()
        var numero = 1

        while (numero <= termine && residuo > 0.0) {
            val scadenza = scadenza(p, numero)
            // Versamenti extra effettuati prima di questa scadenza.
            while (prossimoVersamento < versamenti.size && versamenti[prossimoVersamento].data < scadenza) {
                val versamento = versamenti[prossimoVersamento++]
                residuo = centesimi((residuo - versamento.importo).coerceAtLeast(0.0))
                if (residuo <= 0.0) break
                if (versamento.effetto == EffettoVersamento.RIDUCI_RATA) {
                    rata = rataMensile(residuo, tasso, termine - numero + 1)
                } else {
                    termine = minOf(termine, numero - 1 + mesiNecessari(residuo, tasso, rata))
                }
            }
            if (residuo <= 0.0) break

            p.variazioni.lastOrNull { it.daRata == numero }?.let {
                tasso = it.tasso
                rata = rataMensile(residuo, tasso, termine - numero + 1)
            }

            val interessi = centesimi(residuo * tasso / 1200.0)
            // All'ultima rata si chiude il residuo, per compensare gli arrotondamenti.
            val quotaCapitale = if (numero >= termine) {
                residuo
            } else {
                centesimi((rata - interessi).coerceIn(0.0, residuo))
            }
            residuo = centesimi(residuo - quotaCapitale)
            risultato += Rata(
                numero = numero,
                scadenza = scadenza,
                importo = centesimi(interessi + quotaCapitale + p.speseRata),
                quotaCapitale = quotaCapitale,
                quotaInteressi = interessi,
                residuoDopo = residuo,
                tasso = tasso,
                spese = p.speseRata,
            )
            numero++
        }
        return risultato
    }

    /** Rate necessarie per estinguere [residuo] pagando [rata] al mese. */
    private fun mesiNecessari(residuo: Double, tassoAnnuo: Double, rata: Double): Int {
        val tasso = tassoAnnuo / 1200.0
        if (rata <= residuo * tasso || rata <= 0.0) return Durata.MASSIMO_MESI
        val mesi = if (tasso == 0.0) residuo / rata else -ln(1 - residuo * tasso / rata) / ln(1 + tasso)
        return ceil(mesi - 1e-3).toInt().coerceAtLeast(1)
    }

    /**
     * TAEG in percentuale: tasso annuo che eguaglia l'importo netto ricevuto al valore attuale
     * delle rate comprensive di spese (formula della direttiva UE sul credito, anno di 365 giorni).
     * I versamenti extra non contano. Null se non calcolabile.
     */
    fun taeg(p: Posizione): Double? {
        val netto = p.capitale - p.speseIniziali
        val rate = piano(p.copy(versamenti = emptyList()))
        if (netto <= 0.0 || rate.isEmpty()) return null
        val flussi = rate.map { ChronoUnit.DAYS.between(p.dataInizio, it.scadenza) / 365.0 to it.importo }
        fun differenza(i: Double) = flussi.sumOf { (anni, importo) -> importo / (1 + i).pow(anni) } - netto
        var basso = -0.5
        var alto = 10.0
        if (differenza(basso) < 0 || differenza(alto) > 0) return null
        repeat(100) {
            val medio = (basso + alto) / 2
            if (differenza(medio) > 0) basso = medio else alto = medio
        }
        return (basso + alto) / 2 * 100
    }

    /**
     * Pagamenti da registrare automaticamente: rate con scadenza non successiva a [oggi],
     * non ancora registrate. Vuoto se la posizione non ha il pagamento automatico.
     */
    fun pagamentiAutomatici(p: Posizione, esistenti: List<Pagamento>, oggi: LocalDate): List<Pagamento> =
        if (p.pagamentoAutomatico && !p.archiviata) scaduteNonRegistrate(p, esistenti, oggi) else emptyList()

    /**
     * Rate che si presumono già pagate quando si inserisce una data passata: scadute fino a [oggi].
     * Modificando una posizione ([precedente]) valgono solo quelle che prima non erano ancora scadute,
     * così le rate già arretrate restano tali.
     */
    fun pagamentiPregressi(
        p: Posizione,
        esistenti: List<Pagamento>,
        oggi: LocalDate,
        precedente: Posizione? = null,
    ): List<Pagamento> {
        val giaScadutePrima = precedente?.let { numeroScadute(it, oggi) } ?: 0
        return scaduteNonRegistrate(p, esistenti, oggi).filter { it.numeroRata > giaScadutePrima }
    }

    /** Quante rate hanno scadenza non successiva a [oggi]. */
    fun numeroScadute(p: Posizione, oggi: LocalDate): Int =
        piano(p).count { !it.scadenza.isAfter(oggi) }

    private fun scaduteNonRegistrate(p: Posizione, esistenti: List<Pagamento>, oggi: LocalDate): List<Pagamento> {
        val giaRegistrate = esistenti.map { it.numeroRata }.toSet()
        return piano(p)
            .filter { it.numero !in giaRegistrate && !it.scadenza.isAfter(oggi) }
            .map {
                Pagamento(
                    posizioneId = p.id,
                    numeroRata = it.numero,
                    dataPagamento = it.scadenza,
                    importo = it.importo,
                    automatico = true,
                )
            }
    }

    /** Vero se l'importo non copre la rata. */
    fun eParziale(importo: Double, rata: Rata): Boolean = centesimi(importo) < rata.importo

    /** Vero se cambiano i dati da cui dipendono importi e scadenze. */
    fun pianoCambiato(prima: Posizione, dopo: Posizione): Boolean =
        prima.capitale != dopo.capitale ||
            prima.tassoAnnuo != dopo.tassoAnnuo ||
            prima.durataMesi != dopo.durataMesi ||
            prima.dataInizio != dopo.dataInizio ||
            prima.dataPrimaRata != dopo.dataPrimaRata ||
            prima.speseRata != dopo.speseRata ||
            prima.variazioni != dopo.variazioni ||
            prima.versamenti != dopo.versamenti

    /**
     * Riallinea al nuovo piano i soli pagamenti automatici: aggiorna importo e data,
     * elimina quelli non più scaduti o fuori durata. I pagamenti inseriti dall'utente
     * e le rate annullate restano invariati.
     */
    fun riconcilia(p: Posizione, esistenti: List<Pagamento>, oggi: LocalDate): Riconciliazione {
        val rate = piano(p).associateBy { it.numero }
        val aggiornati = mutableListOf<Pagamento>()
        val eliminati = mutableListOf<Int>()
        for (pagamento in esistenti.filter { it.automatico && !it.annullato }) {
            val rata = rate[pagamento.numeroRata]
            if (rata == null || rata.scadenza.isAfter(oggi)) {
                eliminati += pagamento.numeroRata
            } else {
                val nuovo = pagamento.copy(importo = rata.importo, dataPagamento = rata.scadenza)
                if (nuovo != pagamento) aggiornati += nuovo
            }
        }
        return Riconciliazione(aggiornati, eliminati)
    }

    fun riepilogo(p: Posizione, pagamenti: List<Pagamento>, oggi: LocalDate): RiepilogoPosizione {
        val piano = piano(p)
        val registrati = pagamenti.filterNot { it.annullato }.associateBy { it.numeroRata }
        val (pagate, aperte) = piano.partition { registrati[it.numero]?.parziale == false }
        // Un acconto copre prima spese e interessi della rata, poi il capitale.
        val capitaleDaAcconti = aperte.sumOf { rata ->
            registrati[rata.numero]
                ?.let { (it.importo - rata.quotaInteressi - rata.spese).coerceIn(0.0, rata.quotaCapitale) }
                ?: 0.0
        }
        val capitaleRestituito = pagate.sumOf { it.quotaCapitale } +
            capitaleDaAcconti +
            p.versamenti.sumOf { it.importo }
        return RiepilogoPosizione(
            rataMensile = (aperte.firstOrNull() ?: piano.lastOrNull())?.importo ?: 0.0,
            pagate = pagate.size,
            totale = piano.size,
            residuo = centesimi(p.capitale - capitaleRestituito).coerceAtLeast(0.0),
            interessiTotali = piano.sumOf { it.quotaInteressi },
            prossimaRata = aperte.firstOrNull(),
            rateScadute = aperte.count { it.scadenza.isBefore(oggi) },
        )
    }
}
