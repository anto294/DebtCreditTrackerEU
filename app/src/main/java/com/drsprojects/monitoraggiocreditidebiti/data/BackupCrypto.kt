package com.drsprojects.monitoraggiocreditidebiti.data

import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Thrown when the password does not match or the encrypted file was altered. */
class WrongPasswordException(cause: Throwable? = null) : Exception("Wrong password or damaged file", cause)

/**
 * Password-based encryption of the backup text: PBKDF2-HMAC-SHA256 derives an AES-256 key,
 * AES-GCM encrypts and authenticates. The result is a small JSON envelope so that
 * an encrypted backup can be told apart from a plain one.
 */
object BackupCrypto {

    private const val FORMAT = "encrypted-backup"
    private const val VERSION = 1
    private const val ITERATIONS = 200_000
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BYTES = 32
    private const val TAG_BITS = 128

    fun isEncrypted(text: String): Boolean = try {
        JSONObject(text).optString("format") == FORMAT
    } catch (_: Exception) {
        false
    }

    fun encrypt(plain: String, password: CharArray, random: SecureRandom = SecureRandom()): String {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(password, salt, ITERATIONS), GCMParameterSpec(TAG_BITS, iv))
        val data = cipher.doFinal(plain.toByteArray())
        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("iterations", ITERATIONS)
            .put("salt", salt.toHex())
            .put("iv", iv.toHex())
            .put("data", data.toHex())
            .toString()
    }

    /**
     * @throws WrongPasswordException if password is wrong or the file was modified.
     * @throws IllegalArgumentException if the text is not an encrypted backup.
     */
    fun decrypt(text: String, password: CharArray): String {
        val envelope = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw IllegalArgumentException("Not an encrypted backup", e)
        }
        require(envelope.optString("format") == FORMAT && envelope.optInt("version") == VERSION) {
            "Not an encrypted backup"
        }
        val iterations = envelope.optInt("iterations", ITERATIONS)
        // A forged file must not be able to make the derivation run for minutes.
        require(iterations in 1..1_000_000) { "Invalid backup" }
        return try {
            val salt = envelope.getString("salt").fromHex()
            val iv = envelope.getString("iv").fromHex()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(password, salt, iterations), GCMParameterSpec(TAG_BITS, iv))
            cipher.doFinal(envelope.getString("data").fromHex()).decodeToString()
        } catch (e: java.security.GeneralSecurityException) {
            throw WrongPasswordException(e)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid backup", e)
        }
    }

    private fun key(password: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec =
        SecretKeySpec(pbkdf2(String(password).toByteArray(), salt, iterations), "AES")

    /** PBKDF2 with HMAC-SHA256 (RFC 8018), written out because the platform one needs API 26. */
    private fun pbkdf2(password: ByteArray, salt: ByteArray, iterations: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(password, "HmacSHA256"))
        val output = ByteArray(KEY_BYTES) // exactly one 32-byte block
        mac.update(salt)
        mac.update(byteArrayOf(0, 0, 0, 1))
        var u = mac.doFinal()
        val t = u.copyOf()
        repeat(iterations - 1) {
            u = mac.doFinal(u)
            for (i in t.indices) t[i] = (t[i].toInt() xor u[i].toInt()).toByte()
        }
        t.copyInto(output)
        return output
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.fromHex(): ByteArray {
        require(length % 2 == 0)
        return ByteArray(length / 2) { substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }
}
