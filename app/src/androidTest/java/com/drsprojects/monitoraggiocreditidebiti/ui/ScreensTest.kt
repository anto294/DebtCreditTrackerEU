package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Screen tests without a database: screens receive data as parameters. */
@RunWith(AndroidJUnit4::class)
class ScreensTest {

    @get:Rule
    val rule = createComposeRule()

    private val mortgage = Position(
        id = 1,
        type = PositionType.DEBT,
        name = "Home loan",
        counterparty = "Bank",
        principal = 12_000.0,
        annualRate = 0.0,
        termMonths = 12,
        startDate = LocalDate.of(2025, 1, 1),
    )

    private val auto = mortgage.copy(id = 2, name = "New car", counterparty = "Finance company")

    private fun showList(onOpen: (Long) -> Unit = {}, onSettings: () -> Unit = {}) {
        rule.setContent {
            ListScreen(
                type = PositionType.DEBT,
                positions = listOf(mortgage, auto),
                payments = emptyList(),
                today = LocalDate.of(2025, 1, 15),
                onOpen = onOpen,
                onNew = {},
                onTypeChange = {},
                onSettings = onSettings,
                onOverview = {},
                onArchive = {},
                onSubscriptions = {},
            )
        }
    }

    @Test
    fun summaryShowsWhenTheDebtsAreOver() {
        showList()
        rule.onNodeWithTag("free-on").assertExists()
    }

    @Test
    fun searchFiltersPositions() {
        showList()
        rule.onNodeWithTag("search").performTextInput("car")
        rule.onNodeWithText("New car").assertExists()
        rule.onNodeWithText("Home loan").assertDoesNotExist()
    }

    @Test
    fun archiveRestoreAndDeleteWithConfirmation() {
        var restored = 0L
        var deleted = 0L
        rule.setContent {
            ArchiveScreen(
                positions = listOf(mortgage.copy(archived = true), auto),
                payments = emptyList(),
                today = LocalDate.of(2025, 1, 15),
                onOpen = {},
                onRestore = { restored = it.id },
                onDelete = { deleted = it.id },
                onBack = {},
            )
        }
        rule.onNodeWithText("New car").assertDoesNotExist()
        rule.onNodeWithTag("restore-1").performClick()
        assertEquals(0L, restored) // requires confirmation
        rule.onNodeWithTag("confirm-restore").performClick()
        assertEquals(1L, restored)

        rule.onNodeWithTag("delete-1").performClick()
        assertEquals(0L, deleted) // requires confirmation
        rule.onNodeWithTag("confirm-delete").assertIsNotEnabled() // 5 second wait
        rule.mainClock.advanceTimeBy(DELETE_DELAY_SECONDS * 1_000L)
        rule.onNodeWithTag("confirm-delete").assertIsEnabled().performClick()
        assertEquals(1L, deleted)
    }

    @Test
    fun aboutOpensFromTheMenuAndShowsPrivacyAndWebsite() {
        showList()
        rule.onNodeWithTag("menu").performClick()
        rule.onNodeWithTag("menu-about").performClick()
        rule.onNodeWithTag("about-version").assertExists()
        rule.onNodeWithTag("about-website").assertExists()
        rule.onNodeWithTag("about-privacy").assertExists()
        rule.onNodeWithTag("about-privacy").performClick()
        rule.onNodeWithTag("privacy").assertExists()
    }

    @Test
    fun tappingPositionOpensDetail() {
        var opened = 0L
        showList(onOpen = { opened = it })
        rule.onNodeWithText("New car").performClick()
        assertEquals(2L, opened)
    }

