package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.drsprojects.monitoraggiocreditidebiti.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupPasswordDialogsTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun exportWithoutPasswordIsAllowedAndReturnsAnEmptyPassword() {
        var chosen: String? = null
        rule.setContent { ExportPasswordDialog(onDismiss = {}, onConfirm = { chosen = String(it) }) }

        rule.onNodeWithTag("backup-password-confirm").assertIsEnabled().performClick()
        assertEquals("", chosen)
    }

    @Test
    fun wrongPasswordErrorDisappearsWhenTheUserEditsTheField() {
        val message = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.backup_wrong_password)
        rule.setContent { ImportPasswordDialog(wrongPassword = true, onDismiss = {}, onConfirm = {}) }

        rule.onNodeWithText(message).assertIsDisplayed()
        rule.onNodeWithTag("backup-import-password").performTextInput("x")
        rule.onNodeWithText(message).assertDoesNotExist()
    }

    @Test
    fun exportNeedsAMatchingPasswordOfEnoughCharacters() {
        var chosen: String? = null
        rule.setContent { ExportPasswordDialog(onDismiss = {}, onConfirm = { chosen = String(it) }) }

        rule.onNodeWithTag("backup-password").performTextInput("short")
        rule.onNodeWithTag("backup-password-repeat").performTextInput("short")
        rule.onNodeWithTag("backup-password-confirm").assertIsNotEnabled()

        rule.onNodeWithTag("backup-password").performTextInput("-and-longer")
        rule.onNodeWithTag("backup-password-confirm").assertIsNotEnabled() // repeat does not match yet

        rule.onNodeWithTag("backup-password-repeat").performTextInput("-and-longer")
        rule.onNodeWithTag("backup-password-confirm").assertIsEnabled().performClick()
        assertEquals("short-and-longer", chosen)
    }
}
