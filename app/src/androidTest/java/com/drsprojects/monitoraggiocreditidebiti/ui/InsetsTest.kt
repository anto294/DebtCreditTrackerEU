package com.drsprojects.monitoraggiocreditidebiti.ui

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The room taken by the camera cutout and by the keyboard. */
@RunWith(AndroidJUnit4::class)
class InsetsTest {

    @get:Rule
    val rule = createComposeRule()

    /** Before Android 11 the insets of a test cannot have a cutout. */
    @Test
    @SdkSuppress(minSdkVersion = 30)
    fun theButtonsOfTheFormStayBesideTheCutoutLikeTheFields() {
        val cutout = 48.dp
        val insets = with(rule.density) {
            WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(cutout.roundToPx(), 0, 0, 0))
                .build()
        }
        rule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) {
                FormContent(type = PositionType.DEBT, existing = null, onSave = {}, onBack = {})
            }
        }
        rule.onNodeWithTag("step-next").assertLeftPositionInRootIsEqualTo(cutout + 16.dp)
    }

    /** The room left to a dialog by the keyboard, on a phone in landscape. */
    @Test
    fun theTitleAndTheButtonsOfADialogGiveWayToTheFieldBeingWritten() {
        rule.setContent {
            Box(Modifier.height(60.dp)) {
                FormDialogContent(
                    title = "Title",
                    fields = { OutlinedTextField(value = "", onValueChange = {}, modifier = Modifier.testTag("field")) },
                    confirmButton = { Text("Save") },
                )
            }
        }
        rule.onNodeWithTag("field").assertIsNotDisplayed()

        rule.onNodeWithTag("field").performTextInput("1")

        rule.onNodeWithTag("field").assertIsDisplayed()
        rule.onNodeWithText("Title").assertIsNotDisplayed()
        rule.onNodeWithText("Save").assertIsNotDisplayed()
    }

    /** From Android 11 they were half covered, because the window of the dialog was only as tall as its content. */
    @Test
    fun theButtonsOfADialogStayAboveTheKeyboard() {
        lateinit var view: View
        fun keyboard() = ViewCompat.getRootWindowInsets(view)?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
        rule.setContent {
            FormDialog(
                title = "Title",
                onDismissRequest = {},
                fields = {
                    view = LocalView.current
                    OutlinedTextField(value = "", onValueChange = {}, modifier = Modifier.testTag("field"))
                    // As tall as the longest of these dialogs.
                    Spacer(Modifier.height(320.dp))
                },
                confirmButton = { Text("Save", Modifier.testTag("save")) },
            )
        }

        rule.onNodeWithTag("field").performClick()
        // Not every emulator has a keyboard on the screen.
        assumeTrue("No keyboard", runCatching { rule.waitUntil(5_000) { keyboard() > 0 } }.isSuccess)

        fun button() = rule.onNodeWithTag("save").fetchSemanticsNode().boundsInWindow.bottom
        fun top() = view.rootView.height - keyboard()
        // The keyboard comes in with an animation, and the dialog moves with it.
        runCatching { rule.waitUntil(5_000) { button() <= top() } }
        assertTrue("The button ends at ${button()}, the keyboard starts at ${top()}", button() <= top())
    }

    @Test
    fun aTouchOutsideADialogClosesItAndOneInsideDoesNot() {
        var closed = 0
        rule.setContent {
            FormDialog(
                title = "Title",
                onDismissRequest = { closed++ },
                fields = { Text("Field") },
                confirmButton = { Text("Save") },
            )
        }

        rule.onNodeWithText("Title").performTouchInput { click() }
        rule.runOnIdle { assertEquals(0, closed) }

        // The window is as tall as the screen: well above the title there is no dialog.
        rule.onNode(isDialog()).performTouchInput { click(topCenter + Offset(0f, 200f)) }
        rule.runOnIdle { assertEquals(1, closed) }
    }
}
