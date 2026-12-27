package com.example.ui.screens.settings

import android.content.Context
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.VaultPalette
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

internal data class SettingsCategoryProps(
    val context: Context,
    val lifecycleOwner: LifecycleOwner,
    val viewModel: VaultViewModel,
    val securityManager: PinSecurityManager,
    val isDecoyActive: Boolean,
    val hasNoMedia: Boolean,
    val trashRetentionDays: Int,
    val preferEncryptedInternalVault: Boolean,
    val unencryptedCount: Int,
    val migrationProgress: EncryptedMigrationProgress?,
    val hasNotificationPermission: Boolean,
    val privacyCurtainEnabled: Boolean,
    val unseenIntruderCount: Int,
    val currentAutoLockLabel: String,
    val biometricEnabled: Boolean,
    val onBiometricChange: (Boolean) -> Unit,
    val lockOnScreenOff: Boolean,
    val onLockOnScreenOffChange: (Boolean) -> Unit,
    val flipToLockEnabled: Boolean,
    val onFlipToLockChange: (Boolean) -> Unit,
    val shakeToLock: Boolean,
    val onShakeToLockChange: (Boolean) -> Unit,
    val shakeSensitivityLevel: Int,
    val shuffleKeypadEnabled: Boolean,
    val onShuffleKeypadChange: (Boolean) -> Unit,
    val hapticEnabled: Boolean,
    val onHapticChange: (Boolean) -> Unit,
    val sensitiveActionReauth: Boolean,
    val onSensitiveActionReauthChange: (Boolean) -> Unit,
    val autoWipeDays: Int,
    val currentDisguise: DisguiseMode,
    val directPinLaunch: Boolean,
    val onDirectPinLaunchChange: (Boolean) -> Unit,
    val goStraightToVault: Boolean,
    val onGoStraightToVaultChange: (Boolean) -> Unit,
    val shortcutSyncEnabled: Boolean,
    val onShortcutSyncChange: (Boolean) -> Unit,
    val themeMode: ThemeMode,
    val highContrastDaylight: Boolean,
    val coverThemePolicy: CoverThemePolicy,
    val typographyStyle: TypographyStyle,
    val activePalette: VaultPalette,
    val darkSurfaceStyle: DarkSurfaceStyle,
    val lightSurfaceStyle: LightSurfaceStyle,
    val textScalePreset: TextScalePreset,
    val scheduleStartMinutes: Int,
    val scheduleEndMinutes: Int,
    val ambientTintEnabled: Boolean,
    val oledExtraDimPercent: Float,
    val perCoverPolicies: Map<DisguiseMode, CoverThemePolicy>,
    val disguiseIconStyleId: String,
    val dashboardGreeting: String,
    val defaultLoopMode: Int,
    val stopOnHeadphoneDisconnect: Boolean,
    val onStopHeadphoneChange: (Boolean) -> Unit,
    val setVolumeZeroOnDisconnect: Boolean,
    val onSetVolumeZeroChange: (Boolean) -> Unit,
    val showResumeBanner: Boolean,
    val onShowResumeBannerChange: (Boolean) -> Unit,
    val pauseAudioOnLock: Boolean,
    val onPauseAudioOnLockChange: (Boolean) -> Unit,
    val autoResumeAfterUnlock: Boolean,
    val onAutoResumeChange: (Boolean) -> Unit,
    val flagSecureEnabled: Boolean,
    val onFlagSecureChange: (Boolean) -> Unit,
    val watermarkEnabled: Boolean,
    val onWatermarkChange: (Boolean) -> Unit,
    val clipboardClearSeconds: Int,
    val intruderPhotoEnabled: Boolean,
    val onIntruderPhotoChange: (Boolean) -> Unit,
    val intruderThreshold: Int,
    val captureOnBiometricFailure: Boolean,
    val onCaptureBiometricChange: (Boolean) -> Unit,
    val intruderRetention: Int,
    val isTestingCapture: Boolean,
    val onTestingCaptureChange: (Boolean) -> Unit,
    val filters: SettingsFilterFlags,
    val isExpanded: (SettingsHubCategory) -> Boolean,
    val onToggleExpand: (SettingsHubCategory) -> Unit,
    val onShowAutoLockDialog: () -> Unit,
    val onShowPinChangeDialog: () -> Unit,
    val onShowDecoyPinDialog: () -> Unit,
    val onShowShakeSensitivityDialog: () -> Unit,
    val onShowAutoWipeDialog: () -> Unit,
    val onShowDisguiseDialog: () -> Unit,
    val onShowHelplineDialog: () -> Unit,
    val onLaunchFolderPicker: () -> Unit,
    val onShowTrashRetentionDialog: () -> Unit,
    val onRequestNotificationPermission: () -> Unit,
    val onStartEncryptedExport: (
        passphrase: String?,
        includeWalletAndBookmarks: Boolean,
        portableMediaPack: Boolean,
        exportFilter: com.example.data.backup.BackupExportFilter
    ) -> Unit,
    val onLaunchImportBackup: () -> Unit,
    val onShowGreetingDialog: () -> Unit,
    val onShowLoopDialog: () -> Unit,
    val onShowClipboardClearDialog: () -> Unit,
    val onRequestCameraPermission: () -> Unit,
    val onShowThresholdDialog: () -> Unit,
    val onShowRetentionDialog: () -> Unit,
    val onShowPrivacyDisclosure: () -> Unit,
    val onShowSafeReset: () -> Unit
)

