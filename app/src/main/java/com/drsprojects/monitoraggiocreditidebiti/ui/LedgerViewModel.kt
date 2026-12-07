package com.drsprojects.monitoraggiocreditidebiti.ui

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.container
import com.drsprojects.monitoraggiocreditidebiti.data.Attachment
import com.drsprojects.monitoraggiocreditidebiti.data.AttachmentFiles
import com.drsprojects.monitoraggiocreditidebiti.data.Backup
import com.drsprojects.monitoraggiocreditidebiti.data.BackupCrypto
import com.drsprojects.monitoraggiocreditidebiti.data.CloudBackupPreferences
import com.drsprojects.monitoraggiocreditidebiti.data.Income
import com.drsprojects.monitoraggiocreditidebiti.data.LedgerRepository
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.Subscription
import com.drsprojects.monitoraggiocreditidebiti.data.WrongPasswordException
import com.drsprojects.monitoraggiocreditidebiti.data.runCatchingCancellable
import com.drsprojects.monitoraggiocreditidebiti.domain.Installment
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderPreferences
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderSettings
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderWorker
import com.drsprojects.monitoraggiocreditidebiti.security.AppLock
import com.drsprojects.monitoraggiocreditidebiti.security.LockPreferences
import com.drsprojects.monitoraggiocreditidebiti.widget.NextDueWidget
import kotlinx.coroutines.Dispatchers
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

    val positions: StateFlow<List<Position>> = repository.positions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val payments: StateFlow<List<Payment>> = repository.payments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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

    // Theme

    private val themePreferences = ThemePreferences(application)
    private val _theme = MutableStateFlow(themePreferences.load())
    val theme: StateFlow<ThemeSettings> = _theme.asStateFlow()

    fun setThemeMode(mode: ThemeMode) = updateTheme(_theme.value.copy(mode = mode))

    fun setPalette(palette: ColorPalette) = updateTheme(_theme.value.copy(palette = palette))

    private fun updateTheme(settings: ThemeSettings) {
        _theme.value = settings
        themePreferences.save(settings)
    }

    // Currency

    private val currencyPreferences = CurrencyPreferences(application)
    private val _currency = MutableStateFlow(currencyPreferences.code)
    val currency: StateFlow<String> = _currency.asStateFlow()

    /** Only relabels the amounts: they are not converted. */
    fun setCurrency(code: String) {
        if (Currencies.isValid(code)) applyCurrency(code)
    }

    private fun applyCurrency(code: String) {
        currencyPreferences.code = code
        Format.currencyCode = code
        _currency.value = code
        NextDueWidget.update(getApplication())
    }

    // Backup to the Google account

    private val cloudBackupPreferences = CloudBackupPreferences(application)
    private val _cloudBackup = MutableStateFlow(cloudBackupPreferences.enabled)
    val cloudBackup: StateFlow<Boolean> = _cloudBackup.asStateFlow()

    fun setCloudBackup(enabled: Boolean) {
        cloudBackupPreferences.enabled = enabled
        _cloudBackup.value = enabled
    }

    // First run notice

    private val noticePreferences = NoticePreferences(application)
    private val _noticeAccepted = MutableStateFlow(noticePreferences.accepted)
    val noticeAccepted: StateFlow<Boolean> = _noticeAccepted.asStateFlow()

    fun acceptNotice() {
        noticePreferences.accepted = true
        _noticeAccepted.value = true
    }

    // App lock

    private val lockPreferences = LockPreferences(application)
    private val _lockEnabled = MutableStateFlow(lockPreferences.enabled)
    val lockEnabled: StateFlow<Boolean> = _lockEnabled.asStateFlow()
    private val _unlocked = MutableStateFlow(!lockPreferences.enabled)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()
    private var leftAt: Long? = null

    fun setLockEnabled(enabled: Boolean) {
        lockPreferences.enabled = enabled
        _lockEnabled.value = enabled
        _unlocked.value = true
        if (enabled) {
            // Notifications already posted show names and amounts: remove them (the dot comes back right away).
            NotificationManagerCompat.from(getApplication()).cancelAll()
            ReminderWorker.runNow(getApplication())
        }
    }

    fun unlock() {
        _unlocked.value = true
    }

    fun onBackgrounded() {
        // If already locked there is no need to remember when the app was left.
        if (_unlocked.value) leftAt = SystemClock.elapsedRealtime()
    }

    fun onForegrounded() {
        if (AppLock.shouldLock(_lockEnabled.value, leftAt, SystemClock.elapsedRealtime())) {
            _unlocked.value = false
        }
        leftAt = null
    }

    // Reminders

    private val reminderPreferences = ReminderPreferences(application)
    private val _reminders = MutableStateFlow(reminderPreferences.load())
    val reminders: StateFlow<ReminderSettings> = _reminders.asStateFlow()

    fun setReminders(settings: ReminderSettings) {
        _reminders.value = settings
        reminderPreferences.save(settings)
        ReminderWorker.schedule(getApplication(), settings.isActive)
    }

    // Backup

    private val _backupMessage = MutableStateFlow<UiMessage?>(null)
    /** Outcome of the last backup operation. */
    val backupMessage: StateFlow<UiMessage?> = _backupMessage.asStateFlow()

    /** @param password if not empty the file is encrypted with it; it is wiped when done. */
    fun exportBackup(destination: Uri, password: CharArray = CharArray(0)) {
        viewModelScope.launch {
            _backupMessage.value = runCatchingCancellable {
                val plain = repository.exportBackup(Format.currencyCode)
                withContext(Dispatchers.IO) {
                    val text = if (password.isEmpty()) plain else BackupCrypto.encrypt(plain, password)
                    val resolver = getApplication<Application>().contentResolver
                    checkNotNull(resolver.openOutputStream(destination, "wt")).use { it.write(text.toByteArray()) }
                }
                UiMessage(R.string.backup_saved)
            }.also { password.fill('\u0000') }.getOrElse { UiMessage(R.string.backup_failed) }
        }
    }

    private val _passwordRequest = MutableStateFlow<Uri?>(null)
    /** File waiting for the password of an encrypted backup. */
    val passwordRequest: StateFlow<Uri?> = _passwordRequest.asStateFlow()

    fun cancelPasswordRequest() {
        _passwordRequest.value = null
    }

    /**
     * @param password needed only if the file is encrypted: if missing it is requested through
     * [passwordRequest]. It is wiped when done.
     */
    fun importBackup(source: Uri, password: CharArray? = null) {
        viewModelScope.launch {
            val outcome = runCatchingCancellable {
                val raw = withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    checkNotNull(resolver.openInputStream(source)).use(Backup::read)
                }
                val text = if (BackupCrypto.isEncrypted(raw)) {
                    if (password == null) {
                        _passwordRequest.value = source
                        return@launch
                    }
                    withContext(Dispatchers.Default) { BackupCrypto.decrypt(raw, password) }
                } else {
                    raw
                }
                _passwordRequest.value = null
                val restored = repository.importBackup(text)
                // The amounts of the file are in its currency (the euro for the backups made before the choice existed).
                if (restored.currency != Format.currencyCode) applyCurrency(restored.currency)
                val count = restored.positions.size
                // Restoring replaces every position: files of the old ones are no longer reachable.
                withContext(Dispatchers.IO) { attachmentFiles.purgeExcept(emptySet()) }
                UiMessage(R.string.restore_succeeded, count)
            }
            password?.fill('\u0000')
            _backupMessage.value = outcome.getOrElse {
                // A wrong password keeps the request open so that the user can try again.
                if (it is WrongPasswordException) {
                    UiMessage(R.string.backup_wrong_password)
                } else {
                    _passwordRequest.value = null
                    UiMessage(R.string.restore_failed)
                }
            }
        }
    }

    // Positions and payments

    fun observePosition(id: Long): Flow<Position?> = repository.observePosition(id)

    /** Inserts if id == 0, otherwise updates. Closes the form: see [LedgerEvent.SAVED]. */
    fun save(position: Position) = write(LedgerEvent.SAVED) { repository.save(position) }

    /** Saves a change to the schedule (rate, extra repayment) without leaving the screen. */
    fun updateSchedule(position: Position) = write { repository.save(position) }

    fun archive(position: Position) = write(LedgerEvent.ARCHIVED) { repository.archive(position) }

    fun restore(position: Position) = write { repository.restore(position) }

    /** Only archived positions are deleted. Closes the detail screen when it was open: see [LedgerEvent.DELETED]. */
    fun delete(position: Position) = write(LedgerEvent.DELETED) {
        val attachments = repository.attachmentsFor(position.id)
        repository.delete(position)
        // The rows are removed with the position; the files are removed here.
        withContext(Dispatchers.IO) { attachments.forEach(attachmentFiles::delete) }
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
            val outcome = runCatchingCancellable {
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
