package com.drsprojects.monitoraggiocreditidebiti.notifications

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.drsprojects.monitoraggiocreditidebiti.container
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.security.LockPreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** The "mark as paid" action of a notification, delivered as a real broadcast. */
@RunWith(AndroidJUnit4::class)
class MarkPaidReceiverTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dao get() = context.container.dao
    private var position: Position? = null

    @Before
    fun setUp() = runBlocking {
        LockPreferences(context).enabled = false
        val draft = Position(
            type = PositionType.DEBT,
            name = "Receiver loan",
            counterparty = "Bank",
            principal = 1200.0,
            annualRate = 0.0,
            termMonths = 12,
            startDate = LocalDate.now().minusDays(5).minusMonths(1),
            firstDueDate = LocalDate.now().minusDays(5),
        )
        position = draft.copy(id = dao.save(draft))
    }

    @After
    fun tearDown() = runBlocking {
        LockPreferences(context).enabled = false
        position?.let { dao.delete(it) }
        Unit
    }

    private fun send() {
        context.sendBroadcast(
            Intent(context, MarkPaidReceiver::class.java)
                .putExtra(MarkPaidReceiver.POSITION_ID, position!!.id)
                .putExtra(MarkPaidReceiver.INSTALLMENT, 1),
        )
    }

    private suspend fun firstPayment() = dao.paymentsFor(position!!.id).firstOrNull()

    @Test
    fun theActionRecordsTheFullInstallmentWithTodaysDate() = runBlocking {
        send()

        val payment = withTimeoutOrNull(10_000) {
            var found = firstPayment()
            while (found == null) {
                delay(100)
                found = firstPayment()
            }
            found
        }
        assertNotNull("The payment was not recorded", payment)
        assertEquals(1, payment!!.installmentNumber)
        assertEquals(LocalDate.now(), payment.paidOn)
        assertEquals(100.0, payment.amount, 1e-9)
    }

    @Test
    fun aPaymentAlreadyRecordedInTheAppIsNotOverwritten() = runBlocking {
        val typed = LocalDate.now().minusDays(3)
        context.container.repository.recordPayment(position!!.id, 1, 120.0, typed)

        send()
        delay(2_000)

        assertEquals(120.0, firstPayment()!!.amount, 1e-9)
        assertEquals(typed, firstPayment()!!.paidOn)
    }

    @Test
    fun withTheLockOnTheActionDoesNothing() = runBlocking {
        LockPreferences(context).enabled = true

        send()
        delay(2_000)

        assertNull(firstPayment())
    }
}
