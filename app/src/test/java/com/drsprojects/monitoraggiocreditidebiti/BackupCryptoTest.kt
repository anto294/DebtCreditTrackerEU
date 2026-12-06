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
    fun filesOfTheFirstReleasesCanStillBeRead() {
        val legacy = BackupCrypto.encrypt("old data", password, java.security.SecureRandom(), 1, 200_000)
        assertEquals("old data", BackupCrypto.decrypt(legacy, password))
    }

    @Test
    fun newFilesUseTheStrongerDerivation() {
        val envelope = org.json.JSONObject(BackupCrypto.encrypt("data", password))
        assertEquals(2, envelope.getInt("version"))
        assertEquals(600_000, envelope.getInt("iterations"))
    }

    @Test
    fun theHeaderIsAuthenticated() {
        val encrypted = org.json.JSONObject(BackupCrypto.encrypt("data", password))
        // Lowering the iterations would not make the file readable and must be refused, not retried.
        val tampered = org.json.JSONObject(encrypted.toString()).put("iterations", 1_000)
        assertThrows(Exception::class.java) { BackupCrypto.decrypt(tampered.toString(), password) }
        // The version cannot be downgraded to skip the authentication of the header either.
        val downgraded = org.json.JSONObject(encrypted.toString()).put("version", 1)
        assertThrows(Exception::class.java) { BackupCrypto.decrypt(downgraded.toString(), password) }
    }

    @Test
    fun nonHexContentIsRejected() {
        val encrypted = org.json.JSONObject(BackupCrypto.encrypt("data", password)).put("salt", "+1+1+1+1")
        assertThrows(IllegalArgumentException::class.java) { BackupCrypto.decrypt(encrypted.toString(), password) }
    }

    @Test
    fun plainFileIsNotAnEncryptedBackup() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupCrypto.decrypt(Backup.export(emptyList(), emptyList()), password)
        }
    }
}
