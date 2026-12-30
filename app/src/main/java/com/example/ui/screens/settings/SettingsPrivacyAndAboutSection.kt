package com.example.ui.screens.settings

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.BrandingWatermark
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.BlurOff
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Https
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleOwner
import com.example.BuildConfig
import com.example.R
import com.example.core.LocaleHelper
import com.example.security.PinSecurityManager
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

@Composable
internal fun SettingsBrowserHubSection(
    viewModel: VaultViewModel,
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    isHighlighted: Boolean = false
) {
    val store = viewModel.miniAppStateStore
    var adBlock by remember { mutableStateOf(store.isBrowserAdBlockEnabled) }
    var httpsOnly by remember { mutableStateOf(store.isBrowserHttpsOnlyEnabled) }
    var saveTabs by remember { mutableStateOf(store.isBrowserSaveTabsEnabled) }
    val bookmarks by viewModel.browserBookmarks.collectAsState()
    var savedTabCount by remember { mutableStateOf(store.getSavedBrowserTabs().size) }

    val httpsLabel = stringResource(if (httpsOnly) R.string.settings_brw_https_only else R.string.settings_brw_http_allowed)
    val adBlockLabel = stringResource(if (adBlock) R.string.settings_brw_adblock_on else R.string.settings_brw_adblock_off)
    val tabsClearedMsg = stringResource(R.string.settings_brw_clear_tabs_toast)

    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_browser),
        summary = stringResource(R.string.settings_brw_summary_fmt, httpsLabel, adBlockLabel, bookmarks.size),
        icon = Icons.Default.Public,
        accentColor = VColor.AccentB,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_browser",
        isHighlighted = isHighlighted
    ) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_brw_adblock_title),
            subtitle = stringResource(R.string.settings_brw_adblock_sub),
            checked = adBlock,
            onCheckedChange = {
                adBlock = it
                store.isBrowserAdBlockEnabled = it
            },
            icon = Icons.Default.Shield,
            testTag = "browser_adblock_switch"
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_brw_https_title),
            subtitle = stringResource(R.string.settings_brw_https_sub),
            checked = httpsOnly,
            onCheckedChange = {
                httpsOnly = it
                store.isBrowserHttpsOnlyEnabled = it
            },
            icon = Icons.Default.Https,
            testTag = "browser_https_only_switch"
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_brw_save_tabs_title),
            subtitle = stringResource(R.string.settings_brw_save_tabs_sub),
            checked = saveTabs,
            onCheckedChange = {
                saveTabs = it
                store.isBrowserSaveTabsEnabled = it
                if (!it) {
                    store.clearSavedBrowserTabs()
                    savedTabCount = 0
                }
            },
            icon = Icons.Default.Tab
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_brw_clear_tabs_title),
            subtitle = if (savedTabCount > 0) {
                stringResource(R.string.settings_brw_clear_tabs_count_fmt, savedTabCount)
            } else {
                stringResource(R.string.settings_brw_clear_tabs_empty)
            },
            icon = Icons.Default.DeleteSweep,
            buttonLabel = stringResource(R.string.settings_brw_clear_tabs_cta),
            onClick = {
                store.clearSavedBrowserTabs()
                savedTabCount = 0
                viewModel.messenger.show(tabsClearedMsg)
            }
        )
        SettingsNavigationButton(
            label = stringResource(R.string.settings_open_browser),
            icon = Icons.Default.Public,
            onClick = { viewModel.navigateTo(Screen.PrivateBrowser) },
            modifier = Modifier.testTag("settings_open_browser_button")
        )
    }
}

