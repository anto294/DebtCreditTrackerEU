package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Category
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryTest {
    private val debts = Category.offeredFor(PositionType.DEBT)
    private val credits = Category.offeredFor(PositionType.CREDIT)

    @Test
    fun everyCategoryCanBeChosenSomewhere() {
        assertEquals(Category.entries.toSet(), (debts + credits).toSet())
    }

    @Test
    fun noCategoryIsOfferedTwiceInTheSameList() {
        assertEquals(debts.size, debts.toSet().size)
        assertEquals(credits.size, credits.toSet().size)
    }

    @Test
    fun otherIsTheLastChoiceOfBothLists() {
        assertEquals(Category.OTHER, debts.last())
        assertEquals(Category.OTHER, credits.last())
    }

    @Test
    fun theListsDifferWhereTheyShould() {
        assertFalse(Category.MORTGAGE in credits)
        assertFalse(Category.RENT in debts)
        assertTrue(Category.FAMILY_LOAN in debts && Category.FAMILY_LOAN in credits)
    }
}
