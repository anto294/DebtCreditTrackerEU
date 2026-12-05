package com.drsprojects.monitoraggiocreditidebiti

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import com.drsprojects.monitoraggiocreditidebiti.ui.AppNavigazione
import com.drsprojects.monitoraggiocreditidebiti.ui.AvvisoIniziale
import com.drsprojects.monitoraggiocreditidebiti.ui.ImpostazioniTema
import com.drsprojects.monitoraggiocreditidebiti.ui.MonitoraggioTheme
import com.drsprojects.monitoraggiocreditidebiti.ui.MonitoraggioViewModel
import com.drsprojects.monitoraggiocreditidebiti.ui.SchermataBlocco

/** FragmentActivity è richiesta da BiometricPrompt per il blocco dell'app. */
class MainActivity : FragmentActivity() {

    private val vm: MonitoraggioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val impostazioni by vm.impostazioni.collectAsState()
            val scuro = impostazioni.modalita.scuro(isSystemInDarkTheme())
            // Le icone delle barre di sistema seguono il tema dell'app, non quello del telefono.
            LaunchedEffect(scuro) { applicaBarreDiSistema(scuro) }
            val blocco by vm.bloccoAttivo.collectAsState()
            // Con il blocco attivo il contenuto non compare negli screenshot e tra le app recenti.
            LaunchedEffect(blocco) {
                if (blocco) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            AppRoot(vm, impostazioni)
        }
    }

    override fun onStart() {
        super.onStart()
        vm.tornaInPrimoPiano()
    }

    override fun onResume() {
        super.onResume()
        // Registra le rate scadute anche se l'app torna in primo piano in un giorno successivo.
        vm.alRitornoInPrimoPiano()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) vm.vaInSecondoPiano()
    }

    private fun applicaBarreDiSistema(scuro: Boolean) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { scuro },
            navigationBarStyle = SystemBarStyle.auto(
                Color.argb(0xE6, 0xFF, 0xFF, 0xFF),
                Color.argb(0x80, 0x1B, 0x1B, 0x1B),
            ) { scuro },
        )
    }
}

@Composable
private fun AppRoot(vm: MonitoraggioViewModel, impostazioni: ImpostazioniTema) {
    val sbloccata by vm.sbloccata.collectAsState()
    val avvisoAccettato by vm.avvisoAccettato.collectAsState()
    // Conserva la navigazione mentre al suo posto c'è la schermata di blocco.
    val stato = rememberSaveableStateHolder()
    MonitoraggioTheme(impostazioni) {
        Surface(Modifier.fillMaxSize()) {
            if (sbloccata) {
                stato.SaveableStateProvider("app") { AppNavigazione(vm) }
                if (!avvisoAccettato) AvvisoIniziale(onAccetta = vm::accettaAvviso)
            } else {
                SchermataBlocco(onSbloccato = vm::sblocca)
            }
        }
    }
}