    @Test
    fun formShowsScrollHintUntilTheEndIsReached() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                FormContent(type = PositionType.DEBT, existing = null, onSave = {}, onBack = {})
            }
        }
        rule.onNodeWithTag("name").performTextInput("Loan")
        rule.onNodeWithTag("step-next").performClick()
        // The hint stays hidden while the keyboard opened by the name is still visible.
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithTag("scroll-hint").fetchSemanticsNodes().isNotEmpty()
        }
        // Scroll the last bit (the bottom padding) and let the fade-out finish.
        repeat(3) { rule.onNode(hasScrollAction()).performTouchInput { swipeUp() } }
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithTag("scroll-hint").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun savedCounterpartyCanBeRemovedFromSuggestions() {
        var forgotten: String? = null
        rule.setContent {
            FormContent(
                type = PositionType.DEBT,
                existing = null,
                onSave = {},
                onBack = {},
                knownCounterparties = listOf("Alpha Bank"),
                onForgetCounterparty = { forgotten = it },
            )
        }
        rule.onNodeWithTag("counterparty").performScrollTo().performClick()
        rule.onNodeWithTag("forget-Alpha Bank").performClick()
        assertEquals("Alpha Bank", forgotten)
    }

    @Test
    fun turningOnAutomaticRecordingSaysThatItSettlesWhatIsLate() {
        val first = LocalDate.now().minusMonths(2).minusDays(3)
        val late = mortgage.copy(startDate = first.minusMonths(1), firstDueDate = first) // three installments are due
        val paid = Payment(positionId = late.id, installmentNumber = 1, paidOn = first, amount = 1000.0)
        rule.setContent {
            FormContent(type = PositionType.DEBT, existing = late, onSave = {}, onBack = {}, records = listOf(paid))
        }
        repeat(3) { rule.onNodeWithTag("step-next").performClick() }
        rule.onNodeWithTag("settled-on-save").assertDoesNotExist()

        rule.onNodeWithTag("auto-pay").performClick()

        rule.onNodeWithTag("settled-on-save").performScrollTo().assertTextContains("2", substring = true)
    }

    @Test
    fun movingTheDueDatesIntoThePastSaysWhatItSettles() {
        val first = LocalDate.now().minusMonths(2).minusDays(3)
        val past = mortgage.copy(startDate = first.minusMonths(1), firstDueDate = first) // three installments are due
        // The form keeps the dates it was opened with, while the entry they are compared with changes.
        var stored by mutableStateOf(past)
        rule.setContent { FormContent(type = PositionType.DEBT, existing = stored, onSave = {}, onBack = {}) }
        repeat(2) { rule.onNodeWithTag("step-next").performClick() }
        rule.onNodeWithTag("settled-on-save").assertDoesNotExist()

        stored = past.copy(startDate = LocalDate.now(), firstDueDate = LocalDate.now().plusMonths(1))

        rule.onNodeWithTag("settled-on-save").performScrollTo().assertTextContains("3", substring = true)
    }

    @Test
    fun anEntryWithoutAFirstDueDateKeepsItsDueDatesWhenItIsEdited() {
        // Its installments fall on 28 February, 31 March, 30 April: a first date stored on the 28th would move them.
        val old = mortgage.copy(startDate = LocalDate.of(2025, 1, 31), firstDueDate = null)
        var saved: Position? = null
        rule.setContent { FormContent(type = PositionType.DEBT, existing = old, onSave = { saved = it }, onBack = {}) }

        repeat(3) { rule.onNodeWithTag("step-next").performClick() }
        rule.onNodeWithTag("save").performClick()

        assertEquals(old, saved)
    }

    @Test
    fun repayingInFullDoesNotIncludeTheInstallmentsAlreadyDue() {
        val today = LocalDate.of(2025, 4, 15) // three installments of 1,000 are due, and none is paid
        val summary = Amortization.summarize(mortgage, emptyList(), today)
        var saved: Position? = null
        rule.setContent { ScheduleChanges(mortgage, summary, emptyList(), today, onSave = { saved = it }) }

        rule.onNodeWithTag("schedule-menu").performClick()
        rule.onNodeWithTag("extra-repayment").performClick()
        rule.onNodeWithTag("repay-in-full").performScrollTo().performClick()
        rule.onNodeWithTag("repayment-confirm").performClick()

        assertEquals(9000.0, saved!!.prepayments.single().amount, 1e-9)
    }

    @Test
    fun leavingTheFormAsksOnlyWhenSomethingWouldBeLost() {
        var left = 0
        lateinit var system: OnBackPressedDispatcher
        rule.setContent {
            system = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            FormContent(type = PositionType.DEBT, existing = mortgage, onSave = {}, onBack = { left++ })
        }
        rule.onNodeWithTag("leave-form").performClick()
        assertEquals("Nothing has changed: it leaves at once", 1, left)

        rule.onNodeWithTag("name").performTextInput("New ")
        rule.onNodeWithTag("leave-form").performClick()
        rule.onNodeWithTag("confirm-leave").assertExists()
        rule.onNodeWithTag("dismiss").performClick()
        rule.onNodeWithTag("confirm-leave").assertDoesNotExist()

        // The same with the system gesture, on the first step.
        rule.runOnUiThread { system.onBackPressed() }
        rule.onNodeWithTag("confirm-leave").assertExists()
        assertEquals(1, left)
        rule.onNodeWithTag("confirm-leave").performClick()
        assertEquals(2, left)
    }

    @Test
    fun formEnablesSaveOnlyWithRequiredFields() {
        var saved: Position? = null
        rule.setContent {
            FormContent(
                type = PositionType.DEBT,
                existing = null,
                onSave = { saved = it },
                onBack = {},
            )
        }
        // Each step unlocks Next only when its required fields are filled.
        rule.onNodeWithTag("step-next").assertIsNotEnabled()
        rule.onNodeWithTag("name").performTextInput("Loan")
        rule.onNodeWithTag("step-next").assertIsEnabled().performClick()

        rule.onNodeWithTag("step-next").assertIsNotEnabled()
        rule.onNodeWithTag("principal").performScrollTo().performTextInput("1500")
        rule.onNodeWithTag("tan").performScrollTo().performTextInput("3,5")
        rule.onNodeWithTag("term").performScrollTo().performTextInput("2")
        rule.onNodeWithTag("step-next").assertIsEnabled().performClick()

        // The dates have a default: the last step is one tap away, and Back returns to the previous one.
        rule.onNodeWithTag("step-next").assertIsEnabled().performClick()
        rule.onNodeWithTag("loan-reminder-enabled").assertExists()
        rule.onNodeWithTag("step-back").performClick()
        rule.onNodeWithTag("first-installment-date").assertExists()
        rule.onNodeWithTag("step-next").performClick()
        rule.onNodeWithTag("save").assertIsEnabled().performClick()

        assertEquals(1500.0, saved!!.principal, 1e-9)
        assertEquals(24, saved!!.termMonths)
    }
}
