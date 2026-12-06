package com.drsprojects.monitoraggiocreditidebiti.ui

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class SchedulePdfTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    /** Writes the schedule of a loan with the given term and returns the number of pages of the PDF. */
    private fun pagesFor(months: Int): Int {
        val position = Position(
            type = PositionType.DEBT,
            name = "Mortgage",
            counterparty = "Bank",
            principal = 120_000.0,
            annualRate = 3.0,
            termMonths = months,
            startDate = LocalDate.of(2026, 1, 1),
        )
        val file = File(context.cacheDir, "schedule-$months.pdf")
        file.outputStream().use {
            SchedulePdf.write(context, position, Amortization.schedule(position), Amortization.aprc(position), it)
        }
        // PdfRenderer parses the file, so this also proves that the PDF is valid.
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { it.pageCount }
        }.also { file.delete() }
    }

    @Test
    fun shortScheduleFitsOnOnePage() {
        assertEquals(1, pagesFor(12))
    }

    @Test
    fun longScheduleSpansSeveralPages() {
        // 30 years of installments cannot fit on one A4 page.
        assertTrue(pagesFor(360) > 5)
    }
}
