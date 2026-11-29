package com.example.ui.screens.settings

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Storage
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.LifecycleOwner
import com.example.data.repository.EncryptedMigrationProgress
import com.example.security.DisguiseMode
import com.example.security.PinSecurityManager
import com.example.ui.theme.CoverThemePolicy
import com.example.ui.theme.DarkSurfaceStyle
import com.example.ui.theme.LightSurfaceStyle
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TypographyStyle
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultPalette
import com.example.viewmodel.VaultViewModel

@Composable
internal fun SettingsAppearanceHubSection(
    viewModel: VaultViewModel,
    themeMode: ThemeMode,
    highContrastDaylight: Boolean,
    coverThemePolicy: CoverThemePolicy,
    typographyStyle: TypographyStyle,
    activePalette: VaultPalette,
    darkSurfaceStyle: DarkSurfaceStyle,
    lightSurfaceStyle: LightSurfaceStyle,
    textScalePreset: TextScalePreset,
    scheduleStartMinutes: Int,
    scheduleEndMinutes: Int,
    ambientTintEnabled: Boolean,
    oledExtraDimPercent: Float,
    perCoverPolicies: Map<DisguiseMode, CoverThemePolicy>,
    disguiseIconStyleId: String,
    dashboardGreeting: String,
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onShowGreetingDialog: () -> Unit
) {
    SettingsCategoryHub(
        title = "Appearance & Typography",
        summary = "${themeMode.label} • ${typographyStyle.label} • ${activePalette.displayName}",
        icon = Icons.Default.Palette,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_appearance"
    ) {
        AppearanceStudioContent(
            themeMode = themeMode, onSelectThemeMode = viewModel::selectThemeMode,
            highContrastDaylight = highContrastDaylight, onToggleHighContrast = viewModel::setHighContrastDaylight,
            coverPolicy = coverThemePolicy, onSelectCoverPolicy = viewModel::selectCoverThemePolicy,
            typographyStyle = typographyStyle, onSelectTypographyStyle = viewModel::selectTypographyStyle,
            activePalette = activePalette, onSelectPalette = viewModel::selectPalette,
            darkSurfaceStyle = darkSurfaceStyle, onSelectDarkSurfaceStyle = viewModel::selectDarkSurfaceStyle,
            lightSurfaceStyle = lightSurfaceStyle, onSelectLightSurfaceStyle = viewModel::selectLightSurfaceStyle,
            textScalePreset = textScalePreset, onSelectTextScalePreset = viewModel::selectTextScalePreset,
            scheduleStartMinutes = scheduleStartMinutes, scheduleEndMinutes = scheduleEndMinutes,
            onSelectScheduleWindow = viewModel::setDarkScheduleWindow,
            ambientTintEnabled = ambientTintEnabled, onToggleAmbientTint = viewModel::setAmbientTintEnabled,
            oledExtraDimPercent = oledExtraDimPercent, onOledExtraDimChange = viewModel::setOledExtraDimPercent,
            perCoverPolicies = perCoverPolicies, onSetPerCoverPolicy = viewModel::setPerCoverPolicy,
            disguiseIconStyleId = disguiseIconStyleId, onSelectDisguiseIconStyle = viewModel::selectDisguiseIconStyle,
            showThemePolarity = filters.matchAppearanceTheme, showHighContrast = filters.matchAppearanceContrast,
            showCoverPolicy = filters.matchAppearanceCover, showTypography = filters.matchAppearanceFont,
            showPalette = filters.matchAppearancePalette
        )
        SettingsActionRow(
            title = "Dashboard Greeting Title",
            subtitle = "Shown on your Home header: \"$dashboardGreeting\"",
            icon = Icons.Default.EditNote,
            buttonLabel = "Rename",
            onClick = onShowGreetingDialog
        )
        SettingsActionRow(
            title = "Reset Helpful Coach Tips",
            subtitle = "Bring back dismissed contextual feature cards",
            icon = Icons.Default.Close,
            buttonLabel = "Show",
            onClick = { viewModel.resetCoachTips(); viewModel.messenger.show("Contextual tips restored") }
        )
    }
}

