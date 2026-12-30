package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.domain.Installment
import java.io.OutputStream

/** Writes the amortization schedule as a printable A4 PDF (a table that continues over several pages). */
object SchedulePdf {

    private const val PAGE_WIDTH = 595 // A4 in points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val ROW_HEIGHT = 17f

    fun write(
        context: Context,
        position: Position,
        schedule: List<Installment>,
        aprc: Double?,
        output: OutputStream,
    ) {
        val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9f }
        val bold = Paint(text).apply { typeface = Typeface.DEFAULT_BOLD }
        val title = TextPaint(bold).apply { textSize = 15f }
        val small = Paint(text).apply { textSize = 8f; color = 0xFF555555.toInt() }
        val line = Paint().apply { color = 0xFFBBBBBB.toInt(); strokeWidth = 0.5f }

        // The first two columns are left-aligned at their x; the numeric ones end at their x (right-aligned).
        val right = PAGE_WIDTH - MARGIN
        val columns = floatArrayOf(MARGIN, MARGIN + 40f, MARGIN + 250f, MARGIN + 340f, MARGIN + 430f, right)
        val headers = listOf(
            R.string.column_number, R.string.column_due, R.string.column_installment,
            R.string.column_principal, R.string.column_interest, R.string.column_balance,
        ).map(context::getString)

        fun row(canvas: android.graphics.Canvas, y: Float, cells: List<String>, paint: Paint) {
            cells.forEachIndexed { i, cell ->
                if (i < 2) {
                    canvas.drawText(cell, columns[i], y, paint)
                } else {
                    canvas.drawText(cell, columns[i] - paint.measureText(cell), y, paint)
                }
            }
        }

        val document = PdfDocument()
        try {
            var pageNumber = 0
            var index = 0
            val totalLines = listOfNotNull(
                context.getString(R.string.total_installments, Format.money(schedule.sumOf { it.amount })),
                context.getString(
                    R.string.principal_and_interest,
                    Format.money(schedule.sumOf { it.principalPart }),
                    Format.money(schedule.sumOf { it.interestPart }),
                ),
                schedule.sumOf { it.fee }.takeIf { it > 0 }
                    ?.let { context.getString(R.string.fees_on_installments, Format.money(it)) },
                aprc?.let { context.getString(R.string.aprc_value, Format.percent(it)) },
            )
            do {
                pageNumber++
                val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                val canvas = page.canvas
                var y = MARGIN + 12f
                if (pageNumber == 1) {
                    canvas.drawText(fit(position.name, title), MARGIN, y, title)
                    y += 16f
                    canvas.drawText(
                        fit(joinParts(context.getString(position.category.labelRes), position.counterparty), text),
                        MARGIN, y, text,
                    )
                    y += 14f
                    canvas.drawText(context.getString(R.string.estimated_schedule), MARGIN, y, bold)
                    y += 20f
                }
                row(canvas, y, headers, bold)
                canvas.drawLine(MARGIN, y + 5f, right, y + 5f, line)
                y += ROW_HEIGHT + 2f
                val footerTop = PAGE_HEIGHT - MARGIN - 30f
                while (index < schedule.size && y < footerTop - totalLines.size * 14f) {
                    val it = schedule[index]
                    row(
                        canvas, y,
                        listOf(
                            it.number.toString(), Format.shortDate(it.dueDate), Format.figure(it.amount),
                            Format.figure(it.principalPart), Format.figure(it.interestPart),
                            Format.figure(it.balanceAfter),
                        ),
                        text,
                    )
                    y += ROW_HEIGHT
                    index++
                }
                if (index >= schedule.size) {
                    canvas.drawLine(MARGIN, y - 8f, right, y - 8f, line)
                    y += 8f
                    totalLines.forEach {
                        canvas.drawText(it, MARGIN, y, text)
                        y += 14f
                    }
                }
                canvas.drawText(context.getString(R.string.schedule_note, Format.currencyCode), MARGIN, PAGE_HEIGHT - MARGIN, small)
                canvas.drawText("$pageNumber", right - 6f, PAGE_HEIGHT - MARGIN + 12f, small)
                document.finishPage(page)
            } while (index < schedule.size)
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    /** The part of a text that fits between the margins, with an ellipsis: a long name ended off the paper. */
    private fun fit(text: String, paint: TextPaint): String =
        TextUtils.ellipsize(text, paint, PAGE_WIDTH - 2 * MARGIN, TextUtils.TruncateAt.END).toString()
}
