package com.drsprojects.monitoraggiocreditidebiti.ui

import android.app.Application
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.AppDatabase
import com.drsprojects.monitoraggiocreditidebiti.data.Backup
import com.drsprojects.monitoraggiocreditidebiti.data.BackupCrypto
import com.drsprojects.monitoraggiocreditidebiti.data.LedgerRepository
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/** Export and restore of a file, with and without a password, on an in-memory database. */
@RunWith(AndroidJUnit4::class)
class BackupViewModelTest {

    private val application: Application = ApplicationProvider.getApplicationContext()
    private val file = File(application.cacheDir, "backup-test.json")
    private lateinit var db: AppDatabase
    private lateinit var vm: BackupViewModel

    @Before
    fun setUp() {
        file.delete()
        db = Room.inMemoryDatabaseBuilder(application, AppDatabase::class.java).build()
        vm = BackupViewModel(application, LedgerRepository.create(db), AppSettings(application))
    }

    @After
    fun tearDown() {
        db.close()
        file.delete()
    }

    private fun waitForMessage(textRes: Int) = runBlocking {
        withTimeout(20_000) { vm.backupMessage.first { it?.textRes == textRes } }
    }

    @Test
    fun theFileIsEncryptedWithTheChosenPassword() {
        vm.chooseExportPassword("correct horse".toCharArray())
        vm.exportTo(Uri.fromFile(file))
        waitForMessage(R.string.backup_saved)

        assertTrue(BackupCrypto.isEncrypted(file.readText()))
        Backup.import(BackupCrypto.decrypt(file.readText(), "correct horse".toCharArray()))
    }

    @Test
    fun anEmptyPasswordIsTheOnlyWayToAFileInTheClear() {
        vm.chooseExportPassword(CharArray(0))
        vm.exportTo(Uri.fromFile(file))
        waitForMessage(R.string.backup_saved)

        assertFalse(BackupCrypto.isEncrypted(file.readText()))
    }

    @Test
    fun aPasswordLostWithTheProcessIsAskedAgain() {
        // The file arrives, but this ViewModel never saw the password: the process was closed meanwhile.
        vm.exportTo(Uri.fromFile(file))

        assertFalse("Nothing must be written before the password is known", file.exists())
        assertEquals(Uri.fromFile(file), vm.exportDestination.value)

        vm.chooseExportPassword("correct horse".toCharArray())
        vm.exportTo(vm.exportDestination.value)
        waitForMessage(R.string.backup_saved)
        assertNull(vm.exportDestination.value)
        assertTrue(BackupCrypto.isEncrypted(file.readText()))
    }

    /** A backup with one debt called [name], encrypted with "correct horse". */
    private fun encryptedBackupOf(name: String) {
        val text = Backup.export(listOf(debt(name).copy(id = 1)), emptyList())
        file.writeText(BackupCrypto.encrypt(text, "correct horse".toCharArray()))
    }

    private fun debt(name: String) = Position(
        type = PositionType.DEBT,
        name = name,
        counterparty = "Bank",
        principal = 1200.0,
        annualRate = 0.0,
        termMonths = 12,
        startDate = LocalDate.now(),
    )

    private fun names() = runBlocking { db.dao().positionsOnce() }.map { it.name }

    private fun waitUntilIdle() = runBlocking { withTimeout(20_000) { vm.busy.first { !it } } }

    @Test
    fun anEncryptedFileIsRestoredWithItsPassword() {
        encryptedBackupOf("From the file")

        vm.importBackup(Uri.fromFile(file))
        waitUntilIdle()
        assertEquals(Uri.fromFile(file), vm.passwordRequest.value)

        vm.importBackup(Uri.fromFile(file), "correct horse".toCharArray())
        waitForMessage(R.string.restore_succeeded)
        assertNull(vm.passwordRequest.value)
        assertEquals(listOf("From the file"), names())
    }

    @Test
    fun aNewFileDoesNotStartWithTheErrorOfTheOneBefore() {
        encryptedBackupOf("From the file")
        vm.importBackup(Uri.fromFile(file), "wrong password".toCharArray())
        waitForMessage(R.string.backup_wrong_password)
        vm.cancelPasswordRequest()

        vm.importBackup(Uri.fromFile(file))
        waitUntilIdle()

        assertEquals(Uri.fromFile(file), vm.passwordRequest.value)
        assertNull(vm.backupMessage.value)
    }

    @Test
    fun cancellingWhileTheFileIsDecryptedChangesNothing() {
        runBlocking { db.dao().save(debt("Already here")) }
        encryptedBackupOf("From the file")
        vm.importBackup(Uri.fromFile(file))
        waitUntilIdle()

        vm.importBackup(Uri.fromFile(file), "correct horse".toCharArray())
        vm.cancelPasswordRequest()
        waitUntilIdle()
        Thread.sleep(2_000) // the time the restore would have needed

        assertEquals(listOf("Already here"), names())
    }

    @Test
    fun aPasswordIsUsedForOneFileOnly() {
        vm.chooseExportPassword("correct horse".toCharArray())
        vm.exportTo(null) // gave up in the file picker

        vm.exportTo(Uri.fromFile(file))

        assertFalse(file.exists())
        assertEquals(Uri.fromFile(file), vm.exportDestination.value)
    }
}
