package com.example.security

/**
 * Thrown when AndroidKeyStore cryptographic key material cannot be retrieved or created
 * and fallback keys are disallowed (all Release builds and non-test environments).
 */
class VaultCryptoException(
    message: String = DEFAULT_MESSAGE,
    cause: Throwable? = null
) : SecurityException(message, cause) {
    companion object {
        const val DEFAULT_MESSAGE = "Keystore unavailable; vault cannot be unlocked securely"
    }
}
