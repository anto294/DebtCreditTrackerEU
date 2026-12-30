package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Attachment
import com.drsprojects.monitoraggiocreditidebiti.data.Income
import com.drsprojects.monitoraggiocreditidebiti.data.LedgerDao
import com.drsprojects.monitoraggiocreditidebiti.data.LedgerRepository
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.data.Prepayment
import com.drsprojects.monitoraggiocreditidebiti.data.PrepaymentEffect
import com.drsprojects.monitoraggiocreditidebiti.data.RateChange
import com.drsprojects.monitoraggiocreditidebiti.data.Subscription
import com.drsprojects.monitoraggiocreditidebiti.data.Transactor
import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import com.drsprojects.monitoraggiocreditidebiti.domain.Analytics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

/** In-memory DAO for testing the repository without an emulator. */
private class FakeDao(private val inTransaction: () -> Boolean = { true }) : LedgerDao {
    val positions = mutableMapOf<Long, Position>()
    val payments = mutableMapOf<Pair<Long, Int>, Payment>()

    /** Multi-row writes done outside a transaction. */
    val unsafeWrites = mutableListOf<String>()

    private fun requireTransaction(what: String) {
        if (!inTransaction()) unsafeWrites += what
    }

    override fun observePositions(): Flow<List<Position>> = flowOf(positions.values.toList())
    override fun observePosition(id: Long): Flow<Position?> = flowOf(positions[id])
    override fun observePayments(): Flow<List<Payment>> = flowOf(payments.values.filterNot { it.voided })
    override fun observeRecords(positionId: Long): Flow<List<Payment>> =
        flowOf(payments.values.filter { it.positionId == positionId })
    override suspend fun positionsOnce() = positions.values.toList()
    override suspend fun positionOnce(id: Long) = positions[id]
    override suspend fun paymentsFor(positionId: Long) = payments.values.filter { it.positionId == positionId }
    override suspend fun paymentsOnce() = payments.values.toList()

    override suspend fun save(position: Position): Long {
        val isNew = position.id == 0L
        val id = if (isNew) positions.size + 1L else position.id
        positions[id] = position.copy(id = id)
        return if (isNew) id else -1
    }

    override suspend fun delete(position: Position) {
        positions.remove(position.id)
    }

    override suspend fun clearPayments(positionId: Long) {
        payments.keys.removeAll { it.first == positionId }
    }

    override suspend fun clearAllPayments() = payments.clear()

    override suspend fun clearPositions() = positions.clear()

    override suspend fun recordPayment(payment: Payment) {
        payments[payment.positionId to payment.installmentNumber] = payment
    }

    override suspend fun recordPayments(payments: List<Payment>) {
        if (payments.size > 1) requireTransaction("recordPayments")
        payments.forEach { recordPayment(it) }
    }

    override suspend fun insertMissingPayments(payments: List<Payment>) {
        requireTransaction("insertMissingPayments")
        payments.forEach { this.payments.putIfAbsent(it.positionId to it.installmentNumber, it) }
    }

    override suspend fun deletePayment(positionId: Long, installmentNumber: Int) {
        payments.remove(positionId to installmentNumber)
    }

    val incomes = mutableMapOf<Long, Income>()

    override fun observeIncomes(): Flow<List<Income>> = flowOf(incomes.values.toList())
    override suspend fun incomesOnce() = incomes.values.toList()

    override suspend fun saveIncome(income: Income): Long {
        val id = if (income.id == 0L) incomes.size + 1L else income.id
        incomes[id] = income.copy(id = id)
        return id
    }

    override suspend fun deleteIncome(income: Income) {
        incomes.remove(income.id)
    }

    override suspend fun clearIncomes() = incomes.clear()

    val subscriptions = mutableMapOf<Long, Subscription>()

    override fun observeSubscriptions(): Flow<List<Subscription>> = flowOf(subscriptions.values.toList())
    override suspend fun subscriptionsOnce() = subscriptions.values.toList()

    override suspend fun saveSubscription(subscription: Subscription): Long {
        val id = if (subscription.id == 0L) subscriptions.size + 1L else subscription.id
        subscriptions[id] = subscription.copy(id = id)
        return id
    }

    override suspend fun deleteSubscription(subscription: Subscription) {
        subscriptions.remove(subscription.id)
    }

    override suspend fun clearSubscriptions() = subscriptions.clear()

