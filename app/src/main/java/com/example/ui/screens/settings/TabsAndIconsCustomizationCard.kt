package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.NavBadgeStyle
import com.example.security.TabAppearanceConfig
import com.example.security.VaultCustomizationDefaults
import com.example.security.VaultCustomizationStore
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults

fun resolveCustomTabIcon(tabKey: String, iconName: String?): ImageVector = when (iconName) {
    "home" -> Icons.Default.Home
    "dashboard" -> Icons.Default.Dashboard
    "shield" -> Icons.Default.Shield
    "gallery" -> Icons.Default.PhotoLibrary
    "collections" -> Icons.Default.Collections
    "folder_open" -> Icons.Default.FolderOpen
    "folder" -> Icons.Default.Folder
    "star" -> Icons.Default.Star
    "lock" -> Icons.Default.Lock
    "settings" -> Icons.Default.Settings
    "tune" -> Icons.Default.Tune
    else -> when (tabKey) {
        "PHOTOS" -> Icons.Default.PhotoLibrary
        "FILES" -> Icons.Default.FolderOpen
        "ALBUMS" -> Icons.Default.Folder
        "SETTINGS" -> Icons.Default.Settings
        else -> Icons.Default.Home
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TabsAndIconsCustomizationCard() {
    val state by VaultCustomizationStore.state.collectAsState()
    val tabs = state.wave2.tabs
    var editingTabKey by remember { mutableStateOf<String?>(null) }

    SettingsGroupCard(
        title = stringResource(R.string.w2_tabs_icons_title),
        icon = Icons.Default.Tab
    ) {
        Text(
            text = stringResource(R.string.w2_tabs_icons_sub),
            style = MaterialTheme.typography.bodySmall,
            color = VColor.TextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))
        LiveBottomBarPreview(tabs = tabs)
        Spacer(modifier = Modifier.height(10.dp))

        VaultCustomizationDefaults.DEFAULT_BOTTOM_TABS.forEach { key ->
            val defaultLabel = tabDefaultLabel(key)
            val displayLabel = tabs.customLabels[key] ?: defaultLabel
            val iconVec = resolveCustomTabIcon(key, tabs.customIcons[key])
            Surface(
                color = VColor.Surface2,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(iconVec, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(displayLabel, style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                        if (tabs.customLabels.containsKey(key)) {
                            Text(
                                text = stringResource(R.string.w2_tab_default_fmt, defaultLabel),
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.TextTertiary
                            )
                        }
                    }
                    IconButton(
                        onClick = { editingTabKey = key },
                        modifier = Modifier.testTag("w2_edit_tab_${key.lowercase()}")
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = stringResource(R.string.w2_tab_edit_cd_fmt, defaultLabel),
                            tint = VColor.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.w2_nav_badge_title),
            style = MaterialTheme.typography.labelLarge,
            color = VColor.TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                NavBadgeStyle.COUNT to R.string.w2_badge_count,
                NavBadgeStyle.DOT to R.string.w2_badge_dot,
                NavBadgeStyle.NONE to R.string.w2_badge_none
            ).forEach { (style, resId) ->
                FilterChip(
                    selected = tabs.navBadgeStyle == style,
                    onClick = {
                        VaultCustomizationStore.updateWave2 { w ->
                            w.copy(tabs = w.tabs.copy(navBadgeStyle = style))
                        }
                    },
                    label = { Text(stringResource(resId)) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        CustomizationSwitchItem(
            title = stringResource(R.string.w2_top_customize_btn_title),
            subtitle = stringResource(R.string.w2_top_customize_btn_sub),
            checked = tabs.showTopCustomizeButton,
            onCheckedChange = { on ->
                VaultCustomizationStore.updateWave2 { w ->
                    w.copy(tabs = w.tabs.copy(showTopCustomizeButton = on))
                }
            },
            testTag = "w2_top_customize_switch"
        )
    }

    editingTabKey?.let { key ->
        val defaultLabel = tabDefaultLabel(key)
        var labelInput by remember(key) { mutableStateOf(tabs.customLabels[key] ?: "") }
        var iconPick by remember(key) { mutableStateOf(tabs.customIcons[key] ?: "") }
        AlertDialog(
            onDismissRequest = { editingTabKey = null },
            containerColor = VColor.Surface1,
            title = { Text(stringResource(R.string.w2_tab_dialog_title_fmt, defaultLabel), color = VColor.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = { labelInput = it.take(14) },
                        label = { Text(stringResource(R.string.w2_tab_custom_label_hint)) },
                        placeholder = { Text(defaultLabel) },
                        singleLine = true,
                        colors = VaultThemeDefaults.outlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("w2_tab_label_input")
                    )
                    Text(stringResource(R.string.w2_tab_pick_icon), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TabAppearanceConfig.ALLOWED_TAB_ICONS.forEach { iconKey ->
                            val selected = iconPick == iconKey
                            Surface(
                                color = if (selected) VColor.AccentSolid else VColor.Surface2,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) VColor.AccentSolid else VColor.Outline),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { iconPick = if (selected) "" else iconKey }
                            ) {
                                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = resolveCustomTabIcon(key, iconKey),
                                        contentDescription = iconKey,
                                        tint = if (selected) com.example.ui.theme.onAccentSolid() else VColor.TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTabKey = null }) { Text(stringResource(R.string.btn_cancel)) }
            },
            confirmButton = {
                TextButton(onClick = {
                    VaultCustomizationStore.updateWave2 { w ->
                        val nextLabels = w.tabs.customLabels.toMutableMap()
                        val clean = labelInput.trim().take(14)
                        if (clean.isEmpty()) nextLabels.remove(key) else nextLabels[key] = clean
                        val nextIcons = w.tabs.customIcons.toMutableMap()
                        if (iconPick.isBlank()) nextIcons.remove(key) else nextIcons[key] = iconPick
                        w.copy(tabs = w.tabs.copy(customLabels = nextLabels, customIcons = nextIcons))
                    }
                    editingTabKey = null
                }) { Text(stringResource(R.string.cust_preset_apply)) }
            }
        )
    }
}

@Composable
private fun tabDefaultLabel(key: String): String = when (key) {
    "PHOTOS" -> stringResource(R.string.nav_gallery)
    "FILES" -> stringResource(R.string.nav_files)
    "ALBUMS" -> stringResource(R.string.nav_albums)
    "SETTINGS" -> stringResource(R.string.nav_settings)
    else -> stringResource(R.string.nav_home)
}
