package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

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

/**
 * The big amount of a panel, on one line: with large text, a narrow screen or a long amount it gets
 * smaller instead of breaking in the middle of the number.
 */
@Composable
fun AmountText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    BasicText(
        text,
        modifier,
        style = style.copy(color = color),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = style.fontSize),
    )
}
