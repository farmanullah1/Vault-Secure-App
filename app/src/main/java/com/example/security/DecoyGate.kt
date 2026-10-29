package com.example.security

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * DecoyGate conforming to Master Spec 04 §X-L.
 * Validates PIN against both main vault and optional decoy vault records.
 * Ensures constant-time evaluation across both checks to prevent timing leak attacks.
 */
class DecoyGate(
    private val hasher: PinHasher,
    private val securityManager: PinSecurityManager
) {

    enum class Result {
        MAIN,
        DECOY,
        WRONG
    }

    suspend fun check(pin: String): Result = withContext(Dispatchers.Default) {
        val mainRecord = securityManager.getStoredPinRecord()
        val decoyRecord = securityManager.getStoredDecoyPinRecord()

        // Compute both checks to prevent timing discrepancy hints.
        // Each call receives a fresh CharArray because derive() zeroes the array on completion.
        val isMain = if (mainRecord != null) hasher.verify(pin.toCharArray(), mainRecord) else false
        val isDecoy = if (decoyRecord != null) hasher.verify(pin.toCharArray(), decoyRecord) else false

        when {
            isMain -> Result.MAIN
            isDecoy -> Result.DECOY
            else -> Result.WRONG
        }
    }
}