    val attachments = mutableMapOf<Long, Attachment>()

    override fun observeAttachments(positionId: Long): Flow<List<Attachment>> =
        flowOf(attachments.values.filter { it.positionId == positionId })

    override suspend fun attachmentsFor(positionId: Long) = attachments.values.filter { it.positionId == positionId }
    override suspend fun attachmentsOnce() = attachments.values.toList()

    override suspend fun saveAttachment(attachment: Attachment): Long {
        val id = attachments.size + 1L
        attachments[id] = attachment.copy(id = id)
        return id
    }

    override suspend fun deleteAttachment(attachment: Attachment) {
        attachments.remove(attachment.id)
    }
}

/** Counts how many transactions are open, so that the tests can tell whether a write was protected. */
private class CountingTransactor : Transactor {
    var depth = 0
    var started = 0

    override suspend fun <R> run(block: suspend () -> R): R {
        depth++
        started++
        try {
            return block()
        } finally {
            depth--
        }
    }
}

class RepositoryTest {

    private val transactor = CountingTransactor()
    private val dao = FakeDao { transactor.depth > 0 }
    private val repo = LedgerRepository(dao, transactor)
    private val today = LocalDate.of(2025, 4, 15)

    private fun position(startDate: LocalDate) = Position(
        type = PositionType.DEBT,
        name = "Loan",
        counterparty = "Bank",
        principal = 1200.0,
        annualRate = 0.0,
        termMonths = 12,
        startDate = startDate,
    )

    private fun recordedInstallments() = dao.payments.values.filterNot { it.voided }.map { it.installmentNumber }.sorted()

    @Test
    fun aPastDateAssumesInstallmentsArePaidThroughToday() = runBlocking {
        repo.save(position(LocalDate.of(2025, 1, 15)), today)

        assertEquals(listOf(1, 2, 3), recordedInstallments()) // 15 Feb, 15 Mar, 15 Apr (today)
        assertEquals(LocalDate.of(2025, 2, 15), dao.payments.getValue(1L to 1).paidOn)
    }

    @Test
    fun onlyArchivedPositionsCanBeDeletedAndTheyCanBeRestored() = runBlocking {
        repo.save(position(today), today)
        repo.addAttachment(Attachment(positionId = 1, name = "a.pdf", mimeType = "application/pdf", fileName = "a"))
        // Active: it cannot be deleted, and the files of its documents must stay where they are.
        assertTrue(repo.delete(dao.positions.getValue(1)).isEmpty())
        assertEquals(1, dao.positions.size)

        repo.archive(dao.positions.getValue(1))
        repo.restore(dao.positions.getValue(1), today)
        assertEquals(false, dao.positions.getValue(1).archived)

        repo.archive(dao.positions.getValue(1))
        assertEquals(listOf("a"), repo.delete(dao.positions.getValue(1)).map { it.fileName })
        assertTrue(dao.positions.isEmpty())
    }

    @Test
    fun aStartDateOfTodayRecordsNoPayments() = runBlocking {
        repo.save(position(today), today)
        assertTrue(recordedInstallments().isEmpty())
    }

    @Test
    fun aVoidedAssumedPaymentRemainsUnpaid() = runBlocking {
        repo.save(position(LocalDate.of(2025, 1, 1)), today)
        repo.voidPayment(1, 2)

        repo.save(dao.positions.getValue(1).copy(name = "Another name"), today)

        assertEquals(listOf(1, 3), recordedInstallments())
    }

    @Test
    fun movingTheStartEarlierOnlyAssumesNewlyDueInstallmentsArePaid() = runBlocking {
        repo.save(position(LocalDate.of(2025, 2, 1)), today) // installments 1 and 2 are due
        repo.voidPayment(1, 1)
        dao.deletePayment(1, 2) // overdue but never recorded

        repo.save(dao.positions.getValue(1).copy(startDate = LocalDate.of(2024, 12, 1)), today)

        // Four installments are now due, but only 3 and 4 are assumed paid.
        assertEquals(listOf(3, 4), recordedInstallments())
    }

    @Test
    fun aLongerTermLeavesTheInstallmentsItAddsToSettle() = runBlocking {
        repo.save(position(LocalDate.of(2025, 1, 1)).copy(termMonths = 2), today) // 1 February and 1 March
        val saved = dao.positions.getValue(1)

        // The first due date is the one it already had, now written explicitly.
        repo.save(saved.copy(termMonths = 12, firstDueDate = LocalDate.of(2025, 2, 1)), today)

        // The installment of 1 April is late: only a change of the due dates assumes that the past was paid.
        assertEquals(listOf(1, 2), recordedInstallments())
    }

