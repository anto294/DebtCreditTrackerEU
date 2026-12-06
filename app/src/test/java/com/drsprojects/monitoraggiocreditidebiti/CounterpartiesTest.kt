package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.domain.Counterparties
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CounterpartiesTest {

    private val known = Counterparties.known(listOf("Crédit Agricole", "Marco", "Intesa", "intesa ", "Marco", "Intesa"))

    @Test
    fun knownNamesAreDistinctAndMostUsedFirst() {
        assertEquals(listOf("Intesa", "Marco", "Crédit Agricole"), known)
    }

    @Test
    fun nothingIsSuggestedWhenNothingWasEntered() {
        assertTrue(Counterparties.suggest("", emptyList()).isEmpty())
    }

    @Test
    fun emptyTextShowsKnownNames() {
        assertEquals(known, Counterparties.suggest("", known))
        assertEquals(2, Counterparties.suggest("", known, limit = 2).size)
    }

    @Test
    fun filtersByTextIgnoringCase() {
        assertEquals(listOf("Intesa"), Counterparties.suggest("INTE", known))
    }

    @Test
    fun ignoresAccents() {
        assertTrue(Counterparties.suggest("credit", known).contains("Crédit Agricole"))
    }

    @Test
    fun doesNotSuggestTheTextAlreadyTyped() {
        assertFalse(Counterparties.suggest("Marco", known).contains("Marco"))
    }
}
