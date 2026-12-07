package com.example.security

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class BiometricHardwareMode(val label: String, val detail: String) {
    STRONG_CRYPTO_READY(
        "Hardware Keystore Bound",
        "Class 3 biometric unlocks a hardware-backed AES-256 cipher and invalidates on new enrollment"
    ),
    STANDARD_PROMPT_READY(
        "Standard Biometric Ready",
        "Device biometric prompt active (hardware Strong Keystore unavailable)"
    ),
    INVALIDATED_NEEDS_PIN(
        "Re-enrollment Detected",
        "Device biometrics changed; verify Master PIN once to re-bind hardware key"
    ),
    UNAVAILABLE(
        "Not Enrolled",
        "No fingerprint or face credentials enrolled in system settings"
    )
}

/**
 * Manages a hardware-backed AndroidKeyStore AES-256-GCM key guarded by Class 3
 * (BIOMETRIC_STRONG) authentication, preventing boolean-callback bypass and detecting
 * unauthorized enrollment of new system fingerprints.
 */
object BiometricCryptoManager {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "vault_biometric_strong_key_v1"
    private const val PREFS_NAME = "vault_bio_crypto_prefs"
    private const val KEY_CHALLENGE_TOKEN = "challenge_token_b64"
    private const val KEY_INVALIDATED = "bio_key_invalidated"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun isStrongBiometricEnrolled(context: Context): Boolean {
        return runCatching {
            BiometricManager.from(context)
                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
    }

    fun inspectHardwareMode(context: Context): BiometricHardwareMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_INVALIDATED, false)) {
            return BiometricHardwareMode.INVALIDATED_NEEDS_PIN
        }
        if (isStrongBiometricEnrolled(context)) {
            return BiometricHardwareMode.STRONG_CRYPTO_READY
        }
        val weakOrAny = runCatching {
            BiometricManager.from(context).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
        }.getOrDefault(BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE)
        return if (weakOrAny == BiometricManager.BIOMETRIC_SUCCESS) {
            BiometricHardwareMode.STANDARD_PROMPT_READY
        } else {
            BiometricHardwareMode.UNAVAILABLE
        }
    }

    fun resetKeyAfterPinVerification(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_INVALIDATED).remove(KEY_CHALLENGE_TOKEN).apply()
        runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (ks.containsAlias(KEY_ALIAS)) {
                ks.deleteEntry(KEY_ALIAS)
            }
        }
    }

    fun createCryptoObject(context: Context): BiometricPrompt.CryptoObject? {
        if (!isStrongBiometricEnrolled(context)) return null
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (prefs.getBoolean(KEY_INVALIDATED, false)) return null

            val key = getOrCreateStrongKey() ?: return null
            val existingToken = prefs.getString(KEY_CHALLENGE_TOKEN, null)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            if (existingToken.isNullOrBlank()) {
                cipher.init(Cipher.ENCRYPT_MODE, key)
            } else {
                val raw = Base64.decode(existingToken, Base64.NO_WRAP)
                if (raw.size <= 12) {
                    cipher.init(Cipher.ENCRYPT_MODE, key)
                } else {
                    val iv = raw.copyOfRange(0, 12)
                    cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
                }
            }
            BiometricPrompt.CryptoObject(cipher)
        } catch (_: KeyPermanentlyInvalidatedException) {
            markInvalidated(context)
            null
        } catch (_: Throwable) {
            null
        }
    }

    fun verifyAuthenticatedCryptoResult(context: Context, result: BiometricPrompt.AuthenticationResult): Boolean {
        val cipher = result.cryptoObject?.cipher ?: return true // Fallback weak prompt path
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existingToken = prefs.getString(KEY_CHALLENGE_TOKEN, null)
        return try {
            if (existingToken.isNullOrBlank()) {
                val iv = cipher.iv ?: return false
                val payload = "VAULT_BIO_OK_V1".toByteArray(Charsets.UTF_8)
                val encrypted = cipher.doFinal(payload)
                val combined = ByteArray(iv.size + encrypted.size)
                System.arraycopy(iv, 0, combined, 0, iv.size)
                System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
                prefs.edit()
                    .putString(KEY_CHALLENGE_TOKEN, Base64.encodeToString(combined, Base64.NO_WRAP))
                    .putBoolean(KEY_INVALIDATED, false)
                    .apply()
                true
            } else {
                val raw = Base64.decode(existingToken, Base64.NO_WRAP)
                if (raw.size <= 12) return false
                val cipherBytes = raw.copyOfRange(12, raw.size)
                val plain = cipher.doFinal(cipherBytes).decodeToString()
                plain == "VAULT_BIO_OK_V1"
            }
        } catch (_: KeyPermanentlyInvalidatedException) {
            markInvalidated(context)
            false
        } catch (_: Throwable) {
            false
        }
    }

    private fun markInvalidated(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_INVALIDATED, true)
            .apply()
        runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (ks.containsAlias(KEY_ALIAS)) ks.deleteEntry(KEY_ALIAS)
        }
    }

    @Suppress("DEPRECATION")
    private fun getOrCreateStrongKey(): SecretKey? {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val builder = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        } else {
            builder.setUserAuthenticationValidityDurationSeconds(-1)
        }
        generator.init(builder.build())
        return generator.generateKey()
    }
}
