package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Backup
import com.drsprojects.monitoraggiocreditidebiti.data.BackupCrypto
import com.drsprojects.monitoraggiocreditidebiti.data.WrongPasswordException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCryptoTest {

    private val password = "correct horse".toCharArray()

    @Test
    fun roundTripReturnsTheOriginalText() {
        val plain = Backup.export(emptyList(), emptyList())
        val encrypted = BackupCrypto.encrypt(plain, password)
        assertEquals(plain, BackupCrypto.decrypt(encrypted, password))
    }

    @Test
    fun encryptedTextIsRecognizedAndHidesTheContent() {
        val encrypted = BackupCrypto.encrypt("""{"secret":"Mario Rossi"}""", password)
        assertTrue(BackupCrypto.isEncrypted(encrypted))
        assertFalse(encrypted.contains("Mario"))
        assertFalse(BackupCrypto.isEncrypted(Backup.export(emptyList(), emptyList())))
        assertFalse(BackupCrypto.isEncrypted("not json"))
    }

    @Test
    fun wrongPasswordIsRejected() {
        val encrypted = BackupCrypto.encrypt("data", password)
        assertThrows(WrongPasswordException::class.java) { BackupCrypto.decrypt(encrypted, "other".toCharArray()) }
    }

    @Test
    fun alteredFileIsRejected() {
        val encrypted = BackupCrypto.encrypt("data", password)
        val altered = encrypted.replace("\"data\":\"", "\"data\":\"00")
        assertThrows(Exception::class.java) { BackupCrypto.decrypt(altered, password) }
    }

    @Test
    fun everyEncryptionUsesNewSaltAndIv() {
        assertNotEquals(BackupCrypto.encrypt("data", password), BackupCrypto.encrypt("data", password))
    }

    @Test
    fun plainFileIsNotAnEncryptedBackup() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupCrypto.decrypt(Backup.export(emptyList(), emptyList()), password)
        }
    }
}