@Composable
internal fun SettingsPrivacyHubSection(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    viewModel: VaultViewModel,
    securityManager: PinSecurityManager,
    isDecoyActive: Boolean,
    privacyCurtainEnabled: Boolean,
    onPrivacyCurtainChange: (Boolean) -> Unit,
    flagSecureEnabled: Boolean,
    onFlagSecureChange: (Boolean) -> Unit,
    watermarkEnabled: Boolean,
    onWatermarkChange: (Boolean) -> Unit,
    clipboardClearSeconds: Int,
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
    onShowClipboardClearDialog: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onShowThresholdDialog: () -> Unit,
    onShowRetentionDialog: () -> Unit,
    isHighlighted: Boolean = false
) {
    val reduceMotion by viewModel.reduceMotionEnabled.collectAsState()
    val reduceBlur by viewModel.reduceBlurEnabled.collectAsState()
    val securityAuditEvents by viewModel.securityAuditEvents.collectAsState()
    var showSecurityTimelineSheet by remember { mutableStateOf(false) }

    val flagLabel = stringResource(if (flagSecureEnabled) R.string.settings_priv_flag_secure_on else R.string.settings_priv_flag_secure_off)
    val curtainLabel = stringResource(if (privacyCurtainEnabled) R.string.settings_priv_curtain_on else R.string.settings_priv_curtain_off)
    val wmOnMsg = stringResource(R.string.settings_priv_wm_on_toast)
    val wmOffMsg = stringResource(R.string.settings_priv_wm_off_toast)

    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_privacy),
        summary = stringResource(R.string.settings_priv_summary_fmt, flagLabel, curtainLabel),
        icon = Icons.Default.Shield,
        accentColor = if (unseenIntruderCount > 0 && !isDecoyActive) VColor.Danger else VColor.AccentSolid,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_privacy",
        isHighlighted = isHighlighted
    ) {
        if (filters.matchFlagSecure) {
            SettingsSwitchRow(
                title = stringResource(R.string.settings_priv_curtain_title),
                subtitle = stringResource(R.string.settings_priv_curtain_sub),
                checked = privacyCurtainEnabled,
                onCheckedChange = onPrivacyCurtainChange,
                icon = Icons.Default.VisibilityOff,
                testTag = "privacy_curtain_switch"
            )
            SettingsSwitchRow(
                title = stringResource(R.string.settings_priv_flag_title),
                subtitle = stringResource(R.string.settings_priv_flag_sub),
                checked = flagSecureEnabled,
                onCheckedChange = {
                    onFlagSecureChange(it)
                    securityManager.isFlagSecureEnabled = it
                },
                icon = Icons.Default.Security
            )
        }
        if (filters.matchWatermark) {
            SettingsSwitchRow(
                title = stringResource(R.string.settings_priv_wm_title),
                subtitle = stringResource(R.string.settings_priv_wm_sub),
                checked = watermarkEnabled,
                onCheckedChange = {
                    onWatermarkChange(it)
                    securityManager.isWatermarkEnabled = it
                    viewModel.messenger.show(if (it) wmOnMsg else wmOffMsg)
                },
                icon = Icons.AutoMirrored.Filled.BrandingWatermark
            )
            WatermarkAndExportCustomizationCard()
        }
        if (filters.matchReduceEffects) {
            SettingsSwitchRow(
                title = stringResource(R.string.settings_priv_reduce_motion_title),
                subtitle = stringResource(R.string.settings_priv_reduce_motion_sub),
                checked = reduceMotion,
                onCheckedChange = viewModel::setReduceMotionEnabled,
                icon = Icons.Default.Animation
            )
            SettingsSwitchRow(
                title = stringResource(R.string.settings_priv_reduce_blur_title),
                subtitle = stringResource(R.string.settings_priv_reduce_blur_sub),
                checked = reduceBlur,
                onCheckedChange = viewModel::setReduceBlurEnabled,
                icon = Icons.Default.BlurOff
            )
        }
        if (filters.matchClipboard) {
            SettingsActionRow(
                title = stringResource(R.string.settings_priv_clipboard_title),
                subtitle = stringResource(R.string.settings_priv_clipboard_sub),
                icon = Icons.Default.Timer,
                trailingText = when (clipboardClearSeconds) {
                    0 -> stringResource(R.string.settings_priv_clip_off)
                    15 -> stringResource(R.string.settings_priv_clip_15s)
                    30 -> stringResource(R.string.settings_priv_clip_30s)
                    60 -> stringResource(R.string.settings_priv_clip_60s)
                    120 -> stringResource(R.string.settings_priv_clip_120s)
                    else -> stringResource(R.string.settings_priv_clip_custom_fmt, clipboardClearSeconds)
                },
                onClick = onShowClipboardClearDialog
            )
        }
        if (filters.matchIntruder && !isDecoyActive) {
            SettingsIntruderSectionContent(
                context = context,
                lifecycleOwner = lifecycleOwner,
                viewModel = viewModel,
                unseenIntruderCount = unseenIntruderCount,
                intruderPhotoEnabled = intruderPhotoEnabled,
                onIntruderPhotoChange = onIntruderPhotoChange,
                intruderThreshold = intruderThreshold,
                captureOnBiometricFailure = captureOnBiometricFailure,
                onCaptureBiometricChange = onCaptureBiometricChange,
                intruderRetention = intruderRetention,
                isTestingCapture = isTestingCapture,
                onTestingCaptureChange = onTestingCaptureChange,
                onRequestCameraPermission = onRequestCameraPermission,
                onShowThresholdDialog = onShowThresholdDialog,
                onShowRetentionDialog = onShowRetentionDialog
            )
        }
        if (filters.matchAuditTimeline && !isDecoyActive) {
            SettingsActionRow(
                title = stringResource(R.string.settings_priv_timeline_title),
                subtitle = stringResource(R.string.settings_priv_timeline_sub_fmt, securityAuditEvents.size),
                icon = Icons.Default.History,
                buttonLabel = stringResource(R.string.settings_priv_timeline_cta),
                onClick = { showSecurityTimelineSheet = true }
            )
        }
    }

    if (showSecurityTimelineSheet) {
        SecurityTimelineSheet(
            events = securityAuditEvents,
            onClearTimeline = { viewModel.clearSecurityAuditTimeline() },
            onDismiss = { showSecurityTimelineSheet = false }
        )
    }
}

