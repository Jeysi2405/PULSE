package com.jeysi.pulse.data.local

import android.content.Context
import java.security.MessageDigest

class PinManager(context: Context) {
    private val prefs = context.getSharedPreferences("pulse_app_lock_prefs", Context.MODE_PRIVATE)

    fun savePin(pin: String) {
        val hash = hashPin(pin)
        prefs.edit().putString(KEY_PIN_HASH, hash).apply()
    }

    fun verifyPin(pin: String): Boolean {
        val storedHash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return hashPin(pin) == storedHash
    }

    fun hasPin(): Boolean {
        return prefs.contains(KEY_PIN_HASH)
    }

    fun clearPin() {
        prefs.edit().remove(KEY_PIN_HASH).apply()
    }

    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(pin.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val KEY_PIN_HASH = "pin_hash_sha256"
    }
}
