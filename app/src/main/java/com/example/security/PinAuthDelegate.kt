package com.example.security

import android.content.SharedPreferences
import android.os.SystemClock
import android.util.Base64
import com.example.security.PinSecurityManager.Companion.AUTO_LOCK_1_MIN
import com.example.security.PinSecurityManager.Companion.KEY_AUTO_LOCK_SECONDS
import com.example.security.PinSecurityManager.Companion.KEY_DECOY_PIN_HASH
import com.example.security.PinSecurityManager.Companion.KEY_DECOY_PIN_ITERATIONS
import com.example.security.PinSecurityManager.Companion.KEY_DECOY_PIN_SALT
import com.example.security.PinSecurityManager.Companion.KEY_FAILED_ATTEMPTS
import com.example.security.PinSecurityManager.Companion.KEY_FIRST_TIME_SETUP_DONE
import com.example.security.PinSecurityManager.Companion.KEY_LOCKOUT_DURATION_MS
import com.example.security.PinSecurityManager.Companion.KEY_LOCKOUT_UNTIL_ELAPSED_MS
import com.example.security.PinSecurityManager.Companion.KEY_LOCKOUT_UNTIL_WALL_TIME_MS
import com.example.security.PinSecurityManager.Companion.KEY_PIN_HASH
import com.example.security.PinSecurityManager.Companion.KEY_PIN_ITERATIONS
import com.example.security.PinSecurityManager.Companion.KEY_PIN_LENGTH
import com.example.security.PinSecurityManager.Companion.KEY_PIN_SALT
import com.example.security.PinSecurityManager.Companion.KEY_PIN_VERSION
import com.example.security.PinSecurityManager.Companion.LEGACY_ITERATIONS
import com.example.security.PinSecurityManager.VerificationResult

