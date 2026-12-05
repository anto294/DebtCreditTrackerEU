package com.drsprojects.monitoraggiocreditidebiti.ui

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import com.drsprojects.monitoraggiocreditidebiti.R
import android.os.SystemClock
import com.drsprojects.monitoraggiocreditidebiti.sicurezza.Blocco
import com.drsprojects.monitoraggiocreditidebiti.sicurezza.PreferenzeBlocco
import com.drsprojects.monitoraggiocreditidebiti.notifiche.ImpostazioniNotifiche
import com.drsprojects.monitoraggiocreditidebiti.notifiche.PreferenzeNotifiche
import com.drsprojects.monitoraggiocreditidebiti.notifiche.PromemoriaWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.drsprojects.monitoraggiocreditidebiti.data.AppDatabase
import com.drsprojects.monitoraggiocreditidebiti.data.MonitoraggioRepository
import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.domain.Rata
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Testo tradotto da mostrare, con un eventuale numero. */
data class Messaggio(@StringRes val testo: Int, val numero: Int = 0)

class MonitoraggioViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = MonitoraggioRepository(AppDatabase.ottieni(application).dao())

    private val preferenzeTema = PreferenzeTema(application)
    private val _impostazioni = MutableStateFlow(preferenzeTema.leggi())
    val impostazioni: StateFlow<ImpostazioniTema> = _impostazioni.asStateFlow()

    val posizioni: StateFlow<List<Posizione>> = repo.posizioni
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pagamenti: StateFlow<List<Pagamento>> = repo.pagamenti
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _oggi = MutableStateFlow(LocalDate.now())
    /** Data corrente usata dalle schermate per scadenze e rate scadute. */
    val oggi: StateFlow<LocalDate> = _oggi.asStateFlow()

    /** Da chiamare a ogni ritorno in primo piano: il giorno può essere cambiato. */
    fun alRitornoInPrimoPiano() {
        _oggi.value = LocalDate.now()
        viewModelScope.launch { repo.sincronizzaScadenze() }
    }

    private val preferenzeAvviso = PreferenzeAvviso(application)
    private val _avvisoAccettato = MutableStateFlow(preferenzeAvviso.accettato)
    val avvisoAccettato: StateFlow<Boolean> = _avvisoAccettato.asStateFlow()

    fun accettaAvviso() {
        preferenzeAvviso.accettato = true
        _avvisoAccettato.value = true
    }

    private val preferenzeBlocco = PreferenzeBlocco(application)
    private val _bloccoAttivo = MutableStateFlow(preferenzeBlocco.attivo)
    val bloccoAttivo: StateFlow<Boolean> = _bloccoAttivo.asStateFlow()
    private val _sbloccata = MutableStateFlow(!preferenzeBlocco.attivo)
    val sbloccata: StateFlow<Boolean> = _sbloccata.asStateFlow()
    private var uscita: Long? = null

    fun impostaBlocco(attivo: Boolean) {
        preferenzeBlocco.attivo = attivo
        _bloccoAttivo.value = attivo
        _sbloccata.value = true
    }

    fun sblocca() {
        _sbloccata.value = true
    }

    fun vaInSecondoPiano() {
        // Se è già bloccata non serve ricordare l'uscita.
        if (_sbloccata.value) uscita = SystemClock.elapsedRealtime()
    }

    fun tornaInPrimoPiano() {
        if (Blocco.deveBloccare(_bloccoAttivo.value, uscita, SystemClock.elapsedRealtime())) {
            _sbloccata.value = false
        }
        uscita = null
    }

    private val preferenzeNotifiche = PreferenzeNotifiche(application)
    private val _notifiche = MutableStateFlow(preferenzeNotifiche.leggi())
    val notifiche: StateFlow<ImpostazioniNotifiche> = _notifiche.asStateFlow()

    fun impostaNotifiche(nuove: ImpostazioniNotifiche) {
        _notifiche.value = nuove
        preferenzeNotifiche.salva(nuove)
        PromemoriaWorker.pianifica(getApplication(), nuove.attive)
    }

    private val _messaggio = MutableStateFlow<Messaggio?>(null)
    /** Esito dell'ultima operazione di backup. */
    val messaggio: StateFlow<Messaggio?> = _messaggio.asStateFlow()

    fun esportaBackup(destinazione: Uri) {
        viewModelScope.launch {
            _messaggio.value = runCatching {
                val testo = repo.esportaBackup()
                withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    checkNotNull(resolver.openOutputStream(destinazione, "wt"))
                        .use { it.write(testo.toByteArray()) }
                }
                Messaggio(R.string.backup_salvato)
            }.getOrElse { Messaggio(R.string.backup_fallito) }
        }
    }

    fun importaBackup(origine: Uri) {
        viewModelScope.launch {
            _messaggio.value = runCatching {
                val testo = withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    checkNotNull(resolver.openInputStream(origine)).use { it.readBytes().decodeToString() }
                }
                Messaggio(R.string.ripristino_riuscito, repo.importaBackup(testo))
            }.getOrElse { Messaggio(R.string.ripristino_fallito) }
        }
    }

    fun impostaModalita(modalita: ModalitaTema) =
        aggiornaImpostazioni(_impostazioni.value.copy(modalita = modalita))

    fun impostaPalette(palette: PaletteColore) =
        aggiornaImpostazioni(_impostazioni.value.copy(palette = palette))

    private fun aggiornaImpostazioni(nuove: ImpostazioniTema) {
        _impostazioni.value = nuove
        preferenzeTema.salva(nuove)
    }

    fun osservaPosizione(id: Long): Flow<Posizione?> = repo.osservaPosizione(id)

    /** Inserisce se id == 0, altrimenti aggiorna. */
    fun salva(posizione: Posizione, alTermine: () -> Unit) {
        viewModelScope.launch {
            repo.salva(posizione)
            alTermine()
        }
    }

    fun archivia(posizione: Posizione, alTermine: () -> Unit) {
        viewModelScope.launch {
            repo.archivia(posizione)
            alTermine()
        }
    }

    fun ripristina(posizione: Posizione) {
        viewModelScope.launch { repo.ripristina(posizione) }
    }

    fun elimina(posizione: Posizione, alTermine: () -> Unit) {
        viewModelScope.launch {
            repo.elimina(posizione)
            alTermine()
        }
    }

    /** Scorciatoia della checkbox: registra la rata con importo e data di oggi, oppure la annulla. */
    fun impostaPagata(posizione: Posizione, rata: Rata, pagata: Boolean) {
        viewModelScope.launch {
            if (pagata) {
                repo.registraPagamento(posizione.id, rata.numero, rata.importo, LocalDate.now())
            } else {
                repo.annullaPagamento(posizione.id, rata.numero)
            }
        }
    }

    /** Registrazione manuale con importo e data scelti (anche diversi dalla rata). */
    fun registraPagamento(posizione: Posizione, rata: Rata, importo: Double, data: LocalDate) {
        viewModelScope.launch {
            repo.registraPagamento(posizione.id, rata.numero, importo, data)
        }
    }

    fun annullaPagamento(posizione: Posizione, rata: Rata) {
        viewModelScope.launch { repo.annullaPagamento(posizione.id, rata.numero) }
    }
}
