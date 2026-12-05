package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val Chiaro = lightColorScheme(
    primary = Color(0xFF00675B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA3F3E4),
    onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFF4A6360),
    secondaryContainer = Color(0xFFCCE8E4),
    onSecondaryContainer = Color(0xFF05201E),
    background = Color(0xFFF4FAF8),
    surface = Color(0xFFF4FAF8),
    surfaceContainer = Color(0xFFE8F1EE),
)

private val Scuro = darkColorScheme(
    primary = Color(0xFF88D6C9),
    onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF005047),
    onPrimaryContainer = Color(0xFFA3F3E4),
    secondary = Color(0xFFB1CCC8),
    secondaryContainer = Color(0xFF334B48),
    onSecondaryContainer = Color(0xFFCCE8E4),
    background = Color(0xFF0E1514),
    surface = Color(0xFF0E1514),
    surfaceContainer = Color(0xFF1A2322),
)

/** Angoli arrotondati su tutti i componenti: campi, card, pannelli. */
private val Forme = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** Tema unico dell'app: stessi colori, forme e spaziature ovunque. */
@Composable
fun MonitoraggioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Scuro else Chiaro,
        shapes = Forme,
        content = content,
    )
}
