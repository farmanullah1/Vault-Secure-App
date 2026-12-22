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
            buttonLabel = "Update",
            onClick = onShowPinChangeDialog
        )
    }
    if (matchDecoyPin && !isDecoyActive) {
        SettingsActionRow(
            title = stringResource(R.string.settings_security_decoy_pin),
            subtitle = if (securityManager.isDecoyPinSetup) "Active • Opens an empty plausible safe" else "Set a secondary code that opens an empty vault",
            icon = Icons.Default.VisibilityOff,
            buttonLabel = if (securityManager.isDecoyPinSetup) "Manage" else "Set Up",
            onClick = onShowDecoyPinDialog
        )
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
            title = "Screen Privacy Protection",
            subtitle = "Blocks screenshots and blurs recent app previews",
            checked = flagSecureEnabled,
            onCheckedChange = {
                onFlagSecureChange(it)
                securityManager.isFlagSecureEnabled = it
            },
            icon = Icons.Default.Security
        )
        SettingsSwitchRow(
            title = "App-Switcher Privacy Curtain",
            subtitle = "Masks unlocked screens immediately whenever you leave or switch apps",
            checked = privacyCurtainEnabled,
            onCheckedChange = onPrivacyCurtainChange,
            icon = Icons.Default.VisibilityOff,
            testTag = "privacy_curtain_switch"
        )
    }
    if (matchWatermark) {
        SettingsSwitchRow(
            title = "Anti-Leak Watermark",
            subtitle = "Subtle overlay stamp when viewing protected photos and videos",
            checked = watermarkEnabled,
            onCheckedChange = {
                onWatermarkChange(it)
                securityManager.isWatermarkEnabled = it
                onShowMessage(if (it) "Watermark overlay enabled" else "Watermark overlay disabled")
            },
            icon = Icons.AutoMirrored.Filled.BrandingWatermark
        )
    }
    if (matchScreenOff) {
        SettingsSwitchRow(
            title = "Lock on Screen Off",
            subtitle = "Automatically return to cover when power button turns off screen",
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
            title = "Flip-to-Lock Panic",
            subtitle = "Instantly lock the vault when phone is placed face down",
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
            title = "Emergency Shake-to-Lock",
            subtitle = "Rapid device shake immediately locks and returns to cover",
            checked = shakeToLock,
            onCheckedChange = {
                onShakeToLockChange(it)
                securityManager.isShakeToLockEnabled = it
            },
            icon = Icons.Default.Vibration
        )
        if (shakeToLock) {
            SettingsActionRow(
                title = "Shake Panic Sensitivity",
                subtitle = "Force threshold needed to trigger emergency lock",
                icon = Icons.Default.Speed,
                trailingText = when (shakeSensitivityLevel) {
                    0 -> "Gentle"
                    2 -> "Firm"
                    else -> "Balanced"
                },
                onClick = onShowShakeSensitivityDialog
            )
        }
    }
    if (matchClipboard) {
        SettingsActionRow(
            title = "Clipboard Auto-Clear",
            subtitle = "Wipes copied wallet passwords, 2FA codes & notes from clipboard",
            icon = Icons.Default.Timer,
            trailingText = when (clipboardClearSeconds) {
                0 -> "Off"
                15 -> "15 sec"
                30 -> "30 sec"
                60 -> "1 min"
                120 -> "2 min"
                else -> "${clipboardClearSeconds}s"
            },
            onClick = onShowClipboardClearDialog
        )
    }
    if (matchShuffle) {
        SettingsSwitchRow(
            title = "Shuffle Keypad Digits",
            subtitle = "Randomizes PIN pad numbers to prevent shoulder surfing",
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
            title = "Haptic Tactile Feedback",
            subtitle = "Subtle vibration on keypad presses and vault actions",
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
            title = "Re-Verify PIN on Export or Purge",
            subtitle = "Requires PIN confirmation before permanent deletion or export",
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
            title = "Inactivity Auto-Wipe Guard",
            subtitle = when (autoWipeDays) {
                30 -> "Clears vault index after 30 days unopened"
                60 -> "Clears vault index after 60 days unopened"
                90 -> "Clears vault index after 90 days unopened"
                else -> "Disabled (never auto-erases)"
            },
            icon = Icons.Default.DeleteSweep,
            iconTint = if (autoWipeDays > 0) VColor.Danger else VColor.AccentSolid,
            buttonLabel = if (autoWipeDays > 0) "${autoWipeDays}d" else "Configure",
            onClick = onShowAutoWipeDialog
        )
    }
}
