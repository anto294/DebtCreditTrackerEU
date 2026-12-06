package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance

/** Background of the big colored panels, which show text in `onPrimary`. */
object Hero {

    /** Minimum contrast of normal text (WCAG AA). */
    const val MIN_CONTRAST = 4.5

    fun contrast(a: Color, b: Color): Double {
        val lighter = maxOf(a.luminance(), b.luminance()).toDouble()
        val darker = minOf(a.luminance(), b.luminance()).toDouble()
        return (lighter + 0.05) / (darker + 0.05)
    }

    /**
     * The gradient from primary to tertiary is nicer, but the text is chosen for primary: with a palette whose
     * tertiary is too far from it the text would be unreadable at that end, so the panel stays solid.
     */
    fun useGradient(scheme: ColorScheme): Boolean =
        contrast(scheme.onPrimary, scheme.tertiary) >= MIN_CONTRAST

    fun brush(scheme: ColorScheme): Brush =
        if (useGradient(scheme)) Brush.linearGradient(listOf(scheme.primary, scheme.tertiary)) else SolidColor(scheme.primary)
}

@Composable
fun heroBrush(): Brush = Hero.brush(MaterialTheme.colorScheme)
