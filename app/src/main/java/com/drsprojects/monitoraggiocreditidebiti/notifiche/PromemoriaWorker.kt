package com.drsprojects.monitoraggiocreditidebiti.notifiche

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.drsprojects.monitoraggiocreditidebiti.data.AppDatabase
import com.drsprojects.monitoraggiocreditidebiti.data.MonitoraggioRepository
import com.drsprojects.monitoraggiocreditidebiti.domain.Promemoria
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Controllo periodico: registra le rate automatiche e avvisa di quelle in scadenza. */
class PromemoriaWorker(context: Context, parametri: WorkerParameters) : CoroutineWorker(context, parametri) {

    override suspend fun doWork(): Result {
        val preferenze = PreferenzeNotifiche(applicationContext)
        val impostazioni = preferenze.leggi()
        if (!impostazioni.attive || !Notifiche.permesso(applicationContext)) return Result.success()

        val dao = AppDatabase.ottieni(applicationContext).dao()
        val oggi = LocalDate.now()
        MonitoraggioRepository(dao).sincronizzaScadenze(oggi)
        val avvisi = Promemoria.daAvvisare(dao.posizioniOnce(), dao.pagamentiOnce(), oggi, impostazioni.preavviso)
        val mostrati = preferenze.mostrati()
        avvisi.filterNot { it.chiave in mostrati }.forEach { Notifiche.mostra(applicationContext, it) }
        // Si conservano solo le chiavi ancora attuali, così l'elenco non cresce all'infinito.
        preferenze.segnaMostrati(avvisi.map { it.chiave }.toSet())
        return Result.success()
    }

    companion object {
        private const val PERIODICO = "promemoria"
        private const val IMMEDIATO = "promemoria-subito"

        fun pianifica(context: Context, attive: Boolean) {
            val gestore = WorkManager.getInstance(context)
            if (!attive) {
                gestore.cancelUniqueWork(PERIODICO)
                gestore.cancelUniqueWork(IMMEDIATO)
                return
            }
            gestore.enqueueUniquePeriodicWork(
                PERIODICO,
                ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<PromemoriaWorker>(12, TimeUnit.HOURS).build(),
            )
            gestore.enqueueUniqueWork(
                IMMEDIATO,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<PromemoriaWorker>().build(),
            )
        }
    }
}
