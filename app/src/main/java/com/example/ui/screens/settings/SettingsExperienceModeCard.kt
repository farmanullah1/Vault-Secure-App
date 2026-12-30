package com.example.ui.screens.settings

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.RestorePage
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.LocalVaultCustomization
import com.example.security.VaultCustomizationStore
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics

/**
 * Friendly top-level mode toggle allowing everyday users to keep Settings & Home calm
 * (Simple Mode) or expose every granular diagnostic/sync/power control (Advanced Mode).
 * Display-only: never modifies stored media, locks, encryption, or Decoy isolation.
 */
@Composable
internal fun SettingsExperienceModeCard(
    modifier: Modifier = Modifier
) {
    val state = LocalVaultCustomization.current

    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = modifier
            .fillMaxWidth()
            .border(0.75.dp, VColor.Outline.copy(alpha = 0.55f), RoundedCornerShape(Dimens.RadiusCard))
            .testTag("settings_experience_mode_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.ux_mode_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary
                )
                Text(
                    text = stringResource(
                        if (state.isSimpleMode) R.string.ux_mode_simple_desc
                        else R.string.ux_mode_advanced_desc
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(VColor.Surface2)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ModeSegmentChip(
                    label = stringResource(R.string.ux_mode_simple),
                    selected = state.isSimpleMode,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.update { it.copy(isSimpleMode = true) }
                    },
                    modifier = Modifier.weight(1f).testTag("ux_mode_simple_btn")
                )
                ModeSegmentChip(
                    label = stringResource(R.string.ux_mode_advanced),
                    selected = !state.isSimpleMode,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.update { it.copy(isSimpleMode = false) }
                    },
                    modifier = Modifier.weight(1f).testTag("ux_mode_advanced_btn")
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            SettingsSwitchRow(
                title = stringResource(R.string.ux_resume_tab_title),
                subtitle = stringResource(R.string.ux_resume_tab_desc),
                checked = state.resumeLastTabEnabled,
                onCheckedChange = { enabled ->
                    VaultCustomizationStore.update { it.copy(resumeLastTabEnabled = enabled) }
                },
                icon = Icons.Default.RestorePage,
                testTag = "ux_resume_last_tab_switch"
            )

            SettingsSwitchRow(
                title = stringResource(R.string.ux_auto_bio_title),
                subtitle = stringResource(R.string.ux_auto_bio_desc),
                checked = state.autoPromptBiometric,
                onCheckedChange = { enabled ->
                    VaultCustomizationStore.update { it.copy(autoPromptBiometric = enabled) }
                },
                icon = Icons.Default.Fingerprint,
                testTag = "ux_auto_biometric_switch"
            )

            SettingsSwitchRow(
                title = stringResource(R.string.ux_confirm_trash_delete_title),
                subtitle = stringResource(R.string.ux_confirm_trash_delete_desc),
                checked = state.confirmTrashPermanentDelete,
                onCheckedChange = { enabled ->
                    VaultCustomizationStore.update { it.copy(confirmTrashPermanentDelete = enabled) }
                },
                icon = Icons.Default.DeleteForever,
                testTag = "ux_confirm_trash_delete_switch"
            )
        }
    }
}

@Composable
private fun ModeSegmentChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = Dimens.Touch)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) VColor.AccentSolid else VColor.Surface2)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) onAccentSolid() else VColor.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal val SIMPLE_MODE_SETTINGS_CATEGORIES = setOf(
    SettingsHubCategory.SECURITY,
    SettingsHubCategory.BACKUP,
    SettingsHubCategory.APPEARANCE,
    SettingsHubCategory.LANGUAGE,
    SettingsHubCategory.ABOUT
)