internal class PinAuthDelegate(
    private val prefs: SharedPreferences,
    private val pinHasher: PinHasher,
    private val lockoutPolicy: LockoutPolicy,
    private val onDecoyActiveChanged: (Boolean) -> Unit,
    private val onRecordSensitiveAuth: () -> Unit,
    private val onRecordIntruder: (pinLength: Int, failedCount: Int) -> Unit,
    private val elapsedClockMs: () -> Long = { SystemClock.elapsedRealtime() },
    private val wallClockMs: () -> Long = { System.currentTimeMillis() }
) {

    fun setPin(pin: String): Boolean {
        if (pin.length < 4) return false
        val rec = pinHasher.create(pin.toCharArray(), PinHasher.DEFAULT_ITERATIONS)
        prefs.edit()
            .putString(KEY_PIN_HASH, Base64.encodeToString(rec.hash, Base64.NO_WRAP))
            .putString(KEY_PIN_SALT, Base64.encodeToString(rec.salt, Base64.NO_WRAP))
            .putInt(KEY_PIN_ITERATIONS, rec.iterations)
            .putInt(KEY_PIN_VERSION, rec.version)
            .putInt(KEY_PIN_LENGTH, pin.length)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL_ELAPSED_MS, 0L)
            .putLong(KEY_LOCKOUT_UNTIL_WALL_TIME_MS, 0L)
            .putLong(KEY_LOCKOUT_DURATION_MS, 0L)
            .apply()
        return true
    }

    fun setDecoyPin(pin: String): Boolean {
        if (pin.length < 4) return false
        val rec = pinHasher.create(pin.toCharArray(), PinHasher.DEFAULT_ITERATIONS)
        prefs.edit()
            .putString(KEY_DECOY_PIN_HASH, Base64.encodeToString(rec.hash, Base64.NO_WRAP))
            .putString(KEY_DECOY_PIN_SALT, Base64.encodeToString(rec.salt, Base64.NO_WRAP))
            .putInt(KEY_DECOY_PIN_ITERATIONS, rec.iterations)
            .apply()
        return true
    }

    fun removeDecoyPin() {
        prefs.edit()
            .remove(KEY_DECOY_PIN_HASH)
            .remove(KEY_DECOY_PIN_SALT)
            .remove(KEY_DECOY_PIN_ITERATIONS)
            .apply()
    }

    fun getStoredPinRecord(): PinHasher.Record? {
        val hash = prefs.getString(KEY_PIN_HASH, null) ?: return null
        val salt = prefs.getString(KEY_PIN_SALT, null) ?: return null
        val iters = prefs.getInt(KEY_PIN_ITERATIONS, LEGACY_ITERATIONS)
        val ver = prefs.getInt(KEY_PIN_VERSION, PinHasher.VERSION_LEGACY_PBKDF2_12K)
        return PinHasher.Record(Base64.decode(salt, Base64.NO_WRAP), Base64.decode(hash, Base64.NO_WRAP), iters, ver)
    }

    fun getStoredDecoyPinRecord(): PinHasher.Record? {
        val hash = prefs.getString(KEY_DECOY_PIN_HASH, null) ?: return null
        val salt = prefs.getString(KEY_DECOY_PIN_SALT, null) ?: return null
        val iters = prefs.getInt(KEY_DECOY_PIN_ITERATIONS, LEGACY_ITERATIONS)
        return PinHasher.Record(Base64.decode(salt, Base64.NO_WRAP), Base64.decode(hash, Base64.NO_WRAP), iters)
    }

    fun changePin(oldPin: String, newPin: String): Boolean {
        val verification = verifyPin(oldPin)
        if (verification is VerificationResult.Success) {
            return setPin(newPin)
        }
        return false
    }

    fun verifyPin(pin: String): VerificationResult {
        val lockoutRemainingMs = getLockoutRemainingMs()
        if (lockoutRemainingMs > 0) {
            return VerificationResult.LockedOut(lockoutRemainingMs)
        }

        // Check if Decoy PIN matches first
        val storedDecoyHash = prefs.getString(KEY_DECOY_PIN_HASH, null)
        val storedDecoySalt = prefs.getString(KEY_DECOY_PIN_SALT, null)
        if (storedDecoyHash != null && storedDecoySalt != null) {
            val decoySaltBytes = Base64.decode(storedDecoySalt, Base64.NO_WRAP)
            val decoyHashBytes = Base64.decode(storedDecoyHash, Base64.NO_WRAP)
            val decoyIterations = prefs.getInt(KEY_DECOY_PIN_ITERATIONS, LEGACY_ITERATIONS)
            val decoyRecord = PinHasher.Record(decoySaltBytes, decoyHashBytes, decoyIterations)
            if (pinHasher.verify(pin.toCharArray(), decoyRecord)) {
                onDecoyActiveChanged(true)
                prefs.edit().putInt(KEY_FAILED_ATTEMPTS, 0).apply()
                onRecordSensitiveAuth()
                return VerificationResult.DecoySuccess
            }
        }

        val storedHashBase64 = prefs.getString(KEY_PIN_HASH, null)
        val storedSaltBase64 = prefs.getString(KEY_PIN_SALT, null)
        if (storedHashBase64 == null || storedSaltBase64 == null) {
            return VerificationResult.NoPinConfigured
        }

        val storedHash = Base64.decode(storedHashBase64, Base64.NO_WRAP)
        val storedSalt = Base64.decode(storedSaltBase64, Base64.NO_WRAP)
        val storedIterations = prefs.getInt(KEY_PIN_ITERATIONS, LEGACY_ITERATIONS)
        val storedVersion = prefs.getInt(KEY_PIN_VERSION, PinHasher.VERSION_LEGACY_PBKDF2_12K)

        val record = PinHasher.Record(
            salt = storedSalt,
            hash = storedHash,
            iterations = storedIterations,
            version = storedVersion
        )

        val verification = pinHasher.verifyAndCheckMigration(pin.toCharArray(), record)
        if (verification.isValid) {
            onDecoyActiveChanged(false)

            // Automatic silent migration per Spec v6 R-03:
            // Upgrade legacy hash (SHA-256 or 12k iterations) to PBKDF2-HMAC-SHA256 >= 210,000 iterations
            if (verification.needsMigration) {
                setPin(pin)
            } else {
                prefs.edit()
                    .putInt(KEY_FAILED_ATTEMPTS, 0)
                    .putLong(KEY_LOCKOUT_UNTIL_ELAPSED_MS, 0L)
                    .putLong(KEY_LOCKOUT_UNTIL_WALL_TIME_MS, 0L)
                    .putLong(KEY_LOCKOUT_DURATION_MS, 0L)
                    .apply()
            }
            onRecordSensitiveAuth()
            return VerificationResult.Success
        } else {
            val currentFailed = prefs.getInt(KEY_FAILED_ATTEMPTS, 0)
            val decision = lockoutPolicy.onAttemptFailed(currentFailed)
            onRecordIntruder(pin.length, currentFailed + 1)

            val editor = prefs.edit().putInt(KEY_FAILED_ATTEMPTS, currentFailed + 1)
            return when (decision) {
                is LockoutPolicy.Decision.LockedOut -> {
                    val lockoutUntilElapsed = elapsedClockMs() + decision.lockoutDurationMs
                    val lockoutUntilWall = wallClockMs() + decision.lockoutDurationMs
                    editor.putLong(KEY_LOCKOUT_UNTIL_ELAPSED_MS, lockoutUntilElapsed)
                    editor.putLong(KEY_LOCKOUT_UNTIL_WALL_TIME_MS, lockoutUntilWall)
                    editor.putLong(KEY_LOCKOUT_DURATION_MS, decision.lockoutDurationMs)
                    editor.apply()
                    VerificationResult.LockedOut(decision.lockoutDurationMs)
                }
                is LockoutPolicy.Decision.Failed -> {
                    editor.apply()
                    VerificationResult.Failed(decision.attemptsRemaining)
                }
            }
        }
    }

    /**
     * Verifies whether a typed utility expression (e.g. Calculator `=`, Alarm/Timer code)
     * matches the Decoy or Master PIN WITHOUT recording failed attempts or intruder alerts.
     */
    fun verifyPinForUtilityCover(pin: String): VerificationResult {
        val lockoutRemainingMs = getLockoutRemainingMs()
        if (lockoutRemainingMs > 0) {
            return VerificationResult.LockedOut(lockoutRemainingMs)
        }

        val storedDecoyHash = prefs.getString(KEY_DECOY_PIN_HASH, null)
        val storedDecoySalt = prefs.getString(KEY_DECOY_PIN_SALT, null)
        if (storedDecoyHash != null && storedDecoySalt != null) {
            val decoySaltBytes = Base64.decode(storedDecoySalt, Base64.NO_WRAP)
            val decoyHashBytes = Base64.decode(storedDecoyHash, Base64.NO_WRAP)
            val decoyIterations = prefs.getInt(KEY_DECOY_PIN_ITERATIONS, LEGACY_ITERATIONS)
            val decoyRecord = PinHasher.Record(decoySaltBytes, decoyHashBytes, decoyIterations)
            if (pinHasher.verify(pin.toCharArray(), decoyRecord)) {
                onDecoyActiveChanged(true)
                prefs.edit().putInt(KEY_FAILED_ATTEMPTS, 0).apply()
                onRecordSensitiveAuth()
                return VerificationResult.DecoySuccess
            }
        }

        val storedHashBase64 = prefs.getString(KEY_PIN_HASH, null)
        val storedSaltBase64 = prefs.getString(KEY_PIN_SALT, null)
        if (storedHashBase64 == null || storedSaltBase64 == null) {
            return VerificationResult.NoPinConfigured
        }

        val record = PinHasher.Record(
            salt = Base64.decode(storedSaltBase64, Base64.NO_WRAP),
            hash = Base64.decode(storedHashBase64, Base64.NO_WRAP),
            iterations = prefs.getInt(KEY_PIN_ITERATIONS, LEGACY_ITERATIONS),
            version = prefs.getInt(KEY_PIN_VERSION, PinHasher.VERSION_LEGACY_PBKDF2_12K)
        )
        val verification = pinHasher.verifyAndCheckMigration(pin.toCharArray(), record)
        return if (verification.isValid) {
            onDecoyActiveChanged(false)
            if (verification.needsMigration) {
                setPin(pin)
            } else {
                prefs.edit()
                    .putInt(KEY_FAILED_ATTEMPTS, 0)
                    .putLong(KEY_LOCKOUT_UNTIL_ELAPSED_MS, 0L)
                    .putLong(KEY_LOCKOUT_UNTIL_WALL_TIME_MS, 0L)
                    .putLong(KEY_LOCKOUT_DURATION_MS, 0L)
                    .apply()
            }
            onRecordSensitiveAuth()
            VerificationResult.Success
        } else {
            VerificationResult.Failed(LockoutPolicy.ATTEMPTS_BEFORE_LOCKOUT)
        }
    }

    fun getLockoutRemainingMs(): Long {
        val lockoutUntilElapsed = prefs.getLong(KEY_LOCKOUT_UNTIL_ELAPSED_MS, 0L)
        val lockoutUntilWall = prefs.getLong(KEY_LOCKOUT_UNTIL_WALL_TIME_MS, 0L)
        val lockoutDuration = prefs.getLong(KEY_LOCKOUT_DURATION_MS, 0L)
        return lockoutPolicy.isLockedOut(
            lockoutUntilElapsedMs = lockoutUntilElapsed,
            currentElapsedMs = elapsedClockMs(),
            lockoutUntilWallTimeMs = lockoutUntilWall,
            currentWallTimeMs = wallClockMs(),
            lockoutDurationMs = lockoutDuration
        )
    }

    fun safeResetAuth() {
        prefs.edit()
            .remove(KEY_PIN_HASH)
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_ITERATIONS)
            .remove(KEY_PIN_VERSION)
            .remove(KEY_DECOY_PIN_HASH)
            .remove(KEY_DECOY_PIN_SALT)
            .remove(KEY_DECOY_PIN_ITERATIONS)
            .remove(KEY_FAILED_ATTEMPTS)
            .remove(KEY_LOCKOUT_UNTIL_ELAPSED_MS)
            .remove(KEY_LOCKOUT_UNTIL_WALL_TIME_MS)
            .remove(KEY_LOCKOUT_DURATION_MS)
            .remove(KEY_FIRST_TIME_SETUP_DONE)
            .putInt(KEY_AUTO_LOCK_SECONDS, AUTO_LOCK_1_MIN) // Reset to 1 minute default
            .apply()
    }
}
