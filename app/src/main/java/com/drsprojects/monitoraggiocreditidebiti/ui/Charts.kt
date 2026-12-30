package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.domain.Installment
import com.drsprojects.monitoraggiocreditidebiti.domain.MonthFlow
import java.time.format.TextStyle
import java.util.Locale

/**
 * Grouped bars of the installments to pay and to receive, month by month.
 * The chart is drawn on a canvas, so the summary for screen readers is given as description.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthlyFlowChart(flow: List<MonthFlow>, modifier: Modifier = Modifier) {
    val payColor = MaterialTheme.colorScheme.error
    val receiveColor = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val max = flow.maxOfOrNull { maxOf(it.toPay, it.toReceive) }?.takeIf { it > 0 } ?: 1.0
    val locale: Locale = LocalConfiguration.current.locales[0]
    val description = stringResource(
        R.string.chart_monthly_description,
        flow.size,
        Format.money(flow.sumOf { it.toPay }),
        Format.money(flow.sumOf { it.toReceive }),
    )

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(Format.money(max), style = MaterialTheme.typography.labelSmall)
        Canvas(Modifier.fillMaxWidth().height(140.dp).semantics { contentDescription = description }) {
            drawLine(grid, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
            val slot = size.width / flow.size
            val bar = slot * 0.32f
            flow.forEachIndexed { i, month ->
                val left = i * slot + slot / 2 - bar
                listOf(month.toPay to payColor, month.toReceive to receiveColor).forEachIndexed { j, entry ->
                    val h = (entry.first / max * size.height).toFloat()
                    if (h > 0f) drawRect(entry.second, Offset(left + j * bar, size.height - h), Size(bar, h))
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            flow.forEach {
                Text(
                    // Capitalized: Italian gives lowercase initials ("g f m"), which look like typos on an axis.
                    it.month.month.getDisplayName(TextStyle.NARROW, locale).uppercase(locale),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        // Wraps: with large text the second entry goes to the next line instead of being squeezed.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Legend(payColor, stringResource(R.string.chart_to_pay))
            Legend(receiveColor, stringResource(R.string.chart_to_receive))
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(10.dp)) { drawRect(color) }
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

/**
 * Residual balance after each installment, with the part already paid highlighted.
 * [paidCount] is the number of installments settled so far, [balance] what is left now.
 */
@Composable
fun BalanceChart(
    principal: Double,
    schedule: List<Installment>,
    paidCount: Int,
    balance: Double,
    modifier: Modifier = Modifier,
) {
    if (schedule.isEmpty()) return
    val paidColor = MaterialTheme.colorScheme.primary
    val futureColor = MaterialTheme.colorScheme.outline
    val fill = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    // Repaid in full ahead of time, a loan ends with the extra payment: the line goes down to zero there.
    val end = if (schedule.last().balanceAfter > 0) listOf(0.0) else emptyList()
    val points = listOf(principal) + schedule.map { it.balanceAfter } + end
    val max = points.max().takeIf { it > 0 } ?: 1.0
    val description = stringResource(
        R.string.chart_balance_description,
        Format.money(principal),
        schedule.size,
        paidCount,
        Format.money(balance),
    )

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(Format.money(max), style = MaterialTheme.typography.labelSmall)
        Canvas(Modifier.fillMaxWidth().height(120.dp).semantics { contentDescription = description }) {
            val step = size.width / (points.size - 1).coerceAtLeast(1)
            fun x(i: Int) = i * step
            fun y(v: Double) = size.height - (v / max * size.height).toFloat()

            val area = Path().apply {
                moveTo(0f, size.height)
                points.forEachIndexed { i, v -> lineTo(x(i), y(v)) }
                lineTo(x(points.lastIndex), size.height)
                close()
            }
            drawPath(area, fill)

            fun line(from: Int, to: Int, color: Color) {
                if (to <= from) return
                val path = Path().apply {
                    moveTo(x(from), y(points[from]))
                    for (i in from + 1..to) lineTo(x(i), y(points[i]))
                }
                drawPath(path, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            }
            val split = if (paidCount >= schedule.size) points.lastIndex else paidCount
            line(0, split, paidColor)
            line(split, points.lastIndex, futureColor)
            drawCircle(paidColor, radius = 4.dp.toPx(), center = Offset(x(split), y(points[split])))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(Format.shortDate(schedule.first().dueDate), style = MaterialTheme.typography.labelSmall)
            Text(Format.shortDate(schedule.last().dueDate), style = MaterialTheme.typography.labelSmall)
        }
    }
}
