package com.example.data.repository

import android.util.Base64
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Passphrase-protected AES-256-GCM backup envelope using PBKDF2WithHmacSHA256.
 * Plain JSON backups remain supported alongside encrypted backups.
 */
object BackupCrypto {

    private const val FORMAT_ID = "namaz-times-encrypted-backup"
    private const val KDF_NAME = "PBKDF2WithHmacSHA256"
    private const val CIPHER_NAME = "AES/GCM/NoPadding"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    fun isEncryptedEnvelope(raw: String): Boolean = runCatching {
        val obj = JSONObject(raw)
        obj.optString("format") == FORMAT_ID &&
            obj.has("salt") &&
            obj.has("iv") &&
            obj.has("ciphertext")
    }.getOrDefault(false)

    fun encrypt(plainJson: String, passphrase: String): Result<String> {
        val cleanPassphrase = passphrase.trim()
        if (cleanPassphrase.length < 6) {
            return Result.failure(IllegalArgumentException("Use a passphrase of at least 6 characters."))
        }
        return runCatching {
            val random = SecureRandom()
            val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
            val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
            val secretKey = deriveKey(cleanPassphrase.toCharArray(), salt, ITERATIONS)

            val cipher = Cipher.getInstance(CIPHER_NAME)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            val encryptedBytes = cipher.doFinal(plainJson.toByteArray(StandardCharsets.UTF_8))

            JSONObject().apply {
                put("format", FORMAT_ID)
                put("version", 1)
                put("kdf", KDF_NAME)
                put("iterations", ITERATIONS)
                put("cipher", CIPHER_NAME)
                put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
                put("ciphertext", Base64.encodeToString(encryptedBytes, Base64.NO_WRAP))
            }.toString(2)
        }
    }

    fun decrypt(rawEnvelope: String, passphrase: String): Result<String> {
        val cleanPassphrase = passphrase.trim()
        if (cleanPassphrase.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter the backup passphrase."))
        }
        return try {
            val obj = JSONObject(rawEnvelope)
            if (obj.optString("format") != FORMAT_ID) {
                return Result.failure(IllegalArgumentException("This file is not a Namaz Times encrypted backup."))
            }
            val iterations = obj.optInt("iterations", ITERATIONS).coerceIn(10_000, 500_000)
            val salt = Base64.decode(obj.getString("salt"), Base64.DEFAULT)
            val iv = Base64.decode(obj.getString("iv"), Base64.DEFAULT)
            val ciphertext = Base64.decode(obj.getString("ciphertext"), Base64.DEFAULT)
            val secretKey = deriveKey(cleanPassphrase.toCharArray(), salt, iterations)

            val cipher = Cipher.getInstance(CIPHER_NAME)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            val plainBytes = cipher.doFinal(ciphertext)
            Result.success(String(plainBytes, StandardCharsets.UTF_8))
        } catch (error: Exception) {
            Result.failure(IllegalArgumentException("Incorrect passphrase or corrupted encrypted backup."))
        }
    }

    private fun deriveKey(passphrase: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase, salt, iterations, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(KDF_NAME)
            val bytes = factory.generateSecret(spec).encoded
            SecretKeySpec(bytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}
