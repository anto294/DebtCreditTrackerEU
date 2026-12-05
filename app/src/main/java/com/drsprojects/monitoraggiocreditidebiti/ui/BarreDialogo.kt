package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

/**
 * Da chiamare dentro un dialogo a schermo intero: la sua finestra ha barre di sistema
 * proprie, le cui icone devono seguire il tema.
 */
@Composable
fun BarreDiSistemaDialogo() {
    val vista = LocalView.current
    val temaChiaro = MaterialTheme.colorScheme.background.luminance() > 0.5f
    SideEffect {
        (vista.parent as? DialogWindowProvider)?.window?.let { finestra ->
            val barre = WindowCompat.getInsetsController(finestra, vista)
            barre.isAppearanceLightStatusBars = temaChiaro
            barre.isAppearanceLightNavigationBars = temaChiaro
        }
    }
}
