package com.example.dam_t2ep.util

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Password hashing for operator credentials.
 *
 * The [Operator][com.example.dam_t2ep.domain.model.Operator] model carries both a
 * `passwordHash` and a `salt`. For that salt to mean anything the hash has to be
 * a genuine key-derivation output, so registration and login share this helper
 * instead of comparing raw strings.
 *
 * PBKDF2-HMAC-SHA256 is available from API 26 (this app's `minSdk`), so no
 * third-party crypto dependency is needed.
 *
 * Note: this is intentionally a *discrete* helper rather than hashing logic
 * inlined in a ViewModel — hashing is a data concern and stays replaceable
 * without touching the UI layer.
 */
object PasswordHasher {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 60_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    private val secureRandom = SecureRandom()

    /** Generates a fresh, cryptographically random salt, hex-encoded. */
    fun newSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(bytes)
        return bytes.toHex()
    }

    /** Derives the hex-encoded hash for [password] under [salt]. */
    fun hash(password: String, salt: String): String = derive(password, salt).toHex()

    /**
     * Constant-time comparison of [password] against a stored [expectedHash].
     * Returns false rather than throwing when the stored hash is malformed, so a
     * corrupted row can never crash the login screen.
     */
    fun verify(password: String, salt: String, expectedHash: String): Boolean {
        val expected = expectedHash.hexToBytes() ?: return false
        return MessageDigest.isEqual(derive(password, salt), expected)
    }

    private fun derive(password: String, salt: String): ByteArray {
        val spec = PBEKeySpec(
            password.toCharArray(),
            salt.hexToBytes() ?: ByteArray(0),
            ITERATIONS,
            KEY_LENGTH_BITS
        )
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}

private fun ByteArray.toHex(): String =
    joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xFF) }

private fun String.hexToBytes(): ByteArray? {
    if (length % 2 != 0) return null
    return try {
        ByteArray(length / 2) { i ->
            ((this[i * 2].digitToInt(16) shl 4) + this[i * 2 + 1].digitToInt(16)).toByte()
        }
    } catch (e: IllegalArgumentException) {
        null
    }
}