@Composable
internal fun SettingsLanguageHubSection(
    viewModel: VaultViewModel,
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    isHighlighted: Boolean = false
) {
    val activeLang by viewModel.appLanguage.collectAsState()
    val isRtl = LocaleHelper.isRtl(activeLang)

    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_language),
        summary = if (isRtl) stringResource(R.string.rtl_layout_active) else stringResource(R.string.ltr_layout_active),
        icon = Icons.Default.Language,
        accentColor = VColor.AccentSolid,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_language",
        isHighlighted = isHighlighted
    ) {
        Text(
            text = stringResource(R.string.language_picker_title),
            style = MaterialTheme.typography.titleSmall,
            color = VColor.TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = stringResource(R.string.language_picker_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = VColor.TextSecondary
        )
        LocaleHelper.SUPPORTED_OPTIONS.forEach { option ->
            val selected = LocaleHelper.normalizeLanguageCode(activeLang) == option.code
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) VColor.AccentContainer else VColor.Surface2,
                border = BorderStroke(1.dp, if (selected) VColor.AccentSolid else VColor.Outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.Touch)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        Haptics.tick()
                        viewModel.setAppLanguage(option.code)
                    }
                    .testTag("language_option_${option.code}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = option.nativeName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary
                        )
                        Text(
                            text = option.englishName,
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary
                        )
                    }
                    RadioButton(
                        selected = selected,
                        onClick = {
                            Haptics.tick()
                            viewModel.setAppLanguage(option.code)
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsAboutHubSection(
    viewModel: VaultViewModel,
    isDecoyActive: Boolean,
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onShowPrivacyDisclosure: () -> Unit,
    onShowSafeReset: () -> Unit,
    isHighlighted: Boolean = false
) {
    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_about),
        summary = stringResource(R.string.settings_about_summary_fmt, stringResource(R.string.app_name), BuildConfig.VERSION_NAME),
        icon = Icons.Default.Info,
        accentColor = VColor.TextSecondary,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_about",
        isHighlighted = isHighlighted
    ) {
        if (filters.matchPrivacyDisclosure) {
            SettingsActionRow(
                title = stringResource(R.string.settings_about_disclosure_title),
                subtitle = stringResource(R.string.settings_about_disclosure_sub_fmt, BuildConfig.VERSION_NAME),
                icon = Icons.Default.Info,
                buttonLabel = stringResource(R.string.settings_about_disclosure_cta),
                onClick = onShowPrivacyDisclosure
            )
        }
        if (filters.matchDiagnostics && !isDecoyActive) {
            SettingsNavigationButton(
                label = stringResource(R.string.settings_open_diagnostics),
                icon = Icons.Default.BugReport,
                onClick = { viewModel.navigateTo(Screen.Diagnostics) },
                modifier = Modifier.testTag("open_diagnostics_button")
            )
            SettingsNavigationButton(
                label = stringResource(R.string.settings_open_error_log),
                icon = Icons.Default.ReportProblem,
                onClick = { viewModel.navigateTo(Screen.ErrorLog) },
                modifier = Modifier.testTag("open_error_log_button")
            )
        }
        if (filters.matchSafeReset) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = VColor.Danger.copy(alpha = 0.08f)),
                border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Danger.copy(alpha = 0.35f)))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.settings_safe_reset_title), style = MaterialTheme.typography.titleMedium, color = VColor.Danger)
                    Text(
                        stringResource(R.string.settings_safe_reset_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                    Button(
                        onClick = {
                            Haptics.heavy()
                            onShowSafeReset()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("safe_reset_button")
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_safe_reset_cta), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
