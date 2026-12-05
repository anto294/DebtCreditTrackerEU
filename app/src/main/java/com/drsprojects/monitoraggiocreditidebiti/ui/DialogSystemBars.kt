package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

/**
 * Call inside a full-screen dialog: its window has its own system bars,
 * whose icons must follow the theme.
 */
@Composable
fun DialogSystemBars() {
    val view = LocalView.current
    val lightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
    SideEffect {
        (view.parent as? DialogWindowProvider)?.window?.let { window ->
            val bars = WindowCompat.getInsetsController(window, view)
            bars.isAppearanceLightStatusBars = lightTheme
            bars.isAppearanceLightNavigationBars = lightTheme
        }
    }
}
