package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.util.Base64
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import java.security.spec.InvalidKeySpecException
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class DisguiseMode {
    SIM_SERVICE,
    CALCULATOR,
    NOTES,
    WEATHER,
    CLOCK
}

data class IntruderLog(
    val timestamp: Long,
    val attemptedPinLength: Int,
    val failedCount: Int
)

/**
 * PinSecurityManager handles PIN setup, cryptographic hashing (PBKDF2-HMAC-SHA256),
 * decoy PIN verification, lockout rate-limiting, and auto-lock timeouts using SystemClock.elapsedRealtime().
 * Conforms to Master Build Spec v3 (Sections 9.1-9.4, Acceptance Criteria 15-17).
 */
class PinSecurityManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("vault_security_prefs", Context.MODE_PRIVATE)

    companion object {
        internal const val KEY_PIN_HASH = "key_pin_hash"
        internal const val KEY_PIN_SALT = "key_pin_salt"
        internal const val KEY_PIN_ITERATIONS = "key_pin_iterations"
        internal const val KEY_PIN_VERSION = "key_pin_version"
        internal const val KEY_DECOY_PIN_HASH = "key_decoy_pin_hash"
        internal const val KEY_DECOY_PIN_SALT = "key_decoy_pin_salt"
        internal const val KEY_DECOY_PIN_ITERATIONS = "key_decoy_pin_iterations"
        internal const val KEY_FAILED_ATTEMPTS = "key_failed_attempts"
        internal const val KEY_LOCKOUT_UNTIL_ELAPSED_MS = "key_lockout_until_elapsed_ms"
        internal const val KEY_BIOMETRIC_ENABLED = "key_biometric_enabled"
        internal const val KEY_FLAG_SECURE = "key_flag_secure"
        internal const val KEY_GO_STRAIGHT_TO_VAULT = "key_go_straight_to_vault"
        internal const val KEY_AUTO_LOCK_SECONDS = "key_auto_lock_seconds"
        internal const val KEY_LAST_BACKGROUND_ELAPSED_MS = "key_last_background_elapsed_ms"
        internal const val KEY_FIRST_TIME_SETUP_DONE = "key_first_time_setup_done"
        internal const val KEY_HAPTIC_ENABLED = "key_haptic_enabled"
        internal const val KEY_SHUFFLE_KEYPAD = "key_shuffle_keypad"
        internal const val KEY_JAZZ_HELPLINE = "key_jazz_helpline"
        internal const val KEY_ZONG_HELPLINE = "key_zong_helpline"
        internal const val KEY_VAULT_FOLDER_URI = "key_vault_folder_uri"
        internal const val KEY_DISGUISE_MODE = "key_disguise_mode"
        internal const val KEY_FLIP_TO_LOCK = "key_flip_to_lock"
        internal const val KEY_INTRUDER_LOGS = "key_intruder_logs"
        internal const val KEY_PIN_LENGTH = "key_pin_length"
        private const val KEY_LOCK_ON_SCREEN_OFF = "key_lock_on_screen_off"
        private const val KEY_DIRECT_PIN_LAUNCH = "key_direct_pin_launch"
        private const val KEY_SHAKE_TO_LOCK = "key_shake_to_lock"
        private const val KEY_SENSITIVE_ACTION_REAUTH = "key_sensitive_action_reauth"
        private const val KEY_WATERMARK_ENABLED = "key_watermark_enabled"
        private const val KEY_AUTO_WIPE_DAYS = "key_auto_wipe_days"
        private const val KEY_LAST_UNLOCK_TIMESTAMP = "key_last_unlock_timestamp"

        // Master Spec v3 Section 32: Intruder Photo Settings
        private const val KEY_INTRUDER_PHOTO_ENABLED = "key_intruder_photo_enabled"
        private const val KEY_INTRUDER_THRESHOLD = "key_intruder_threshold"
        private const val KEY_INTRUDER_CAPTURE_ON_BIOMETRIC = "key_intruder_capture_on_biometric"
        private const val KEY_INTRUDER_RETENTION_COUNT = "key_intruder_retention_count"
        private const val KEY_INTRUDER_IMMEDIATE_NOTIFICATION = "key_intruder_immediate_notification"

        // Master Spec v3 Section 33: Playback Privacy & Loop Settings
        private const val KEY_STOP_ON_HEADPHONE_DISCONNECT = "key_stop_on_headphone_disconnect"
        private const val KEY_SET_VOLUME_ZERO_ON_DISCONNECT = "key_set_volume_zero_on_disconnect"
        private const val KEY_SHOW_RESUME_BANNER = "key_show_resume_banner"
        private const val KEY_PAUSE_AUDIO_ON_LOCK = "key_pause_audio_on_lock"
        private const val KEY_AUTO_RESUME_AFTER_UNLOCK = "key_auto_resume_after_unlock"
        private const val KEY_DEFAULT_LOOP_MODE = "key_default_loop_mode"

        // Cryptographic keys per Spec v6 R-03 and Code Pack A5
        internal const val KEY_LOCKOUT_UNTIL_WALL_TIME_MS = "key_lockout_until_wall_time_ms"

        private const val ITERATIONS = PinHasher.DEFAULT_ITERATIONS
        private const val LEGACY_ITERATIONS = 12000

        // Auto-lock timing constants (Master Spec v3 Section 9.4 & Acceptance Criterion 15)
        const val AUTO_LOCK_IMMEDIATE = 0
        const val AUTO_LOCK_1_MIN = 60      // DEFAULT: 1 minute
        const val AUTO_LOCK_2_MIN = 120
        const val AUTO_LOCK_5_MIN = 300
        const val AUTO_LOCK_30_MIN = 1800
        const val AUTO_LOCK_ON_APP_CLOSE = -1

        private const val KEY_EXPERIMENTAL_COVERS = "key_experimental_covers"

        // Verified Pakistani Telecom Customer Care Helplines (Section 10.2)
        const val DEFAULT_JAZZ_HELPLINE = "111"
        const val DEFAULT_ZONG_HELPLINE = "310"
    }

    val pinHasher = PinHasher()
    val lockoutPolicy = LockoutPolicy()
    val autoLockPolicy = AutoLockPolicy()

    var isExperimentalCoversEnabled: Boolean
        get() = prefs.getBoolean(KEY_EXPERIMENTAL_COVERS, false)
        set(value) = prefs.edit().putBoolean(KEY_EXPERIMENTAL_COVERS, value).apply()

    var disguiseMode: DisguiseMode
        get() {
            if (!isExperimentalCoversEnabled) return DisguiseMode.SIM_SERVICE
            val name = prefs.getString(KEY_DISGUISE_MODE, DisguiseMode.SIM_SERVICE.name)
            return try { DisguiseMode.valueOf(name ?: DisguiseMode.SIM_SERVICE.name) } catch (e: Exception) { DisguiseMode.SIM_SERVICE }
        }
        set(value) = prefs.edit().putString(KEY_DISGUISE_MODE, value.name).apply()

    var isFlipToLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_FLIP_TO_LOCK, true)
        set(value) = prefs.edit().putBoolean(KEY_FLIP_TO_LOCK, value).apply()

    var activePaletteId: String
        get() = prefs.getString("key_active_palette", "emerald_mint") ?: "emerald_mint"
        set(value) = prefs.edit().putString("key_active_palette", value).apply()

    var themeModeId: String
        get() = prefs.getString("key_theme_mode", "system") ?: "system"
        set(value) = prefs.edit().putString("key_theme_mode", value).apply()

    var coverThemePolicyId: String
        get() = prefs.getString("key_cover_theme_policy", "match_system") ?: "match_system"
        set(value) = prefs.edit().putString("key_cover_theme_policy", value).apply()

    var typographyStyleId: String
        get() = prefs.getString("key_typography_style", "modern_geometric") ?: "modern_geometric"
        set(value) = prefs.edit().putString("key_typography_style", value).apply()

    var isHighContrastDaylightEnabled: Boolean
        get() = prefs.getBoolean("key_high_contrast_daylight", false)
        set(value) = prefs.edit().putBoolean("key_high_contrast_daylight", value).apply()

    var darkSurfaceStyleId: String
        get() = prefs.getString("key_dark_surface_style", "amoled") ?: "amoled"
        set(value) = prefs.edit().putString("key_dark_surface_style", value).apply()

    var lightSurfaceStyleId: String
        get() = prefs.getString("key_light_surface_style", "daylight") ?: "daylight"
        set(value) = prefs.edit().putString("key_light_surface_style", value).apply()

    var textScalePresetId: String
        get() = prefs.getString("key_text_scale_preset", "standard") ?: "standard"
        set(value) = prefs.edit().putString("key_text_scale_preset", value).apply()

    var scheduleStartMinutes: Int
        get() = prefs.getInt("key_schedule_start_minutes", 20 * 60)
        set(value) = prefs.edit().putInt("key_schedule_start_minutes", ((value % 1440) + 1440) % 1440).apply()

    var scheduleEndMinutes: Int
        get() = prefs.getInt("key_schedule_end_minutes", 7 * 60)
        set(value) = prefs.edit().putInt("key_schedule_end_minutes", ((value % 1440) + 1440) % 1440).apply()

    var isAmbientTintEnabled: Boolean
        get() = prefs.getBoolean("key_ambient_tint_enabled", true)
        set(value) = prefs.edit().putBoolean("key_ambient_tint_enabled", value).apply()

    // Cycle 3: OLED Extra-Dim bedtime slider (0.0f..0.65f)
    var oledExtraDimPercent: Float
        get() = prefs.getFloat("key_oled_extra_dim_percent", 0f).coerceIn(0f, 0.65f)
        set(value) = prefs.edit().putFloat("key_oled_extra_dim_percent", value.coerceIn(0f, 0.65f)).apply()

    // Cycle 3: Per-cover disguise theme override (null = follow global coverThemePolicyId)
    fun getPerCoverThemePolicyId(mode: DisguiseMode): String? =
        prefs.getString("key_cover_policy_${mode.name}", null)

    fun setPerCoverThemePolicyId(mode: DisguiseMode, policyId: String?) {
        if (policyId == null) {
            prefs.edit().remove("key_cover_policy_${mode.name}").apply()
        } else {
            prefs.edit().putString("key_cover_policy_${mode.name}", policyId).apply()
        }
    }

    fun getAllPerCoverThemePolicyIds(): Map<DisguiseMode, String> {
        return DisguiseMode.entries.mapNotNull { mode ->
            getPerCoverThemePolicyId(mode)?.let { mode to it }
        }.toMap()
    }

    // Cycle 3: Independent App Icon Style ID ("" = match active disguiseMode)
    var disguiseIconStyleId: String
        get() = prefs.getString("key_disguise_icon_style", "") ?: ""
        set(value) = prefs.edit().putString("key_disguise_icon_style", value).apply()

    // Cycle 3: Customizable Dashboard Greeting & Configurable Trash Retention (7 / 14 / 30 days)
    var dashboardGreeting: String
        get() = prefs.getString("key_dashboard_greeting", "Private Safe") ?: "Private Safe"
        set(value) = prefs.edit().putString("key_dashboard_greeting", value.trim().take(36)).apply()

    var trashRetentionDays: Int
        get() = prefs.getInt("key_trash_retention_days", 30).coerceIn(1, 90)
        set(value) = prefs.edit().putInt("key_trash_retention_days", value.coerceIn(1, 90)).apply()

    // Cycle 3: Dismissible contextual Feature Coach tips
    var dismissedCoachTips: Set<String>
        get() = prefs.getStringSet("key_dismissed_coach_tips", emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet("key_dismissed_coach_tips", value).apply()

    fun dismissCoachTip(tipKey: String) {
        dismissedCoachTips = dismissedCoachTips + tipKey
    }

    fun resetCoachTips() {
        prefs.edit().remove("key_dismissed_coach_tips").apply()
    }

    var preferEncryptedInternalVault: Boolean
        get() = prefs.getBoolean("key_prefer_encrypted_internal_vault", true)
        set(value) = prefs.edit().putBoolean("key_prefer_encrypted_internal_vault", value).apply()

    var lastMaintenanceTimestamp: Long
        get() = prefs.getLong("key_last_maintenance_ts", 0L)
        set(value) = prefs.edit().putLong("key_last_maintenance_ts", value).apply()

    fun recordIntruderAttempt(pinLength: Int, failedCount: Int) {
        val entry = "${System.currentTimeMillis()}:$pinLength:$failedCount"
        val existing = prefs.getStringSet(KEY_INTRUDER_LOGS, emptySet()) ?: emptySet()
        val updated = (existing + entry).toList().takeLast(30).toSet()
        prefs.edit().putStringSet(KEY_INTRUDER_LOGS, updated).apply()
    }

    fun getIntruderLogs(): List<IntruderLog> {
        val entries = prefs.getStringSet(KEY_INTRUDER_LOGS, emptySet()) ?: emptySet()
        return entries.mapNotNull { str ->
            val parts = str.split(":")
            if (parts.size >= 3) {
                val time = parts[0].toLongOrNull() ?: return@mapNotNull null
                val len = parts[1].toIntOrNull() ?: 0
                val count = parts[2].toIntOrNull() ?: 1
                IntruderLog(time, len, count)
            } else null
        }.sortedByDescending { it.timestamp }
    }

    fun clearIntruderLogs() {
        prefs.edit().remove(KEY_INTRUDER_LOGS).apply()
    }

    val isPinSetup: Boolean
        get() = prefs.getString(KEY_PIN_HASH, null) != null

    val isDecoyPinSetup: Boolean
        get() = prefs.getString(KEY_DECOY_PIN_HASH, null) != null

    var isBiometricEnabled: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, value).apply()

    var isFlagSecureEnabled: Boolean
        get() = prefs.getBoolean(KEY_FLAG_SECURE, true)
        set(value) = prefs.edit().putBoolean(KEY_FLAG_SECURE, value).apply()

    var goStraightToVault: Boolean
        get() = prefs.getBoolean(KEY_GO_STRAIGHT_TO_VAULT, false)
        set(value) = prefs.edit().putBoolean(KEY_GO_STRAIGHT_TO_VAULT, value).apply()

    // Default auto-lock is 1 minute (Section 9.4 & Acceptance Criterion 21)
    var autoLockSeconds: Int
        get() = prefs.getInt(KEY_AUTO_LOCK_SECONDS, AUTO_LOCK_1_MIN)
        set(value) = prefs.edit().putInt(KEY_AUTO_LOCK_SECONDS, value).apply()

    // Track background timing via SystemClock.elapsedRealtime() (Criterion 17)
    var lastBackgroundElapsedRealtime: Long
        get() = prefs.getLong(KEY_LAST_BACKGROUND_ELAPSED_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_BACKGROUND_ELAPSED_MS, value).apply()

    var isFirstTimeSetupDone: Boolean
        get() = prefs.getBoolean(KEY_FIRST_TIME_SETUP_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_FIRST_TIME_SETUP_DONE, value).apply()

    var isHapticEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTIC_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTIC_ENABLED, value).apply()

    var isShuffleKeypadEnabled: Boolean
        get() = prefs.getBoolean(KEY_SHUFFLE_KEYPAD, false)
        set(value) = prefs.edit().putBoolean(KEY_SHUFFLE_KEYPAD, value).apply()

    var jazzHelpline: String
        get() = prefs.getString(KEY_JAZZ_HELPLINE, DEFAULT_JAZZ_HELPLINE) ?: DEFAULT_JAZZ_HELPLINE
        set(value) = prefs.edit().putString(KEY_JAZZ_HELPLINE, value.trim()).apply()

    var zongHelpline: String
        get() = prefs.getString(KEY_ZONG_HELPLINE, DEFAULT_ZONG_HELPLINE) ?: DEFAULT_ZONG_HELPLINE
        set(value) = prefs.edit().putString(KEY_ZONG_HELPLINE, value.trim()).apply()

    var vaultFolderUri: String?
        get() = prefs.getString(KEY_VAULT_FOLDER_URI, null)
        set(value) = prefs.edit().putString(KEY_VAULT_FOLDER_URI, value).apply()

    var isDecoySessionActive: Boolean = false

    // Sensitive action re-auth timestamp (valid for 2 minutes per Section 9.4)
    private var lastSensitiveActionAuthTime: Long = 0L

    fun recordSensitiveActionAuth() {
        lastSensitiveActionAuthTime = SystemClock.elapsedRealtime()
    }

    fun isSensitiveActionAuthValid(): Boolean {
        if (lastSensitiveActionAuthTime == 0L) return false
        val diff = SystemClock.elapsedRealtime() - lastSensitiveActionAuthTime
        return diff < 120_000L // 2 minutes
    }

    var pinLength: Int
        get() = prefs.getInt(KEY_PIN_LENGTH, 4)
        set(value) = prefs.edit().putInt(KEY_PIN_LENGTH, value.coerceIn(4, 8)).apply()

    var isLockOnScreenOffEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOCK_ON_SCREEN_OFF, true)
        set(value) = prefs.edit().putBoolean(KEY_LOCK_ON_SCREEN_OFF, value).apply()

    var isDirectPinLaunchEnabled: Boolean
        get() = prefs.getBoolean(KEY_DIRECT_PIN_LAUNCH, false)
        set(value) = prefs.edit().putBoolean(KEY_DIRECT_PIN_LAUNCH, value).apply()

    var isShakeToLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_SHAKE_TO_LOCK, false)
        set(value) = prefs.edit().putBoolean(KEY_SHAKE_TO_LOCK, value).apply()

    // 0 = Gentle (9.5 m/s²), 1 = Balanced (12.0 m/s²), 2 = Firm (16.0 m/s²)
    var shakeSensitivityLevel: Int
        get() = prefs.getInt("key_shake_sensitivity", 1).coerceIn(0, 2)
        set(value) = prefs.edit().putInt("key_shake_sensitivity", value.coerceIn(0, 2)).apply()

    // Automatic sensitive clipboard clear delay in seconds (0 = Disabled)
    var clipboardClearSeconds: Int
        get() = prefs.getInt("key_clipboard_clear_seconds", 30).coerceIn(0, 300)
        set(value) = prefs.edit().putInt("key_clipboard_clear_seconds", value.coerceIn(0, 300)).apply()

    var isDisguiseShortcutSyncEnabled: Boolean
        get() = prefs.getBoolean("key_disguise_shortcut_sync", true)
        set(value) = prefs.edit().putBoolean("key_disguise_shortcut_sync", value).apply()

    var isSensitiveActionReauthRequired: Boolean
        get() = prefs.getBoolean(KEY_SENSITIVE_ACTION_REAUTH, true)
        set(value) = prefs.edit().putBoolean(KEY_SENSITIVE_ACTION_REAUTH, value).apply()

    // --- Master Spec v3 Section 32: Intruder Photo Settings ---
    var isIntruderPhotoEnabled: Boolean
        get() = prefs.getBoolean(KEY_INTRUDER_PHOTO_ENABLED, false) // Default OFF per Spec 32.1
        set(value) = prefs.edit().putBoolean(KEY_INTRUDER_PHOTO_ENABLED, value).apply()

    var intruderThreshold: Int
        get() = prefs.getInt(KEY_INTRUDER_THRESHOLD, 1) // Default 1 attempt per Spec 32.1
        set(value) = prefs.edit().putInt(KEY_INTRUDER_THRESHOLD, value.coerceIn(1, 3)).apply()

    var isCaptureOnBiometricFailureEnabled: Boolean
        get() = prefs.getBoolean(KEY_INTRUDER_CAPTURE_ON_BIOMETRIC, false) // Default OFF per Spec 32.1
        set(value) = prefs.edit().putBoolean(KEY_INTRUDER_CAPTURE_ON_BIOMETRIC, value).apply()

    var intruderRetentionCount: Int
        get() = prefs.getInt(KEY_INTRUDER_RETENTION_COUNT, 50) // Default 50 per Spec 32.3
        set(value) = prefs.edit().putInt(KEY_INTRUDER_RETENTION_COUNT, value).apply()

    var isIntruderImmediateNotificationEnabled: Boolean
        get() = prefs.getBoolean(KEY_INTRUDER_IMMEDIATE_NOTIFICATION, false) // Default OFF per Spec 32.4
        set(value) = prefs.edit().putBoolean(KEY_INTRUDER_IMMEDIATE_NOTIFICATION, value).apply()

    // --- Master Spec v3 Section 33: Playback Privacy Settings ---
    var isStopOnHeadphoneDisconnectEnabled: Boolean
        get() = prefs.getBoolean(KEY_STOP_ON_HEADPHONE_DISCONNECT, true) // Default ON per Spec 33.2
        set(value) = prefs.edit().putBoolean(KEY_STOP_ON_HEADPHONE_DISCONNECT, value).apply()

    var isSetVolumeZeroOnDisconnectEnabled: Boolean
        get() = prefs.getBoolean(KEY_SET_VOLUME_ZERO_ON_DISCONNECT, true) // Default ON per Spec 33.2
        set(value) = prefs.edit().putBoolean(KEY_SET_VOLUME_ZERO_ON_DISCONNECT, value).apply()

    var isShowResumeBannerEnabled: Boolean
        get() = prefs.getBoolean(KEY_SHOW_RESUME_BANNER, true) // Default ON per Spec 33.2
        set(value) = prefs.edit().putBoolean(KEY_SHOW_RESUME_BANNER, value).apply()

    var isPauseAudioOnLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_PAUSE_AUDIO_ON_LOCK, false) // Default OFF per Spec 33.3
        set(value) = prefs.edit().putBoolean(KEY_PAUSE_AUDIO_ON_LOCK, value).apply()

    var isAutoResumeAfterUnlockEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_RESUME_AFTER_UNLOCK, false) // Default OFF per Spec 33.3
        set(value) = prefs.edit().putBoolean(KEY_AUTO_RESUME_AFTER_UNLOCK, value).apply()

    var defaultLoopMode: Int
        get() = prefs.getInt(KEY_DEFAULT_LOOP_MODE, 0) // 0: OFF, 1: LOOP_ONE, 2: LOOP_ALL
        set(value) = prefs.edit().putInt(KEY_DEFAULT_LOOP_MODE, value.coerceIn(0, 2)).apply()

    // Spec 04 §X-20 First-run checklist dismissal state
    var isChecklistDismissed: Boolean
        get() = prefs.getBoolean("key_first_run_checklist_dismissed", false)
        set(value) = prefs.edit().putBoolean("key_first_run_checklist_dismissed", value).apply()

    var isWatermarkEnabled: Boolean
        get() = prefs.getBoolean(KEY_WATERMARK_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_WATERMARK_ENABLED, value).apply()

    var autoWipeDays: Int
        get() = prefs.getInt(KEY_AUTO_WIPE_DAYS, 0) // 0 = Disabled
        set(value) = prefs.edit().putInt(KEY_AUTO_WIPE_DAYS, value).apply()

    var lastUnlockTimestamp: Long
        get() = prefs.getLong(KEY_LAST_UNLOCK_TIMESTAMP, System.currentTimeMillis())
        set(value) = prefs.edit().putLong(KEY_LAST_UNLOCK_TIMESTAMP, value).apply()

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
                isDecoySessionActive = true
                prefs.edit().putInt(KEY_FAILED_ATTEMPTS, 0).apply()
                recordSensitiveActionAuth()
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
            isDecoySessionActive = false

            // Automatic silent migration per Spec v6 R-03:
            // Upgrade legacy hash (SHA-256 or 12k iterations) to PBKDF2-HMAC-SHA256 >= 210,000 iterations
            if (verification.needsMigration) {
                setPin(pin)
            } else {
                prefs.edit()
                    .putInt(KEY_FAILED_ATTEMPTS, 0)
                    .putLong(KEY_LOCKOUT_UNTIL_ELAPSED_MS, 0L)
                    .putLong(KEY_LOCKOUT_UNTIL_WALL_TIME_MS, 0L)
                    .apply()
            }
            recordSensitiveActionAuth()
            return VerificationResult.Success
        } else {
            val currentFailed = prefs.getInt(KEY_FAILED_ATTEMPTS, 0)
            val decision = lockoutPolicy.onAttemptFailed(currentFailed)
            recordIntruderAttempt(pin.length, currentFailed + 1)

            val editor = prefs.edit().putInt(KEY_FAILED_ATTEMPTS, currentFailed + 1)
            return when (decision) {
                is LockoutPolicy.Decision.LockedOut -> {
                    val lockoutUntilElapsed = SystemClock.elapsedRealtime() + decision.lockoutDurationMs
                    val lockoutUntilWall = System.currentTimeMillis() + decision.lockoutDurationMs
                    editor.putLong(KEY_LOCKOUT_UNTIL_ELAPSED_MS, lockoutUntilElapsed)
                    editor.putLong(KEY_LOCKOUT_UNTIL_WALL_TIME_MS, lockoutUntilWall)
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

    fun getLockoutRemainingMs(): Long {
        val lockoutUntilElapsed = prefs.getLong(KEY_LOCKOUT_UNTIL_ELAPSED_MS, 0L)
        val lockoutUntilWall = prefs.getLong(KEY_LOCKOUT_UNTIL_WALL_TIME_MS, 0L)
        return lockoutPolicy.isLockedOut(
            lockoutUntilElapsedMs = lockoutUntilElapsed,
            currentElapsedMs = SystemClock.elapsedRealtime(),
            lockoutUntilWallTimeMs = lockoutUntilWall,
            currentWallTimeMs = System.currentTimeMillis()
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
            .remove(KEY_FIRST_TIME_SETUP_DONE)
            .putInt(KEY_AUTO_LOCK_SECONDS, AUTO_LOCK_1_MIN) // Reset to 1 minute default
            .apply()
    }

    sealed class VerificationResult {
        object Success : VerificationResult()
        object DecoySuccess : VerificationResult()
        data class Failed(val attemptsRemainingBeforeLockout: Int) : VerificationResult()
        data class LockedOut(val remainingMs: Long) : VerificationResult()
        object NoPinConfigured : VerificationResult()
        data class Error(val message: String) : VerificationResult()
    }
}
