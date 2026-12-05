package com.drsprojects.monitoraggiocreditidebiti.domain

import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import kotlin.math.pow

/** Una singola rata del piano di ammortamento. */
data class Rata(
    val numero: Int,
    val scadenza: LocalDate,
    val importo: Double,
    val quotaCapitale: Double,
    val quotaInteressi: Double,
    val residuoDopo: Double,
)

data class RiepilogoPosizione(
    val rataMensile: Double,
    val pagate: Int,
    val totale: Int,
    /** Capitale ancora da restituire (debito) o da incassare (credito). */
    val residuo: Double,
    val interessiTotali: Double,
    val prossimaRata: Rata?,
    val rateScadute: Int,
)

/** Modifiche ai pagamenti necessarie dopo un cambio del piano. */
data class Riconciliazione(
    val daAggiornare: List<Pagamento>,
    val daEliminare: List<Int>,
)

/** Ammortamento alla francese: rata costante, interessi calcolati sul debito residuo. */
object Ammortamento {

    /** Arrotonda un importo ai centesimi. */
    fun centesimi(valore: Double): Double =
        BigDecimal.valueOf(valore).setScale(2, RoundingMode.HALF_UP).toDouble()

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

    fun piano(p: Posizione): List<Rata> {
        // Il limite protegge anche da posizioni già salvate con durate assurde.
        if (p.durataMesi !in 1..Durata.MASSIMO_MESI || p.capitale <= 0.0) return emptyList()
        val tasso = p.tassoAnnuo / 100.0 / 12.0
        val rata = rataMensile(p.capitale, p.tassoAnnuo, p.durataMesi)
        var residuo = centesimi(p.capitale)
        return (1..p.durataMesi).map { n ->
            val interessi = centesimi(residuo * tasso)
            // All'ultima rata si chiude il residuo, per compensare gli arrotondamenti.
            val quotaCapitale = if (n == p.durataMesi) {
                residuo
            } else {
                centesimi((rata - interessi).coerceIn(0.0, residuo))
            }
            residuo = centesimi(residuo - quotaCapitale)
            Rata(
                numero = n,
                scadenza = p.dataInizio.plusMonths(n.toLong()),
                importo = centesimi(interessi + quotaCapitale),
                quotaCapitale = quotaCapitale,
                quotaInteressi = interessi,
                residuoDopo = residuo,
            )
        }
    }

    /**
     * Pagamenti da registrare automaticamente: rate con scadenza non successiva a [oggi],
     * non ancora registrate. Vuoto se la posizione non ha il pagamento automatico.
     */
    fun pagamentiAutomatici(p: Posizione, esistenti: List<Pagamento>, oggi: LocalDate): List<Pagamento> =
        if (p.pagamentoAutomatico) scaduteNonRegistrate(p, esistenti, oggi) else emptyList()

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
        val giaScadutePrima = precedente
            ?.let { numeroScadute(it.dataInizio, it.durataMesi, oggi) }
            ?: 0
        return scaduteNonRegistrate(p, esistenti, oggi).filter { it.numeroRata > giaScadutePrima }
    }

    /** Quante rate hanno scadenza non successiva a [oggi]. */
    fun numeroScadute(dataInizio: LocalDate, durataMesi: Int, oggi: LocalDate): Int =
        (1..durataMesi.coerceIn(0, Durata.MASSIMO_MESI))
            .count { !dataInizio.plusMonths(it.toLong()).isAfter(oggi) }

    private fun scaduteNonRegistrate(p: Posizione, esistenti: List<Pagamento>, oggi: LocalDate): List<Pagamento> {
        val giaPagate = esistenti.map { it.numeroRata }.toSet()
        return piano(p)
            .filter { it.numero !in giaPagate && !it.scadenza.isAfter(oggi) }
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
            prima.dataInizio != dopo.dataInizio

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
        // Un acconto copre prima gli interessi della rata, poi il capitale.
        val capitaleDaAcconti = aperte.sumOf { rata ->
            registrati[rata.numero]
                ?.let { (it.importo - rata.quotaInteressi).coerceIn(0.0, rata.quotaCapitale) }
                ?: 0.0
        }
        val capitaleRestituito = pagate.sumOf { it.quotaCapitale } + capitaleDaAcconti
        return RiepilogoPosizione(
            rataMensile = rataMensile(p.capitale, p.tassoAnnuo, p.durataMesi),
            pagate = pagate.size,
            totale = piano.size,
            residuo = centesimi(p.capitale - capitaleRestituito).coerceAtLeast(0.0),
            interessiTotali = piano.sumOf { it.quotaInteressi },
            prossimaRata = aperte.firstOrNull(),
            rateScadute = aperte.count { it.scadenza.isBefore(oggi) },
        )
    }
}
