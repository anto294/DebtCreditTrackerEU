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
    private fun exportBackup(destination: Uri, password: CharArray) {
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
                if (restored.currency != Format.currencyCode) settings.applyCurrency(restored.currency)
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

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                BackupViewModel(application, application.container.repository, application.container.settings)
            }
        }
    }
}
