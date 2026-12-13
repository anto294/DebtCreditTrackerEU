package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier

// With large text a segment label can wrap: without these the segment that wraps grows taller than
// the others and the outline of the row breaks. Use segmentRow() on the row and segment() on each button.

/** The row of segmented buttons takes the height of its tallest segment. */
fun Modifier.segmentRow(): Modifier = height(IntrinsicSize.Min)

/** A segmented button as tall as the row. */
fun Modifier.segment(): Modifier = fillMaxHeight()
