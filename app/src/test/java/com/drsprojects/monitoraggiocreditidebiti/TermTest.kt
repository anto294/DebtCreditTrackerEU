package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.domain.Term
import com.drsprojects.monitoraggiocreditidebiti.domain.TermUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class TermTest {

    @Test
    fun yearsAreConvertedToMonths() {
        assertEquals(240, Term.toMonths(20, TermUnit.YEARS))
    }

    @Test
    fun monthsAreUnchanged() {
        assertEquals(18, Term.toMonths(18, TermUnit.MONTHS))
    }

    @Test
    fun multiplesOfTwelveAreShownInYears() {
        assertEquals(20 to TermUnit.YEARS, Term.fromMonths(240))
    }

    @Test
    fun otherValuesAreShownInMonths() {
        assertEquals(18 to TermUnit.MONTHS, Term.fromMonths(18))
        assertEquals(0 to TermUnit.MONTHS, Term.fromMonths(0))
    }

    @Test
    fun rejectsTermsOutOfRangeWithoutOverflow() {
        assertEquals(600, Term.validMonths(50, TermUnit.YEARS))
        assertEquals(null, Term.validMonths(51, TermUnit.YEARS))
        assertEquals(null, Term.validMonths(601, TermUnit.MONTHS))
        assertEquals(null, Term.validMonths(200_000_000, TermUnit.YEARS))
        assertEquals(null, Term.validMonths(0, TermUnit.MONTHS))
    }

    @Test
    fun conversionRoundTrips() {
        listOf(6, 12, 60, 240, 7).forEach { months ->
            val term = Term.fromMonths(months)
            assertEquals(months, Term.toMonths(term.first, term.second))
        }
    }
}
