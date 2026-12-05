package com.drsprojects.monitoraggiocreditidebiti.data

import com.drsprojects.monitoraggiocreditidebiti.domain.Ammortamento
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** Operazioni sui dati: unico punto in cui si registrano anche i pagamenti automatici. */
class MonitoraggioRepository(private val dao: MonitoraggioDao) {

    val posizioni: Flow<List<Posizione>> = dao.osservaPosizioni()

    /** Pagamenti effettivi o parziali; le rate segnate come non pagate sono escluse. */
    val pagamenti: Flow<List<Pagamento>> =
        dao.osservaPagamenti().map { lista -> lista.filterNot { it.annullato } }

    fun osservaPosizione(id: Long): Flow<Posizione?> = dao.osservaPosizione(id)

    /**
     * Salva la posizione. Se cambia il piano, riallinea i pagamenti automatici;
     * poi registra quelli già scaduti.
     */
    suspend fun salva(posizione: Posizione, oggi: LocalDate = LocalDate.now()) {
        val precedente = if (posizione.id != 0L) dao.posizioneOnce(posizione.id) else null
        dao.salva(posizione)
        if (precedente != null && Ammortamento.pianoCambiato(precedente, posizione)) {
            val esito = Ammortamento.riconcilia(posizione, dao.pagamentiDi(posizione.id), oggi)
            esito.daEliminare.forEach { dao.eliminaPagamento(posizione.id, it) }
            esito.daAggiornare.forEach { dao.registraPagamento(it) }
        }
        sincronizzaScadenze(oggi)
    }

    suspend fun elimina(posizione: Posizione) {
        dao.cancellaPagamenti(posizione.id)
        dao.elimina(posizione)
    }

    /** Pagamento manuale. Se l'importo è inferiore alla rata, è registrato come parziale. */
    suspend fun registraPagamento(posizioneId: Long, numeroRata: Int, importo: Double, data: LocalDate) {
        val rata = dao.posizioneOnce(posizioneId)
            ?.let { Ammortamento.piano(it).getOrNull(numeroRata - 1) }
        dao.registraPagamento(
            Pagamento(
                posizioneId = posizioneId,
                numeroRata = numeroRata,
                dataPagamento = data,
                importo = importo,
                parziale = rata != null && Ammortamento.eParziale(importo, rata),
            )
        )
    }

    /** Segna la rata come non pagata e lo ricorda, così non viene registrata di nuovo in automatico. */
    suspend fun annullaPagamento(posizioneId: Long, numeroRata: Int) {
        dao.registraPagamento(
            Pagamento(
                posizioneId = posizioneId,
                numeroRata = numeroRata,
                dataPagamento = LocalDate.now(),
                importo = 0.0,
                annullato = true,
            )
        )
    }

    /**
     * Registra come pagate le rate scadute delle posizioni con pagamento automatico.
     * Non tocca rate già registrate o annullate, quindi può essere chiamata più volte.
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
