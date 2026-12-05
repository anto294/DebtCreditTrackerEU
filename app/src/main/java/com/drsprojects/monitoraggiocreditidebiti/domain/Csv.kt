package com.drsprojects.monitoraggiocreditidebiti.domain

import java.util.Locale

/** CSV for euro-area spreadsheets: semicolon delimiter and decimal comma. */
object Csv {

    fun schedule(installments: List<Installment>): String = buildString {
        appendLine("Installment;Due date;Amount;Principal;Interest;Fees;Balance;Nominal rate")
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
                ).joinToString(";"),
            )
        }
    }

    private fun number(value: Double): String = String.format(Locale.ITALY, "%.2f", value)
}
