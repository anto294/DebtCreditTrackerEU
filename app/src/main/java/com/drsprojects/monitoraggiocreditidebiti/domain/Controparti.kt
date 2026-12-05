package com.drsprojects.monitoraggiocreditidebiti.domain

import java.text.Normalizer

/** Banche e società di credito al consumo europee, usate come suggerimenti. */
object Controparti {

    val suggerite: List<String> = listOf(
        // Banche italiane
        "Intesa Sanpaolo",
        "UniCredit",
        "Banco BPM",
        "BPER Banca",
        "Mediobanca",
        "Fineco Bank",
        "Banca Mediolanum",
        "Banca Sella",
        // Banche e gruppi europei
        "BNP Paribas",
        "Crédit Agricole",
        "Société Générale",
        "Santander",
        "BBVA",
        "Deutsche Bank",
        "Commerzbank",
        "ING",
        "ABN AMRO",
        "Rabobank",
        "N26",
        "bunq",
        "Revolut",
        // Società di credito al consumo
        "Compass",
        "Agos",
        "Findomestic",
        "Cofidis",
        "Younited",
        "Santander Consumer Bank",
        "Sofinco",
    )

    /**
     * Suggerimenti per il testo digitato. Ignora maiuscole e accenti.
     * Con testo vuoto restituisce i primi della lista. Non propone il testo già identico.
     */
    fun suggerisci(testo: String, limite: Int = 6): List<String> {
        val query = normalizza(testo)
        if (query.isEmpty()) return suggerite.take(limite)
        return suggerite
            .filter { normalizza(it).contains(query) && normalizza(it) != query }
            .take(limite)
    }

    internal fun normalizza(testo: String): String =
        Normalizer.normalize(testo.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()
}
