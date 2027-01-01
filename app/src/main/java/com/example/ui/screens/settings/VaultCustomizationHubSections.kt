package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.VaultCustomizationDefaults
import com.example.security.VaultCustomizationStore
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics

@Composable
private fun tabLabel(key: String): String = when (key) {
    "ALL" -> stringResource(R.string.cust_tab_home)
    "PHOTOS" -> stringResource(R.string.cust_tab_gallery)
    "FILES" -> stringResource(R.string.cust_tab_files)
    "ALBUMS" -> stringResource(R.string.cust_tab_albums)
    "SETTINGS" -> stringResource(R.string.cust_tab_settings)
    else -> key
}

@Composable
private fun quickActionLabel(key: String): String = when (key) {
    "qa_import" -> stringResource(R.string.cust_qa_import)
    "qa_camera" -> stringResource(R.string.cust_qa_camera)
    "qa_scanner" -> stringResource(R.string.cust_qa_scan)
    "qa_pdf_studio" -> stringResource(R.string.cust_qa_pdf_studio)
    "qa_calendar" -> stringResource(R.string.cust_qa_calendar)
    "qa_privacy_audit" -> stringResource(R.string.cust_qa_audit)
    "qa_gallery" -> stringResource(R.string.cust_tab_gallery)
    "qa_files" -> stringResource(R.string.cust_tab_files)
    "qa_wallet" -> stringResource(R.string.cust_qa_wallet)
    "qa_browser" -> stringResource(R.string.cust_qa_browser)
    else -> key
}

