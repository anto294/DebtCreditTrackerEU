package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.MonitoraggioDao
import com.drsprojects.monitoraggiocreditidebiti.data.MonitoraggioRepository
import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** DAO in memoria, per provare il repository senza emulatore. */
private class DaoFinto : MonitoraggioDao {
    val posizioni = mutableMapOf<Long, Posizione>()
    val pagamenti = mutableMapOf<Pair<Long, Int>, Pagamento>()

    override fun osservaPosizioni(): Flow<List<Posizione>> = flowOf(posizioni.values.toList())
    override fun osservaPosizione(id: Long): Flow<Posizione?> = flowOf(posizioni[id])
    override fun osservaPagamenti(): Flow<List<Pagamento>> = flowOf(pagamenti.values.toList())
    override suspend fun posizioniOnce() = posizioni.values.toList()
    override suspend fun posizioneOnce(id: Long) = posizioni[id]
    override suspend fun pagamentiDi(posizioneId: Long) = pagamenti.values.filter { it.posizioneId == posizioneId }
    override suspend fun pagamentiOnce() = pagamenti.values.toList()

    override suspend fun salva(posizione: Posizione): Long {
        val nuova = posizione.id == 0L
        val id = if (nuova) posizioni.size + 1L else posizione.id
        posizioni[id] = posizione.copy(id = id)
        return if (nuova) id else -1
    }

    override suspend fun elimina(posizione: Posizione) {
        posizioni.remove(posizione.id)
    }

    override suspend fun cancellaPagamenti(posizioneId: Long) {
        pagamenti.keys.removeAll { it.first == posizioneId }
    }

    override suspend fun cancellaTuttiPagamenti() = pagamenti.clear()

    override suspend fun cancellaPosizioni() = posizioni.clear()

    override suspend fun registraPagamento(pagamento: Pagamento) {
        pagamenti[pagamento.posizioneId to pagamento.numeroRata] = pagamento
    }

    override suspend fun eliminaPagamento(posizioneId: Long, numeroRata: Int) {
        pagamenti.remove(posizioneId to numeroRata)
    }
}

class RepositoryTest {

    private val dao = DaoFinto()
    private val repo = MonitoraggioRepository(dao)
    private val oggi = LocalDate.of(2025, 4, 15)

    private fun posizione(inizio: LocalDate) = Posizione(
        tipo = TipoPosizione.DEBITO,
        nome = "Prestito",
        controparte = "Banca",
        capitale = 1200.0,
        tassoAnnuo = 0.0,
        durataMesi = 12,
        dataInizio = inizio,
    )

    private fun registrate() = dao.pagamenti.values.filterNot { it.annullato }.map { it.numeroRata }.sorted()

    @Test
    fun unaDataPassataPresumeLeRatePagateFinoAOggi() = runBlocking {
        repo.salva(posizione(LocalDate.of(2025, 1, 15)), oggi)

        assertEquals(listOf(1, 2, 3), registrate()) // 15 feb, 15 mar, 15 apr (oggi)
        assertEquals(LocalDate.of(2025, 2, 15), dao.pagamenti.getValue(1L to 1).dataPagamento)
    }

    @Test
    fun siEliminaSoloDallArchivioESiPuoTornareAttivi() = runBlocking {
        repo.salva(posizione(oggi), oggi)
        repo.elimina(dao.posizioni.getValue(1))
        assertEquals(1, dao.posizioni.size) // attiva: non si elimina

        repo.archivia(dao.posizioni.getValue(1))
        repo.ripristina(dao.posizioni.getValue(1), oggi)
        assertEquals(false, dao.posizioni.getValue(1).archiviata)

        repo.archivia(dao.posizioni.getValue(1))
        repo.elimina(dao.posizioni.getValue(1))
        assertTrue(dao.posizioni.isEmpty())
    }

    @Test
    fun unaDataOdiernaNonRegistraNulla() = runBlocking {
        repo.salva(posizione(oggi), oggi)
        assertTrue(registrate().isEmpty())
    }

    @Test
    fun unaRataPresuntaMaNonPagataRestaTale() = runBlocking {
        repo.salva(posizione(LocalDate.of(2025, 1, 1)), oggi)
        repo.annullaPagamento(1, 2)

        repo.salva(dao.posizioni.getValue(1).copy(nome = "Altro nome"), oggi)

        assertEquals(listOf(1, 3), registrate())
    }

    @Test
    fun anticipandoLaDataSiPresumonoSoloLeRateNonAncoraScadute() = runBlocking {
        repo.salva(posizione(LocalDate.of(2025, 2, 1)), oggi) // scadute 1 e 2
        repo.annullaPagamento(1, 1)
        dao.eliminaPagamento(1, 2) // arretrata, mai registrata

        repo.salva(dao.posizioni.getValue(1).copy(dataInizio = LocalDate.of(2024, 12, 1)), oggi)

        // Ora scadono 4 rate: si presumono solo la 3 e la 4.
        assertEquals(listOf(3, 4), registrate())
    }

    @Test
    fun posticipandoLaDataSparisconoLeRateNonPiuScadute() = runBlocking {
        repo.salva(posizione(LocalDate.of(2025, 1, 1)), oggi)

        repo.salva(dao.posizioni.getValue(1).copy(dataInizio = LocalDate.of(2025, 3, 1)), oggi)

        assertEquals(listOf(1), registrate())
    }
}
