package com.drsprojects.monitoraggiocreditidebiti.ui

import android.os.Build
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

/** The color that enableEdgeToEdge puts behind the navigation buttons where they cannot be dark. */
private val NavigationVeil = Color(0x801B1B1B)

/**
 * Call inside a dialog that draws behind the system bars (decorFitsSystemWindows = false):
 * its window has its own bars, whose icons must follow the theme.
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

/**
 * For the content of a full-screen dialog. Android 7 only has white navigation buttons, which could not be seen on the
 * light theme: the same veil as in the rest of the app goes behind them. It is drawn, because the color of the bar can
 * only be set with a deprecated call.
 */
@Composable
fun Modifier.navigationBarVeil(): Modifier {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) return this
    val bar = WindowInsets.navigationBars
    return drawWithContent {
        drawContent()
        // At the bottom in portrait, on one side in landscape.
        val left = bar.getLeft(this, layoutDirection).toFloat()
        val right = bar.getRight(this, layoutDirection).toFloat()
        val bottom = bar.getBottom(this).toFloat()
        drawRect(NavigationVeil, size = Size(left, size.height))
        drawRect(NavigationVeil, topLeft = Offset(size.width - right, 0f), size = Size(right, size.height))
        drawRect(NavigationVeil, topLeft = Offset(0f, size.height - bottom), size = Size(size.width, bottom))
    }
}
