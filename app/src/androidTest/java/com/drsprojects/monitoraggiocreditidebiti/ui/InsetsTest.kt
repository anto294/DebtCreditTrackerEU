package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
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
}
