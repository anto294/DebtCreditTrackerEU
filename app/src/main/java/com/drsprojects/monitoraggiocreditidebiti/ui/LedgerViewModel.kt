package com.drsprojects.monitoraggiocreditidebiti.ui

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.drsprojects.monitoraggiocreditidebiti.container
import com.drsprojects.monitoraggiocreditidebiti.data.Attachment
import com.drsprojects.monitoraggiocreditidebiti.data.AttachmentFiles
import com.drsprojects.monitoraggiocreditidebiti.data.Income
import com.drsprojects.monitoraggiocreditidebiti.data.LedgerRepository
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.Subscription
import com.drsprojects.monitoraggiocreditidebiti.data.runCatchingCancellable
import com.drsprojects.monitoraggiocreditidebiti.domain.Installment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Translated message to show, with an optional number. */
data class UiMessage(@StringRes val textRes: Int, val number: Int = 0)

/**
 * One-off results of an operation, delivered exactly once to whoever is on screen. They are events and
 * not state: a rotation must not replay them.
 */
enum class LedgerEvent {
    /** A position was saved from its form: the form can close. */
    SAVED,

    /** The position was archived or deleted from its detail screen: the screen can close. */
    ARCHIVED,
    DELETED,

    /** A write failed and nothing was changed. */
    FAILED,
}

/**
 * The ledger: positions, payments, incomes, subscriptions and attachments. Settings are in
 * [SettingsViewModel] and the backup in [BackupViewModel].
 */
class LedgerViewModel(
    application: Application,
    private val repository: LedgerRepository,
) : AndroidViewModel(application) {

    private val _events = Channel<LedgerEvent>(Channel.BUFFERED)
    val events: Flow<LedgerEvent> = _events.receiveAsFlow()

    /**
     * Runs a write in the scope of the ViewModel, so that a rotation cannot cancel it halfway.
     * [onSuccess] is sent as an event; a failure is always reported with [LedgerEvent.FAILED].
     */
    private fun write(onSuccess: LedgerEvent? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            val result = runCatchingCancellable { block() }
            val event = if (result.isSuccess) onSuccess else LedgerEvent.FAILED
            if (event != null) _events.send(event)
        }
    }

    /** Null until the database is read for the first time: an empty list would say that there are no debts. */
    val positions: StateFlow<List<Position>?> = repository.positions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Null until the database is read for the first time, as [positions]. */
    val payments: StateFlow<List<Payment>?> = repository.payments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val incomes: StateFlow<List<Income>> = repository.incomes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveIncome(income: Income) = write { repository.saveIncome(income) }

    fun deleteIncome(income: Income) = write { repository.deleteIncome(income) }

    val subscriptions: StateFlow<List<Subscription>> = repository.subscriptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveSubscription(subscription: Subscription) = write { repository.saveSubscription(subscription) }

    fun deleteSubscription(subscription: Subscription) = write { repository.deleteSubscription(subscription) }

    // Current date

    private val _today = MutableStateFlow(LocalDate.now())

    /** Date used by the screens for due and overdue installments. */
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    /** Call on every return to the foreground: the day may have changed. */
    fun onResumed() {
        _today.value = LocalDate.now()
        // Not an action of the user: a failure must not show a message or leave an event for later.
        viewModelScope.launch { runCatchingCancellable { repository.syncDueDates() } }
    }

    // Positions and payments

    fun observePosition(id: Long): Flow<Position?> = repository.observePosition(id)

    /** Installments the automatic recording leaves alone: the ones with any record, voided ones included. */
    fun observeRecordedInstallments(id: Long): Flow<List<Int>> = repository.observeRecordedInstallments(id)

    /** Inserts if id == 0, otherwise updates. Closes the form: see [LedgerEvent.SAVED]. */
    fun save(position: Position) = write(LedgerEvent.SAVED) { repository.save(position) }

    /** Saves a change to the schedule (rate, extra repayment) without leaving the screen. */
    fun updateSchedule(position: Position) = write { repository.save(position) }

    fun archive(position: Position) = write(LedgerEvent.ARCHIVED) { repository.archive(position) }

    fun restore(position: Position) = write { repository.restore(position) }

    /** Only archived positions are deleted. Closes the detail screen when it was open: see [LedgerEvent.DELETED]. */
    fun delete(position: Position) = write(LedgerEvent.DELETED) {
        // The rows are removed with the position; the files are removed here.
        val documents = repository.delete(position)
        withContext(Dispatchers.IO) { documents.forEach(attachmentFiles::delete) }
    }

    // Attachments

    private val attachmentFiles = AttachmentFiles(application)

    private val _attachmentError = MutableStateFlow(false)

    /** True when the last attempt to attach a file failed. */
    val attachmentError: StateFlow<Boolean> = _attachmentError.asStateFlow()

    fun dismissAttachmentError() {
        _attachmentError.value = false
    }

    fun observeAttachments(positionId: Long): Flow<List<Attachment>> = repository.observeAttachments(positionId)

    fun addAttachment(position: Position, source: Uri) {
        viewModelScope.launch {
            // To the end even if the app is closed meanwhile: stopped halfway it would leave a copy of the file that
            // no document refers to, and that nothing removes.
            val outcome = withContext(NonCancellable) {
                runCatchingCancellable {
                    val copied = withContext(Dispatchers.IO) { attachmentFiles.copy(source) }
                    try {
                        repository.addAttachment(
                            Attachment(
                                positionId = position.id,
                                name = copied.name,
                                mimeType = copied.mimeType,
                                fileName = copied.fileName,
                            ),
                        )
                    } catch (e: Exception) {
                        // The row was not written (the position may be gone): do not leave the file behind.
                        withContext(Dispatchers.IO) { attachmentFiles.delete(copied.fileName) }
                        throw e
                    }
                }
            }
            if (outcome.isFailure) _attachmentError.value = true
        }
    }

    fun removeAttachment(attachment: Attachment) = write {
        repository.removeAttachment(attachment)
        withContext(Dispatchers.IO) { attachmentFiles.delete(attachment) }
    }

    fun viewIntent(attachment: Attachment) = attachmentFiles.viewIntent(attachment)

    /** Quick action: records the full installment with today's date. */
    fun markPaid(position: Position, installment: Installment) =
        recordPayment(position, installment, installment.amount, LocalDate.now())

    /** Manual payment with chosen amount and date. */
    fun recordPayment(position: Position, installment: Installment, amount: Double, date: LocalDate) =
        write { repository.recordPayment(position.id, installment.number, amount, date) }

    fun voidPayment(position: Position, installment: Installment) =
        write { repository.voidPayment(position.id, installment.number) }

    companion object {
        /** Builds the ViewModel with the repository of the application container. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                LedgerViewModel(application, application.container.repository)
            }
        }
    }
}
