package com.example.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.BrandingWatermark
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.security.PinSecurityManager
import com.example.ui.theme.VColor

@Composable
fun SettingsSecuritySectionContent(
    securityManager: PinSecurityManager,
    isDecoyActive: Boolean,
    currentAutoLockLabel: String,
    biometricEnabled: Boolean,
    onBiometricChange: (Boolean) -> Unit,
    flagSecureEnabled: Boolean,
    onFlagSecureChange: (Boolean) -> Unit,
    privacyCurtainEnabled: Boolean,
    onPrivacyCurtainChange: (Boolean) -> Unit,
    watermarkEnabled: Boolean,
    onWatermarkChange: (Boolean) -> Unit,
    lockOnScreenOff: Boolean,
    onLockOnScreenOffChange: (Boolean) -> Unit,
    flipToLockEnabled: Boolean,
    onFlipToLockChange: (Boolean) -> Unit,
    shakeToLock: Boolean,
    onShakeToLockChange: (Boolean) -> Unit,
    shakeSensitivityLevel: Int,
    clipboardClearSeconds: Int,
    shuffleKeypadEnabled: Boolean,
    onShuffleKeypadChange: (Boolean) -> Unit,
    hapticEnabled: Boolean,
    onHapticChange: (Boolean) -> Unit,
    sensitiveActionReauth: Boolean,
    onSensitiveActionReauthChange: (Boolean) -> Unit,
    autoWipeDays: Int,
    matchAutoLock: Boolean,
    matchChangePin: Boolean,
    matchDecoyPin: Boolean,
    matchBiometric: Boolean,
    matchFlagSecure: Boolean,
    matchWatermark: Boolean,
    matchScreenOff: Boolean,
    matchFlip: Boolean,
    matchShake: Boolean,
    matchClipboard: Boolean,
    matchShuffle: Boolean,
    matchHaptic: Boolean,
    matchReauth: Boolean,
    matchAutoWipe: Boolean,
    onShowAutoLockDialog: () -> Unit,
    onShowPinChangeDialog: () -> Unit,
    onShowDecoyPinDialog: () -> Unit,
    onShowShakeSensitivityDialog: () -> Unit,
    onShowClipboardClearDialog: () -> Unit,
    onShowAutoWipeDialog: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val watermarkOnMsg = stringResource(R.string.settings_watermark_on_msg)
    val watermarkOffMsg = stringResource(R.string.settings_watermark_off_msg)

    if (matchAutoLock) {
        SettingsActionRow(
            title = stringResource(R.string.settings_security_auto_lock),
            subtitle = stringResource(R.string.settings_security_auto_lock_sub),
            icon = Icons.Default.LockClock,
            trailingText = currentAutoLockLabel,
            trailingTag = "auto_lock_label",
            onClick = onShowAutoLockDialog
        )
    }
    if (matchChangePin) {
        SettingsActionRow(
            title = stringResource(R.string.settings_security_change_pin),
            subtitle = stringResource(R.string.settings_security_change_pin_sub),
            icon = Icons.Default.LockReset,
            buttonLabel = stringResource(R.string.settings_btn_update),
            onClick = onShowPinChangeDialog
        )
    }
    if (matchDecoyPin && !isDecoyActive) {
        val decoyStarterEnabled by com.example.security.DecoyStarterVaultStore.enabled.collectAsState()
        val msgEnabled = stringResource(R.string.w3_decoy_starter_enable_msg)
        val msgCleared = stringResource(R.string.w3_decoy_starter_cleared)
        SettingsActionRow(
            title = stringResource(R.string.settings_security_decoy_pin),
            subtitle = stringResource(
                if (securityManager.isDecoyPinSetup) R.string.settings_decoy_active_sub
                else R.string.settings_decoy_inactive_sub
            ),
            icon = Icons.Default.VisibilityOff,
            buttonLabel = stringResource(
                if (securityManager.isDecoyPinSetup) R.string.settings_btn_manage
                else R.string.settings_btn_setup
            ),
            onClick = onShowDecoyPinDialog
        )
        if (securityManager.isDecoyPinSetup) {
            SettingsSwitchRow(
                title = stringResource(R.string.w3_decoy_starter_title),
                subtitle = stringResource(R.string.w3_decoy_starter_sub),
                checked = decoyStarterEnabled,
                onCheckedChange = { on ->
                    com.example.security.DecoyStarterVaultStore.setEnabled(on)
                    onShowMessage(if (on) msgEnabled else msgCleared)
                },
                icon = Icons.Default.VisibilityOff,
                testTag = "decoy_starter_pack_switch"
            )
        }
    }
    if (matchBiometric) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_security_biometric),
            subtitle = stringResource(R.string.settings_security_biometric_sub),
            checked = biometricEnabled,
            onCheckedChange = {
                onBiometricChange(it)
                securityManager.isBiometricEnabled = it
            },
            icon = Icons.Default.Fingerprint
        )
    }
    if (matchFlagSecure) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_screen_privacy_title),
            subtitle = stringResource(R.string.settings_screen_privacy_sub),
            checked = flagSecureEnabled,
            onCheckedChange = {
                onFlagSecureChange(it)
                securityManager.isFlagSecureEnabled = it
            },
            icon = Icons.Default.Security
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_privacy_curtain_title),
            subtitle = stringResource(R.string.settings_privacy_curtain_sub),
            checked = privacyCurtainEnabled,
            onCheckedChange = onPrivacyCurtainChange,
            icon = Icons.Default.VisibilityOff,
            testTag = "privacy_curtain_switch"
        )
    }
    if (matchWatermark) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_watermark_title),
            subtitle = stringResource(R.string.settings_watermark_sub),
            checked = watermarkEnabled,
            onCheckedChange = {
                onWatermarkChange(it)
                securityManager.isWatermarkEnabled = it
                onShowMessage(if (it) watermarkOnMsg else watermarkOffMsg)
            },
            icon = Icons.AutoMirrored.Filled.BrandingWatermark
        )
    }
    if (matchScreenOff) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_lock_screen_off_title),
            subtitle = stringResource(R.string.settings_lock_screen_off_sub),
            checked = lockOnScreenOff,
            onCheckedChange = {
                onLockOnScreenOffChange(it)
                securityManager.isLockOnScreenOffEnabled = it
            },
            icon = Icons.Default.Lock
        )
    }
    if (matchFlip) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_flip_lock_title),
            subtitle = stringResource(R.string.settings_flip_lock_sub),
            checked = flipToLockEnabled,
            onCheckedChange = {
                onFlipToLockChange(it)
                securityManager.isFlipToLockEnabled = it
            },
            icon = Icons.Default.ScreenRotation
        )
    }
    if (matchShake) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_shake_lock_title),
            subtitle = stringResource(R.string.settings_shake_lock_sub),
            checked = shakeToLock,
            onCheckedChange = {
                onShakeToLockChange(it)
                securityManager.isShakeToLockEnabled = it
            },
            icon = Icons.Default.Vibration
        )
        if (shakeToLock) {
            SettingsActionRow(
                title = stringResource(R.string.settings_shake_sens_title),
                subtitle = stringResource(R.string.settings_shake_sens_sub),
                icon = Icons.Default.Speed,
                trailingText = stringResource(
                    when (shakeSensitivityLevel) {
                        0 -> R.string.settings_shake_gentle
                        2 -> R.string.settings_shake_firm
                        else -> R.string.settings_shake_balanced
                    }
                ),
                onClick = onShowShakeSensitivityDialog
            )
        }
    }
    if (matchClipboard) {
        SettingsActionRow(
            title = stringResource(R.string.settings_clipboard_title),
            subtitle = stringResource(R.string.settings_clipboard_sub),
            icon = Icons.Default.Timer,
            trailingText = when (clipboardClearSeconds) {
                0 -> stringResource(R.string.settings_btn_off)
                15 -> stringResource(R.string.settings_clipboard_15s)
                30 -> stringResource(R.string.settings_clipboard_30s)
                60 -> stringResource(R.string.settings_clipboard_1m)
                120 -> stringResource(R.string.settings_clipboard_2m)
                else -> "${clipboardClearSeconds}s"
            },
            onClick = onShowClipboardClearDialog
        )
    }
    if (matchShuffle) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_shuffle_title),
            subtitle = stringResource(R.string.settings_shuffle_sub),
            checked = shuffleKeypadEnabled,
            onCheckedChange = {
                onShuffleKeypadChange(it)
                securityManager.isShuffleKeypadEnabled = it
            },
            icon = Icons.Default.Shuffle
        )
    }
    if (matchHaptic) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_haptic_title),
            subtitle = stringResource(R.string.settings_haptic_sub),
            checked = hapticEnabled,
            onCheckedChange = {
                onHapticChange(it)
                securityManager.isHapticEnabled = it
            },
            icon = Icons.Default.Vibration
        )
    }
    if (matchReauth) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_reauth_title),
            subtitle = stringResource(R.string.settings_reauth_sub),
            checked = sensitiveActionReauth,
            onCheckedChange = {
                onSensitiveActionReauthChange(it)
                securityManager.isSensitiveActionReauthRequired = it
            },
            icon = Icons.Default.Security
        )
    }
    if (matchAutoWipe) {
        SettingsActionRow(
            title = stringResource(R.string.settings_autowipe_title),
            subtitle = if (autoWipeDays > 0) {
                stringResource(R.string.settings_autowipe_days_fmt, autoWipeDays)
            } else {
                stringResource(R.string.settings_autowipe_disabled)
            },
            icon = Icons.Default.DeleteSweep,
            iconTint = if (autoWipeDays > 0) VColor.Danger else VColor.AccentSolid,
            buttonLabel = if (autoWipeDays > 0) "${autoWipeDays}d" else stringResource(R.string.settings_btn_configure),
            onClick = onShowAutoWipeDialog
        )
    }
}
