package com.drsprojects.monitoraggiocreditidebiti.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.drsprojects.monitoraggiocreditidebiti.data.AppDatabase
import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.domain.Rata
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class MonitoraggioViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.ottieni(application).dao()

    val posizioni: StateFlow<List<Posizione>> = dao.osservaPosizioni()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pagamenti: StateFlow<List<Pagamento>> = dao.osservaPagamenti()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun osservaPosizione(id: Long): Flow<Posizione?> = dao.osservaPosizione(id)

    /** Inserisce se id == 0, altrimenti aggiorna. */
    fun salva(posizione: Posizione, alTermine: () -> Unit) {
        viewModelScope.launch {
            dao.salva(posizione)
            alTermine()
        }
    }

    fun elimina(posizione: Posizione, alTermine: () -> Unit) {
        viewModelScope.launch {
            dao.cancellaPagamenti(posizione.id)
            dao.elimina(posizione)
            alTermine()
        }
    }

    fun impostaPagata(posizione: Posizione, rata: Rata, pagata: Boolean) {
        viewModelScope.launch {
            if (pagata) {
                dao.registraPagamento(
                    Pagamento(
                        posizioneId = posizione.id,
                        numeroRata = rata.numero,
                        dataPagamento = LocalDate.now(),
                        importo = rata.importo,
                    )
                )
            } else {
                dao.annullaPagamento(posizione.id, rata.numero)
            }
        }
    }
}
