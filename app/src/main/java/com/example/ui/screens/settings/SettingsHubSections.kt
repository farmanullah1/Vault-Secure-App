package com.example.ui.screens.settings

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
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
    onShowGreetingDialog: () -> Unit,
    isHighlighted: Boolean = false
) {
    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_appearance),
        summary = "${themeMode.label} • ${typographyStyle.label} • ${activePalette.displayName}",
        icon = Icons.Default.Palette,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_appearance",
        isHighlighted = isHighlighted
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
        AppearanceCustomizationSection(onMessage = { viewModel.messenger.show(it) })
        NavigationQuickActionsCustomizationCard()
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
    context: Context,
    securityManager: PinSecurityManager,
    isDecoyActive: Boolean,
    currentAutoLockLabel: String,
    biometricEnabled: Boolean,
    onBiometricChange: (Boolean) -> Unit,
    lockOnScreenOff: Boolean,
    onLockOnScreenOffChange: (Boolean) -> Unit,
    flipToLockEnabled: Boolean,
    onFlipToLockChange: (Boolean) -> Unit,
    shakeToLock: Boolean,
    onShakeToLockChange: (Boolean) -> Unit,
    shakeSensitivityLevel: Int,
    shuffleKeypadEnabled: Boolean,
    onShuffleKeypadChange: (Boolean) -> Unit,
    hapticEnabled: Boolean,
    onHapticChange: (Boolean) -> Unit,
    sensitiveActionReauth: Boolean,
    onSensitiveActionReauthChange: (Boolean) -> Unit,
    autoWipeDays: Int,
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
    onShowAutoLockDialog: () -> Unit,
    onShowPinChangeDialog: () -> Unit,
    onShowDecoyPinDialog: () -> Unit,
    onShowShakeSensitivityDialog: () -> Unit,
    onShowAutoWipeDialog: () -> Unit,
    onShowDisguiseDialog: () -> Unit,
    onShowHelplineDialog: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenSecurityAudit: (() -> Unit)? = null,
    isHighlighted: Boolean = false
) {
    val decoyStatus = if (!isDecoyActive && securityManager.isDecoyPinSetup) " • Decoy Safe Armed" else ""
    val disguiseLabel = when (currentDisguise) {
        DisguiseMode.CALCULATOR -> "Calculator"
        DisguiseMode.NOTES -> "My Notes"
        DisguiseMode.WEATHER -> "Weather"
        DisguiseMode.CLOCK -> "Desk Clock"
        else -> "SIM Service"
    }
    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_security),
        summary = "$currentAutoLockLabel • $disguiseLabel Cover$decoyStatus",
        icon = Icons.Default.Lock,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_security",
        isHighlighted = isHighlighted
    ) {
        if (onOpenSecurityAudit != null && filters.queryNormalized.isEmpty()) {
            SettingsActionRow(
                title = stringResource(R.string.security_audit_title),
                subtitle = stringResource(R.string.security_audit_subtitle),
                icon = Icons.Default.Lock,
                buttonLabel = stringResource(R.string.security_audit_fix),
                onClick = onOpenSecurityAudit
            )
        }
        SettingsSecuritySectionContent(
            securityManager = securityManager,
            isDecoyActive = isDecoyActive,
            currentAutoLockLabel = currentAutoLockLabel,
            biometricEnabled = biometricEnabled,
            onBiometricChange = onBiometricChange,
            flagSecureEnabled = false,
            onFlagSecureChange = {},
            privacyCurtainEnabled = false,
            onPrivacyCurtainChange = {},
            watermarkEnabled = false,
            onWatermarkChange = {},
            lockOnScreenOff = lockOnScreenOff,
            onLockOnScreenOffChange = onLockOnScreenOffChange,
            flipToLockEnabled = flipToLockEnabled,
            onFlipToLockChange = onFlipToLockChange,
            shakeToLock = shakeToLock,
            onShakeToLockChange = onShakeToLockChange,
            shakeSensitivityLevel = shakeSensitivityLevel,
            clipboardClearSeconds = 0,
            shuffleKeypadEnabled = shuffleKeypadEnabled,
            onShuffleKeypadChange = onShuffleKeypadChange,
            hapticEnabled = hapticEnabled,
            onHapticChange = onHapticChange,
            sensitiveActionReauth = sensitiveActionReauth,
            onSensitiveActionReauthChange = onSensitiveActionReauthChange,
            autoWipeDays = autoWipeDays,
            matchAutoLock = filters.matchAutoLock,
            matchChangePin = filters.matchChangePin,
            matchDecoyPin = filters.matchDecoyPin,
            matchBiometric = filters.matchBiometric,
            matchFlagSecure = false,
            matchWatermark = false,
            matchScreenOff = filters.matchScreenOff,
            matchFlip = filters.matchFlip,
            matchShake = filters.matchShake,
            matchClipboard = false,
            matchShuffle = filters.matchShuffle,
            matchHaptic = filters.matchHaptic,
            matchReauth = filters.matchReauth,
            matchAutoWipe = filters.matchAutoWipe,
            onShowAutoLockDialog = onShowAutoLockDialog,
            onShowPinChangeDialog = onShowPinChangeDialog,
            onShowDecoyPinDialog = onShowDecoyPinDialog,
            onShowShakeSensitivityDialog = onShowShakeSensitivityDialog,
            onShowClipboardClearDialog = {},
            onShowAutoWipeDialog = onShowAutoWipeDialog,
            onShowMessage = onShowMessage
        )

        val anyDisguise = filters.matchDisguisePicker || filters.matchDirectPin ||
            filters.matchGoStraight || filters.matchHelplines || filters.matchShortcuts
        if (anyDisguise) {
            HorizontalDivider(color = VColor.Outline, thickness = 1.dp)
            Text(
                text = stringResource(R.string.settings_disguise_header),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = VColor.AccentSolid
            )
            SettingsDisguiseSectionContent(
                context = context,
                securityManager = securityManager,
                currentDisguise = currentDisguise,
                directPinLaunch = directPinLaunch,
                onDirectPinLaunchChange = onDirectPinLaunchChange,
                goStraightToVault = goStraightToVault,
                onGoStraightToVaultChange = onGoStraightToVaultChange,
                shortcutSyncEnabled = shortcutSyncEnabled,
                onShortcutSyncChange = onShortcutSyncChange,
                matchDisguisePicker = filters.matchDisguisePicker,
                matchDirectPin = filters.matchDirectPin,
                matchGoStraight = filters.matchGoStraight,
                matchHelplines = filters.matchHelplines,
                matchShortcuts = filters.matchShortcuts,
                onShowDisguiseDialog = onShowDisguiseDialog,
                onShowHelplineDialog = onShowHelplineDialog,
                onShowMessage = onShowMessage
            )
            CoverBrandingAndTriggersCard()
        }
        PanicAndHapticsCustomizationCard(hasDecoyPin = !isDecoyActive && securityManager.isDecoyPinSetup)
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
    onShowLoopDialog: () -> Unit,
    isHighlighted: Boolean = false
) {
    val loopName = when (defaultLoopMode) { 1 -> "Loop One"; 2 -> "Loop All"; else -> "Repeat Off" }
    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_playback),
        summary = "$loopName • ${if (stopOnHeadphoneDisconnect) "Headphone Guard On" else "Headphone Guard Off"}",
        icon = Icons.Default.PlayCircle,
        accentColor = VColor.Videos,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_playback",
        isHighlighted = isHighlighted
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
    isHighlighted: Boolean = false
) {
    val summaryText = "${if (preferEncryptedInternalVault) "AES-256 Vault Active" else "SAF Folder Mode"} • " +
        if (hasNoMedia) ".nomedia Guard Active" else ".nomedia Missing"
    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_storage),
        summary = summaryText,
        icon = Icons.Default.Storage,
        accentColor = if (hasNoMedia) VColor.Files else VColor.Warning,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_storage",
        isHighlighted = isHighlighted
    ) {
        SettingsStorageSectionContent(
            viewModel = viewModel,
            hasNoMedia = hasNoMedia,
            trashRetentionDays = trashRetentionDays,
            preferEncryptedInternalVault = preferEncryptedInternalVault,
            unencryptedCount = unencryptedCount,
            migrationProgress = migrationProgress,
            isDecoyActive = isDecoyActive,
            hasNotificationPermission = hasNotificationPermission,
            matchFolder = filters.matchFolder,
            matchTools = filters.matchTools,
            matchPermissions = filters.matchPermissions,
            onLaunchFolderPicker = onLaunchFolderPicker,
            onShowTrashRetentionDialog = onShowTrashRetentionDialog,
            onRequestNotificationPermission = onRequestNotificationPermission
        )
    }
}
