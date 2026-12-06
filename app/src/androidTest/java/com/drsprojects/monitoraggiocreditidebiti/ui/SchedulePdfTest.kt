package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.test.platform.app.InstrumentationRegistry
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.time.LocalDate

class SchedulePdfTest {

    private fun pdfFor(months: Int): ByteArray {
        val position = Position(
            type = PositionType.DEBT,
            name = "Mortgage",
            counterparty = "Bank",
            principal = 120_000.0,
            annualRate = 3.0,
            termMonths = months,
            startDate = LocalDate.of(2026, 1, 1),
        )
        val output = ByteArrayOutputStream()
        SchedulePdf.write(
            InstrumentationRegistry.getInstrumentation().targetContext,
            position,
            Amortization.schedule(position),
            Amortization.aprc(position),
            output,
        )
        return output.toByteArray()
    }

    @Test
    fun producesAValidPdf() {
        val bytes = pdfFor(12)
        assertEquals("%PDF", String(bytes, 0, 4))
        assertTrue(bytes.size > 500)
    }

    @Test
    fun longScheduleSpansSeveralPages() {
        val short = pdfFor(12)
        val long = pdfFor(360)
        assertEquals("%PDF", String(long, 0, 4))
        // 30 years of installments need many more pages than a single year.
        assertTrue(long.size > short.size * 3)
    }
}
