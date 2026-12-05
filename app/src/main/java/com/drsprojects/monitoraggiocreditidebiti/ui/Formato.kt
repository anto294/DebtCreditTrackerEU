package com.drsprojects.monitoraggiocreditidebiti.ui

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

object Formato {
    private val valuta = NumberFormat.getCurrencyInstance(Locale.ITALY)
    private val formatoData = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    // STRICT: date impossibili come 31/02 vengono rifiutate invece di essere corrette in silenzio.
    private val formatoDataInput = DateTimeFormatter.ofPattern("d/M/uuuu")
        .withResolverStyle(ResolverStyle.STRICT)

    fun euro(importo: Double): String = valuta.format(importo)

    fun data(data: LocalDate): String = data.format(formatoData)

    /** "5,12 %" */
    fun percentuale(valore: Double): String = "${cifra(valore)} %"

    private val formatoDataBreve = DateTimeFormatter.ofPattern("dd/MM/yy")

    fun dataBreve(data: LocalDate): String = data.format(formatoDataBreve)

    /** Importo senza simbolo di valuta, per le tabelle: "1.234,50". */
    fun cifra(valore: Double): String =
        NumberFormat.getNumberInstance(Locale.ITALY).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(valore)

    fun parseData(testo: String): LocalDate? =
        runCatching { LocalDate.parse(testo.trim(), formatoDataInput) }.getOrNull()

    private val importoConMigliaia = Regex("[1-9]\\d{0,2}(\\.\\d{3})+(,\\d{1,2})?")
    private val importoSemplice = Regex("\\d+([.,]\\d{1,2})?")
    private val tasso = Regex("\\d{1,3}([.,]\\d{1,4})?")

    /**
     * Importo in formato italiano: "1.500" e "1.500,50" usano il punto per le migliaia,
     * "1500,5" e "1500.5" sono decimali. Massimo due decimali; null se non interpretabile.
     */
    fun parseImporto(testo: String): Double? {
        val t = testo.trim().removeSuffix("€").trim()
        val normalizzato = when {
            importoConMigliaia.matches(t) -> t.replace(".", "").replace(',', '.')
            importoSemplice.matches(t) -> t.replace(',', '.')
            else -> return null
        }
        return normalizzato.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    /** Percentuale: punto o virgola sono sempre il separatore decimale. */
    fun parseTasso(testo: String): Double? {
        val t = testo.trim()
        return if (tasso.matches(t)) t.replace(',', '.').toDouble() else null
    }

    /** Numero da mostrare in un campo di testo, con la virgola decimale. */
    fun numeroInput(valore: Double): String =
        BigDecimal.valueOf(valore).stripTrailingZeros().toPlainString().replace('.', ',')

    /** Importo da mostrare in un campo di testo, arrotondato ai centesimi. */
    fun importoInput(valore: Double): String =
        BigDecimal.valueOf(valore)
            .setScale(2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
            .replace('.', ',')
}
