package com.drsprojects.monitoraggiocreditidebiti.domain

import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * CSV for spreadsheets, written the way the spreadsheet of the same language expects it: where the decimal
 * separator is the comma the fields are separated by a semicolon, otherwise by a comma.
 */
object Csv {

    /** The eight columns, in order: number, due date, amount, principal, interest, fees, balance, nominal rate. */
    const val COLUMNS = 8

    /** Written at the start of the file: without it Excel does not recognize UTF-8 and breaks the accents. */
    const val UTF8_MARK = "\uFEFF"

    fun schedule(
        installments: List<Installment>,
        headers: List<String>,
        locale: Locale = Locale.getDefault(),
    ): String {
        require(headers.size == COLUMNS) { "Expected $COLUMNS headers" }
        val separator = if (DecimalFormatSymbols.getInstance(locale).decimalSeparator == ',') ';' else ','
        fun number(value: Double) = String.format(locale, "%.2f", value)
        return buildString {
            appendLine(headers.joinToString(separator.toString()) { field(it, separator) })
            installments.forEach {
                appendLine(
                    listOf(
                        it.number.toString(),
                        it.dueDate.toString(),
                        number(it.amount),
                        number(it.principalPart),
                        number(it.interestPart),
                        number(it.fee),
                        number(it.balanceAfter),
                        number(it.annualRate),
                    ).joinToString(separator.toString()),
                )
            }
        }
    }

    /** Quotes a text field that contains the separator, a quote or a line break. */
    private fun field(text: String, separator: Char): String =
        if (text.any { it == separator || it == '"' || it == '\n' }) "\"${text.replace("\"", "\"\"")}\"" else text
}
