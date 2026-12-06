package com.drsprojects.monitoraggiocreditidebiti.domain

import java.text.Normalizer

/** Suggestions for the counterparty field, built from the names the user already entered. */
object Counterparties {

    /** Distinct known names, most used first, then alphabetical. */
    fun known(entered: List<String>): List<String> =
        entered.map { it.trim() }
            .filter { it.isNotEmpty() }
            .groupBy { normalize(it) }
            .values
            .sortedWith(compareByDescending<List<String>> { it.size }.thenBy { normalize(it.first()) })
            .map { it.first() }

    /**
     * Suggestions among [known] names for the typed text, ignoring case and accents.
     * Empty text returns the first entries. An identical entry is not suggested.
     */
    fun suggest(text: String, known: List<String>, limit: Int = 6): List<String> {
        val query = normalize(text)
        return known
            .filter { query.isEmpty() || (normalize(it).contains(query) && normalize(it) != query) }
            .take(limit)
    }

    /** Case- and accent-insensitive identity of a name. */
    fun key(name: String): String = normalize(name)

    private val diacritics = Regex("\\p{Mn}+")

    private fun normalize(text: String): String =
        Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
            .replace(diacritics, "")
            .lowercase()
}
