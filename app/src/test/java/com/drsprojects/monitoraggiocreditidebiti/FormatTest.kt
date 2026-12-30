package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.ui.Currencies
import com.drsprojects.monitoraggiocreditidebiti.ui.Format
import org.junit.Assert.assertEquals
import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.util.Currency
import java.util.Locale

class FormatTest {

    private val originalLocale = Locale.getDefault()

    @Before
    fun italianEuro() {
        Locale.setDefault(Locale.ITALY)
        Format.currencyCode = "EUR"
    }

    @After
    fun restore() {
        Locale.setDefault(originalLocale)
        Format.currencyCode = "EUR"
    }

    @Test
    fun theCurrencyChangesTheSymbolButNotTheAmount() {
        assertEquals("1.234,50 €", Format.money(1234.5))
        assertEquals("€", Format.currencySymbol())
        Format.currencyCode = "CHF"
        assertEquals(true, Format.money(1234.5).contains("CHF"))
        // The labels of the amount fields follow the currency too.
        assertEquals("CHF", Format.currencySymbol())
        assertEquals(true, Format.money(1234.5).contains("1.234,50"))
    }

    @Test
    fun thePercentSignFollowsTheLanguage() {
        assertEquals("5,12%", Format.percent(5.123))
        assertEquals("40%", Format.wholePercent(40))
        Locale.setDefault(Locale.US)
        assertEquals("5.12%", Format.percent(5.123))
        // German, French and Spanish keep the sign apart, with a space that never breaks the line.
        listOf(Locale.GERMANY, Locale.FRANCE, Locale.forLanguageTag("es-ES")).forEach { locale ->
            Locale.setDefault(locale)
            val text = Format.wholePercent(40)
            assertEquals(true, text.startsWith("40") && text.endsWith("%") && text.length == 4)
            assertEquals(false, text[2] == ' ')
            assertEquals(true, text[2].isWhitespace() || text[2] == ' ' || text[2] == ' ')
        }
    }

    @Test
    fun numbersFollowTheLanguage() {
        Locale.setDefault(Locale.US)
        assertEquals("€1,234.50", Format.money(1234.5))
        assertEquals("1,234.50", Format.figure(1234.5))
        assertEquals(1234.5, Format.parseAmount("1,234.50")!!, 1e-9)
        assertEquals(1234.5, Format.parseAmount("1234.5")!!, 1e-9)
        assertEquals(1234.5, Format.parseAmount("€ 1,234.50")!!, 1e-9)
        assertEquals("299.71", Format.amountInput(299.708971))
        assertNull(Format.parseAmount("1.234,50"))
    }

    @Test
    fun aLanguageThatGroupsWithSpacesIsRead() {
        Locale.setDefault(Locale.FRANCE)
        assertEquals(1234.5, Format.parseAmount("1 234,50")!!, 1e-9)
        assertEquals(1234.5, Format.parseAmount(Format.figure(1234.5))!!, 1e-9)
    }

    @Test
    fun aSwissAmountIsReadWithAnyApostrophe() {
        Locale.setDefault(Locale.forLanguageTag("de-CH"))
        assertEquals(1500.5, Format.parseAmount("1'500.50")!!, 1e-9)
        assertEquals(1500.5, Format.parseAmount("1\u2019500.50")!!, 1e-9)
        assertEquals(1234.5, Format.parseAmount(Format.figure(1234.5))!!, 1e-9)
        // Elsewhere an apostrophe means nothing: better an error than a wrong amount.
        Locale.setDefault(Locale.ITALY)
        assertNull(Format.parseAmount("1'500"))
    }

    @Test
    fun theMonthIsWrittenAsInEachLanguage() {
        val day = LocalDate.of(2031, 3, 15)
        assertEquals("marzo 2031", Format.monthYear(day))
        listOf("en-US" to "March 2031", "es-ES" to "marzo de 2031", "pt-BR" to "março de 2031").forEach { (tag, text) ->
            Locale.setDefault(Locale.forLanguageTag(tag))
            assertEquals(text, Format.monthYear(day))
        }
    }

    @Test
    fun anAbsurdAmountIsRefused() {
        assertEquals(1e12, Format.parseAmount("1000000000000")!!, 1e-9)
        assertNull(Format.parseAmount("1000000000001"))
    }

