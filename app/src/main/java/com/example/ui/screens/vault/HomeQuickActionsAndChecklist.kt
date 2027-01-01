package com.example.ui.screens.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.VaultMediaItem
import com.example.security.PinSecurityManager
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.theme.pressable
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

private data class ChecklistStep(
    val id: Int,
    val title: String,
    val description: String,
    val isCompleted: Boolean,
    val onClick: () -> Unit
)

@Composable
fun FirstRunChecklistCard(
    viewModel: VaultViewModel,
    allMedia: List<VaultMediaItem>,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sec = viewModel.securityManager
    var isDismissed by remember { mutableStateOf(sec.isChecklistDismissed) }

    val isPinSet = sec.isPinSetup
    val isBiometricEnabled = sec.isBiometricEnabled
    val isFolderPicked = !sec.vaultFolderUri.isNullOrBlank()
    val isFirstScanDone = allMedia.isNotEmpty()
    val isResumeConfigured = sec.isShowResumeBannerEnabled || sec.isAutoResumeAfterUnlockEnabled

    val steps = listOf(
        ChecklistStep(1, stringResource(R.string.home_check_pin_title), stringResource(R.string.home_check_pin_desc), isPinSet) {
            viewModel.navigateTo(Screen.PinEntry)
        },
        ChecklistStep(2, stringResource(R.string.home_check_bio_title), stringResource(R.string.home_check_bio_desc), isBiometricEnabled) {
            viewModel.selectTab(VaultTab.SETTINGS)
        },
        ChecklistStep(3, stringResource(R.string.home_check_folder_title), stringResource(R.string.home_check_folder_desc), isFolderPicked, onImportClick),
        ChecklistStep(4, stringResource(R.string.home_check_import_title), stringResource(R.string.home_check_import_desc), isFirstScanDone) {
            if (isFolderPicked) viewModel.syncFolder() else onImportClick()
        },
        ChecklistStep(5, stringResource(R.string.home_check_resume_title), stringResource(R.string.home_check_resume_desc), isResumeConfigured) {
            viewModel.selectTab(VaultTab.SETTINGS)
        }
    )

    val completedCount = steps.count { it.isCompleted }
    if (isDismissed || completedCount == steps.size) return

    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = modifier
            .fillMaxWidth()
            .border(0.75.dp, VColor.Outline.copy(alpha = 0.65f), RoundedCornerShape(Dimens.RadiusCard))
            .testTag("first_run_checklist_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_check_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.home_check_progress_fmt, completedCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
                TextButton(
                    onClick = {
                        sec.isChecklistDismissed = true
                        isDismissed = true
                    },
                    modifier = Modifier.testTag("dismiss_checklist_button")
                ) {
                    Text(stringResource(R.string.home_check_dismiss), color = VColor.TextTertiary, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { completedCount / 5f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = VColor.AccentA,
                trackColor = VColor.Surface2
            )

            Spacer(modifier = Modifier.height(14.dp))

            steps.forEach { step ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Dimens.RadiusButton))
                        .clickable(enabled = !step.isCompleted, onClick = step.onClick)
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag("checklist_step_${step.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step.isCompleted) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringResource(R.string.home_check_completed_cd),
                            tint = VColor.AccentA,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .border(2.dp, VColor.TextTertiary, CircleShape)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (step.isCompleted) VColor.TextSecondary else VColor.TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = step.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!step.isCompleted) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = VColor.TextTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeGreetingBanner(
    greeting: String,
    statusLabel: String,
    autoLockSeconds: Int,
    onCycleAutoLock: () -> Unit,
    onGlobalSearchClick: () -> Unit,
    onCustomizeClick: (() -> Unit)? = null,
    isFocusMode: Boolean = false,
    onToggleFocusMode: (() -> Unit)? = null
) {
    val timerLabel = when (autoLockSeconds) {
        PinSecurityManager.AUTO_LOCK_IMMEDIATE -> stringResource(R.string.home_lock_now)
        PinSecurityManager.AUTO_LOCK_ON_APP_CLOSE -> stringResource(R.string.home_lock_exit)
        in 1..59 -> stringResource(R.string.home_lock_sec_fmt, autoLockSeconds)
        else -> stringResource(R.string.home_lock_min_fmt, autoLockSeconds / 60)
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = greeting.ifBlank { stringResource(R.string.pin_top_safe) },
                    style = MaterialTheme.typography.headlineMedium,
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("home_greeting_title")
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.AccentB
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (onToggleFocusMode != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isFocusMode) VColor.AccentSolid else VColor.Surface1)
                        .border(0.75.dp, if (isFocusMode) VColor.AccentSolid else VColor.Outline.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                        .pressable(onClick = { Haptics.tick(); onToggleFocusMode() })
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("home_focus_mode_pill")
                ) {
                    Text(
                        text = stringResource(if (isFocusMode) R.string.w3_home_focus_calm else R.string.w3_home_focus_full),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isFocusMode) com.example.ui.theme.onAccentSolid() else VColor.TextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            if (onCustomizeClick != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(Dimens.Touch)
                        .clip(CircleShape)
                        .background(VColor.Surface1)
                        .border(0.75.dp, VColor.Outline.copy(alpha = 0.55f), CircleShape)
                        .pressable(onClick = { Haptics.tick(); onCustomizeClick() })
                        .testTag("home_customize_button")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = stringResource(R.string.home_customize_cd), tint = VColor.TextSecondary, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .clip(RoundedCornerShape(999.dp))
                    .background(VColor.Surface1)
                    .border(0.75.dp, VColor.Outline.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                    .pressable(onClick = { Haptics.tick(); onCycleAutoLock() })
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("home_lock_timer_pill")
            ) {
                Text(
                    text = timerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = VColor.AccentSolid
                )
            }
        }

        GlassPanel(
            radius = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .pressable(onClick = {
                    Haptics.tick()
                    onGlobalSearchClick()
                })
                .testTag("home_global_search_trigger")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = VColor.TextSecondary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.home_search_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VColor.TextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun QuickPrivacyToolsGrid(
    walletCount: Int,
    isDecoy: Boolean,
    onOpenWallet: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenBrowser: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.home_suite_title),
            color = VColor.TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrivacyToolMiniCard(
                title = stringResource(R.string.home_suite_wallet),
                subtitle = stringResource(R.string.home_suite_sealed_fmt, if (isDecoy) 0 else walletCount),
                icon = Icons.Default.Key,
                tint = VColor.AccentB,
                onClick = { Haptics.tick(); onOpenWallet() },
                modifier = Modifier.weight(1f).testTag("tool_secret_wallet")
            )
            PrivacyToolMiniCard(
                title = stringResource(R.string.home_suite_camera),
                subtitle = stringResource(R.string.home_suite_camera_sub),
                icon = Icons.Default.CameraAlt,
                tint = VColor.Photos,
                onClick = { Haptics.tick(); onOpenCamera() },
                modifier = Modifier.weight(1f).testTag("tool_private_camera")
            )
            PrivacyToolMiniCard(
                title = stringResource(R.string.home_suite_web),
                subtitle = stringResource(R.string.home_suite_web_sub),
                icon = Icons.Default.Public,
                tint = VColor.Audio,
                onClick = { Haptics.tick(); onOpenBrowser() },
                modifier = Modifier.weight(1f).testTag("tool_private_browser")
            )
        }
    }
}

@Composable
fun PrivacyToolMiniCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = modifier.pressable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = VColor.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = VColor.TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun FeatureCoachCard(
    title: String,
    description: String,
    onDismiss: () -> Unit
) {
    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.75.dp, VColor.Outline.copy(alpha = 0.65f), RoundedCornerShape(Dimens.RadiusCard))
            .testTag("feature_coach_card")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.TipsAndUpdates,
                contentDescription = null,
                tint = VColor.AccentB,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
            }
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("coach_tip_dismiss")) {
                Text(stringResource(R.string.home_tip_got_it), color = VColor.AccentB)
            }
        }
    }
}
