package com.drsprojects.monitoraggiocreditidebiti.ui

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.drsprojects.monitoraggiocreditidebiti.data.AppDatabase
import com.drsprojects.monitoraggiocreditidebiti.data.LedgerRepository
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.data.RoomTransactor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** What the screens are told when a write succeeds or fails, on an in-memory database. */
@RunWith(AndroidJUnit4::class)
class LedgerViewModelTest {

    private val application: Application = ApplicationProvider.getApplicationContext()
    private lateinit var db: AppDatabase
    private lateinit var vm: LedgerViewModel

    private fun position() = Position(
        type = PositionType.DEBT,
        name = "Car",
        counterparty = "Bank",
        principal = 1200.0,
        annualRate = 0.0,
        termMonths = 12,
        startDate = LocalDate.now().plusDays(10),
    )

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(application, AppDatabase::class.java).build()
        vm = LedgerViewModel(application, LedgerRepository(db.dao(), RoomTransactor(db)))
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun nextEvent(): LedgerEvent? = runBlocking { withTimeoutOrNull(5_000) { vm.events.first() } }

    @Test
    fun savingAPositionStoresItAndClosesTheForm() {
        vm.save(position())

        assertEquals(LedgerEvent.SAVED, nextEvent())
        assertEquals(listOf("Car"), runBlocking { db.dao().positionsOnce() }.map { it.name })
    }

    @Test
    fun aFailedWriteIsReportedAndChangesNothing() {
        db.close()

        vm.save(position())

        assertEquals(LedgerEvent.FAILED, nextEvent())
    }

    @Test
    fun archivingTellsTheDetailScreenToClose() {
        val saved = runBlocking { db.dao().let { it.save(position()).let { id -> it.positionOnce(id)!! } } }

        vm.archive(saved)

        assertEquals(LedgerEvent.ARCHIVED, nextEvent())
        assertEquals(true, runBlocking { db.dao().positionOnce(saved.id) }!!.archived)
    }

    @Test
    fun theSyncAtResumeIsSilentEvenWhenItFails() {
        db.close()

        vm.onResumed()

        // It is not an action of the user: no "operation failed" message, now or later.
        assertNull(runBlocking { withTimeoutOrNull(1_500) { vm.events.first() } })
    }

    @Test
    fun resumingMovesTodayForward() {
        vm.onResumed()

        assertEquals(LocalDate.now(), runBlocking { withTimeout(2_000) { vm.today.first() } })
    }
}
