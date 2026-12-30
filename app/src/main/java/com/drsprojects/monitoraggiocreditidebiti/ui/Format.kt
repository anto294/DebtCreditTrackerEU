package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.runtime.mutableStateOf
import com.drsprojects.monitoraggiocreditidebiti.data.Backup
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.LocalDate
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.time.format.ResolverStyle
import java.util.Currency
import java.util.Locale

/**
 * Formatting and parsing of amounts and dates. Both follow the language of the phone (or the one chosen for the app),
 * the amounts also the currency chosen in the settings.
 */
object Format {

    // Snapshot state: a screen that formats an amount while it is drawn reads it, so it is drawn again by
    // itself when the currency changes (no need to recreate the Activity). Other threads read the plain value.
    private val currency = mutableStateOf(Backup.DEFAULT_CURRENCY)

    /** ISO 4217 code of the currency of every amount. Set at startup and when the user changes it. */
    var currencyCode: String
        get() = currency.value
        set(value) {
            currency.value = value
        }

    /**
     * [NumberFormat] is not thread-safe and amounts are formatted from the screen, the reminder worker and the
     * widget at the same time: every thread has its own copy, rebuilt when the language or the currency change.
     */
    private class Formats(val locale: Locale, val code: String) {
        val symbols: DecimalFormatSymbols = DecimalFormatSymbols.getInstance(locale)
        val money: NumberFormat = NumberFormat.getCurrencyInstance(locale).apply {
            currency = Currency.getInstance(code)
        }
        val currencySymbol: String = Currency.getInstance(code).getSymbol(locale)
        val figure: NumberFormat = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        // Where the percent sign goes in the language: "5%" in English and Italian, "5 %" with a no-break
        // space in German, French and Spanish.
        private val percentFormat = NumberFormat.getPercentInstance(locale) as? DecimalFormat
        val percentPrefix: String = percentFormat?.positivePrefix.orEmpty()
        val percentSuffix: String = percentFormat?.positiveSuffix ?: "%"

        /** An amount with its groups ("1.500,50"); null where the groups are separated by [ignored] characters. */
        val grouped: Regex?

        /** What separates the groups without any other meaning: it is removed before reading an amount. */
        val ignored: (Char) -> Boolean
        val plain = Regex("\\d+([.,]\\d{1,2})?")

        // The pattern of the language ("dd/MM/yy", "M/d/yy", "dd.MM.yy"...), then written out in full.
        private val shortPattern = DateTimeFormatterBuilder.getLocalizedDateTimePattern(
            FormatStyle.SHORT, null, IsoChronology.INSTANCE, locale,
        )
        val date: DateTimeFormatter = DateTimeFormatter.ofPattern(
            shortPattern.replace(Regex("d+"), "dd").replace(Regex("M+"), "MM").replace(Regex("y+"), "yyyy"),
            locale,
        )
        val shortDate: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(locale)
        val inputDate: DateTimeFormatter = DateTimeFormatter.ofPattern(
            shortPattern.replace(Regex("d+"), "d").replace(Regex("M+"), "M").replace(Regex("y+"), "uuuu"),
            locale,
        ).withResolverStyle(ResolverStyle.STRICT)

        init {
            val grouping = symbols.groupingSeparator
            // Any space or, in Switzerland, any apostrophe: keyboards do not type the exact one of the language.
            ignored = listOf(::isSpace, ::isApostrophe).firstOrNull { it(grouping) } ?: { false }
            grouped = if (ignored(grouping)) {
                null
            } else {
                val group = Regex.escape(grouping.toString())
                val decimal = Regex.escape(symbols.decimalSeparator.toString())
                Regex("[1-9]\\d{0,2}($group\\d{3})+($decimal\\d{1,2})?")
            }
        }
    }

    private const val NO_BREAK_SPACE = ' '
    private const val NARROW_NO_BREAK_SPACE = ' '

    private fun isSpace(char: Char) = char.isWhitespace() || char == NO_BREAK_SPACE || char == NARROW_NO_BREAK_SPACE

