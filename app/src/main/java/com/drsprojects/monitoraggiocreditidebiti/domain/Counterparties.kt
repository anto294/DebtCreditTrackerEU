package com.drsprojects.monitoraggiocreditidebiti.domain

import java.text.Normalizer

/** European banks and consumer credit companies, offered as suggestions. */
object Counterparties {

    val suggested: List<String> = listOf(
        // Italian banks
        "Intesa Sanpaolo", "UniCredit", "Banco BPM", "BPER Banca", "Mediobanca", "Fineco Bank",
        "Banca Mediolanum", "Banca Sella",
        // European banks and groups
        "BNP Paribas", "Crédit Agricole", "Société Générale", "Santander", "BBVA", "Deutsche Bank",
        "Commerzbank", "ING", "ABN AMRO", "Rabobank", "N26", "bunq", "Revolut",
        // Consumer credit companies
        "Compass", "Agos", "Findomestic", "Cofidis", "Younited", "Santander Consumer Bank", "Sofinco",
    )

    /**
     * Suggestions for the typed text, ignoring case and accents.
     * Empty text returns the first entries. An identical entry is not suggested.
     */
    fun suggest(text: String, limit: Int = 6): List<String> {
        val query = normalize(text)
        if (query.isEmpty()) return suggested.take(limit)
        return suggested
            .filter { normalize(it).contains(query) && normalize(it) != query }
            .take(limit)
    }

    private fun normalize(text: String): String =
        Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()
}
