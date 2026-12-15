package com.dayspace.app.data.storage

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Pure Kotlin/JVM PIN hashing and verification utility.
 * Backward-compatible with legacy plaintext 4- or 6-digit PINs stored before hashing.
 */
object PinSecurityHelper {
    private const val PREFIX = "pbkdf2$"
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun hashPin(pin: String): String {
        val salt = ByteArray(SALT_BYTES).apply { SecureRandom().nextBytes(this) }
        val hash = pbkdf2(pin.toCharArray(), salt)
        return "$PREFIX${salt.toHex()}$${hash.toHex()}"
    }

    fun isHashedPin(stored: String): Boolean {
        if (!stored.startsWith(PREFIX)) return false
        val parts = stored.split('$')
        return parts.size == 3 && parts[1].length == SALT_BYTES * 2 && parts[2].length == (KEY_LENGTH_BITS / 8) * 2
    }

    fun isConfiguredPin(stored: String, expectedLength: Int): Boolean {
        if (stored.isBlank()) return false
        if (isHashedPin(stored)) return true
        return stored.length == expectedLength && stored.all { it.isDigit() }
    }

    fun verifyPin(inputPin: String, storedPin: String): Boolean {
        if (inputPin.isEmpty() || storedPin.isEmpty()) return false
        if (isHashedPin(storedPin)) {
            val parts = storedPin.split('$')
            val salt = parts[1].hexToBytes() ?: return false
            val expectedHash = parts[2].hexToBytes() ?: return false
            val actualHash = pbkdf2(inputPin.toCharArray(), salt)
            return MessageDigest.isEqual(actualHash, expectedHash)
        }
        return MessageDigest.isEqual(
            inputPin.toByteArray(Charsets.UTF_8),
            storedPin.toByteArray(Charsets.UTF_8)
        )
    }

    private fun pbkdf2(chars: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray? {
        if (length % 2 != 0) return null
        return runCatching {
            ByteArray(length / 2) { i ->
                substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }
}
