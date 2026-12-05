package com.drsprojects.monitoraggiocreditidebiti.notifiche

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.drsprojects.monitoraggiocreditidebiti.data.AppDatabase
import com.drsprojects.monitoraggiocreditidebiti.data.MonitoraggioRepository
import com.drsprojects.monitoraggiocreditidebiti.domain.Ammortamento
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Azione della notifica: registra la rata intera con la data di oggi. Non esportato. */
class SegnaPagataReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val posizioneId = intent.getLongExtra(POSIZIONE, 0L)
        val numeroRata = intent.getIntExtra(RATA, 0)
        val inSospeso = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.ottieni(context).dao()
                val rata = dao.posizioneOnce(posizioneId)
                    ?.takeUnless { it.archiviata }
                    ?.let { Ammortamento.piano(it).getOrNull(numeroRata - 1) }
                if (rata != null) {
                    MonitoraggioRepository(dao)
                        .registraPagamento(posizioneId, numeroRata, rata.importo, LocalDate.now())
                }
                NotificationManagerCompat.from(context)
                    .cancel(Notifiche.identificativo(posizioneId, numeroRata))
            } finally {
                inSospeso.finish()
            }
        }
    }

    companion object {
        const val POSIZIONE = "posizione"
        const val RATA = "rata"
    }
}
