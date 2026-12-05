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
     * Salva la posizione. Le rate già scadute di una posizione nuova si presumono pagate.
     * Se cambia il piano, riallinea i pagamenti automatici; poi registra quelli scaduti.
     */
    suspend fun salva(posizione: Posizione, oggi: LocalDate = LocalDate.now()) {
        val precedente = if (posizione.id != 0L) dao.posizioneOnce(posizione.id) else null
        val nuovoId = dao.salva(posizione)
        if (precedente == null) {
            val salvata = if (posizione.id == 0L) posizione.copy(id = nuovoId) else posizione
            registraTutti(Ammortamento.pagamentiPregressi(salvata, emptyList(), oggi))
        } else if (Ammortamento.pianoCambiato(precedente, posizione)) {
            val esito = Ammortamento.riconcilia(posizione, dao.pagamentiDi(posizione.id), oggi)
            esito.daEliminare.forEach { dao.eliminaPagamento(posizione.id, it) }
            registraTutti(esito.daAggiornare)
            if (precedente.dataInizio != posizione.dataInizio ||
                precedente.dataPrimaRata != posizione.dataPrimaRata
            ) {
                val esistenti = dao.pagamentiDi(posizione.id)
                registraTutti(Ammortamento.pagamentiPregressi(posizione, esistenti, oggi, precedente))
            }
        }
        sincronizzaScadenze(oggi)
    }

    suspend fun esportaBackup(): String = Backup.esporta(dao.posizioniOnce(), dao.pagamentiOnce())

    /** Sostituisce tutti i dati con quelli del backup. Se il file non è valido non cambia nulla. */
    suspend fun importaBackup(testo: String): Int {
        val contenuto = Backup.importa(testo)
        dao.sostituisci(contenuto.posizioni, contenuto.pagamenti)
        sincronizzaScadenze()
        return contenuto.posizioni.size
    }

    private suspend fun registraTutti(pagamenti: List<Pagamento>) {
        pagamenti.forEach { dao.registraPagamento(it) }
    }

    suspend fun archivia(posizione: Posizione) {
        dao.salva(posizione.copy(archiviata = true))
    }

    /** Riporta tra le attive; se è automatica registra le rate scadute nel frattempo. */
    suspend fun ripristina(posizione: Posizione, oggi: LocalDate = LocalDate.now()) {
        dao.salva(posizione.copy(archiviata = false))
        sincronizzaScadenze(oggi)
    }

    /** Si elimina solo dall'archivio: le posizioni attive restano dove sono. */
    suspend fun elimina(posizione: Posizione) {
        if (dao.posizioneOnce(posizione.id)?.archiviata != true) return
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
