package com.drsprojects.monitoraggiocreditidebiti.data

import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class LedgerRepository(private val dao: LedgerDao) {

    val positions: Flow<List<Position>> = dao.observePositions()

    val payments: Flow<List<Payment>> =
        dao.observePayments().map { list -> list.filterNot { it.voided } }

    fun observePosition(id: Long): Flow<Position?> = dao.observePosition(id)

    val incomes: Flow<List<Income>> = dao.observeIncomes()

    /** Inserts if id == 0, otherwise updates. */
    suspend fun saveIncome(income: Income) {
        dao.saveIncome(income)
    }

    suspend fun deleteIncome(income: Income) {
        dao.deleteIncome(income)
    }

    val subscriptions: Flow<List<Subscription>> = dao.observeSubscriptions()

    /** Inserts if id == 0, otherwise updates. */
    suspend fun saveSubscription(subscription: Subscription) {
        dao.saveSubscription(subscription)
    }

    suspend fun deleteSubscription(subscription: Subscription) {
        dao.deleteSubscription(subscription)
    }

    fun observeAttachments(positionId: Long): Flow<List<Attachment>> = dao.observeAttachments(positionId)

    suspend fun attachmentsFor(positionId: Long): List<Attachment> = dao.attachmentsFor(positionId)

    suspend fun addAttachment(attachment: Attachment) {
        dao.saveAttachment(attachment)
    }

    suspend fun removeAttachment(attachment: Attachment) {
        dao.deleteAttachment(attachment)
    }

    suspend fun save(position: Position, today: LocalDate = LocalDate.now()) {
        val previous = if (position.id != 0L) dao.positionOnce(position.id) else null
        val newId = dao.save(position)
        if (previous == null) {
            val saved = if (position.id == 0L) position.copy(id = newId) else position
            recordAll(Amortization.assumedPastPayments(saved, emptyList(), today))
        } else if (Amortization.scheduleChanged(previous, position)) {
            val result = Amortization.reconcile(position, dao.paymentsFor(position.id), today)
            result.toDelete.forEach { dao.deletePayment(position.id, it) }
            recordAll(result.toUpdate)
            if (previous.startDate != position.startDate ||
                previous.firstDueDate != position.firstDueDate
            ) {
                val existing = dao.paymentsFor(position.id)
                recordAll(Amortization.assumedPastPayments(position, existing, today, previous))
            }
        }
        syncDueDates(today)
    }

    suspend fun exportBackup(): String = Backup.export(
        dao.positionsOnce(),
        dao.paymentsOnce(),
        dao.incomesOnce(),
        dao.subscriptionsOnce(),
    )

    suspend fun importBackup(text: String): Int {
        val content = Backup.import(text)
        dao.replaceData(content.positions, content.payments, content.incomes, content.subscriptions)
        syncDueDates()
        return content.positions.size
    }

    private suspend fun recordAll(payments: List<Payment>) {
        payments.forEach { dao.recordPayment(it) }
    }

    suspend fun archive(position: Position) {
        dao.save(position.copy(archived = true))
    }

    suspend fun restore(position: Position, today: LocalDate = LocalDate.now()) {
        dao.save(position.copy(archived = false))
        syncDueDates(today)
    }

    suspend fun delete(position: Position) {
        if (dao.positionOnce(position.id)?.archived != true) return
        dao.clearPayments(position.id)
        dao.delete(position)
    }

    suspend fun recordPayment(positionId: Long, installmentNumber: Int, amount: Double, date: LocalDate) {
        val installment = dao.positionOnce(positionId)
            ?.let { Amortization.schedule(it).getOrNull(installmentNumber - 1) }
        dao.recordPayment(
            Payment(
                positionId = positionId,
                installmentNumber = installmentNumber,
                paidOn = date,
                amount = amount,
                partial = installment != null && Amortization.isPartial(amount, installment),
            )
        )
    }

    suspend fun voidPayment(positionId: Long, installmentNumber: Int) {
        dao.recordPayment(
            Payment(
                positionId = positionId,
                installmentNumber = installmentNumber,
                paidOn = LocalDate.now(),
                amount = 0.0,
                voided = true,
            )
        )
    }

    suspend fun syncDueDates(today: LocalDate = LocalDate.now()): Int {
        val paymentsByPosition = dao.paymentsOnce().groupBy { it.positionId }
        var recorded = 0
        for (p in dao.positionsOnce()) {
            val newPayments = Amortization.automaticPayments(p, paymentsByPosition[p.id].orEmpty(), today)
            newPayments.forEach { dao.recordPayment(it) }
            recorded += newPayments.size
        }
        return recorded
    }
}