private fun moveListElement(list: List<String>, from: Int, to: Int): List<String> {
    if (from !in list.indices || to !in list.indices || from == to) return list
    val m = list.toMutableList()
    val item = m.removeAt(from)
    m.add(to, item)
    return m
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NavigationQuickActionsCustomizationCard() {
    val state by VaultCustomizationStore.state.collectAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("nav_quick_actions_customization"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(color = VColor.Outline, thickness = 1.dp)
        Text(
            text = stringResource(R.string.cust_bottom_bar_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = VColor.AccentSolid
        )
        Text(
            text = stringResource(R.string.cust_bottom_bar_sub),
            style = MaterialTheme.typography.labelSmall,
            color = VColor.TextSecondary
        )
        state.bottomTabOrder.forEachIndexed { idx, key ->
            val protected = key in VaultCustomizationDefaults.PROTECTED_BOTTOM_TABS
            val visible = protected || key !in state.hiddenBottomTabs
            val label = tabLabel(key)
            Surface(
                shape = RoundedCornerShape(state.cornerProfile.chipRadius),
                color = VColor.Surface2,
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (visible) VColor.TextPrimary else VColor.TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = idx > 0,
                        onClick = {
                            Haptics.tick()
                            VaultCustomizationStore.update {
                                it.copy(bottomTabOrder = moveListElement(it.bottomTabOrder, idx, idx - 1))
                            }
                        }
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = stringResource(R.string.cust_move_up_fmt, label), modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        enabled = idx < state.bottomTabOrder.lastIndex,
                        onClick = {
                            Haptics.tick()
                            VaultCustomizationStore.update {
                                it.copy(bottomTabOrder = moveListElement(it.bottomTabOrder, idx, idx + 1))
                            }
                        }
                    ) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = stringResource(R.string.cust_move_down_fmt, label), modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        enabled = !protected,
                        onClick = {
                            Haptics.tick()
                            VaultCustomizationStore.update {
                                val next = it.hiddenBottomTabs.toMutableSet()
                                if (key in next) next.remove(key) else next.add(key)
                                it.copy(hiddenBottomTabs = next)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = when {
                                protected -> Icons.Default.Lock
                                visible -> Icons.Default.Visibility
                                else -> Icons.Default.VisibilityOff
                            },
                            contentDescription = if (protected) stringResource(R.string.cust_protected_tab_cd) else stringResource(R.string.cust_toggle_vis_fmt, label),
                            tint = if (protected) VColor.TextSecondary else if (visible) VColor.AccentSolid else VColor.Danger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Text(stringResource(R.string.cust_landing_tab_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            state.bottomTabOrder.filter {
                it in VaultCustomizationDefaults.PROTECTED_BOTTOM_TABS || it !in state.hiddenBottomTabs
            }.forEach { key ->
                FilterChip(
                    selected = state.landingTabKey == key,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.update { it.copy(landingTabKey = key) }
                    },
                    label = { Text(tabLabel(key)) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                )
            }
        }

        Text(stringResource(R.string.cust_quick_actions_order_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        state.quickActionOrder.forEachIndexed { idx, key ->
            val shown = key !in state.hiddenQuickActions
            val label = quickActionLabel(key)
            Surface(
                shape = RoundedCornerShape(state.cornerProfile.chipRadius),
                color = VColor.Surface2,
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (shown) VColor.TextPrimary else VColor.TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = idx > 0,
                        onClick = {
                            Haptics.tick()
                            VaultCustomizationStore.update {
                                it.copy(quickActionOrder = moveListElement(it.quickActionOrder, idx, idx - 1))
                            }
                        }
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = stringResource(R.string.cust_move_up_fmt, label), modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        enabled = idx < state.quickActionOrder.lastIndex,
                        onClick = {
                            Haptics.tick()
                            VaultCustomizationStore.update {
                                it.copy(quickActionOrder = moveListElement(it.quickActionOrder, idx, idx + 1))
                            }
                        }
                    ) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = stringResource(R.string.cust_move_down_fmt, label), modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            Haptics.tick()
                            VaultCustomizationStore.update {
                                val next = it.hiddenQuickActions.toMutableSet()
                                if (key in next) next.remove(key) else next.add(key)
                                it.copy(hiddenQuickActions = next)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (shown) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = stringResource(R.string.cust_toggle_vis_fmt, label),
                            tint = if (shown) VColor.AccentSolid else VColor.Danger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FolderPrivacyAndGridCard(folders: List<String>) {
    val state by VaultCustomizationStore.state.collectAsState()
    val sortedFolders = (listOf("Default") + folders).distinct().sorted()
    val modeOptions = listOf(
        null to stringResource(R.string.cust_thumb_default),
        "SHOW" to stringResource(R.string.cust_thumb_show),
        "BLUR" to stringResource(R.string.cust_thumb_blur),
        "HIDE" to stringResource(R.string.cust_thumb_hide)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("folder_privacy_customization"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(color = VColor.Outline, thickness = 1.dp)
        Text(
            text = stringResource(R.string.cust_grid_override_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = VColor.AccentSolid
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                0 to stringResource(R.string.cust_cols_auto),
                2 to stringResource(R.string.cust_cols_2),
                3 to stringResource(R.string.cust_cols_3),
                4 to stringResource(R.string.cust_cols_4)
            ).forEach { (cols, label) ->
                FilterChip(
                    selected = state.galleryGridColumns == cols,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.update { it.copy(galleryGridColumns = cols) }
                    },
                    label = { Text(label) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(R.string.cust_allow_grid_captions), style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
            Switch(
                checked = state.showGridCaptions,
                onCheckedChange = { checked ->
                    VaultCustomizationStore.update { it.copy(showGridCaptions = checked) }
                },
                colors = VaultThemeDefaults.switchColors()
            )
        }

        Text(stringResource(R.string.cust_folder_thumb_privacy_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        sortedFolders.take(8).forEach { folder ->
            val currentOverride = state.folderThumbOverrides[folder]
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(folder, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = VColor.TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    modeOptions.forEach { (modeVal, label) ->
                        FilterChip(
                            selected = currentOverride == modeVal,
                            onClick = {
                                Haptics.tick()
                                VaultCustomizationStore.setFolderThumbOverride(folder, modeVal)
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VColor.AccentContainer,
                                selectedLabelColor = VColor.AccentSolid
                            ),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                }
            }
        }
    }
}
