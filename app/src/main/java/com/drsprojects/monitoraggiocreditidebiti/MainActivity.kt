package com.drsprojects.monitoraggiocreditidebiti

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.ui.Modifier
import com.drsprojects.monitoraggiocreditidebiti.ui.AppNavigazione
import com.drsprojects.monitoraggiocreditidebiti.ui.ImpostazioniTema
import com.drsprojects.monitoraggiocreditidebiti.ui.MonitoraggioTheme
import com.drsprojects.monitoraggiocreditidebiti.ui.MonitoraggioViewModel

class MainActivity : ComponentActivity() {

    private val vm: MonitoraggioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val impostazioni by vm.impostazioni.collectAsState()
            val scuro = impostazioni.modalita.scuro(isSystemInDarkTheme())
            // Le icone delle barre di sistema seguono il tema dell'app, non quello del telefono.
            LaunchedEffect(scuro) { applicaBarreDiSistema(scuro) }
            AppRoot(vm, impostazioni)
        }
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

    override fun onResume() {
        super.onResume()
        // Registra le rate scadute anche se l'app torna in primo piano in un giorno successivo.
        vm.alRitornoInPrimoPiano()
    }
}

@Composable
private fun AppRoot(vm: MonitoraggioViewModel, impostazioni: ImpostazioniTema) {
    MonitoraggioTheme(impostazioni) {
        Surface(Modifier.fillMaxSize()) {
            AppNavigazione(vm)
        }
    }
}
