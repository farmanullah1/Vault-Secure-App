package com.example.ui.screens.settings

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleOwner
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
import com.example.ui.theme.VaultPalette
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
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
    val onStartEncryptedExport: (passphrase: String?, includeWalletAndBookmarks: Boolean, portableMediaPack: Boolean) -> Unit,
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
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.SECURITY) },
            onShowAutoLockDialog = props.onShowAutoLockDialog,
            onShowPinChangeDialog = props.onShowPinChangeDialog,
            onShowDecoyPinDialog = props.onShowDecoyPinDialog,
            onShowShakeSensitivityDialog = props.onShowShakeSensitivityDialog,
            onShowAutoWipeDialog = props.onShowAutoWipeDialog,
            onShowDisguiseDialog = props.onShowDisguiseDialog,
            onShowHelplineDialog = props.onShowHelplineDialog,
            onShowMessage = { props.viewModel.messenger.show(it) }
        )

        SettingsHubCategory.GALLERY -> SettingsGalleryHubSection(
            viewModel = props.viewModel,
            filters = props.filters,
            expanded = forceExpanded || props.isExpanded(SettingsHubCategory.GALLERY),
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.GALLERY) }
        )

        SettingsHubCategory.FILE_MANAGER -> SettingsFileManagerHubSection(
            viewModel = props.viewModel,
            filters = props.filters,
            expanded = forceExpanded || props.isExpanded(SettingsHubCategory.FILE_MANAGER),
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.FILE_MANAGER) }
        )

        SettingsHubCategory.FAR_GALLERY -> if (!props.isDecoyActive) {
            SettingsFarGalleryHubSection(
                viewModel = props.viewModel,
                filters = props.filters,
                expanded = forceExpanded || props.isExpanded(SettingsHubCategory.FAR_GALLERY),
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
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.PLAYBACK) },
            onShowLoopDialog = props.onShowLoopDialog
        )

        SettingsHubCategory.BROWSER -> SettingsBrowserHubSection(
            viewModel = props.viewModel,
            filters = props.filters,
            expanded = forceExpanded || props.isExpanded(SettingsHubCategory.BROWSER),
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
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.LANGUAGE) }
        )

        SettingsHubCategory.ABOUT -> SettingsAboutHubSection(
            viewModel = props.viewModel,
            isDecoyActive = props.isDecoyActive,
            filters = props.filters,
            expanded = forceExpanded || props.isExpanded(SettingsHubCategory.ABOUT),
            onToggleExpand = { props.onToggleExpand(SettingsHubCategory.ABOUT) },
            onShowPrivacyDisclosure = props.onShowPrivacyDisclosure,
            onShowSafeReset = props.onShowSafeReset
        )
    }
}

@Composable
internal fun SettingsHubLayout(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: SettingsHubCategory,
    onSelectCategory: (SettingsHubCategory) -> Unit,
    props: SettingsCategoryProps,
    modifier: Modifier = Modifier
) {
    val filters = props.filters
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (maxWidth >= 600.dp) {
            val visibleCategories = remember(props.isDecoyActive) {
                if (props.isDecoyActive) {
                    SettingsHubCategory.entries.filter {
                        it != SettingsHubCategory.FAR_GALLERY && it != SettingsHubCategory.BACKUP
                    }
                } else {
                    SettingsHubCategory.entries
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsCategoryRail(
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    visibleCategories = visibleCategories,
                    selectedCategory = selectedCategory,
                    isQueryEmpty = filters.queryNormalized.isEmpty(),
                    onSelectCategory = { cat -> onSearchQueryChange(""); onSelectCategory(cat) }
                )
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filters.queryNormalized.isNotEmpty()) {
                        if (!filters.anyHubMatches) item { EmptySearchCard(onClear = { onSearchQueryChange("") }) }
                        else {
                            if (filters.showSecurityHub) item { SettingsCategoryContent(SettingsHubCategory.SECURITY, true, props) }
                            if (filters.showGalleryHub) item { SettingsCategoryContent(SettingsHubCategory.GALLERY, true, props) }
                            if (filters.showFileManagerHub) item { SettingsCategoryContent(SettingsHubCategory.FILE_MANAGER, true, props) }
                            if (filters.showFarGalleryHub) item { SettingsCategoryContent(SettingsHubCategory.FAR_GALLERY, true, props) }
                            if (filters.showStorageHub) item { SettingsCategoryContent(SettingsHubCategory.STORAGE, true, props) }
                            if (filters.showBackupHub) item { SettingsCategoryContent(SettingsHubCategory.BACKUP, true, props) }
                            if (filters.showAppearanceHub) item { SettingsCategoryContent(SettingsHubCategory.APPEARANCE, true, props) }
                            if (filters.showPlaybackHub) item { SettingsCategoryContent(SettingsHubCategory.PLAYBACK, true, props) }
                            if (filters.showBrowserHub) item { SettingsCategoryContent(SettingsHubCategory.BROWSER, true, props) }
                            if (filters.showPrivacyHub) item { SettingsCategoryContent(SettingsHubCategory.PRIVACY, true, props) }
                            if (filters.showLanguageHub) item { SettingsCategoryContent(SettingsHubCategory.LANGUAGE, true, props) }
                            if (filters.showAboutHub) item { SettingsCategoryContent(SettingsHubCategory.ABOUT, true, props) }
                        }
                    } else {
                        item { SettingsCategoryContent(selectedCategory, true, props) }
                    }
                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Dimens.EdgeMargin),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_search_input"),
                        placeholder = {
                            Text(
                                stringResource(R.string.settings_search_placeholder),
                                color = VColor.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = VColor.TextSecondary) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }, modifier = Modifier.size(Dimens.Touch)) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search", tint = VColor.TextSecondary)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1)
                    )
                }
                if (!filters.anyHubMatches) item { EmptySearchCard(onClear = { onSearchQueryChange("") }) }
                if (filters.showSecurityHub) item { SettingsCategoryContent(SettingsHubCategory.SECURITY, false, props) }
                if (filters.showGalleryHub) item { SettingsCategoryContent(SettingsHubCategory.GALLERY, false, props) }
                if (filters.showFileManagerHub) item { SettingsCategoryContent(SettingsHubCategory.FILE_MANAGER, false, props) }
                if (filters.showFarGalleryHub) item { SettingsCategoryContent(SettingsHubCategory.FAR_GALLERY, false, props) }
                if (filters.showStorageHub) item { SettingsCategoryContent(SettingsHubCategory.STORAGE, false, props) }
                if (filters.showBackupHub) item { SettingsCategoryContent(SettingsHubCategory.BACKUP, false, props) }
                if (filters.showAppearanceHub) item { SettingsCategoryContent(SettingsHubCategory.APPEARANCE, false, props) }
                if (filters.showPlaybackHub) item { SettingsCategoryContent(SettingsHubCategory.PLAYBACK, false, props) }
                if (filters.showBrowserHub) item { SettingsCategoryContent(SettingsHubCategory.BROWSER, false, props) }
                if (filters.showPrivacyHub) item { SettingsCategoryContent(SettingsHubCategory.PRIVACY, false, props) }
                if (filters.showLanguageHub) item { SettingsCategoryContent(SettingsHubCategory.LANGUAGE, false, props) }
                if (filters.showAboutHub) item { SettingsCategoryContent(SettingsHubCategory.ABOUT, false, props) }
                item { Spacer(modifier = Modifier.height(84.dp)) }
            }
        }
    }
}