@Composable
internal fun SettingsSecurityHubSection(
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
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onShowAutoLockDialog: () -> Unit,
    onShowPinChangeDialog: () -> Unit,
    onShowDecoyPinDialog: () -> Unit,
    onShowShakeSensitivityDialog: () -> Unit,
    onShowClipboardClearDialog: () -> Unit,
    onShowAutoWipeDialog: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val decoyStatus = if (!isDecoyActive && securityManager.isDecoyPinSetup) " • Decoy Safe Armed" else ""
    SettingsCategoryHub(
        title = "Security & Lock",
        summary = "Locks: $currentAutoLockLabel${if (biometricEnabled) " • Biometrics Ready" else ""}$decoyStatus",
        icon = Icons.Default.Lock,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_security"
    ) {
        SettingsSecuritySectionContent(
            securityManager = securityManager, isDecoyActive = isDecoyActive,
            currentAutoLockLabel = currentAutoLockLabel,
            biometricEnabled = biometricEnabled, onBiometricChange = onBiometricChange,
            flagSecureEnabled = flagSecureEnabled, onFlagSecureChange = onFlagSecureChange,
            privacyCurtainEnabled = privacyCurtainEnabled, onPrivacyCurtainChange = onPrivacyCurtainChange,
            watermarkEnabled = watermarkEnabled, onWatermarkChange = onWatermarkChange,
            lockOnScreenOff = lockOnScreenOff, onLockOnScreenOffChange = onLockOnScreenOffChange,
            flipToLockEnabled = flipToLockEnabled, onFlipToLockChange = onFlipToLockChange,
            shakeToLock = shakeToLock, onShakeToLockChange = onShakeToLockChange,
            shakeSensitivityLevel = shakeSensitivityLevel, clipboardClearSeconds = clipboardClearSeconds,
            shuffleKeypadEnabled = shuffleKeypadEnabled, onShuffleKeypadChange = onShuffleKeypadChange,
            hapticEnabled = hapticEnabled, onHapticChange = onHapticChange,
            sensitiveActionReauth = sensitiveActionReauth, onSensitiveActionReauthChange = onSensitiveActionReauthChange,
            autoWipeDays = autoWipeDays,
            matchAutoLock = filters.matchAutoLock, matchChangePin = filters.matchChangePin,
            matchDecoyPin = filters.matchDecoyPin, matchBiometric = filters.matchBiometric,
            matchFlagSecure = filters.matchFlagSecure, matchWatermark = filters.matchWatermark,
            matchScreenOff = filters.matchScreenOff, matchFlip = filters.matchFlip,
            matchShake = filters.matchShake, matchClipboard = filters.matchClipboard,
            matchShuffle = filters.matchShuffle, matchHaptic = filters.matchHaptic,
            matchReauth = filters.matchReauth, matchAutoWipe = filters.matchAutoWipe,
            onShowAutoLockDialog = onShowAutoLockDialog,
            onShowPinChangeDialog = onShowPinChangeDialog,
            onShowDecoyPinDialog = onShowDecoyPinDialog,
            onShowShakeSensitivityDialog = onShowShakeSensitivityDialog,
            onShowClipboardClearDialog = onShowClipboardClearDialog,
            onShowAutoWipeDialog = onShowAutoWipeDialog,
            onShowMessage = onShowMessage
        )
    }
}

