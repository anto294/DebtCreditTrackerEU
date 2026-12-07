package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.domain.Installment
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class PaymentDialogTest {

    @get:Rule
    val rule = createComposeRule()

    private val installment = Installment(
        number = 3,
        dueDate = LocalDate.of(2025, 4, 1),
        amount = 421.5,
        principalPart = 400.0,
        interestPart = 21.5,
        balanceAfter = 9_600.0,
    )

    @Test
    fun prefilledAmountAndRegisterWithChosenValues() {
        var confirmedAmount: Double? = null
        var confirmedDate: LocalDate? = null

        rule.setContent {
            PaymentDialog(
                installment = installment,
                payment = null,
                onConfirm = { i, d -> confirmedAmount = i; confirmedDate = d },
                onRemove = {},
                onDismiss = {},
            )
        }

        rule.onNodeWithTag("amount").assertIsDisplayed()
        rule.onNodeWithTag("amount").performTextReplacement("300,50")
        rule.onNodeWithTag("confirm").assertIsEnabled().performClick()

        assertEquals(300.5, confirmedAmount!!, 1e-9)
        // The date is picked from the calendar; if left unchanged it stays today.
        assertEquals(LocalDate.now(), confirmedDate)
    }

    @Test
    fun confirmDisabledWithInvalidAmount() {
        rule.setContent {
            PaymentDialog(
                installment = installment,
                payment = null,
                onConfirm = { _, _ -> },
                onRemove = {},
                onDismiss = {},
            )
        }

        rule.onNodeWithTag("amount").performTextReplacement("abc")
        rule.onNodeWithTag("confirm").assertIsNotEnabled()
    }

    @Test
    fun paidInstallmentShowsRemoveAndPrefillsWithExistingValues() {
        var rimosso = false
        val esistente = Payment(
            positionId = 1,
            installmentNumber = 3,
            paidOn = LocalDate.of(2025, 4, 2),
            amount = 410.0,
        )

        rule.setContent {
            PaymentDialog(
                installment = installment,
                payment = esistente,
                onConfirm = { _, _ -> },
                onRemove = { rimosso = true },
                onDismiss = {},
            )
        }

        rule.onNodeWithTag("remove").performClick()
        assertEquals(true, rimosso)
        rule.onNodeWithTag("amount").assertTextContains("410")
        rule.onNodeWithTag("date").assertTextContains(Format.date(java.time.LocalDate.of(2025, 4, 2)))
    }
}
