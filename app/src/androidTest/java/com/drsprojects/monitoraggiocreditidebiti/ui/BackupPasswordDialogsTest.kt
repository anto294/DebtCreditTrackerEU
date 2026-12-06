package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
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
