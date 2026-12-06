package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Attachment
import com.drsprojects.monitoraggiocreditidebiti.data.Income
import com.drsprojects.monitoraggiocreditidebiti.data.LedgerDao
import com.drsprojects.monitoraggiocreditidebiti.data.LedgerRepository
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.data.Subscription
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** In-memory DAO for testing the repository without an emulator. */
private class FakeDao : LedgerDao {
    val positions = mutableMapOf<Long, Position>()
    val payments = mutableMapOf<Pair<Long, Int>, Payment>()

    override fun observePositions(): Flow<List<Position>> = flowOf(positions.values.toList())
    override fun observePosition(id: Long): Flow<Position?> = flowOf(positions[id])
    override fun observePayments(): Flow<List<Payment>> = flowOf(payments.values.toList())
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

class RepositoryTest {

    private val dao = FakeDao()
    private val repo = LedgerRepository(dao)
    private val today = LocalDate.of(2025, 4, 15)

    private fun position(startDate: LocalDate) = Position(
        type = PositionType.DEBT,
        name = "Prestito",
        counterparty = "Banca",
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
        repo.delete(dao.positions.getValue(1))
        assertEquals(1, dao.positions.size) // active: cannot be deleted

        repo.archive(dao.positions.getValue(1))
        repo.restore(dao.positions.getValue(1), today)
        assertEquals(false, dao.positions.getValue(1).archived)

        repo.archive(dao.positions.getValue(1))
        repo.delete(dao.positions.getValue(1))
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
    fun movingTheStartLaterRemovesAssumedPaymentsNoLongerDue() = runBlocking {
        repo.save(position(LocalDate.of(2025, 1, 1)), today)

        repo.save(dao.positions.getValue(1).copy(startDate = LocalDate.of(2025, 3, 1)), today)

        assertEquals(listOf(1), recordedInstallments())
    }
}
