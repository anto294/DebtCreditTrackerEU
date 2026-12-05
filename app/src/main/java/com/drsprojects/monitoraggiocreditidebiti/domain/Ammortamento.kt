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
    fun pagamentiAutomatici(p: Posizione, esistenti: List<Pagamento>, oggi: LocalDate): List<Pagamento> {
        if (!p.pagamentoAutomatico) return emptyList()
        val giaPagate = esistenti.map { it.numeroRata }.toSet()
        return piano(p)
            .filter { it.numero !in giaPagate && !it.scadenza.isAfter(oggi) }
            .map {
                Pagamento(
                    posizioneId = p.id,
                    numeroRata = it.numero,
                    dataPagamento = it.scadenza,
                    importo = it.importo,
                )
            }
    }

    fun riepilogo(p: Posizione, pagamenti: List<Pagamento>, oggi: LocalDate): RiepilogoPosizione {
        val piano = piano(p)
        val numeriPagati = pagamenti.map { it.numeroRata }.toSet()
        val pagate = piano.filter { it.numero in numeriPagati }
        val aperte = piano.filter { it.numero !in numeriPagati }
        return RiepilogoPosizione(
            rataMensile = rataMensile(p.capitale, p.tassoAnnuo, p.durataMesi),
            pagate = pagate.size,
            totale = piano.size,
            residuo = (p.capitale - pagate.sumOf { it.quotaCapitale }).coerceAtLeast(0.0),
            interessiTotali = piano.sumOf { it.quotaInteressi },
            prossimaRata = aperte.firstOrNull(),
            rateScadute = aperte.count { it.scadenza.isBefore(oggi) },
        )
    }
}
