package com.drsprojects.monitoraggiocreditidebiti

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.drsprojects.monitoraggiocreditidebiti.ui.AppNavigazione
import com.drsprojects.monitoraggiocreditidebiti.ui.MonitoraggioTheme
import com.drsprojects.monitoraggiocreditidebiti.ui.MonitoraggioViewModel

class MainActivity : ComponentActivity() {

    private val vm: MonitoraggioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppRoot(vm)
        }
    }

    override fun onResume() {
        super.onResume()
        // Registra le rate scadute anche se l'app torna in primo piano in un giorno successivo.
        vm.alRitornoInPrimoPiano()
    }
}

@Composable
private fun AppRoot(vm: MonitoraggioViewModel) {
    val impostazioni by vm.impostazioni.collectAsState()
    MonitoraggioTheme(impostazioni) {
        Surface(Modifier.fillMaxSize()) {
            AppNavigazione(vm)
        }
    }
}
