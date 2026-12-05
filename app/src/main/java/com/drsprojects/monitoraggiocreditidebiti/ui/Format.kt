package com.drsprojects.monitoraggiocreditidebiti.ui

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

/** Formatting and parsing. Amounts and dates follow the Italian (euro area) conventions. */
object Format {
    private val currency = NumberFormat.getCurrencyInstance(Locale.ITALY)
    private val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val shortDateFormat = DateTimeFormatter.ofPattern("dd/MM/yy")

    // STRICT: impossible dates such as 31/02 are rejected instead of silently adjusted.
    private val inputDateFormat = DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT)

    private val groupedAmount = Regex("[1-9]\\d{0,2}(\\.\\d{3})+(,\\d{1,2})?")
    private val plainAmount = Regex("\\d+([.,]\\d{1,2})?")
    private val ratePattern = Regex("\\d{1,3}([.,]\\d{1,4})?")

    fun money(amount: Double): String = currency.format(amount)

    fun date(date: LocalDate): String = date.format(dateFormat)

    fun shortDate(date: LocalDate): String = date.format(shortDateFormat)

    fun parseDate(text: String): LocalDate? =
        runCatching { LocalDate.parse(text.trim(), inputDateFormat) }.getOrNull()

    /**
     * Amount: "1.500" and "1.500,50" use the dot for thousands, "1500,5" and "1500.5" are
     * decimals. At most two decimals; null if it cannot be interpreted.
     */
    fun parseAmount(text: String): Double? {
        val trimmed = text.trim().removeSuffix("€").trim()
        val normalized = when {
            groupedAmount.matches(trimmed) -> trimmed.replace(".", "").replace(',', '.')
            plainAmount.matches(trimmed) -> trimmed.replace(',', '.')
            else -> return null
        }
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    /** Percentage: dot or comma are always the decimal separator. */
    fun parseRate(text: String): Double? {
        val trimmed = text.trim()
        return if (ratePattern.matches(trimmed)) trimmed.replace(',', '.').toDouble() else null
    }

    /** Number to prefill a text field, with decimal comma. */
    fun numberInput(value: Double): String =
        BigDecimal.valueOf(value).stripTrailingZeros().toPlainString().replace('.', ',')

    /** Amount to prefill a text field, rounded to cents. */
    fun amountInput(value: Double): String =
        BigDecimal.valueOf(value)
            .setScale(2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
            .replace('.', ',')

    /** Amount without currency symbol, for tables: "1.234,50". */
    fun figure(value: Double): String =
        NumberFormat.getNumberInstance(Locale.ITALY).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(value)

    /** "5,12 %" */
    fun percent(value: Double): String = "${figure(value)} %"
}
