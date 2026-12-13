package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * [start] and [end] on one line, [end] against the end edge, when they fit; otherwise [end] goes
 * under [start]. A plain Row gives the unweighted side all the width it asks for, so with large
 * text or a narrow screen the other side was squeezed to a sliver with one letter per line.
 *
 * They fit when [start] keeps at least [minStartFraction] of the width (and never less than its
 * longest word) next to [end]. [end] is measured at its full width, unless [wrapEnd]: then only its
 * longest word has to fit, and it takes whatever [start] leaves (a fixed graphic next to text).
 * Once stacked, [end] gets the whole width: what it aligns to the end stays against the end edge.
 */
@Composable
fun SideBySide(
    modifier: Modifier = Modifier,
    spacing: Dp = 12.dp,
    stackedSpacing: Dp = 4.dp,
    minStartFraction: Float = 0.5f,
    wrapEnd: Boolean = false,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    start: @Composable () -> Unit,
    end: @Composable () -> Unit,
) {
    Layout(
        content = {
            Box { start() }
            // Passes the full width on when stacked, so an end-aligned column stays against the end edge.
            Box(propagateMinConstraints = true) { end() }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val (startMeasurable, endMeasurable) = measurables
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val gap = spacing.roundToPx()
        val height = constraints.maxHeight
        val endNeed = if (wrapEnd) endMeasurable.minIntrinsicWidth(height) else endMeasurable.maxIntrinsicWidth(height)

        if (!constraints.hasBoundedWidth) {
            val endPlaceable = endMeasurable.measure(loose)
            val startPlaceable = startMeasurable.measure(loose)
            val rowHeight = maxOf(startPlaceable.height, endPlaceable.height)
            val rowWidth = startPlaceable.width + gap + endPlaceable.width
            return@Layout layout(rowWidth, rowHeight) {
                startPlaceable.placeRelative(0, verticalAlignment.align(startPlaceable.height, rowHeight))
                endPlaceable.placeRelative(rowWidth - endPlaceable.width, verticalAlignment.align(endPlaceable.height, rowHeight))
            }
        }

        val width = constraints.maxWidth
        val startNeed = maxOf(startMeasurable.minIntrinsicWidth(height), (width * minStartFraction).toInt())
        if (startNeed + gap + endNeed <= width) {
            val startPlaceable: Placeable
            val endPlaceable: Placeable
            if (wrapEnd) {
                startPlaceable = startMeasurable.measure(loose.copy(maxWidth = width - gap - endNeed))
                endPlaceable = endMeasurable.measure(loose.copy(maxWidth = width - gap - startPlaceable.width))
            } else {
                endPlaceable = endMeasurable.measure(loose.copy(maxWidth = endNeed))
                startPlaceable = startMeasurable.measure(loose.copy(maxWidth = width - gap - endPlaceable.width))
            }
            val rowHeight = maxOf(startPlaceable.height, endPlaceable.height).coerceAtLeast(constraints.minHeight)
            layout(width, rowHeight) {
                startPlaceable.placeRelative(0, verticalAlignment.align(startPlaceable.height, rowHeight))
                val endX = if (wrapEnd) startPlaceable.width + gap else width - endPlaceable.width
                endPlaceable.placeRelative(endX, verticalAlignment.align(endPlaceable.height, rowHeight))
            }
        } else {
            val full = loose.copy(maxWidth = width)
            val startPlaceable = startMeasurable.measure(full)
            val endPlaceable = endMeasurable.measure(full.copy(minWidth = width))
            val between = stackedSpacing.roundToPx()
            val columnHeight = (startPlaceable.height + between + endPlaceable.height).coerceAtLeast(constraints.minHeight)
            layout(width, columnHeight) {
                startPlaceable.placeRelative(0, 0)
                endPlaceable.placeRelative(0, startPlaceable.height + between)
            }
        }
    }
}