@Composable
internal fun SettingsDisguiseHubSection(
    context: Context,
    securityManager: PinSecurityManager,
    currentDisguise: DisguiseMode,
    directPinLaunch: Boolean,
    onDirectPinLaunchChange: (Boolean) -> Unit,
    goStraightToVault: Boolean,
    onGoStraightToVaultChange: (Boolean) -> Unit,
    shortcutSyncEnabled: Boolean,
    onShortcutSyncChange: (Boolean) -> Unit,
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onShowDisguiseDialog: () -> Unit,
    onShowHelplineDialog: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val disguiseLabel = when (currentDisguise) {
        DisguiseMode.CALCULATOR -> "Calculator"
        DisguiseMode.NOTES -> "My Notes"
        DisguiseMode.WEATHER -> "Weather"
        DisguiseMode.CLOCK -> "Desk Clock"
        else -> "SIM Service"
    }
    val disguiseIcon: ImageVector = when (currentDisguise) {
        DisguiseMode.CALCULATOR -> Icons.Default.Calculate
        DisguiseMode.NOTES -> Icons.Default.EditNote
        DisguiseMode.WEATHER -> Icons.Default.Cloud
        DisguiseMode.CLOCK -> Icons.Default.AccessTime
        else -> Icons.Default.SimCard
    }
    SettingsCategoryHub(
        title = "Disguise & Cover",
        summary = "$disguiseLabel • ${if (directPinLaunch) "Direct PIN" else "Stealth Cover"}",
        icon = disguiseIcon,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_disguise"
    ) {
        SettingsDisguiseSectionContent(
            context = context, securityManager = securityManager, currentDisguise = currentDisguise,
            directPinLaunch = directPinLaunch, onDirectPinLaunchChange = onDirectPinLaunchChange,
            goStraightToVault = goStraightToVault, onGoStraightToVaultChange = onGoStraightToVaultChange,
            shortcutSyncEnabled = shortcutSyncEnabled, onShortcutSyncChange = onShortcutSyncChange,
            matchDisguisePicker = filters.matchDisguisePicker, matchDirectPin = filters.matchDirectPin,
            matchGoStraight = filters.matchGoStraight, matchHelplines = filters.matchHelplines,
            matchShortcuts = filters.matchShortcuts,
            onShowDisguiseDialog = onShowDisguiseDialog,
            onShowHelplineDialog = onShowHelplineDialog,
            onShowMessage = onShowMessage
        )
    }
}

@Composable
internal fun SettingsIntruderHubSection(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    viewModel: VaultViewModel,
    securityManager: PinSecurityManager,
    unseenIntruderCount: Int,
    intruderPhotoEnabled: Boolean,
    onIntruderPhotoChange: (Boolean) -> Unit,
    intruderThreshold: Int,
    captureOnBiometricFailure: Boolean,
    onCaptureBiometricChange: (Boolean) -> Unit,
    intruderRetention: Int,
    isTestingCapture: Boolean,
    onTestingCaptureChange: (Boolean) -> Unit,
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onShowThresholdDialog: () -> Unit,
    onShowRetentionDialog: () -> Unit
) {
    val intruderCount = securityManager.getIntruderLogs().size
    SettingsCategoryHub(
        title = "Intruder Protection",
        summary = if (intruderPhotoEnabled) "Camera Armed ($intruderThreshold attempts) • $intruderCount logs"
        else if (intruderCount > 0) "$intruderCount failed attempt(s) logged"
        else "Passcode attempt logging active",
        icon = Icons.Default.Shield,
        accentColor = if (unseenIntruderCount > 0) VColor.Danger else VColor.AccentSolid,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_intruder"
    ) {
        SettingsIntruderSectionContent(
            context = context, lifecycleOwner = lifecycleOwner, viewModel = viewModel,
            unseenIntruderCount = unseenIntruderCount,
            intruderPhotoEnabled = intruderPhotoEnabled, onIntruderPhotoChange = onIntruderPhotoChange,
            intruderThreshold = intruderThreshold, captureOnBiometricFailure = captureOnBiometricFailure,
            onCaptureBiometricChange = onCaptureBiometricChange,
            intruderRetention = intruderRetention, isTestingCapture = isTestingCapture,
            onTestingCaptureChange = onTestingCaptureChange,
            onRequestCameraPermission = onRequestCameraPermission,
            onShowThresholdDialog = onShowThresholdDialog,
            onShowRetentionDialog = onShowRetentionDialog
        )
    }
}

