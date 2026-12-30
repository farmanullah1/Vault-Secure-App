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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.security.VaultCustomizationDefaults
import com.example.security.VaultCustomizationStore
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics

private fun tabLabel(key: String): String = when (key) {
    "ALL" -> "Home"
    "PHOTOS" -> "Gallery"
    "FILES" -> "Files"
    "ALBUMS" -> "Albums"
    "SETTINGS" -> "Settings"
    else -> key
}

private fun quickActionLabel(key: String): String = when (key) {
    "qa_import" -> "Import"
    "qa_camera" -> "Camera"
    "qa_scanner" -> "Scan"
    "qa_pdf_studio" -> "PDF Studio"
    "qa_calendar" -> "Calendar"
    "qa_privacy_audit" -> "Audit"
    "qa_gallery" -> "Gallery"
    "qa_files" -> "Files"
    "qa_wallet" -> "Wallet"
    "qa_browser" -> "Browser"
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
            text = "Bottom Bar Order & Visibility",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = VColor.AccentSolid
        )
        Text(
            text = "Home and Settings stay pinned so you can never get locked out.",
            style = MaterialTheme.typography.labelSmall,
            color = VColor.TextSecondary
        )
        state.bottomTabOrder.forEachIndexed { idx, key ->
            val protected = key in VaultCustomizationDefaults.PROTECTED_BOTTOM_TABS
            val visible = protected || key !in state.hiddenBottomTabs
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VColor.Surface2,
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tabLabel(key),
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
                    ) { Icon(Icons.Default.ArrowUpward, contentDescription = "Move ${tabLabel(key)} up", modifier = Modifier.size(18.dp)) }
                    IconButton(
                        enabled = idx < state.bottomTabOrder.lastIndex,
                        onClick = {
                            Haptics.tick()
                            VaultCustomizationStore.update {
                                it.copy(bottomTabOrder = moveListElement(it.bottomTabOrder, idx, idx + 1))
                            }
                        }
                    ) { Icon(Icons.Default.ArrowDownward, contentDescription = "Move ${tabLabel(key)} down", modifier = Modifier.size(18.dp)) }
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
                            contentDescription = if (protected) "Protected tab" else "Toggle ${tabLabel(key)} visibility",
                            tint = if (protected) VColor.TextSecondary else if (visible) VColor.AccentSolid else VColor.Danger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Text("Landing Tab on Unlock", style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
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
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                )
            }
        }

        Text("Home Quick Actions", style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            state.quickActionOrder.forEach { key ->
                val shown = key !in state.hiddenQuickActions
                FilterChip(
                    selected = shown,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.update {
                            val next = it.hiddenQuickActions.toMutableSet()
                            if (key in next) next.remove(key) else next.add(key)
                            it.copy(hiddenQuickActions = next)
                        }
                    },
                    label = { Text(quickActionLabel(key)) },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FolderPrivacyAndGridCard(folders: List<String>) {
    val state by VaultCustomizationStore.state.collectAsState()
    val sortedFolders = (listOf("Default") + folders).distinct().sorted()
    val modeOptions = listOf(null to "Default", "SHOW" to "Show", "BLUR" to "Blur", "HIDE" to "Hide")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("folder_privacy_customization"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(color = VColor.Outline, thickness = 1.dp)
        Text(
            text = "Gallery Grid Override & Captions",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = VColor.AccentSolid
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0 to "Auto", 2 to "2 cols", 3 to "3 cols", 4 to "4 cols").forEach { (cols, label) ->
                FilterChip(
                    selected = state.galleryGridColumns == cols,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.update { it.copy(galleryGridColumns = cols) }
                    },
                    label = { Text(label) },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Allow Grid Captions", style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
            Switch(
                checked = state.showGridCaptions,
                onCheckedChange = { checked ->
                    VaultCustomizationStore.update { it.copy(showGridCaptions = checked) }
                }
            )
        }

        Text("Per-Folder Thumbnail Privacy", style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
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
