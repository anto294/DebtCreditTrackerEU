package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The room taken by the camera cutout. */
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
}