@Composable
internal fun SettingsPlaybackHubSection(
    securityManager: PinSecurityManager,
    defaultLoopMode: Int,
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
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onShowLoopDialog: () -> Unit
) {
    val loopName = when (defaultLoopMode) { 1 -> "Loop One"; 2 -> "Loop All"; else -> "Repeat Off" }
    SettingsCategoryHub(
        title = "Playback & Media Privacy",
        summary = "$loopName • ${if (stopOnHeadphoneDisconnect) "Headphone Guard On" else "Headphone Guard Off"}",
        icon = Icons.Default.PlayCircle,
        accentColor = VColor.Videos,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_playback"
    ) {
        SettingsPlaybackSectionContent(
            securityManager = securityManager, loopName = loopName,
            stopOnHeadphoneDisconnect = stopOnHeadphoneDisconnect, onStopHeadphoneChange = onStopHeadphoneChange,
            setVolumeZeroOnDisconnect = setVolumeZeroOnDisconnect, onSetVolumeZeroChange = onSetVolumeZeroChange,
            showResumeBanner = showResumeBanner, onShowResumeBannerChange = onShowResumeBannerChange,
            pauseAudioOnLock = pauseAudioOnLock, onPauseAudioOnLockChange = onPauseAudioOnLockChange,
            autoResumeAfterUnlock = autoResumeAfterUnlock, onAutoResumeChange = onAutoResumeChange,
            matchHeadphone = filters.matchHeadphone, matchVolume = filters.matchVolume,
            matchResumeBanner = filters.matchResumeBanner, matchPauseLock = filters.matchPauseLock,
            matchAutoResume = filters.matchAutoResume, matchRepeat = filters.matchRepeat,
            onShowLoopDialog = onShowLoopDialog
        )
    }
}

@Composable
internal fun SettingsStorageHubSection(
    viewModel: VaultViewModel,
    hasNoMedia: Boolean,
    trashRetentionDays: Int,
    preferEncryptedInternalVault: Boolean,
    unencryptedCount: Int,
    migrationProgress: EncryptedMigrationProgress?,
    isDecoyActive: Boolean,
    hasNotificationPermission: Boolean,
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onLaunchFolderPicker: () -> Unit,
    onShowTrashRetentionDialog: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onStartEncryptedExport: (String?, Boolean, Boolean) -> Unit,
    onLaunchImportBackup: () -> Unit,
    onShowPrivacyDisclosure: () -> Unit,
    onShowSafeReset: () -> Unit
) {
    val summaryText = "${if (preferEncryptedInternalVault) "AES-256 Vault Active" else "SAF Folder Mode"} • " +
        if (hasNoMedia) ".nomedia Guard Active" else ".nomedia Missing"
    SettingsCategoryHub(
        title = "Storage, Encryption & Backup",
        summary = summaryText,
        icon = Icons.Default.Storage,
        accentColor = if (hasNoMedia) VColor.Files else VColor.Warning,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_storage"
    ) {
        SettingsStorageAndBackupContent(
            viewModel = viewModel, hasNoMedia = hasNoMedia, trashRetentionDays = trashRetentionDays,
            preferEncryptedInternalVault = preferEncryptedInternalVault, unencryptedCount = unencryptedCount,
            migrationProgress = migrationProgress, isDecoyActive = isDecoyActive,
            hasNotificationPermission = hasNotificationPermission,
            matchFolder = filters.matchFolder, matchTools = filters.matchTools,
            matchPermissions = filters.matchPermissions, matchBackup = filters.matchBackup,
            matchPrivacyReset = filters.matchPrivacyReset,
            onLaunchFolderPicker = onLaunchFolderPicker,
            onShowTrashRetentionDialog = onShowTrashRetentionDialog,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onStartEncryptedExport = onStartEncryptedExport,
            onLaunchImportBackup = onLaunchImportBackup,
            onShowPrivacyDisclosure = onShowPrivacyDisclosure,
            onShowSafeReset = onShowSafeReset
        )
    }
}
