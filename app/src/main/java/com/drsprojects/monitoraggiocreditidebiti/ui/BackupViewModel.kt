package com.drsprojects.monitoraggiocreditidebiti.ui

import android.app.Application
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.container
import com.drsprojects.monitoraggiocreditidebiti.data.AttachmentFiles
import com.drsprojects.monitoraggiocreditidebiti.data.Backup
import com.drsprojects.monitoraggiocreditidebiti.data.BackupCrypto
import com.drsprojects.monitoraggiocreditidebiti.data.LedgerRepository
import com.drsprojects.monitoraggiocreditidebiti.data.WrongPasswordException
import com.drsprojects.monitoraggiocreditidebiti.data.runCatchingCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Export and restore of the backup file, with its optional password. */
class BackupViewModel(
    application: Application,
    private val repository: LedgerRepository,
    private val settings: AppSettings,
) : AndroidViewModel(application) {

    private val attachmentFiles = AttachmentFiles(application)

    private val _backupMessage = MutableStateFlow<UiMessage?>(null)

    /** Outcome of the last backup operation. */
    val backupMessage: StateFlow<UiMessage?> = _backupMessage.asStateFlow()

    private val _busy = MutableStateFlow(false)

    /** True while a file is written or read: turning a password into a key takes seconds on a slow phone. */
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private var job: Job? = null

    /** Runs one operation at a time: a second tap while the first one is running is ignored. */
    private fun work(block: suspend () -> Unit) {
        if (_busy.value) return
        _busy.value = true
        // Not in a "finally" of the block: cancelled before it starts, it would never get there.
        job = viewModelScope.launch { block() }.apply { invokeOnCompletion { _busy.value = false } }
    }

    // The password of the export in progress, while the user picks where to save the file. It is kept here and not
    // in the screen, which a rotation builds again: the password was lost and the file written in the clear.
    // It is never part of the saved state, because Android writes that to disk.
    private var exportPassword: CharArray? = null

    private val _exportDestination = MutableStateFlow<Uri?>(null)

    /** A file already chosen whose password is no longer known: it has to be asked again. */
    val exportDestination: StateFlow<Uri?> = _exportDestination.asStateFlow()

    /** First step of the export: the password, empty for a file that is not encrypted. */
    fun chooseExportPassword(password: CharArray) {
        exportPassword?.fill('\u0000')
        exportPassword = password
    }

    /** Second step: the file chosen by the user, null if they gave up. */
    fun exportTo(destination: Uri?) {
        val password = exportPassword
        exportPassword = null
        when {
            destination == null -> password?.fill('\u0000')
            // The process was closed while the file was being chosen: never assume that there was no password.
            password == null -> _exportDestination.value = destination
            else -> {
                _exportDestination.value = null
                exportBackup(destination, password)
            }
        }
    }

    /** The user does not want to type the password again: the file just created stays empty, so it is removed. */
    fun cancelExport() {
        val destination = _exportDestination.value ?: return
        _exportDestination.value = null
        viewModelScope.launch(Dispatchers.IO) {
            runCatchingCancellable {
                DocumentsContract.deleteDocument(getApplication<Application>().contentResolver, destination)
            }
        }
    }

    /** @param password if not empty the file is encrypted with it; it is wiped when done. */
    private fun exportBackup(destination: Uri, password: CharArray) = work {
        try {
            _backupMessage.value = runCatchingCancellable {
                val currency = Format.currencyCode
                withContext(Dispatchers.IO) {
                    val plain = repository.exportBackup(currency)
                    val text = if (password.isEmpty()) plain else BackupCrypto.encrypt(plain, password)
                    val resolver = getApplication<Application>().contentResolver
                    checkNotNull(resolver.openOutputStream(destination, "wt")).use { it.write(text.toByteArray()) }
                }
                UiMessage(R.string.backup_saved)
            }.getOrElse { UiMessage(R.string.backup_failed) }
        } finally {
            password.fill('\u0000')
        }
    }

    private val _passwordRequest = MutableStateFlow<Uri?>(null)

    /** File waiting for the password of an encrypted backup. */
    val passwordRequest: StateFlow<Uri?> = _passwordRequest.asStateFlow()

    /** Also stops a file that is being decrypted: after "Cancel" the data must not be replaced. */
    fun cancelPasswordRequest() {
        _passwordRequest.value = null
        job?.cancel()
    }

    /**
     * @param password needed only if the file is encrypted: if missing it is requested through
     * [passwordRequest]. It is wiped when done.
     */
    fun importBackup(source: Uri, password: CharArray? = null) = work {
        // A new file: the outcome of an earlier one says nothing about it. A "wrong password" left there was
        // shown in the new request before the user had typed anything.
        if (password == null) _backupMessage.value = null
        try {
            runCatchingCancellable { restore(source, password) }
                .onSuccess { message -> if (message != null) _backupMessage.value = message }
                .onFailure {
                    // A wrong password keeps the request open so that the user can try again.
                    val wrongPassword = it is WrongPasswordException
                    if (!wrongPassword) _passwordRequest.value = null
                    _backupMessage.value =
                        UiMessage(if (wrongPassword) R.string.backup_wrong_password else R.string.restore_failed)
                }
        } finally {
            password?.fill('\u0000')
        }
    }

    /** Replaces the data with the file; null when it needs a password, which is then requested. */
    private suspend fun restore(source: Uri, password: CharArray?): UiMessage? {
        val raw = withContext(Dispatchers.IO) {
            checkNotNull(getApplication<Application>().contentResolver.openInputStream(source)).use(Backup::read)
        }
        // Reading the JSON of a long ledger and deriving the key are slow: never on the main thread.
        val encrypted = withContext(Dispatchers.Default) { BackupCrypto.isEncrypted(raw) }
        val text = when {
            !encrypted -> raw
            password != null -> withContext(Dispatchers.Default) { BackupCrypto.decrypt(raw, password) }
            else -> {
                _passwordRequest.value = source
                return null
            }
        }
        _passwordRequest.value = null
        val restored = withContext(Dispatchers.Default) { repository.importBackup(text) }
        // The amounts of the file are in its currency (the euro for the backups made before the choice existed).
        if (restored.currency != Format.currencyCode) settings.applyCurrency(restored.currency)
        // The documents of the loans that are not in the file are gone: their files are no longer reachable.
        withContext(Dispatchers.IO) { attachmentFiles.purgeExcept(repository.documentFiles()) }
        return UiMessage(R.string.restore_succeeded, restored.positions.size)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                BackupViewModel(application, application.container.repository, application.container.settings)
            }
        }
    }
}
