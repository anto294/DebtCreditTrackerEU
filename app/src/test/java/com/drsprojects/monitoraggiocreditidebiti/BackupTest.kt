package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Backup
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.data.Prepayment
import com.drsprojects.monitoraggiocreditidebiti.data.PrepaymentEffect
import com.drsprojects.monitoraggiocreditidebiti.data.RateChange
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import com.drsprojects.monitoraggiocreditidebiti.domain.Csv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class BackupTest {

    private val position = Position(
        id = 7,
        type = PositionType.CREDIT,
        name = "Loan \"a\" Marco; extra",
        counterparty = "Marco",
        principal = 1200.0,
        annualRate = 2.5,
        termMonths = 12,
        startDate = LocalDate.of(2025, 1, 1),
        firstDueDate = LocalDate.of(2025, 3, 5),
        installmentFee = 1.5,
        rateChanges = listOf(RateChange(4, 3.0)),
        prepayments = listOf(Prepayment(LocalDate.of(2025, 6, 1), 100.0, PrepaymentEffect.REDUCE_PAYMENT)),
    )
    private val payment = Payment(
        positionId = 7, installmentNumber = 1, paidOn = LocalDate.of(2025, 3, 5),
        amount = 50.0, partial = true,
    )

    @Test
    fun exportAndImportWithoutLosingData() {
        val restored = Backup.import(Backup.export(listOf(position), listOf(payment)))
        assertEquals(listOf(position), restored.positions)
        assertEquals(listOf(payment), restored.payments)
    }

    @Test
    fun theReminderOfALoanSurvivesABackup() {
        listOf(null, emptyList(), listOf(3), listOf(1, 7), listOf(1, 3, 7)).forEach { leads ->
            val saved = position.copy(reminderMask = Position.maskOf(leads))
            val restored = Backup.import(Backup.export(listOf(saved), emptyList())).positions.single()
            assertEquals(leads, restored.reminderLeads)
            assertEquals(saved.reminderMask, restored.reminderMask)
        }
    }

    @Test
    fun rejectsInvalidBackups() {
        assertThrows(IllegalArgumentException::class.java) { Backup.import("ciao") }
        assertThrows(IllegalArgumentException::class.java) { Backup.import("{\"version\":99}") }
        val orphanedPayment = Backup.export(emptyList(), listOf(payment))
        assertThrows(IllegalArgumentException::class.java) { Backup.import(orphanedPayment) }
        val excessiveTerm = Backup.export(listOf(position.copy(termMonths = 100_000)), emptyList())
        assertThrows(IllegalArgumentException::class.java) { Backup.import(excessiveTerm) }
    }

    @Test
    fun rejectsNumbersThatWouldBreakTheSchedule() {
        // org.json refuses to write NaN or Infinity as numbers, but a file edited by hand can contain them as text.
        listOf("annualRate" to "NaN", "annualRate" to "Infinity", "principal" to "Infinity").forEach { (field, value) ->
            val root = org.json.JSONObject(Backup.export(listOf(position), listOf(payment)))
            root.getJSONArray("positions").getJSONObject(0).put(field, value)
            assertThrows(field, IllegalArgumentException::class.java) { Backup.import(root.toString()) }
        }
        listOf(
            position.copy(annualRate = -1.0),
            position.copy(annualRate = 5_000.0),
            position.copy(upfrontFees = -10.0),
            position.copy(rateChanges = listOf(RateChange(2, Double.NaN))),
            position.copy(rateChanges = listOf(RateChange(0, 3.0))),
            position.copy(prepayments = listOf(Prepayment(LocalDate.of(2025, 6, 1), -5.0, PrepaymentEffect.REDUCE_TERM))),
            position.copy(principal = 1e300),
            // Dates the calendar cannot show, or whose schedule would go past the last date there is.
            position.copy(startDate = LocalDate.MAX.minusMonths(1)),
            position.copy(firstDueDate = LocalDate.of(1789, 7, 14)),
        ).forEach { invalid ->
            assertThrows(invalid.toString(), IllegalArgumentException::class.java) {
                Backup.import(Backup.export(listOf(invalid), emptyList()))
            }
        }
        listOf(payment.copy(amount = -1.0), payment.copy(paidOn = LocalDate.of(1789, 7, 14))).forEach { invalid ->
            assertThrows(invalid.toString(), IllegalArgumentException::class.java) {
                Backup.import(Backup.export(listOf(position), listOf(invalid)))
            }
        }
    }

    @Test
    fun theCurrencyTravelsWithTheBackup() {
        assertEquals("CHF", Backup.import(Backup.export(listOf(position), emptyList(), currency = "CHF")).currency)
        // A backup without the key (made before the currency could be chosen) is in euro.
        val old = org.json.JSONObject(Backup.export(listOf(position), emptyList())).also { it.remove("currency") }
        assertEquals("EUR", Backup.import(old.toString()).currency)
        val unknown = org.json.JSONObject(Backup.export(listOf(position), emptyList())).put("currency", "XXQ")
        assertThrows(IllegalArgumentException::class.java) { Backup.import(unknown.toString()) }
    }

    @Test
    fun aFileBiggerThanTheLimitIsRefusedWhileReading() {
        val text = Backup.export(listOf(position), listOf(payment))
        assertEquals(text, Backup.read(text.byteInputStream()))
        assertThrows(IllegalArgumentException::class.java) {
            Backup.read(ByteArray(2_000) { 'a'.code.toByte() }.inputStream(), maxBytes = 1_000)
        }
    }

    @Test
    fun csvHasOneRowPerInstallment() {
        val schedule = Amortization.schedule(position.copy(prepayments = emptyList()))
        val headers = List(Csv.COLUMNS) { "column $it" }
        val rows = Csv.schedule(schedule, headers, Locale.ITALY).trim().lines()
        assertEquals(schedule.size + 1, rows.size)
        assertEquals(8, rows[1].split(';').size)
        assertEquals("2025-03-05", rows[1].split(';')[1])
        // Decimal comma, as the spreadsheet of an Italian user expects it.
        assertEquals(true, rows[1].split(';')[2].matches(Regex("\\d+,\\d{2}")))
    }

    @Test
    fun csvFollowsTheSeparatorsOfTheLanguage() {
        val schedule = Amortization.schedule(position.copy(prepayments = emptyList()))
        val headers = List(Csv.COLUMNS) { "column $it" }

        val english = Csv.schedule(schedule, headers, Locale.US).lines()[1].split(',')
        val italian = Csv.schedule(schedule, headers, Locale.ITALY).lines()[1].split(';')

        assertEquals(8, english.size)
        assertEquals(english[2].replace('.', ','), italian[2])
        assertEquals(headers.joinToString(";"), Csv.schedule(schedule, headers, Locale.ITALY).lines()[0])
    }

    @Test
    fun theFileStartsWithTheMarkThatTellsExcelItIsUtf8() {
        assertEquals(listOf(0xEF, 0xBB, 0xBF), Csv.UTF8_MARK.toByteArray().map { it.toInt() and 0xFF })
    }

    @Test
    fun aHeaderWithTheSeparatorIsQuoted() {
        val headers = List(Csv.COLUMNS) { "a;b" }
        assertEquals(true, Csv.schedule(emptyList(), headers, Locale.ITALY).startsWith("\"a;b\";\"a;b\""))
        // In a language that uses the comma as separator the semicolon needs no quotes.
        assertEquals(true, Csv.schedule(emptyList(), headers, Locale.US).startsWith("a;b,a;b"))
    }
}
