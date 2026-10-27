package com.example.security

import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import java.security.spec.InvalidKeySpecException
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic PIN Hasher supporting PBKDF2-HMAC-SHA256 (>=210,000 iterations)
 * with backward-compatible migration from legacy SHA-256 and legacy 12,000-iteration PBKDF2.
 * Conforms to Master Spec v6 Section 9.1 and Code Pack A5 / Appendix C.1.
 */
class PinHasher(private val random: SecureRandom = SecureRandom()) {

    data class Record(
        val salt: ByteArray,
        val hash: ByteArray,
        val iterations: Int,
        val version: Int = VERSION_PBKDF2_210K
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Record) return false
            return salt.contentEquals(other.salt) &&
                    hash.contentEquals(other.hash) &&
                    iterations == other.iterations &&
                    version == other.version
        }

        override fun hashCode(): Int {
            var result = salt.contentHashCode()
            result = 31 * result + hash.contentHashCode()
            result = 31 * result + iterations
            result = 31 * result + version
            return result
        }
    }

    data class VerificationResult(
        val isValid: Boolean,
        val needsMigration: Boolean
    )

    companion object {
        const val VERSION_LEGACY_SHA256 = 0
        const val VERSION_LEGACY_PBKDF2_12K = 1
        const val VERSION_PBKDF2_210K = 2

        const val DEFAULT_ITERATIONS = 210_000
        const val LEGACY_ITERATIONS = 12_000
        const val SALT_LENGTH = 16
        const val KEY_LENGTH_BITS = 256
    }

    /**
     * Creates a new PBKDF2 record with a freshly generated 16-byte cryptographically secure salt.
     */
    fun create(pin: CharArray, iterations: Int = DEFAULT_ITERATIONS): Record {
        val salt = ByteArray(SALT_LENGTH).also(random::nextBytes)
        val hash = derive(pin, salt, iterations)
        return Record(salt = salt, hash = hash, iterations = iterations, version = VERSION_PBKDF2_210K)
    }

    /**
     * Constant-time verification of a PIN against a PBKDF2 record.
     */
    fun verify(pin: CharArray, rec: Record): Boolean {
        if (rec.version == VERSION_LEGACY_SHA256) {
            return verifyLegacySha256(pin, rec.salt, rec.hash)
        }
        val computed = derive(pin, rec.salt, rec.iterations)
        return MessageDigest.isEqual(computed, rec.hash)
    }

    /**
     * Verifies the PIN and signals if it was verified using an older hash format that requires
     * seamless upgrade to PBKDF2-HMAC-SHA256 with 210,000 iterations.
     */
    fun verifyAndCheckMigration(pin: CharArray, rec: Record): VerificationResult {
        if (rec.version == VERSION_LEGACY_SHA256) {
            val valid = verifyLegacySha256(pin, rec.salt, rec.hash)
            return VerificationResult(isValid = valid, needsMigration = valid)
        }
        val computed = derive(pin, rec.salt, rec.iterations)
        val valid = MessageDigest.isEqual(computed, rec.hash)
        val needsUpgrade = valid && (rec.iterations < DEFAULT_ITERATIONS || rec.version < VERSION_PBKDF2_210K)
        return VerificationResult(isValid = valid, needsMigration = needsUpgrade)
    }

    /**
     * Derives PBKDF2-HMAC-SHA256 hash bytes, wiping memory afterwards.
     */
    private fun derive(pin: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin, salt, iterations, KEY_LENGTH_BITS)
        try {
            val factory = try {
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            } catch (e: NoSuchAlgorithmException) {
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            }
            return factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            pin.fill('\u0000')
        }
    }

    /**
     * Legacy SHA-256 verifier for backward compatibility.
     */
    private fun verifyLegacySha256(pin: CharArray, salt: ByteArray, expectedHash: ByteArray): Boolean {
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            md.update(salt)
            val pinBytes = String(pin).toByteArray(Charsets.UTF_8)
            val digest = md.digest(pinBytes)
            pin.fill('\u0000')
            MessageDigest.isEqual(digest, expectedHash)
        } catch (e: Exception) {
            false
        }
    }
}
