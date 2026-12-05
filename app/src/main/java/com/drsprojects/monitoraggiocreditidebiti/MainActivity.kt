package com.drsprojects.monitoraggiocreditidebiti

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.drsprojects.monitoraggiocreditidebiti.ui.AppNavigazione
import com.drsprojects.monitoraggiocreditidebiti.ui.MonitoraggioTheme
import com.drsprojects.monitoraggiocreditidebiti.ui.MonitoraggioViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MonitoraggioTheme {
                Surface(Modifier.fillMaxSize()) {
                    AppRoot()
                }
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val vm: MonitoraggioViewModel = viewModel()
    AppNavigazione(vm)
}
