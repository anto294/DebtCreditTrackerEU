package com.drsprojects.monitoraggiocreditidebiti.ui

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formato {
    private val valuta = NumberFormat.getCurrencyInstance(Locale.ITALY)
    private val formatoData = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val formatoDataInput = DateTimeFormatter.ofPattern("d/M/yyyy")

    fun euro(importo: Double): String = valuta.format(importo)

    fun data(data: LocalDate): String = data.format(formatoData)

    fun parseData(testo: String): LocalDate? =
        runCatching { LocalDate.parse(testo.trim(), formatoDataInput) }.getOrNull()

    fun parseNumero(testo: String): Double? = testo.trim().replace(',', '.').toDoubleOrNull()

    fun numeroInput(valore: Double): String =
        if (valore % 1.0 == 0.0) valore.toLong().toString() else valore.toString()
}
