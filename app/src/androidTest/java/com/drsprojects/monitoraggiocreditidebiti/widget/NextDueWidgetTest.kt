package com.drsprojects.monitoraggiocreditidebiti.widget

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.container
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.security.LockPreferences
import com.drsprojects.monitoraggiocreditidebiti.ui.Format
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** The widget as the launcher draws it, on the database of the app. */
@RunWith(AndroidJUnit4::class)
class NextDueWidgetTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dao get() = context.container.dao
    private val inserted = mutableListOf<Position>()

    @Before
    fun setUp() {
        // On a phone with its own loans the first row could be another one.
        assumeTrue("The app has data", runBlocking { dao.positionsOnce() }.isEmpty())
        LockPreferences(context).enabled = false
    }

    @After
    fun tearDown() = runBlocking {
        LockPreferences(context).enabled = false
        inserted.forEach { dao.delete(it) }
    }

    /** A loan of 100 a month whose first installment was due yesterday: the first of all, so in the first row. */
    private fun dueYesterday(autoPay: Boolean): Position = runBlocking {
        val position = Position(
            type = PositionType.DEBT,
            name = "Widget loan",
            counterparty = "Bank",
            principal = 1200.0,
            annualRate = 0.0,
            termMonths = 12,
            startDate = LocalDate.now().minusDays(1).minusMonths(1),
            firstDueDate = LocalDate.now().minusDays(1),
            autoPay = autoPay,
        )
        position.copy(id = dao.save(position)).also(inserted::add)
    }

    private fun drawn(): View {
        val views = runBlocking { NextDueWidget.views(context) }
        lateinit var view: View
        InstrumentationRegistry.getInstrumentation().runOnMainSync { view = views.apply(context, FrameLayout(context)) }
        return view
    }

    private fun View.text(id: Int) = findViewById<TextView>(id).text.toString()

    @Test
    fun anInstallmentRecordedAutomaticallyIsNotShownAsOverdue() {
        val loan = dueYesterday(autoPay = true)

        val date = drawn().text(R.id.widget_date_1)

        assertEquals(1, runBlocking { dao.paymentsFor(loan.id) }.single().installmentNumber)
        assertEquals(Format.date(loan.firstDueDate!!.plusMonths(1)), date)
    }

    @Test
    fun onlyWhatIsLeftOfAPartlyPaidInstallmentIsShown() {
        val loan = dueYesterday(autoPay = false)
        runBlocking { context.container.repository.recordPayment(loan.id, 1, 30.0, LocalDate.now()) }

        assertEquals(Format.money(70.0), drawn().text(R.id.widget_amount_1))
    }

    @Test
    fun withTheLockOnNoNameOrAmountIsShown() {
        dueYesterday(autoPay = false)
        LockPreferences(context).enabled = true

        val view = drawn()

        assertEquals(View.GONE, view.findViewById<View>(R.id.widget_row_1).visibility)
        assertFalse(view.text(R.id.widget_message).contains("Widget loan"))
    }
}