@Composable
internal fun SettingsCategoryContent(
    cat: SettingsHubCategory,
    forceExpanded: Boolean,
    isHighlighted: Boolean = false,
    props: SettingsCategoryProps
) {
    when (cat) {
        SettingsHubCategory.SECURITY -> SettingsSecurityHubSection(
            context = props.context,
            securityManager = props.securityManager,
            isDecoyActive = props.isDecoyActive,
            currentAutoLockLabel = props.currentAutoLockLabel,
            biometricEnabled = props.biometricEnabled,
            onBiometricChange = props.onBiometricChange,
            lockOnScreenOff = props.lockOnScreenOff,
            onLockOnScreenOffChange = props.onLockOnScreenOffChange,
            flipToLockEnabled = props.flipToLockEnabled,
            onFlipToLockChange = props.onFlipToLockChange,
            shakeToLock = props.shakeToLock,
            onShakeToLockChange = props.onShakeToLockChange,
            shakeSensitivityLevel = props.shakeSensitivityLevel,
            shuffleKeypadEnabled = props.shuffleKeypadEnabled,
            onShuffleKeypadChange = props.onShuffleKeypadChange,
            hapticEnabled = props.hapticEnabled,
            onHapticChange = props.onHapticChange,
            sensitiveActionReauth = props.sensitiveActionReauth,
            onSensitiveActionReauthChange = props.onSensitiveActionReauthChange,
            autoWipeDays = props.autoWipeDays,
            currentDisguise = props.currentDisguise,
            directPinLaunch = props.directPinLaunch,
            onDirectPinLaunchChange = props.onDirectPinLaunchChange,
            goStraightToVault = props.goStraightToVault,
            onGoStraightToVaultChange = props.onGoStraightToVaultChange,
            shortcutSyncEnabled = props.shortcutSyncEnabled,
            onShortcutSyncChange = props.onShortcutSyncChange,
            filters = props.filters,
            expanded = forceExpanded || props.isExpanded(SettingsHubCategory.SECURITY),
            isHighlighted = isHighlighted,
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.SECURITY) },
            onShowAutoLockDialog = props.onShowAutoLockDialog,
            onShowPinChangeDialog = props.onShowPinChangeDialog,
            onShowDecoyPinDialog = props.onShowDecoyPinDialog,
            onShowShakeSensitivityDialog = props.onShowShakeSensitivityDialog,
            onShowAutoWipeDialog = props.onShowAutoWipeDialog,
            onShowDisguiseDialog = props.onShowDisguiseDialog,
            onShowHelplineDialog = props.onShowHelplineDialog,
            onShowMessage = { props.viewModel.messenger.show(it) },
            onOpenSecurityAudit = { props.viewModel.navigateTo(Screen.SecurityAudit) }
        )

        SettingsHubCategory.GALLERY -> SettingsGalleryHubSection(
            viewModel = props.viewModel,
            filters = props.filters,
            expanded = forceExpanded || props.isExpanded(SettingsHubCategory.GALLERY),
            isHighlighted = isHighlighted,
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.GALLERY) }
        )

        SettingsHubCategory.FILE_MANAGER -> SettingsFileManagerHubSection(
            viewModel = props.viewModel,
            filters = props.filters,
            expanded = forceExpanded || props.isExpanded(SettingsHubCategory.FILE_MANAGER),
            isHighlighted = isHighlighted,
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.FILE_MANAGER) }
        )

        SettingsHubCategory.FAR_GALLERY -> if (!props.isDecoyActive) {
            SettingsFarGalleryHubSection(
                viewModel = props.viewModel,
                filters = props.filters,
                expanded = forceExpanded || props.isExpanded(SettingsHubCategory.FAR_GALLERY),
                isHighlighted = isHighlighted,
                onToggleExpand = { props.onToggleExpand(SettingsHubCategory.FAR_GALLERY) }
            )
        }

        SettingsHubCategory.STORAGE -> SettingsStorageHubSection(
            viewModel = props.viewModel,
            hasNoMedia = props.hasNoMedia,
            trashRetentionDays = props.trashRetentionDays,
            preferEncryptedInternalVault = props.preferEncryptedInternalVault,
            unencryptedCount = props.unencryptedCount,
            migrationProgress = props.migrationProgress,
            isDecoyActive = props.isDecoyActive,
            hasNotificationPermission = props.hasNotificationPermission,
            filters = props.filters,
            expanded = forceExpanded || props.isExpanded(SettingsHubCategory.STORAGE),
            isHighlighted = isHighlighted,
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.STORAGE) },
            onLaunchFolderPicker = props.onLaunchFolderPicker,
            onShowTrashRetentionDialog = props.onShowTrashRetentionDialog,
            onRequestNotificationPermission = props.onRequestNotificationPermission
        )

        SettingsHubCategory.BACKUP -> if (!props.isDecoyActive) {
            SettingsBackupHubSection(
                viewModel = props.viewModel,
                hasNotificationPermission = props.hasNotificationPermission,
                filters = props.filters,
                expanded = forceExpanded || props.isExpanded(SettingsHubCategory.BACKUP),
                isHighlighted = isHighlighted,
                onToggleExpand = { props.onToggleExpand(SettingsHubCategory.BACKUP) },
                onRequestNotificationPermission = props.onRequestNotificationPermission,
                onStartEncryptedExport = props.onStartEncryptedExport,
                onLaunchImportBackup = props.onLaunchImportBackup
            )
        }

        SettingsHubCategory.APPEARANCE -> SettingsAppearanceHubSection(
            viewModel = props.viewModel,
            themeMode = props.themeMode,
            highContrastDaylight = props.highContrastDaylight,
            coverThemePolicy = props.coverThemePolicy,
            typographyStyle = props.typographyStyle,
            activePalette = props.activePalette,
            darkSurfaceStyle = props.darkSurfaceStyle,
            lightSurfaceStyle = props.lightSurfaceStyle,
            textScalePreset = props.textScalePreset,
            scheduleStartMinutes = props.scheduleStartMinutes,
            scheduleEndMinutes = props.scheduleEndMinutes,
            ambientTintEnabled = props.ambientTintEnabled,
            oledExtraDimPercent = props.oledExtraDimPercent,
            perCoverPolicies = props.perCoverPolicies,
            disguiseIconStyleId = props.disguiseIconStyleId,
            dashboardGreeting = props.dashboardGreeting,
            filters = props.filters,
            expanded = forceExpanded || props.isExpanded(SettingsHubCategory.APPEARANCE),
            isHighlighted = isHighlighted,
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.APPEARANCE) },
            onShowGreetingDialog = props.onShowGreetingDialog
        )

        SettingsHubCategory.PLAYBACK -> SettingsPlaybackHubSection(
            securityManager = props.securityManager,
            defaultLoopMode = props.defaultLoopMode,
            stopOnHeadphoneDisconnect = props.stopOnHeadphoneDisconnect,
            onStopHeadphoneChange = props.onStopHeadphoneChange,
            setVolumeZeroOnDisconnect = props.setVolumeZeroOnDisconnect,
            onSetVolumeZeroChange = props.onSetVolumeZeroChange,
            showResumeBanner = props.showResumeBanner,
            onShowResumeBannerChange = props.onShowResumeBannerChange,
            pauseAudioOnLock = props.pauseAudioOnLock,
            onPauseAudioOnLockChange = props.onPauseAudioOnLockChange,
            autoResumeAfterUnlock = props.autoResumeAfterUnlock,
            onAutoResumeChange = props.onAutoResumeChange,
            filters = props.filters,
            expanded = forceExpanded || props.isExpanded(SettingsHubCategory.PLAYBACK),
            isHighlighted = isHighlighted,
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.PLAYBACK) },
            onShowLoopDialog = props.onShowLoopDialog
        )

        SettingsHubCategory.BROWSER -> SettingsBrowserHubSection(
            viewModel = props.viewModel,
            filters = props.filters,
            expanded = forceExpanded || props.isExpanded(SettingsHubCategory.BROWSER),
            isHighlighted = isHighlighted,
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.BROWSER) }
        )

        SettingsHubCategory.PRIVACY -> SettingsPrivacyHubSection(
            context = props.context,
            lifecycleOwner = props.lifecycleOwner,
            viewModel = props.viewModel,
            securityManager = props.securityManager,
            isDecoyActive = props.isDecoyActive,
            privacyCurtainEnabled = props.privacyCurtainEnabled,
            onPrivacyCurtainChange = props.viewModel::setPrivacyCurtainEnabled,
            flagSecureEnabled = props.flagSecureEnabled,
            onFlagSecureChange = props.onFlagSecureChange,
            watermarkEnabled = props.watermarkEnabled,
            onWatermarkChange = props.onWatermarkChange,
            clipboardClearSeconds = props.clipboardClearSeconds,
            unseenIntruderCount = props.unseenIntruderCount,
            intruderPhotoEnabled = props.intruderPhotoEnabled,
            onIntruderPhotoChange = props.onIntruderPhotoChange,
            intruderThreshold = props.intruderThreshold,
            captureOnBiometricFailure = props.captureOnBiometricFailure,
            onCaptureBiometricChange = props.onCaptureBiometricChange,
            intruderRetention = props.intruderRetention,
            isTestingCapture = props.isTestingCapture,
            onTestingCaptureChange = props.onTestingCaptureChange,
            filters = props.filters,
            expanded = forceExpanded || props.isExpanded(SettingsHubCategory.PRIVACY),
            isHighlighted = isHighlighted,
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.PRIVACY) },
            onShowClipboardClearDialog = props.onShowClipboardClearDialog,
            onRequestCameraPermission = props.onRequestCameraPermission,
            onShowThresholdDialog = props.onShowThresholdDialog,
            onShowRetentionDialog = props.onShowRetentionDialog
        )

        SettingsHubCategory.LANGUAGE -> SettingsLanguageHubSection(
            viewModel = props.viewModel,
            filters = props.filters,
            expanded = forceExpanded || props.isExpanded(SettingsHubCategory.LANGUAGE),
            isHighlighted = isHighlighted,
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.LANGUAGE) }
        )

        SettingsHubCategory.ABOUT -> SettingsAboutHubSection(
            viewModel = props.viewModel,
            isDecoyActive = props.isDecoyActive,
            filters = props.filters,
            expanded = forceExpanded || props.isExpanded(SettingsHubCategory.ABOUT),
            isHighlighted = isHighlighted,
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.ABOUT) },
            onShowPrivacyDisclosure = props.onShowPrivacyDisclosure,
            onShowSafeReset = props.onShowSafeReset
        )
    }
}
