package com.drsprojects.monitoraggiocreditidebiti.data

import com.drsprojects.monitoraggiocreditidebiti.domain.Amortization
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Every method that writes more than one row runs inside [transactor]: the app can be killed or
 * another writer (reminder worker, notification action) can run at any time, and the ledger must
 * never be left half updated.
 */
class LedgerRepository(
    private val dao: LedgerDao,
    private val transactor: Transactor = NoTransaction,
) {

    val positions: Flow<List<Position>> = dao.observePositions()

    /** Recorded payments, without the voided ones (those only mean "deliberately unpaid"). */
    val payments: Flow<List<Payment>> = dao.observePayments()

    fun observePosition(id: Long): Flow<Position?> = dao.observePosition(id)

    fun observeRecordedInstallments(positionId: Long): Flow<List<Int>> = dao.observeRecordedInstallments(positionId)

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

    suspend fun addAttachment(attachment: Attachment) {
        dao.saveAttachment(attachment)
    }

    suspend fun removeAttachment(attachment: Attachment) {
        dao.deleteAttachment(attachment)
    }

    suspend fun save(position: Position, today: LocalDate = LocalDate.now()) {
        transactor.run {
            val previous = if (position.id != 0L) dao.positionOnce(position.id) else null
            val newId = dao.save(position)
            if (previous == null) {
                val saved = if (position.id == 0L) position.copy(id = newId) else position
                dao.recordPayments(Amortization.assumedPastPayments(saved, emptyList(), today))
            } else if (Amortization.scheduleChanged(previous, position)) {
                val result = Amortization.reconcile(position, dao.paymentsFor(position.id), today)
                result.toDelete.forEach { dao.deletePayment(position.id, it) }
                dao.recordPayments(result.toUpdate)
                if (previous.startDate != position.startDate ||
                    previous.firstDueDate != position.firstDueDate
                ) {
                    val existing = dao.paymentsFor(position.id)
                    dao.recordPayments(Amortization.assumedPastPayments(position, existing, today, previous))
                }
            }
            syncDueDates(today)
        }
    }

    suspend fun exportBackup(currency: String = Backup.DEFAULT_CURRENCY): String = Backup.export(
        dao.positionsOnce(),
        dao.paymentsOnce(),
        dao.incomesOnce(),
        dao.subscriptionsOnce(),
        currency,
    )

    /**
     * Replaces all the data with the backup. Returns what was restored, so the caller can apply the rest.
     * The documents are not in the file: the ones of the loans it brings back are kept.
     */
    suspend fun importBackup(text: String): Backup.Content {
        val content = Backup.import(text)
        transactor.run {
            val documents = documentsOf(content.positions)
            dao.replaceData(content.positions, content.payments, content.incomes, content.subscriptions)
            documents.forEach { dao.saveAttachment(it) }
            syncDueDates()
        }
        return content
    }

    /**
     * The documents attached to the loans that are also in [restored]. The ID alone is not enough: in a file made on
     * another phone it can belong to a different loan, so the name or the start date must match too (either may
     * have been edited after the backup).
     */
    private suspend fun documentsOf(restored: List<Position>): List<Attachment> {
        val current = dao.positionsOnce().associateBy { it.id }
        val kept = restored.filter { position ->
            current[position.id]?.let {
                it.type == position.type && (it.name == position.name || it.startDate == position.startDate)
            } == true
        }.map { it.id }.toSet()
        return dao.attachmentsOnce().filter { it.positionId in kept }
    }

    /** Names of the stored files that belong to a document: all the others can be deleted. */
    suspend fun documentFiles(): Set<String> = dao.attachmentsOnce().map { it.fileName }.toSet()

    suspend fun archive(position: Position) {
        dao.save(position.copy(archived = true))
    }

    suspend fun restore(position: Position, today: LocalDate = LocalDate.now()) {
        transactor.run {
            dao.save(position.copy(archived = false))
            syncDueDates(today)
        }
    }

    /**
     * Deletes an archived position with its payments and documents. Returns the documents, whose files are left to
     * remove: none when the position is not archived, because then nothing was deleted.
     */
    suspend fun delete(position: Position): List<Attachment> = transactor.run {
        if (dao.positionOnce(position.id)?.archived != true) return@run emptyList()
        val documents = dao.attachmentsFor(position.id)
        dao.clearPayments(position.id)
        dao.delete(position)
        documents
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

    /**
     * Records the automatic payments that fell due. Existing records always win: the user (or the
     * notification action) may write a payment while this runs.
     */
    suspend fun syncDueDates(today: LocalDate = LocalDate.now()): Int = transactor.run {
        val paymentsByPosition = dao.paymentsOnce().groupBy { it.positionId }
        val missing = dao.positionsOnce().flatMap {
            Amortization.automaticPayments(it, paymentsByPosition[it.id].orEmpty(), today)
        }
        if (missing.isNotEmpty()) dao.insertMissingPayments(missing)
        missing.size
    }

    companion object {
        fun create(database: AppDatabase) = LedgerRepository(database.dao(), RoomTransactor(database))
    }
}
