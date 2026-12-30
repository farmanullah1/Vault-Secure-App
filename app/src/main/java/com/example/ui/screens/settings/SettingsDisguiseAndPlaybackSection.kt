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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.R
import com.example.security.DisguiseMode
import com.example.security.PinSecurityManager
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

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
            title = stringResource(R.string.settings_disg_style_title),
            subtitle = when (currentDisguise) {
                DisguiseMode.CALCULATOR -> stringResource(R.string.settings_disg_sub_calc)
                DisguiseMode.NOTES -> stringResource(R.string.settings_disg_sub_notes)
                DisguiseMode.WEATHER -> stringResource(R.string.settings_disg_sub_weather)
                DisguiseMode.CLOCK -> stringResource(R.string.settings_disg_sub_clock)
                else -> stringResource(R.string.settings_disg_sub_sim)
            },
            icon = Icons.Default.SimCard,
            buttonLabel = stringResource(R.string.settings_disg_switch),
            onClick = onShowDisguiseDialog
        )
    }
    if (matchDirectPin) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_disg_direct_pin_title),
            subtitle = stringResource(R.string.settings_disg_direct_pin_sub),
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
            title = stringResource(R.string.settings_disg_straight_title),
            subtitle = stringResource(R.string.settings_disg_straight_sub),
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
            title = stringResource(R.string.settings_disg_helplines_title),
            subtitle = stringResource(R.string.settings_disg_helplines_fmt, securityManager.jazzHelpline, securityManager.zongHelpline),
            icon = Icons.Default.Phone,
            buttonLabel = stringResource(R.string.settings_disg_edit),
            onClick = onShowHelplineDialog
        )
    }
    if (matchShortcuts) {
        val syncedMsg = stringResource(R.string.settings_disg_shortcuts_synced)
        val clearedMsg = stringResource(R.string.settings_disg_shortcuts_cleared)
        SettingsSwitchRow(
            title = stringResource(R.string.settings_disg_shortcuts_title),
            subtitle = stringResource(R.string.settings_disg_shortcuts_sub),
            checked = shortcutSyncEnabled,
            onCheckedChange = { enabled ->
                onShortcutSyncChange(enabled)
                securityManager.isDisguiseShortcutSyncEnabled = enabled
                com.example.security.DisguiseShortcutSync.sync(context)
                com.example.widget.DisguiseGlanceWidgetProvider.updateAll(context)
                onShowMessage(if (enabled) syncedMsg else clearedMsg)
            },
            icon = Icons.Default.Widgets
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val awm = remember(context) { AppWidgetManager.getInstance(context) }
            if (awm.isRequestPinAppWidgetSupported) {
                val pickerHint = stringResource(R.string.settings_disg_widget_hint)
                SettingsActionRow(
                    title = stringResource(R.string.settings_disg_widget_title),
                    subtitle = stringResource(R.string.settings_disg_widget_sub),
                    icon = Icons.Default.Widgets,
                    buttonLabel = stringResource(R.string.settings_disg_widget_pin),
                    onClick = {
                        val provider = ComponentName(
                            context,
                            com.example.widget.DisguiseGlanceWidgetProvider::class.java
                        )
                        val ok = awm.requestPinAppWidget(provider, null, null)
                        if (!ok) {
                            onShowMessage(pickerHint)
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
        title = stringResource(R.string.settings_intruder_title),
        subtitle = stringResource(R.string.settings_intruder_sub),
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
            text = stringResource(R.string.settings_intruder_notice),
            style = MaterialTheme.typography.bodySmall,
            color = VColor.TextSecondary
        )
    }

    SettingsActionRow(
        title = stringResource(R.string.settings_intruder_threshold_title),
        subtitle = stringResource(R.string.settings_intruder_threshold_sub),
        icon = Icons.Default.Warning,
        trailingText = stringResource(R.string.settings_intruder_threshold_fmt, intruderThreshold),
        onClick = onShowThresholdDialog
    )

    SettingsSwitchRow(
        title = stringResource(R.string.settings_intruder_bio_title),
        subtitle = stringResource(R.string.settings_intruder_bio_sub),
        checked = captureOnBiometricFailure,
        onCheckedChange = {
            onCaptureBiometricChange(it)
            viewModel.securityManager.isCaptureOnBiometricFailureEnabled = it
        },
        icon = Icons.Default.Fingerprint
    )

    SettingsActionRow(
        title = stringResource(R.string.settings_intruder_retention_title),
        subtitle = stringResource(R.string.settings_intruder_retention_sub),
        icon = Icons.Default.DeleteSweep,
        trailingText = if (intruderRetention == 0) stringResource(R.string.settings_intruder_unlimited) else stringResource(R.string.settings_intruder_latest_fmt, intruderRetention),
        onClick = onShowRetentionDialog
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val sampleOk = stringResource(R.string.settings_intruder_sample_ok)
        Button(
            onClick = {
                Haptics.tick()
                onTestingCaptureChange(true)
                viewModel.intruderCaptureManager.testCapture(lifecycleOwner) { success, msg ->
                    onTestingCaptureChange(false)
                    viewModel.messenger.show(
                        if (success) sampleOk else context.getString(R.string.settings_intruder_capture_fail_fmt, msg),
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
            Text(
                stringResource(if (isTestingCapture) R.string.settings_intruder_capturing else R.string.settings_intruder_test_btn),
                color = VColor.TextPrimary,
                style = MaterialTheme.typography.labelMedium
            )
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
                text = if (unseenIntruderCount > 0) stringResource(R.string.settings_intruder_logs_new_fmt, unseenIntruderCount) else stringResource(R.string.settings_intruder_view_logs),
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
            title = stringResource(R.string.settings_play_headphone_title),
            subtitle = stringResource(R.string.settings_play_headphone_sub),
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
            title = stringResource(R.string.settings_play_mute_title),
            subtitle = stringResource(R.string.settings_play_mute_sub),
            checked = setVolumeZeroOnDisconnect,
            onCheckedChange = {
                onSetVolumeZeroChange(it)
                securityManager.isSetVolumeZeroOnDisconnectEnabled = it
            },
            icon = Icons.AutoMirrored.Filled.VolumeMute
        )
    }
    if (matchResumeBanner) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_play_resume_banner_title),
            subtitle = stringResource(R.string.settings_play_resume_banner_sub),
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
            title = stringResource(R.string.settings_play_pause_lock_title),
            subtitle = stringResource(R.string.settings_play_pause_lock_sub),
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
            title = stringResource(R.string.settings_play_auto_resume_title),
            subtitle = stringResource(R.string.settings_play_auto_resume_sub),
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
            title = stringResource(R.string.settings_play_repeat_title),
            subtitle = stringResource(R.string.settings_play_repeat_sub),
            icon = Icons.Default.Repeat,
            trailingText = loopName,
            onClick = onShowLoopDialog
        )
    }
}
