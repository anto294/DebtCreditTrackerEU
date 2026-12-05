package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.domain.Counterparties
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CounterpartiesTest {

    @Test
    fun emptyTextShowsTheFirstSuggestions() {
        assertEquals(6, Counterparties.suggest("").size)
        assertEquals(Counterparties.suggested.take(6), Counterparties.suggest(""))
    }

    @Test
    fun filtersByTextIgnoringCase() {
        assertEquals(listOf("Intesa Sanpaolo"), Counterparties.suggest("INTESA"))
    }

    @Test
    fun ignoresAccents() {
        // "credit" finds "Crédit Agricole" without the accent.
        assertTrue(Counterparties.suggest("credit").contains("Crédit Agricole"))
    }

    @Test
    fun doesNotSuggestTheTextAlreadyTyped() {
        assertFalse(Counterparties.suggest("Santander").contains("Santander"))
    }

    @Test
    fun aPersonHasNoSuggestions() {
        assertTrue(Counterparties.suggest("Mario Rossi").isEmpty())
    }
}
