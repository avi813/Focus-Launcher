package com.focuslauncher.app.data

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic helper for App Lock passwords and one-time recovery codes.
 * Uses salted PBKDF2WithHmacSHA256 and constant-time comparison.
 * Plaintext secrets are never persisted anywhere.
 */
object SecurityManager {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    private val secureRandom = SecureRandom()

    data class HashedSecret(
        val hashBase64: String,
        val saltBase64: String
    )

    fun hashSecret(secret: String): HashedSecret {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val hash = pbkdf2(secret.toCharArray(), salt)
        return HashedSecret(
            hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP),
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        )
    }

    fun verifySecret(candidate: String, storedHashBase64: String, storedSaltBase64: String): Boolean {
        if (storedHashBase64.isBlank() || storedSaltBase64.isBlank()) return false
        return try {
            val salt = Base64.decode(storedSaltBase64, Base64.NO_WRAP)
            val expectedHash = Base64.decode(storedHashBase64, Base64.NO_WRAP)
            val actualHash = pbkdf2(candidate.toCharArray(), salt)
            MessageDigest.isEqual(expectedHash, actualHash)
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    fun generateRecoveryCode(): String {
        val groups = (0 until 3).map {
            buildString(4) {
                repeat(4) {
                    val idx = secureRandom.nextInt(RECOVERY_ALPHABET.length)
                    append(RECOVERY_ALPHABET[idx])
                }
            }
        }
        return groups.joinToString("-")
    }

    fun normalizeRecoveryCode(input: String): String {
        return input.uppercase().replace(Regex("[^A-Z0-9]"), "")
    }

    /**
     * Exponential backoff delay for wrong password attempts.
     * First 3 attempts have no delay; subsequent failures escalate up to 5 minutes.
     */
    fun lockoutDelayMillisForAttempt(failedAttemptCount: Int): Long {
        return when {
            failedAttemptCount <= 2 -> 0L
            failedAttemptCount == 3 -> 5_000L
            failedAttemptCount == 4 -> 15_000L
            failedAttemptCount == 5 -> 30_000L
            failedAttemptCount == 6 -> 60_000L
            failedAttemptCount == 7 -> 120_000L
            else -> 300_000L
        }
    }

    private fun pbkdf2(chars: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
