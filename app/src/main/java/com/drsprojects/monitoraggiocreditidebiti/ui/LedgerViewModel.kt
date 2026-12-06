package com.drsprojects.monitoraggiocreditidebiti.ui

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.AppDatabase
import com.drsprojects.monitoraggiocreditidebiti.data.Attachment
import com.drsprojects.monitoraggiocreditidebiti.data.AttachmentFiles
import com.drsprojects.monitoraggiocreditidebiti.data.Backup
import com.drsprojects.monitoraggiocreditidebiti.data.BackupCrypto
import com.drsprojects.monitoraggiocreditidebiti.data.WrongPasswordException
import com.drsprojects.monitoraggiocreditidebiti.data.Income
import com.drsprojects.monitoraggiocreditidebiti.data.LedgerRepository
import com.drsprojects.monitoraggiocreditidebiti.data.Payment
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.Subscription
import com.drsprojects.monitoraggiocreditidebiti.domain.Installment
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderPreferences
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderSettings
import com.drsprojects.monitoraggiocreditidebiti.notifications.ReminderWorker
import com.drsprojects.monitoraggiocreditidebiti.security.AppLock
import com.drsprojects.monitoraggiocreditidebiti.security.LockPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Translated message to show, with an optional number. */
data class UiMessage(@StringRes val textRes: Int, val number: Int = 0)

class LedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LedgerRepository.create(AppDatabase.get(application))

    val positions: StateFlow<List<Position>> = repository.positions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val payments: StateFlow<List<Payment>> = repository.payments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val incomes: StateFlow<List<Income>> = repository.incomes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveIncome(income: Income) {
        viewModelScope.launch { repository.saveIncome(income) }
    }

    fun deleteIncome(income: Income) {
        viewModelScope.launch { repository.deleteIncome(income) }
    }

    val subscriptions: StateFlow<List<Subscription>> = repository.subscriptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveSubscription(subscription: Subscription) {
        viewModelScope.launch { repository.saveSubscription(subscription) }
    }

    fun deleteSubscription(subscription: Subscription) {
        viewModelScope.launch { repository.deleteSubscription(subscription) }
    }

    // Current date

    private val _today = MutableStateFlow(LocalDate.now())
    /** Date used by the screens for due and overdue installments. */
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    /** Call on every return to the foreground: the day may have changed. */
    fun onResumed() {
        _today.value = LocalDate.now()
        viewModelScope.launch { repository.syncDueDates() }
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
        ReminderWorker.schedule(getApplication(), settings.enabled)
    }

    // Backup

    private val _backupMessage = MutableStateFlow<UiMessage?>(null)
    /** Outcome of the last backup operation. */
    val backupMessage: StateFlow<UiMessage?> = _backupMessage.asStateFlow()

    /** @param password if not empty the file is encrypted with it. */
    fun exportBackup(destination: Uri, password: CharArray = CharArray(0)) {
        viewModelScope.launch {
            _backupMessage.value = runCatching {
                val plain = repository.exportBackup()
                withContext(Dispatchers.IO) {
                    val text = if (password.isEmpty()) plain else BackupCrypto.encrypt(plain, password)
                    val resolver = getApplication<Application>().contentResolver
                    checkNotNull(resolver.openOutputStream(destination, "wt")).use { it.write(text.toByteArray()) }
                }
                UiMessage(R.string.backup_saved)
            }.getOrElse { UiMessage(R.string.backup_failed) }
        }
    }

    private val _passwordRequest = MutableStateFlow<Uri?>(null)
    /** File waiting for the password of an encrypted backup. */
    val passwordRequest: StateFlow<Uri?> = _passwordRequest.asStateFlow()

    fun cancelPasswordRequest() {
        _passwordRequest.value = null
    }

    /** @param password needed only if the file is encrypted: if missing it is requested through [passwordRequest]. */
    fun importBackup(source: Uri, password: CharArray? = null) {
        viewModelScope.launch {
            _backupMessage.value = runCatching {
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
                val count = repository.importBackup(text).positions.size
                // Restoring replaces every position: files of the old ones are no longer reachable.
                withContext(Dispatchers.IO) { attachmentFiles.purgeExcept(emptySet()) }
                UiMessage(R.string.restore_succeeded, count)
            }.getOrElse {
                // A wrong password keeps the request open so that the user can try again.
                if (it is WrongPasswordException) UiMessage(R.string.backup_wrong_password) else {
                    _passwordRequest.value = null
                    UiMessage(R.string.restore_failed)
                }
            }
        }
    }

    // Positions and payments

    fun observePosition(id: Long): Flow<Position?> = repository.observePosition(id)

    /** Inserts if id == 0, otherwise updates. */
    fun save(position: Position, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.save(position)
            onDone()
        }
    }

    fun archive(position: Position, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.archive(position)
            onDone()
        }
    }

    fun restore(position: Position) {
        viewModelScope.launch { repository.restore(position) }
    }

    fun delete(position: Position, onDone: () -> Unit) {
        viewModelScope.launch {
            val attachments = repository.attachmentsFor(position.id)
            repository.delete(position)
            // The rows are removed with the position; the files are removed here.
            withContext(Dispatchers.IO) { attachments.forEach(attachmentFiles::delete) }
            onDone()
        }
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
            runCatching {
                val copied = withContext(Dispatchers.IO) { attachmentFiles.copy(source) }
                repository.addAttachment(
                    Attachment(
                        positionId = position.id,
                        name = copied.name,
                        mimeType = copied.mimeType,
                        fileName = copied.fileName,
                    ),
                )
            }.onFailure { _attachmentError.value = true }
        }
    }

    fun removeAttachment(attachment: Attachment) {
        viewModelScope.launch {
            repository.removeAttachment(attachment)
            withContext(Dispatchers.IO) { attachmentFiles.delete(attachment) }
        }
    }

    fun viewIntent(attachment: Attachment) = attachmentFiles.viewIntent(attachment)

    /** Quick action: records the full installment with today's date. */
    fun markPaid(position: Position, installment: Installment) =
        recordPayment(position, installment, installment.amount, LocalDate.now())

    /** Manual payment with chosen amount and date. */
    fun recordPayment(position: Position, installment: Installment, amount: Double, date: LocalDate) {
        viewModelScope.launch { repository.recordPayment(position.id, installment.number, amount, date) }
    }

    fun voidPayment(position: Position, installment: Installment) {
        viewModelScope.launch { repository.voidPayment(position.id, installment.number) }
    }
}
