package com.drsprojects.monitoraggiocreditidebiti.data

import org.json.JSONObject
import java.nio.CharBuffer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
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
 *
 * Version 2 also authenticates the envelope header (format, version, iterations) as GCM associated
 * data, so it cannot be changed without the file being rejected. Version 1 files, written by the
 * first releases with 200,000 iterations and no associated data, can still be read.
 */
object BackupCrypto {

    private const val FORMAT = "encrypted-backup"
    private const val VERSION = 2
    private const val LEGACY_VERSION = 1

    /** OWASP recommendation (2023) for PBKDF2-HMAC-SHA256. */
    private const val ITERATIONS = 600_000
    private const val LEGACY_ITERATIONS = 200_000
    private const val MAX_ITERATIONS = 1_000_000
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BYTES = 32
    private const val TAG_BITS = 128

    fun isEncrypted(text: String): Boolean = try {
        JSONObject(text).optString("format") == FORMAT
    } catch (_: Exception) {
        false
    }

    fun encrypt(plain: String, password: CharArray, random: SecureRandom = SecureRandom()): String =
        encrypt(plain, password, random, VERSION, ITERATIONS)

    /** Also used by the tests to produce files in the format of the first releases. */
    internal fun encrypt(
        plain: String,
        password: CharArray,
        random: SecureRandom,
        version: Int,
        iterations: Int,
    ): String {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(password, salt, iterations), GCMParameterSpec(TAG_BITS, iv))
        if (version >= VERSION) cipher.updateAAD(header(version, iterations))
        val data = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return JSONObject()
            .put("format", FORMAT)
            .put("version", version)
            .put("iterations", iterations)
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
        val version = envelope.optInt("version")
        require(envelope.optString("format") == FORMAT && version in LEGACY_VERSION..VERSION) {
            "Not an encrypted backup"
        }
        val iterations = envelope.optInt("iterations", LEGACY_ITERATIONS)
        // A forged file must not be able to make the derivation run for minutes.
        require(iterations in 1..MAX_ITERATIONS) { "Invalid backup" }
        return try {
            val salt = envelope.getString("salt").fromHex()
            val iv = envelope.getString("iv").fromHex()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(password, salt, iterations), GCMParameterSpec(TAG_BITS, iv))
            if (version >= VERSION) cipher.updateAAD(header(version, iterations))
            cipher.doFinal(envelope.getString("data").fromHex()).decodeToString()
        } catch (e: AEADBadTagException) {
            throw WrongPasswordException(e)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid backup", e)
        }
    }

    private fun header(version: Int, iterations: Int): ByteArray =
        "$FORMAT|$version|$iterations".toByteArray(Charsets.UTF_8)

    private fun key(password: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val bytes = Charsets.UTF_8.encode(CharBuffer.wrap(password)).let { buffer ->
            ByteArray(buffer.remaining()).also(buffer::get)
        }
        try {
            return SecretKeySpec(pbkdf2(bytes, salt, iterations), "AES")
        } finally {
            bytes.fill(0)
        }
    }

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
        require(length % 2 == 0 && all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' })
        return ByteArray(length / 2) { substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }
}
