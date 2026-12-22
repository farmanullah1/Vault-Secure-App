package com.example.security

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.example.BuildConfig
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

/**
 * Centralized AndroidKeyStore key provider with explicit, tightly-gated debug/test fallback.
 * Release builds NEVER allow static/deterministic SecretKeySpec fallback keys.
 */
object SecurityTestHooks {

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"

    fun interface KeystoreProvider {
        @Throws(Throwable::class)
        fun getOrCreateAesKey(alias: String): SecretKey
    }

    @Volatile
    private var debugOverrideForTest: Boolean? = null

    @Volatile
    private var customKeystoreProvider: KeystoreProvider? = null

    fun isTestOrRobolectricEnvironment(): Boolean {
        if (Build.FINGERPRINT?.equals("robolectric", ignoreCase = true) == true) {
            return true
        }
        return runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess ||
            runCatching { Class.forName("org.junit.Test") }.isSuccess
    }

    /**
     * Keystore fallback is strictly permitted only when BOTH:
     * 1) The build is a Debug build (never Release), and
     * 2) Execution is inside a JVM unit test / Robolectric environment.
     */
    fun isKeystoreFallbackAllowed(): Boolean {
        val isDebug = debugOverrideForTest ?: BuildConfig.DEBUG
        if (!isDebug) return false
        return isTestOrRobolectricEnvironment()
    }

    fun getOrCreateAesKey(alias: String, testFallbackSeed: String): SecretKey {
        return try {
            val provider = customKeystoreProvider
            if (provider != null) {
                provider.getOrCreateAesKey(alias)
            } else {
                loadOrGenerateAndroidKeyStoreKey(alias)
            }
        } catch (t: Throwable) {
            if (isKeystoreFallbackAllowed()) {
                val digest = MessageDigest.getInstance("SHA-256")
                    .digest(testFallbackSeed.toByteArray(Charsets.UTF_8))
                SecretKeySpec(digest, "AES")
            } else {
                throw VaultCryptoException(VaultCryptoException.DEFAULT_MESSAGE, t)
            }
        }
    }

    private fun loadOrGenerateAndroidKeyStoreKey(alias: String): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(alias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun <T> withKeystoreOverrideForTest(
        simulateReleaseBuild: Boolean = false,
        provider: KeystoreProvider? = null,
        block: () -> T
    ): T {
        check(BuildConfig.DEBUG && isTestOrRobolectricEnvironment()) {
            "SecurityTestHooks overrides are strictly restricted to debug unit tests"
        }
        val prevDebug = debugOverrideForTest
        val prevProvider = customKeystoreProvider
        return try {
            debugOverrideForTest = if (simulateReleaseBuild) false else null
            customKeystoreProvider = provider
            block()
        } finally {
            debugOverrideForTest = prevDebug
            customKeystoreProvider = prevProvider
        }
    }

    fun resetForTest() {
        debugOverrideForTest = null
        customKeystoreProvider = null
    }
}
