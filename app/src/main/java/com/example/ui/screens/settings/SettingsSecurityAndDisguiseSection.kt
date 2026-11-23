package com.example.ui.screens.settings

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.security.DisguiseMode
import com.example.security.PinSecurityManager
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

@Composable
fun SettingsSecuritySectionContent(
    securityManager: PinSecurityManager,
    isDecoyActive: Boolean,
    currentAutoLockLabel: String,
    biometricEnabled: Boolean,
    onBiometricChange: (Boolean) -> Unit,
    flagSecureEnabled: Boolean,
    onFlagSecureChange: (Boolean) -> Unit,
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
            title = "Auto-Lock Timeout",
            subtitle = "Choose how quickly the vault locks when you leave",
            icon = Icons.Default.LockClock,
            trailingText = currentAutoLockLabel,
            trailingTag = "auto_lock_label",
            onClick = onShowAutoLockDialog
        )
    }
    if (matchChangePin) {
        SettingsActionRow(
            title = "Change Master PIN",
            subtitle = "Update your primary 4–8 digit unlock code",
            icon = Icons.Default.LockReset,
            buttonLabel = "Update",
            onClick = onShowPinChangeDialog
        )
    }
    if (matchDecoyPin && !isDecoyActive) {
        SettingsActionRow(
            title = "Decoy PIN Safe",
            subtitle = if (securityManager.isDecoyPinSetup) "Active • Opens an empty plausible safe" else "Set a secondary code that opens an empty vault",
            icon = Icons.Default.VisibilityOff,
            buttonLabel = if (securityManager.isDecoyPinSetup) "Manage" else "Set Up",
            onClick = onShowDecoyPinDialog
        )
    }
    if (matchBiometric) {
        SettingsSwitchRow(
            title = "Biometric Unlock",
            subtitle = "Use fingerprint or face recognition to unlock",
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
            icon = Icons.Default.BrandingWatermark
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

@Composable
fun SettingsDisguiseSectionContent(
    context: Context,
    securityManager: PinSecurityManager,
    currentDisguise: DisguiseMode,
    directPinLaunch: Boolean,
    onDirectPinLaunchChange: (Boolean) -> Unit,
    goStraightToVault: Boolean,
    onGoStraightToVaultChange: (Boolean) -> Unit,
    shortcutSyncEnabled: Boolean,
    onShortcutSyncChange: (Boolean) -> Unit,
    matchDisguisePicker: Boolean,
    matchDirectPin: Boolean,
    matchGoStraight: Boolean,
    matchHelplines: Boolean,
    matchShortcuts: Boolean,
    onShowDisguiseDialog: () -> Unit,
    onShowHelplineDialog: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    if (matchDisguisePicker) {
        SettingsActionRow(
            title = "Cover Disguise Style",
            subtitle = when (currentDisguise) {
                DisguiseMode.CALCULATOR -> "Working math calculator cover"
                DisguiseMode.NOTES -> "Daily checklist and note pad cover"
                DisguiseMode.WEATHER -> "Realistic local weather forecast cover"
                DisguiseMode.CLOCK -> "Bedside digital clock and alarm cover"
                else -> "Carrier service utility cover"
            },
            icon = Icons.Default.SimCard,
            buttonLabel = "Switch",
            onClick = onShowDisguiseDialog
        )
    }
    if (matchDirectPin) {
        SettingsSwitchRow(
            title = "Direct PIN Screen on Launch",
            subtitle = "Skip cover disguise and open PIN keypad immediately",
            checked = directPinLaunch,
            onCheckedChange = {
                onDirectPinLaunchChange(it)
                securityManager.isDirectPinLaunchEnabled = it
            },
            icon = Icons.Default.Password
        )
    }
    if (matchGoStraight) {
        SettingsSwitchRow(
            title = "Go Straight to Vault",
            subtitle = "Open library directly after carrier unlock authentication",
            checked = goStraightToVault,
            onCheckedChange = {
                onGoStraightToVaultChange(it)
                securityManager.goStraightToVault = it
            },
            icon = Icons.Default.Visibility
        )
    }
    if (matchHelplines) {
        SettingsActionRow(
            title = "Carrier Disguise Helplines",
            subtitle = "Jazz: ${securityManager.jazzHelpline} • Zong: ${securityManager.zongHelpline}",
            icon = Icons.Default.Phone,
            buttonLabel = "Edit",
            onClick = onShowHelplineDialog
        )
    }
    if (matchShortcuts) {
        SettingsSwitchRow(
            title = "Cover Launcher Shortcuts",
            subtitle = "Sync safe cover shortcuts matching your active disguise",
            checked = shortcutSyncEnabled,
            onCheckedChange = { enabled ->
                onShortcutSyncChange(enabled)
                securityManager.isDisguiseShortcutSyncEnabled = enabled
                com.example.security.DisguiseShortcutSync.sync(context)
                com.example.widget.DisguiseGlanceWidgetProvider.updateAll(context)
                onShowMessage(if (enabled) "Cover shortcuts synced" else "Dynamic cover shortcuts cleared")
            },
            icon = Icons.Default.Widgets
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val awm = remember(context) { AppWidgetManager.getInstance(context) }
            if (awm.isRequestPinAppWidgetSupported) {
                SettingsActionRow(
                    title = "Utility Home Widget",
                    subtitle = "Pin cover widget matching your current disguise",
                    icon = Icons.Default.Widgets,
                    buttonLabel = "Pin Widget",
                    onClick = {
                        val provider = ComponentName(
                            context,
                            com.example.widget.DisguiseGlanceWidgetProvider::class.java
                        )
                        val ok = awm.requestPinAppWidget(provider, null, null)
                        if (!ok) {
                            onShowMessage("Add widget from your home screen picker")
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun SettingsIntruderSectionContent(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    viewModel: VaultViewModel,
    unseenIntruderCount: Int,
    intruderPhotoEnabled: Boolean,
    onIntruderPhotoChange: (Boolean) -> Unit,
    intruderThreshold: Int,
    captureOnBiometricFailure: Boolean,
    onCaptureBiometricChange: (Boolean) -> Unit,
    intruderRetention: Int,
    isTestingCapture: Boolean,
    onTestingCaptureChange: (Boolean) -> Unit,
    onRequestCameraPermission: () -> Unit,
    onShowThresholdDialog: () -> Unit,
    onShowRetentionDialog: () -> Unit
) {
    SettingsSwitchRow(
        title = "Intruder Front-Camera Capture",
        subtitle = "Take a front-camera photo on failed unlock attempts",
        checked = intruderPhotoEnabled,
        onCheckedChange = { enable ->
            if (enable) {
                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                    onIntruderPhotoChange(true)
                    viewModel.securityManager.isIntruderPhotoEnabled = true
                } else {
                    onRequestCameraPermission()
                }
            } else {
                onIntruderPhotoChange(false)
                viewModel.securityManager.isIntruderPhotoEnabled = false
            }
        },
        icon = Icons.Default.CameraAlt
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(VColor.Surface2)
            .padding(12.dp)
    ) {
        Text(
            text = "Privacy Notice: Android displays the green camera dot whenever the camera is accessed. No sound or indicator is bypassed.",
            style = MaterialTheme.typography.bodySmall,
            color = VColor.TextSecondary
        )
    }

    SettingsActionRow(
        title = "Capture Trigger Threshold",
        subtitle = "Number of wrong attempts before taking a photo",
        icon = Icons.Default.Warning,
        trailingText = "After $intruderThreshold attempt(s)",
        onClick = onShowThresholdDialog
    )

    SettingsSwitchRow(
        title = "Capture on Biometric Mismatch",
        subtitle = "Also take a photo when fingerprint scan fails repeatedly",
        checked = captureOnBiometricFailure,
        onCheckedChange = {
            onCaptureBiometricChange(it)
            viewModel.securityManager.isCaptureOnBiometricFailureEnabled = it
        },
        icon = Icons.Default.Fingerprint
    )

    SettingsActionRow(
        title = "Photo Retention Limit",
        subtitle = "Automatically prunes oldest captures beyond limit",
        icon = Icons.Default.DeleteSweep,
        trailingText = if (intruderRetention == 0) "Unlimited" else "Latest $intruderRetention",
        onClick = onShowRetentionDialog
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = {
                Haptics.tick()
                onTestingCaptureChange(true)
                viewModel.intruderCaptureManager.testCapture(lifecycleOwner) { success, msg ->
                    onTestingCaptureChange(false)
                    viewModel.messenger.show(
                        if (success) "Sample photo captured" else "Capture failed: $msg",
                        isError = !success
                    )
                }
            },
            enabled = !isTestingCapture,
            colors = ButtonDefaults.buttonColors(containerColor = VColor.Surface2),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
        ) {
            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isTestingCapture) "Capturing..." else "Test Camera", color = VColor.TextPrimary, style = MaterialTheme.typography.labelMedium)
        }

        Button(
            onClick = {
                Haptics.tick()
                viewModel.navigateTo(Screen.IntruderLogs)
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (unseenIntruderCount > 0) VColor.Danger else VColor.Surface2
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
        ) {
            Icon(
                Icons.Default.Shield,
                contentDescription = null,
                tint = if (unseenIntruderCount > 0) Color.White else VColor.AccentSolid,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (unseenIntruderCount > 0) "Logs ($unseenIntruderCount New)" else "View Logs",
                color = if (unseenIntruderCount > 0) Color.White else VColor.TextPrimary,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
fun SettingsPlaybackSectionContent(
    securityManager: PinSecurityManager,
    loopName: String,
    stopOnHeadphoneDisconnect: Boolean,
    onStopHeadphoneChange: (Boolean) -> Unit,
    setVolumeZeroOnDisconnect: Boolean,
    onSetVolumeZeroChange: (Boolean) -> Unit,
    showResumeBanner: Boolean,
    onShowResumeBannerChange: (Boolean) -> Unit,
    pauseAudioOnLock: Boolean,
    onPauseAudioOnLockChange: (Boolean) -> Unit,
    autoResumeAfterUnlock: Boolean,
    onAutoResumeChange: (Boolean) -> Unit,
    matchHeadphone: Boolean,
    matchVolume: Boolean,
    matchResumeBanner: Boolean,
    matchPauseLock: Boolean,
    matchAutoResume: Boolean,
    matchRepeat: Boolean,
    onShowLoopDialog: () -> Unit
) {
    if (matchHeadphone) {
        SettingsSwitchRow(
            title = "Pause on Headphone Disconnect",
            subtitle = "Immediately pause playback if earphones are unplugged",
            checked = stopOnHeadphoneDisconnect,
            onCheckedChange = {
                onStopHeadphoneChange(it)
                securityManager.isStopOnHeadphoneDisconnectEnabled = it
            },
            icon = Icons.Default.Headphones
        )
    }
    if (matchVolume) {
        SettingsSwitchRow(
            title = "Mute Media Volume on Unplug",
            subtitle = "Silences device speaker output when headphones disconnect",
            checked = setVolumeZeroOnDisconnect,
            onCheckedChange = {
                onSetVolumeZeroChange(it)
                securityManager.isSetVolumeZeroOnDisconnectEnabled = it
            },
            icon = Icons.Default.VolumeMute
        )
    }
    if (matchResumeBanner) {
        SettingsSwitchRow(
            title = "Show Quick Resume Banner",
            subtitle = "Displays an on-screen resume prompt after accidental unplug",
            checked = showResumeBanner,
            onCheckedChange = {
                onShowResumeBannerChange(it)
                securityManager.isShowResumeBannerEnabled = it
            },
            icon = Icons.Default.PlayCircle
        )
    }
    if (matchPauseLock) {
        SettingsSwitchRow(
            title = "Pause Music When Screen Locks",
            subtitle = "Off by default so audio plays in pocket; enable for strict silence",
            checked = pauseAudioOnLock,
            onCheckedChange = {
                onPauseAudioOnLockChange(it)
                securityManager.isPauseAudioOnLockEnabled = it
            },
            icon = Icons.Default.Lock
        )
    }
    if (matchAutoResume) {
        SettingsSwitchRow(
            title = "Auto-Resume After Unlock",
            subtitle = "Continue paused playback immediately after unlocking the safe",
            checked = autoResumeAfterUnlock,
            onCheckedChange = {
                onAutoResumeChange(it)
                securityManager.isAutoResumeAfterUnlockEnabled = it
            },
            icon = Icons.Default.PlayCircle
        )
    }
    if (matchRepeat) {
        SettingsActionRow(
            title = "Default Repeat Mode",
            subtitle = "Initial loop behavior for video and audio players",
            icon = Icons.Default.Repeat,
            trailingText = loopName,
            onClick = onShowLoopDialog
        )
    }
}
