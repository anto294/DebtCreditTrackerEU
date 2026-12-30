package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Checks that matter for TalkBack and for people who raise the system font size. */
@RunWith(AndroidJUnit4::class)
class AccessibilityTest {

    @get:Rule
    val rule = createComposeRule()

    private val position = Position(
        id = 1,
        type = PositionType.DEBT,
        name = "Home loan",
        counterparty = "Bank",
        principal = 12_000.0,
        annualRate = 0.0,
        termMonths = 12,
        startDate = LocalDate.of(2025, 1, 1),
    )

    private fun hasRole(role: Role) = SemanticsMatcher("has role $role") {
        it.config.getOrNull(SemanticsProperties.Role) == role
    }

    @Test
    fun listStaysUsableWithTheLargestSystemFont() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                ListScreen(
                    type = PositionType.DEBT,
                    positions = listOf(position),
                    payments = emptyList(),
                    today = LocalDate.of(2025, 1, 15),
                    onOpen = {},
                    onNew = {},
                    onTypeChange = {},
                    onSettings = {},
                    onOverview = {},
                    onArchive = {},
                    onSubscriptions = {},
                )
            }
        }
        rule.onNodeWithTag("search").assertIsDisplayed()
        rule.onNodeWithTag("menu").assertIsDisplayed()
    }

    @Test
    fun formCanBeSavedWithTheLargestSystemFont() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                FormContent(type = PositionType.DEBT, existing = null, onSave = {}, onBack = {})
            }
        }
        // The step buttons live in a fixed bar: they must stay reachable with a large font.
        rule.onNodeWithTag("step-next").assertIsDisplayed()
    }

    @Test
    fun colorChoicesAreAnnouncedAsSelectableOptions() {
        rule.setContent {
            SettingsScreen(
                theme = ThemeSettings(),
                onModeChange = {},
                onPaletteChange = {},
                onBack = {},
            )
        }
        rule.onNodeWithTag("palette-${ColorPalette.BLUE.name}")
            .assertHasClickAction()
            .assert(hasRole(Role.RadioButton))
    }

    @Test
    fun dateFieldIsAnnouncedAsAButtonWithItsNameAndItsDate() {
        val date = LocalDate.of(2025, 1, 15)
        rule.setContent { DateField(date = date, onDateChange = {}, label = "Payment date", tag = "d") }
        rule.onNodeWithTag("d-open")
            .assertHasClickAction()
            .assert(hasRole(Role.Button))
            .assertContentDescriptionEquals("Payment date, ${Format.date(date)}")
    }
}