    private fun isApostrophe(char: Char) = char == '\'' || char == '\u2019'

    private val cache = ThreadLocal<Formats?>()

    private fun formats(): Formats {
        val locale = Locale.getDefault()
        val code = currencyCode
        val cached = cache.get()
        if (cached != null && cached.locale == locale && cached.code == code) return cached
        return Formats(locale, code).also(cache::set)
    }

    private val ratePattern = Regex("\\d{1,3}([.,]\\d{1,4})?")

    fun money(amount: Double): String = formats().money.format(amount)

    /** Symbol of the chosen currency as the language writes it, for the labels of amount fields: "€", "CHF"... */
    fun currencySymbol(): String = formats().currencySymbol

    /** Date in the order and with the separators of the language, always with a four digit year. */
    fun date(date: LocalDate): String = date.format(formats().date)

    /** Same, with a two digit year: for tables and charts. */
    fun shortDate(date: LocalDate): String = date.format(formats().shortDate)

    /** Month and year in the language of the app: "March 2031", "marzo 2031", in Spanish "marzo de 2031". */
    fun monthYear(date: LocalDate): String {
        val locale = Locale.getDefault()
        val pattern = if (locale.language in setOf("es", "pt")) "LLLL 'de' yyyy" else "LLLL yyyy"
        return date.format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    /** A date typed in the format of [date]; impossible dates such as 31/02 are rejected, not adjusted. */
    fun parseDate(text: String): LocalDate? =
        runCatching { LocalDate.parse(text.trim(), formats().inputDate) }.getOrNull()

    /**
     * Amount typed by the user, in the format of the language: with the dot for thousands and the comma for decimals
     * ("1.500,50") or the other way round, depending on the language. A single separator followed by one or two digits
     * is always a decimal ("1500,5" and "1500.5"). At most two decimals and [Backup.MAX_AMOUNT]; null if it cannot be
     * interpreted.
     */
    fun parseAmount(text: String): Double? {
        val formats = formats()
        // The currency may be typed or pasted too: any sign (€, £, $) and the chosen one when it has letters (R$, CHF).
        // Spaces may separate the groups.
        val trimmed = text.replace(formats.currencySymbol, "")
            .filterNot { Character.getType(it) == Character.CURRENCY_SYMBOL.toInt() || formats.ignored(it) }
            .trim()
        val normalized = when {
            formats.grouped?.matches(trimmed) == true ->
                trimmed.replace(formats.symbols.groupingSeparator.toString(), "")
                    .replace(formats.symbols.decimalSeparator, '.')
            formats.plain.matches(trimmed) -> trimmed.replace(',', '.')
            else -> return null
        }
        return normalized.toDoubleOrNull()?.takeIf { it <= Backup.MAX_AMOUNT }
    }

    /** Percentage: dot or comma are always the decimal separator. */
    fun parseRate(text: String): Double? {
        val trimmed = text.trim()
        return if (ratePattern.matches(trimmed)) trimmed.replace(',', '.').toDouble() else null
    }

    /** Number to prefill a text field, with the decimal separator of the language. */
    fun numberInput(value: Double): String =
        BigDecimal.valueOf(value).stripTrailingZeros().toPlainString().withLocalDecimal()

    /** Amount to prefill a text field, rounded to cents. */
    fun amountInput(value: Double): String =
        BigDecimal.valueOf(value)
            .setScale(2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
            .withLocalDecimal()

    private fun String.withLocalDecimal(): String = replace('.', formats().symbols.decimalSeparator)

    /** Amount without currency symbol, for tables: "1.234,50". */
    fun figure(value: Double): String = formats().figure.format(value)

    /** "5.12%", "5,12%" or "5,12 %": two decimals and the percent sign where the language puts it. */
    fun percent(value: Double): String = withPercentSign(figure(value))

    /** A whole percentage, such as the progress of a loan: "40%" or "40 %". */
    fun wholePercent(value: Int): String = withPercentSign(value.toString())

    private fun withPercentSign(number: String): String =
        formats().run { percentPrefix + number + percentSuffix }
}
