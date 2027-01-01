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
        ColorHexStudioCard(onMessage = { viewModel.messenger.show(it) })
        ThemePresetsAndAtmosphereCard(onMessage = { viewModel.messenger.show(it) })
        TabsAndIconsCustomizationCard()
        NavigationQuickActionsCustomizationCard()
        ScreenLayoutsCustomizationCard()
        HomeAndVaultLayoutCustomizationCard()
        val tipsRestored = stringResource(R.string.settings_hub_tips_restored)
        SettingsActionRow(
            title = stringResource(R.string.settings_hub_greeting_title),
            subtitle = stringResource(R.string.settings_hub_greeting_sub_fmt, dashboardGreeting),
            icon = Icons.Default.EditNote,
            buttonLabel = stringResource(R.string.settings_hub_rename),
            onClick = onShowGreetingDialog
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_hub_reset_tips_title),
            subtitle = stringResource(R.string.settings_hub_reset_tips_sub),
            icon = Icons.Default.Close,
            buttonLabel = stringResource(R.string.settings_hub_show),
            onClick = { viewModel.resetCoachTips(); viewModel.messenger.show(tipsRestored) }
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
    val decoyStatus = if (!isDecoyActive && securityManager.isDecoyPinSetup) stringResource(R.string.settings_hub_decoy_armed_suffix) else ""
    val disguiseLabel = stringResource(
        when (currentDisguise) {
            DisguiseMode.CALCULATOR -> R.string.settings_dlg_disguise_calc_title
            DisguiseMode.NOTES -> R.string.settings_dlg_disguise_notes_title
            DisguiseMode.WEATHER -> R.string.settings_dlg_disguise_weather_title
            DisguiseMode.CLOCK -> R.string.settings_dlg_disguise_clock_name
            else -> R.string.settings_dlg_disguise_sim_name
        }
    )
    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_security),
        summary = stringResource(R.string.settings_hub_sec_sum_fmt, currentAutoLockLabel, disguiseLabel, decoyStatus),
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
        DisguiseSkinsAndGesturesCard(isDecoyActive = isDecoyActive)
        LockScreenAndDecoyCustomizationCard(isDecoyActive = isDecoyActive)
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
    val loopName = stringResource(
        when (defaultLoopMode) {
            1 -> R.string.settings_hub_loop_one
            2 -> R.string.settings_hub_loop_all
            else -> R.string.settings_hub_loop_off
        }
    )
    val hpLabel = stringResource(if (stopOnHeadphoneDisconnect) R.string.settings_hub_hp_on else R.string.settings_hub_hp_off)
    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_playback),
        summary = stringResource(R.string.settings_hub_play_sum_fmt, loopName, hpLabel),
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
        MediaViewerAndPlayerDefaultsCard()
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
    val vaultLabel = stringResource(if (preferEncryptedInternalVault) R.string.settings_hub_aes_active else R.string.settings_hub_saf_mode)
    val noMediaLabel = stringResource(if (hasNoMedia) R.string.settings_hub_nomedia_ok else R.string.settings_hub_nomedia_missing)
    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_storage),
        summary = stringResource(R.string.settings_hub_stor_sum_fmt, vaultLabel, noMediaLabel),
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
