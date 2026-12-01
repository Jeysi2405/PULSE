package com.jeysi.pulse.data.local

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class PinManager(context: Context) {
    private val prefs = context.getSharedPreferences("pulse_app_lock_prefs", Context.MODE_PRIVATE)

    fun savePin(pin: String) {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        val encoded = "${salt.toHex()}:${hash.toHex()}"
        prefs.edit()
            .putString(KEY_PIN_PBKDF2, encoded)
            .remove(KEY_PIN_HASH)
            .apply()
    }

    fun verifyPin(pin: String): Boolean {
        val pbkdf2Stored = prefs.getString(KEY_PIN_PBKDF2, null)
        if (pbkdf2Stored != null) {
            val parts = pbkdf2Stored.split(":")
            if (parts.size != 2) return false
            val salt = parts[0].hexToBytes() ?: return false
            val expectedHash = parts[1].hexToBytes() ?: return false
            val actualHash = pbkdf2(pin, salt)
            return MessageDigest.isEqual(actualHash, expectedHash)
        }

        // Backward-compatible verification and automatic migration for legacy SHA-256 PINs
        val legacyStored = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val legacyExpected = legacyStored.hexToBytes() ?: return false
        val legacyActual = MessageDigest.getInstance("SHA-256")
            .digest(pin.toByteArray(Charsets.UTF_8))
        val matches = MessageDigest.isEqual(legacyActual, legacyExpected)
        if (matches) {
            savePin(pin)
        }
        return matches
    }

    fun hasPin(): Boolean {
        return prefs.contains(KEY_PIN_PBKDF2) || prefs.contains(KEY_PIN_HASH)
    }

    fun clearPin() {
        prefs.edit()
            .remove(KEY_PIN_PBKDF2)
            .remove(KEY_PIN_HASH)
            .apply()
    }

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray? {
        if (length % 2 != 0) return null
        return try {
            ByteArray(length / 2) { i ->
                substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        } catch (_: NumberFormatException) {
            null
        }
    }

    companion object {
        private const val KEY_PIN_HASH = "pin_hash_sha256"
        private const val KEY_PIN_PBKDF2 = "pin_hash_pbkdf2"
        private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val PBKDF2_ITERATIONS = 100_000
        private const val SALT_BYTES = 16
        private const val KEY_LENGTH_BITS = 256
    }
}
