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

    @Test
    fun aPasswordIsUsedForOneFileOnly() {
        vm.chooseExportPassword("correct horse".toCharArray())
        vm.exportTo(null) // gave up in the file picker

        vm.exportTo(Uri.fromFile(file))

        assertFalse(file.exists())
        assertEquals(Uri.fromFile(file), vm.exportDestination.value)
    }
}
