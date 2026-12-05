package com.drsprojects.monitoraggiocreditidebiti.data

import com.drsprojects.monitoraggiocreditidebiti.domain.Ammortamento
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Operazioni sui dati: unico punto in cui si registrano anche i pagamenti automatici. */
class MonitoraggioRepository(private val dao: MonitoraggioDao) {

    val posizioni: Flow<List<Posizione>> = dao.osservaPosizioni()

    val pagamenti: Flow<List<Pagamento>> = dao.osservaPagamenti()

    fun osservaPosizione(id: Long): Flow<Posizione?> = dao.osservaPosizione(id)

    /** Salva la posizione e applica subito i pagamenti automatici già scaduti. */
    suspend fun salva(posizione: Posizione, oggi: LocalDate = LocalDate.now()) {
        dao.salva(posizione)
        sincronizzaScadenze(oggi)
    }

    suspend fun elimina(posizione: Posizione) {
        dao.cancellaPagamenti(posizione.id)
        dao.elimina(posizione)
    }

    suspend fun registraPagamento(posizioneId: Long, numeroRata: Int, importo: Double, data: LocalDate) {
        dao.registraPagamento(
            Pagamento(
                posizioneId = posizioneId,
                numeroRata = numeroRata,
                dataPagamento = data,
                importo = importo,
            )
        )
    }

    suspend fun annullaPagamento(posizioneId: Long, numeroRata: Int) {
        dao.annullaPagamento(posizioneId, numeroRata)
    }

    /**
     * Registra come pagate le rate scadute delle posizioni con pagamento automatico.
     * Non duplica rate già registrate, quindi può essere chiamata più volte.
     * @return numero di pagamenti registrati.
     */
    suspend fun sincronizzaScadenze(oggi: LocalDate = LocalDate.now()): Int {
        val pagamentiPerPosizione = dao.pagamentiOnce().groupBy { it.posizioneId }
        var registrati = 0
        for (p in dao.posizioniOnce()) {
            val nuovi = Ammortamento.pagamentiAutomatici(p, pagamentiPerPosizione[p.id].orEmpty(), oggi)
            nuovi.forEach { dao.registraPagamento(it) }
            registrati += nuovi.size
        }
        return registrati
    }
}
