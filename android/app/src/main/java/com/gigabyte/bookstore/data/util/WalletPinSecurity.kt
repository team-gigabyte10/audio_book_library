package com.gigabyte.bookstore.data.util

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Salted SHA-256 hashing & constant-time verification for 4-digit Wallet PINs.
 * Backward-compatible with legacy 4-digit plaintext PINs so existing users can migrate
 * transparently on their next verification without lockouts.
 */
object WalletPinSecurity {
    private const val PREFIX = "sha256$"
    private const val SALT_BYTES = 16

    fun isValidRawPin(pin: String): Boolean {
        val clean = pin.trim()
        return clean.length == 4 && clean.all { it.isDigit() }
    }

    fun isHashed(storedValue: String): Boolean = storedValue.startsWith(PREFIX)

    fun needsMigration(storedValue: String): Boolean {
        val clean = storedValue.trim()
        return clean.isNotBlank() && !isHashed(clean) && isValidRawPin(clean)
    }

    fun hashPin(rawPin: String): String {
        val clean = rawPin.trim()
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val saltHex = salt.toHexString()
        val digestHex = sha256Hex("$saltHex:$clean")
        return "$PREFIX$saltHex$$digestHex"
    }

    fun verifyPin(enteredPin: String, storedValue: String): Boolean {
        val cleanEntered = enteredPin.trim()
        val cleanStored = storedValue.trim()
        if (cleanEntered.isBlank() || cleanStored.isBlank()) return false

        return if (isHashed(cleanStored)) {
            val parts = cleanStored.split('$')
            if (parts.size != 3) return false
            val saltHex = parts[1]
            val expectedHex = parts[2]
            val computedHex = sha256Hex("$saltHex:$cleanEntered")
            MessageDigest.isEqual(
                computedHex.toByteArray(Charsets.UTF_8),
                expectedHex.toByteArray(Charsets.UTF_8)
            )
        } else {
            // Legacy plaintext fallback for existing accounts prior to PIN hashing rollout
            MessageDigest.isEqual(
                cleanEntered.toByteArray(Charsets.UTF_8),
                cleanStored.toByteArray(Charsets.UTF_8)
            )
        }
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return digest.toHexString()
    }

    private fun ByteArray.toHexString(): String =
        joinToString(separator = "") { byte -> "%02x".format(byte) }
}
