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
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.example.security.AlbumViewStyle
import com.example.security.DefaultVaultSort
import com.example.security.HomeSectionKeys
import com.example.security.NavBarStyle
import com.example.security.ThumbnailAspectRatio
import com.example.security.VaultCustomizationStore
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics

private fun swapItem(list: List<String>, from: Int, to: Int): List<String> {
    if (from !in list.indices || to !in list.indices || from == to) return list
    val m = list.toMutableList()
    val v = m.removeAt(from)
    m.add(to, v)
    return m
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HomeAndVaultLayoutCustomizationCard() {
    val state by VaultCustomizationStore.state.collectAsState()
    val e = state.extras

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_vault_layout_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(color = VColor.Outline, thickness = 1.dp)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.DashboardCustomize, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(R.string.cust_home_layout_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = VColor.AccentSolid
            )
        }
        Text(
            text = stringResource(R.string.cust_home_layout_sub),
            style = MaterialTheme.typography.labelSmall,
            color = VColor.TextSecondary
        )

        e.homeSectionOrder.forEachIndexed { idx, key ->
            val visible = key !in e.hiddenHomeSections
            val label = homeSectionLabel(key)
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
                            VaultCustomizationStore.updateExtras {
                                it.copy(homeSectionOrder = swapItem(it.homeSectionOrder, idx, idx - 1))
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.ArrowUpward,
                            contentDescription = stringResource(R.string.cust_move_up_fmt, label),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        enabled = idx < e.homeSectionOrder.lastIndex,
                        onClick = {
                            Haptics.tick()
                            VaultCustomizationStore.updateExtras {
                                it.copy(homeSectionOrder = swapItem(it.homeSectionOrder, idx, idx + 1))
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.ArrowDownward,
                            contentDescription = stringResource(R.string.cust_move_down_fmt, label),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            Haptics.tick()
                            VaultCustomizationStore.updateExtras {
                                val next = it.hiddenHomeSections.toMutableSet()
                                if (key in next) next.remove(key) else next.add(key)
                                it.copy(hiddenHomeSections = next)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = stringResource(R.string.cust_toggle_vis_fmt, label),
                            tint = if (visible) VColor.AccentSolid else VColor.Danger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Bottom bar style
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.SpaceBar, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.cust_nav_style_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            NavBarStyle.entries.forEach { style ->
                val label = stringResource(
                    when (style) {
                        NavBarStyle.STANDARD_M3 -> R.string.cust_nav_standard
                        NavBarStyle.FLOATING_PILL -> R.string.cust_nav_floating
                        NavBarStyle.COMPACT_STRIP -> R.string.cust_nav_compact
                    }
                )
                FilterChip(
                    selected = e.navBarStyle == style,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.updateExtras { it.copy(navBarStyle = style) }
                    },
                    label = { Text(label) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("nav_style_${style.id}")
                )
            }
        }

        // Minimal & label switches
        CustomizationSwitchItem(
            title = stringResource(R.string.cust_show_nav_labels_title),
            subtitle = stringResource(R.string.cust_show_nav_labels_sub),
            checked = e.showBottomBarLabels,
            onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(showBottomBarLabels = on) } },
            icon = Icons.Default.Label,
            testTag = "show_nav_labels_switch"
        )
        CustomizationSwitchItem(
            title = stringResource(R.string.cust_show_media_badges_title),
            subtitle = stringResource(R.string.cust_show_media_badges_sub),
            checked = e.showMediaBadges,
            onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(showMediaBadges = on) } },
            testTag = "show_media_badges_switch"
        )
        CustomizationSwitchItem(
            title = stringResource(R.string.cust_show_file_ext_title),
            subtitle = stringResource(R.string.cust_show_file_ext_sub),
            checked = e.showFileExtensions,
            onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(showFileExtensions = on) } },
            testTag = "show_file_ext_switch"
        )
        CustomizationSwitchItem(
            title = stringResource(R.string.cust_compact_hero_title),
            subtitle = stringResource(R.string.cust_compact_hero_sub),
            checked = e.compactHomeHero,
            onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(compactHomeHero = on) } },
            icon = Icons.Default.ViewAgenda,
            testTag = "compact_hero_switch"
        )

        // Thumbnail aspect ratio
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.AspectRatio, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.cust_thumb_ratio_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ThumbnailAspectRatio.entries.forEach { ratio ->
                val label = stringResource(
                    when (ratio) {
                        ThumbnailAspectRatio.SQUARE_1_1 -> R.string.cust_ratio_square
                        ThumbnailAspectRatio.PORTRAIT_3_4 -> R.string.cust_ratio_portrait
                        ThumbnailAspectRatio.LANDSCAPE_4_3 -> R.string.cust_ratio_landscape
                    }
                )
                FilterChip(
                    selected = e.thumbnailAspectRatio == ratio,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.updateExtras { it.copy(thumbnailAspectRatio = ratio) }
                    },
                    label = { Text(label) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("thumb_ratio_${ratio.id}")
                )
            }
        }

        // Default vault sort
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Sort, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.cust_default_sort_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DefaultVaultSort.entries.forEach { sort ->
                val label = stringResource(
                    when (sort) {
                        DefaultVaultSort.NEWEST -> R.string.cust_sort_newest
                        DefaultVaultSort.OLDEST -> R.string.cust_sort_oldest
                        DefaultVaultSort.NAME_AZ -> R.string.cust_sort_name
                        DefaultVaultSort.LARGEST -> R.string.cust_sort_largest
                    }
                )
                FilterChip(
                    selected = e.defaultSortOrder == sort,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.updateExtras { it.copy(defaultSortOrder = sort) }
                    },
                    label = { Text(label) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("default_sort_${sort.id}")
                )
            }
        }

        // Default album view
        Text(stringResource(R.string.cust_default_album_view_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AlbumViewStyle.entries.forEach { style ->
                val label = stringResource(
                    if (style == AlbumViewStyle.GRID) R.string.cust_album_grid else R.string.cust_album_list
                )
                FilterChip(
                    selected = e.defaultAlbumView == style,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.updateExtras { it.copy(defaultAlbumView = style) }
                    },
                    label = { Text(label) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("album_view_${style.id}")
                )
            }
        }
    }
}

@Composable
private fun homeSectionLabel(key: String): String = when (key) {
    HomeSectionKeys.SUMMARY -> stringResource(R.string.cust_home_sec_summary)
    HomeSectionKeys.QUICK_ACTIONS -> stringResource(R.string.cust_home_sec_quick_actions)
    HomeSectionKeys.PRIVACY_SUITE -> stringResource(R.string.cust_home_sec_privacy_suite)
    HomeSectionKeys.CHECKLIST -> stringResource(R.string.cust_home_sec_checklist)
    HomeSectionKeys.RECENT_IMPORTS -> stringResource(R.string.cust_home_sec_recent)
    HomeSectionKeys.ACTIVITY_SNAPSHOT -> stringResource(R.string.cust_home_sec_activity)
    else -> key
}