    @Test
    fun formattingIsSafeFromManyThreadsAtOnce() {
        val expected = Format.money(98765.43)
        val failures = java.util.concurrent.ConcurrentLinkedQueue<String>()
        val threads = List(8) {
            Thread {
                repeat(5_000) {
                    val text = Format.money(98765.43)
                    if (text != expected) failures += text
                }
            }
        }
        threads.forEach(Thread::start)
        threads.forEach(Thread::join)
        assertEquals(emptyList<String>(), failures.toList())
    }

    @Test
    fun thousandsSeparatorDoesNotShrinkTheAmount() {
        assertEquals(1500.0, Format.parseAmount("1.500")!!, 1e-9)
        assertEquals(1500.5, Format.parseAmount("1.500,50")!!, 1e-9)
        assertEquals(1_250_000.0, Format.parseAmount("1.250.000 €")!!, 1e-9)
    }

    @Test
    fun acceptsDecimalsWithCommaOrDot() {
        assertEquals(1500.5, Format.parseAmount("1500,5")!!, 1e-9)
        assertEquals(421.55, Format.parseAmount("421.55")!!, 1e-9)
    }

    @Test
    fun rejectsAmbiguousOrInvalidAmounts() {
        listOf("", "abc", "-5", "Infinity", "NaN", "0.500", "1,500.50", "1.50.0", "1e5", "9".repeat(400))
            .forEach { assertNull(it, Format.parseAmount(it)) }
    }

    @Test
    fun inARateTheDotIsDecimal() {
        assertEquals(3.125, Format.parseRate("3.125")!!, 1e-9)
        assertEquals(3.5, Format.parseRate("3,5")!!, 1e-9)
        assertNull(Format.parseRate("Infinity"))
    }

    @Test
    fun rejectsImpossibleDates() {
        assertNull(Format.parseDate("31/02/2026"))
        assertNull(Format.parseDate("31/4/2026"))
        assertNull(Format.parseDate("29/02/2025"))
        assertEquals(LocalDate.of(2024, 2, 29), Format.parseDate("29/02/2024"))
    }

    @Test
    fun datesFollowTheOrderOfTheLanguage() {
        val day = LocalDate.of(2026, 3, 7)
        assertEquals("07/03/2026", Format.date(day))
        assertEquals("07/03/26", Format.shortDate(day))

        Locale.setDefault(Locale.US)
        assertEquals("03/07/2026", Format.date(day))
        assertEquals(LocalDate.of(2026, 3, 7), Format.parseDate("3/7/2026"))
        assertNull(Format.parseDate("31/2/2026"))

        Locale.setDefault(Locale.GERMANY)
        assertEquals("07.03.2026", Format.date(day))
        assertEquals(day, Format.parseDate("7.3.2026"))
    }

    @Test
    fun whatIsShownCanBeTypedBack() {
        listOf(Locale.ITALY, Locale.US, Locale.GERMANY, Locale.FRANCE, Locale.JAPAN).forEach { locale ->
            Locale.setDefault(locale)
            val day = LocalDate.of(2031, 11, 28)
            assertEquals(locale.toString(), day, Format.parseDate(Format.date(day)))
        }
    }

    @Test
    fun anAmountIsReadWithItsCurrency() {
        listOf(
            "it-IT" to "EUR", "it-IT" to "USD", "en-US" to "USD", "pt-BR" to "BRL", "pt-BR" to "USD", "de-CH" to "CHF", "sv-SE" to "SEK",
        ).forEach { (tag, code) ->
            Locale.setDefault(Locale.forLanguageTag(tag))
            Format.currencyCode = code
            val shown = Format.money(1234.5)
            assertEquals("$shown in $tag", 1234.5, Format.parseAmount(shown)!!, 1e-9)
        }
    }

    @Test
    fun theCurrenciesCoverTheCountryOfEveryLanguage() {
        listOf("de-DE", "en-US", "en-GB", "es-ES", "fr-FR", "it-IT", "pt-BR").forEach { tag ->
            val code = Currency.getInstance(Locale.forLanguageTag(tag)).currencyCode
            assertTrue("$code for $tag", code in Currencies.offered)
        }
    }

    @Test
    fun prefilledFieldsAreReadBackUnchanged() {
        assertEquals("410", Format.amountInput(410.0))
        assertEquals("299,71", Format.amountInput(299.708971))
        assertEquals(100000.0, Format.parseAmount(Format.amountInput(100000.0))!!, 1e-9)
        assertEquals(3.125, Format.parseRate(Format.numberInput(3.125))!!, 1e-9)
    }
}
