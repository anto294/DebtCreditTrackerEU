package com.drsprojects.monitoraggiocreditidebiti

import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.security.LockPreferences
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * No field may take the cursor, and open the keyboard, before it is touched. It happened on Android 7 and 8 when the
 * window was made again with the list already loaded, as when the phone is turned.
 */
@RunWith(AndroidJUnit4::class)
class FirstFocusTest {

    @get:Rule
    val rule = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dao get() = context.container.dao
    private var inserted = emptyList<Position>()

    @Before
    fun fill() = runBlocking {
        // On a phone with its own loans the results would depend on them.
        assumeTrue("The app has data", dao.positionsOnce().isEmpty())
        LockPreferences(context).enabled = false
        // Its window would take the focus instead of the list.
        context.container.settings.acceptNotice()
        inserted = List(2) { number ->
            val loan = Position(
                type = PositionType.DEBT,
                name = "Loan $number",
                counterparty = "Bank",
                principal = 1200.0,
                annualRate = 0.0,
                termMonths = 12,
                startDate = LocalDate.now(),
            )
            loan.copy(id = dao.save(loan))
        }
    }

    @After
    fun empty() = runBlocking {
        inserted.forEach { dao.delete(it) }
    }

    @Test
    fun theSearchFieldWaitsToBeTouched() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitForTheSearch()
            rule.onNodeWithTag("search").assertIsNotFocused()

            turn(scenario)
            waitForTheSearch()
            rule.onNodeWithTag("search").assertIsNotFocused()

            rule.onNodeWithTag("search").performClick().assertIsFocused()
        }
    }

    private fun turn(scenario: ActivityScenario<MainActivity>) {
        scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        rule.waitUntil(10_000) {
            var landscape = false
            scenario.onActivity {
                landscape = it.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            }
            landscape
        }
    }

    private fun waitForTheSearch() {
        rule.waitUntil(10_000) { rule.onAllNodes(hasTestTag("search")).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }
}