    @Test
    fun savingAPositionWritesAllItsPaymentsInsideOneTransaction() = runBlocking {
        repo.save(position(LocalDate.of(2020, 1, 1)).copy(autoPay = true), today)

        assertTrue("payments were written outside a transaction: ${dao.unsafeWrites}", dao.unsafeWrites.isEmpty())
        assertEquals(12, dao.payments.size)
    }

    @Test
    fun automaticRecordingNeverOverwritesARecordAlreadyThere() = runBlocking {
        repo.save(position(LocalDate.of(2025, 1, 1)).copy(autoPay = true), today)
        // The user records a partial payment for installment 2 while the automatic one is running.
        repo.recordPayment(1, 2, 10.0, today)
        dao.deletePayment(1, 3)

        repo.syncDueDates(today)

        assertTrue(dao.payments.getValue(1L to 2).partial)
        assertEquals(10.0, dao.payments.getValue(1L to 2).amount, 1e-9)
        assertEquals(3, dao.payments.getValue(1L to 3).installmentNumber)
    }

    @Test
    fun movingTheStartLaterRemovesAssumedPaymentsNoLongerDue() = runBlocking {
        repo.save(position(LocalDate.of(2025, 1, 1)), today)

        repo.save(dao.positions.getValue(1).copy(startDate = LocalDate.of(2025, 3, 1)), today)

        assertEquals(listOf(1), recordedInstallments())
    }

    /** One thing the user can do with the position from the screens; returns the installment they recorded, if any. */
    private suspend fun act(random: Random): Int? {
        val current = dao.positions.getValue(1)
        val number = random.nextInt(1, current.termMonths + 1)
        when (random.nextInt(7)) {
            0 -> repo.recordPayment(1, number, random.nextInt(1, 150_00) / 100.0, today.minusDays(random.nextLong(60)))
            1 -> repo.voidPayment(1, number)
            2 -> repo.save(current.copy(autoPay = !current.autoPay), today)
            3 -> repo.save(current.copy(termMonths = random.nextInt(1, 25)), today)
            4 -> repo.save(current.copy(startDate = today.minusMonths(random.nextLong(12))), today)
            5 -> repo.save(current.copy(rateChanges = listOf(RateChange(number, random.nextInt(20).toDouble()))), today)
            else -> {
                val repayable = Amortization.repayable(current, dao.paymentsFor(1), today)
                val amount = Amortization.toCents(repayable.amount * random.nextDouble())
                val extra = Prepayment(today, amount, PrepaymentEffect.entries.random(random), repayable.fromInstallment)
                // Entered, or deleted if there is one already.
                repo.save(current.copy(prepayments = listOf(extra).filter { it.amount > 0 && current.prepayments.isEmpty() }), today)
            }
        }
        return number.takeIf { dao.payments[1L to it]?.automatic == false }
    }

    @Test
    fun whateverIsDoneTheRecordsOfTheUserStayAndNothingIsRecordedAheadOfTime() = runBlocking {
        val random = Random(20261226)
        repeat(300) {
            dao.positions.clear()
            dao.payments.clear()
            repo.save(position(today.minusMonths(random.nextLong(12))).copy(id = 1, autoPay = random.nextBoolean()), today)
            val mine = mutableMapOf<Int, Payment>()
            repeat(15) {
                act(random)?.let { number -> mine[number] = dao.payments.getValue(1L to number) }

                val position = dao.positions.getValue(1)
                val payments = dao.paymentsFor(1)
                val summary = Amortization.summarize(position, payments, today)
                mine.forEach { (number, record) -> assertEquals(record, dao.payments[1L to number]) }
                assertTrue(payments.filter { it.automatic }.all { it.installmentNumber <= Amortization.dueCount(position, today) })
                assertTrue("$summary", summary.balance in 0.0..position.principal)
                // Nothing left to pay means that every installment is settled, and the other way round.
                assertEquals("$summary", summary.isClosed, Analytics.openInstallments(position, payments).isEmpty())
                // Saving again without changing anything does nothing.
                repo.save(position, today)
                assertEquals(payments, dao.paymentsFor(1))
            }
        }
    }
}
