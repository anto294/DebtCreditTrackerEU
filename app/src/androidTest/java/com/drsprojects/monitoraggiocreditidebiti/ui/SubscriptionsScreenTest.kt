package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.drsprojects.monitoraggiocreditidebiti.data.BillingUnit
import com.drsprojects.monitoraggiocreditidebiti.data.Subscription
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** The screen keeps no data of its own: the test plays the role of the ViewModel. */
@RunWith(AndroidJUnit4::class)
class SubscriptionsScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val today = LocalDate.of(2026, 12, 6)
    private var stored by mutableStateOf(emptyList<Subscription>())

    private fun show() {
        rule.setContent {
            SubscriptionsScreen(
                subscriptions = stored,
                today = today,
                onSave = { saved ->
                    stored = if (saved.id == 0L) stored + saved.copy(id = stored.size + 1L)
                    else stored.map { if (it.id == saved.id) saved else it }
                },
                onDelete = { deleted -> stored = stored.filterNot { it.id == deleted.id } },
                onBack = {},
            )
        }
    }

    @Test
    fun emptyScreenInvitesToAddTheFirstSubscription() {
        show()
        rule.onNodeWithTag("subscriptions-empty").assertExists()
    }

    @Test
    fun saveStaysDisabledUntilNameAndAmountAreFilled() {
        show()
        rule.onNodeWithTag("add-subscription").performClick()
        rule.onNodeWithTag("subscription-save").assertIsNotEnabled()
        rule.onNodeWithTag("subscription-name").performTextInput("Netflix")
        rule.onNodeWithTag("subscription-save").assertIsNotEnabled()
    }

    @Test
    fun addEditAndDeleteASubscription() {
        show()
        rule.onNodeWithTag("add-subscription").performClick()
        rule.onNodeWithTag("subscription-name").performTextInput("Gym")
        rule.onNodeWithTag("subscription-amount").performTextInput("30")
        rule.onNodeWithTag("subscription-unit-YEAR").performClick()
        rule.onNodeWithTag("subscription-save").performClick()

        assertEquals(1, stored.size)
        assertEquals(BillingUnit.YEAR, stored[0].periodUnit)
        rule.onNodeWithTag("subscriptions-total-month").assertTextContains(Format.money(2.5), substring = true)

        rule.onNodeWithTag("subscription-1").performClick()
        rule.onNodeWithTag("subscription-amount").performTextReplacement("45")
        rule.onNodeWithTag("subscription-save").performClick()
        assertEquals(45.0, stored[0].amount, 0.0)

        rule.onNodeWithTag("subscription-1").performClick()
        // Not a touch: while the keyboard opens, the button can scroll out of the dialog.
        rule.onNodeWithTag("subscription-delete").performSemanticsAction(SemanticsActions.OnClick)
        // Deleting asks for confirmation: nothing is removed before it.
        assertEquals(1, stored.size)
        rule.onNodeWithTag("confirm-subscription").performClick()
        assertEquals(0, stored.size)
        rule.onNodeWithTag("subscriptions-empty").assertExists()
    }
}
