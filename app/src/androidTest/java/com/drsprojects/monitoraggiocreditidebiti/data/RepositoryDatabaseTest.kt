package com.drsprojects.monitoraggiocreditidebiti.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Room database and repository tests against an in-memory database. */
@RunWith(AndroidJUnit4::class)
class RepositoryDatabaseTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: LedgerRepository

    @Before
    fun newDatabase() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).build()
        repo = LedgerRepository.create(db)
    }

    @After
    fun close() {
        db.close()
    }

    private fun position(automatico: Boolean, startDate: LocalDate = LocalDate.of(2025, 1, 1)) = Position(
        type = PositionType.DEBT,
        name = "Loan",
        counterparty = "Bank",
        principal = 1200.0,
        annualRate = 0.0,
        termMonths = 12,
        startDate = startDate,
        autoPay = automatico,
    )

    @Test
    fun insertMissingPaymentsKeepsWhatIsAlreadyRecorded() = runBlocking {
        val id = db.dao().save(position(automatico = false))
        db.dao().recordPayment(Payment(positionId = id, installmentNumber = 1, paidOn = LocalDate.of(2025, 2, 1), amount = 40.0, partial = true))

        db.dao().insertMissingPayments(
            listOf(
                Payment(positionId = id, installmentNumber = 1, paidOn = LocalDate.of(2025, 2, 1), amount = 100.0, automatic = true),
                Payment(positionId = id, installmentNumber = 2, paidOn = LocalDate.of(2025, 3, 1), amount = 100.0, automatic = true),
            ),
        )

        val payments = db.dao().paymentsOnce().associateBy { it.installmentNumber }
        assertEquals(40.0, payments.getValue(1).amount, 1e-9)
        assertTrue(payments.getValue(1).partial)
        assertEquals(100.0, payments.getValue(2).amount, 1e-9)
    }

    @Test
    fun aFailureInsideATransactionLeavesNothingBehind() = runBlocking {
        runCatching {
            RoomTransactor(db).run {
                db.dao().save(position(automatico = false))
                error("killed halfway")
            }
        }
        assertTrue(db.dao().positionsOnce().isEmpty())
    }

    @Test
    fun voidedPaymentsAreNotObserved() = runBlocking {
        val id = db.dao().save(position(automatico = false))
        db.dao().recordPayment(Payment(positionId = id, installmentNumber = 1, paidOn = LocalDate.of(2025, 2, 1), amount = 0.0, voided = true))
        db.dao().recordPayment(Payment(positionId = id, installmentNumber = 2, paidOn = LocalDate.of(2025, 3, 1), amount = 100.0))

        assertEquals(listOf(2), db.dao().observePayments().first().map { it.installmentNumber })
    }

    @Test
    fun saveAndObservePosition() = runBlocking {
        val id = db.dao().save(position(automatico = false))
        val loaded = db.dao().observePosition(id).first()
        assertEquals("Loan", loaded?.name)
        assertEquals(LocalDate.of(2025, 1, 1), loaded?.startDate)
        assertEquals(false, loaded?.autoPay)
    }

    @Test
    fun autoRecordsDueInstallmentsOnlyOnce() = runBlocking {
        repo.save(position(automatico = true), today = LocalDate.of(2025, 4, 15))
        // Due dates 1 Feb, 1 Mar, 1 Apr -> 3 automatic payments.
        val payments = db.dao().paymentsOnce()
        assertEquals(listOf(1, 2, 3), payments.map { it.installmentNumber }.sorted())

        // Seconda sincronizzazione: nessun duplicato.
        assertEquals(0, repo.syncDueDates(LocalDate.of(2025, 4, 15)))
        assertEquals(3, db.dao().paymentsOnce().size)
    }

    @Test
    fun newPositionWithPastDateHasOverdueInstallmentsPaid() = runBlocking {
        repo.save(position(automatico = false), today = LocalDate.of(2025, 4, 15))
        assertEquals(listOf(1, 2, 3), db.dao().paymentsOnce().map { it.installmentNumber }.sorted())
    }

    @Test
    fun syncRespectsManualPayment() = runBlocking {
        val id = db.dao().save(position(automatico = true))
        // Installment 1 paid manually with a different amount and date.
        repo.recordPayment(id, 1, amount = 90.0, date = LocalDate.of(2025, 1, 20))

        // By March 5, installment 1 (already manual) and installment 2 (automatic) are due.
        repo.syncDueDates(LocalDate.of(2025, 3, 5))

        val firstPayment = db.dao().paymentsOnce().single { it.installmentNumber == 1 }
        assertEquals(90.0, firstPayment.amount, 1e-9)
        assertEquals(LocalDate.of(2025, 1, 20), firstPayment.paidOn)
        assertEquals(2, db.dao().paymentsOnce().size) // installment 1 manual + installment 2 automatic
    }

    @Test
    fun manualEntryReplacesExistingInstallment() = runBlocking {
        val id = db.dao().save(position(automatico = false))
        repo.recordPayment(id, 1, amount = 100.0, date = LocalDate.of(2025, 1, 31))
        repo.recordPayment(id, 1, amount = 120.0, date = LocalDate.of(2025, 2, 1))

        val payments = db.dao().paymentsOnce()
        assertEquals(1, payments.size)
        assertEquals(120.0, payments.single().amount, 1e-9)
    }

    @Test
    fun cancellingPaymentRemovesOnlyThatInstallment() = runBlocking {
        val id = db.dao().save(position(automatico = false))
        repo.recordPayment(id, 1, 100.0, LocalDate.of(2025, 1, 31))
        repo.recordPayment(id, 2, 100.0, LocalDate.of(2025, 2, 28))

        repo.voidPayment(id, 1)

        assertEquals(listOf(2), repo.payments.first().map { it.installmentNumber })
    }

    @Test
    fun voidedInstallmentStaysUnpaidOnSync() = runBlocking {
        repo.save(position(automatico = true), today = LocalDate.of(2025, 4, 15))
        val id = db.dao().positionsOnce().single().id

        repo.voidPayment(id, 2)
        repo.syncDueDates(LocalDate.of(2025, 4, 15))

        assertEquals(listOf(1, 3), repo.payments.first().map { it.installmentNumber }.sorted())
    }

    @Test
    fun changingPrincipalUpdatesAutomaticPayments() = runBlocking {
        val today = LocalDate.of(2025, 4, 15)
        repo.save(position(automatico = true), today = today)
        val p = db.dao().positionsOnce().single()

        repo.save(p.copy(principal = 2400.0), today = today)

        val payments = repo.payments.first()
        assertEquals(3, payments.size)
        assertTrue(payments.all { it.amount == 200.0 })
    }

    @Test
    fun amountBelowInstallmentIsPartialPayment() = runBlocking {
        val id = db.dao().save(position(automatico = false))
        repo.recordPayment(id, 1, 1.0, LocalDate.of(2025, 2, 1))
        assertTrue(repo.payments.first().single().partial)
    }

    @Test
    fun attachmentsFollowTheirPositionAndAreDeletedWithIt() = runBlocking {
        repo.save(position(automatico = false), today = LocalDate.of(2025, 1, 1))
        val saved = db.dao().positionsOnce().single()
        repo.addAttachment(Attachment(positionId = saved.id, name = "Contract.pdf", mimeType = "application/pdf", fileName = "f1"))
        assertEquals(listOf("Contract.pdf"), repo.observeAttachments(saved.id).first().map { it.name })

        repo.archive(saved)
        repo.delete(db.dao().positionOnce(saved.id)!!)
        assertTrue(db.dao().attachmentsOnce().isEmpty())
    }

    @Test
    fun restoringABackupKeepsTheDocumentsOfTheLoansItBringsBack() = runBlocking {
        fun document(id: Long, file: String) =
            Attachment(positionId = id, name = "$file.pdf", mimeType = "application/pdf", fileName = file)
        val kept = db.dao().save(position(automatico = false))
        val renamed = db.dao().save(position(automatico = false).copy(name = "Before"))
        val backup = repo.exportBackup()
        val later = db.dao().save(position(automatico = false).copy(name = "Added after the backup"))
        db.dao().save(db.dao().positionOnce(renamed)!!.copy(name = "After"))
        listOf(kept to "a", renamed to "b", later to "c").forEach { (id, file) -> repo.addAttachment(document(id, file)) }

        repo.importBackup(backup)

        assertEquals(setOf("a", "b"), repo.documentFiles())
        assertEquals(listOf("a.pdf"), db.dao().attachmentsFor(kept).map { it.name })
    }

    @Test
    fun theDocumentsOfAnotherLoanWithTheSameIdAreNotKept() = runBlocking {
        val id = db.dao().save(position(automatico = false))
        repo.addAttachment(Attachment(positionId = id, name = "a.pdf", mimeType = "application/pdf", fileName = "a"))
        // A file made on another phone, where the same ID is a different loan.
        val other = position(automatico = false, startDate = LocalDate.of(2020, 5, 5)).copy(id = id, name = "Other loan")

        repo.importBackup(Backup.export(listOf(other), emptyList()))

        assertTrue(repo.documentFiles().isEmpty())
    }

    @Test
    fun deletingPositionAlsoDeletesPayments() = runBlocking {
        repo.save(position(automatico = true), today = LocalDate.of(2025, 4, 15))
        val p = db.dao().positionsOnce().single()

        repo.archive(p)
        repo.delete(p)

        assertTrue(db.dao().positionsOnce().isEmpty())
        assertTrue(db.dao().paymentsOnce().isEmpty())
    }
}
