package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertTextContains
import org.junit.After
import org.junit.Rule
import org.junit.Test

/** The amounts follow the currency by themselves: changing it must not need the Activity to be recreated. */
class CurrencyRecompositionTest {

    @get:Rule
    val rule = createComposeRule()

    @After
    fun restoreCurrency() {
        Format.currencyCode = "EUR"
    }

    @Test
    fun anAmountOnScreenIsDrawnAgainWhenTheCurrencyChanges() {
        Format.currencyCode = "EUR"
        rule.setContent { Text(Format.money(10.0), Modifier.testTag("amount")) }
        rule.onNodeWithTag("amount").assertTextContains("€", substring = true)

        rule.runOnUiThread { Format.currencyCode = "CHF" }
        rule.waitForIdle()
        rule.onNodeWithTag("amount").assertTextContains("CHF", substring = true)
    }
}
