package com.example.ui.screens.vault

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DurationBucket
import com.example.data.model.SavedFilterViewEntity
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import com.example.viewmodel.VaultTab

@Composable
internal fun VaultFloatingBottomBar(
    selectedTab: VaultTab,
    photoCount: Int,
    videoCount: Int,
    onSelectTab: (VaultTab) -> Unit,
    onOpenGallery: () -> Unit
) {
    val customization = com.example.security.LocalVaultCustomization.current
    val navColors = NavigationBarItemDefaults.colors(
        selectedIconColor = VColor.AccentSolid,
        selectedTextColor = VColor.AccentSolid,
        indicatorColor = VColor.AccentSolid.copy(alpha = 0.16f),
        unselectedIconColor = VColor.TextSecondary,
        unselectedTextColor = VColor.TextSecondary
    )
    val galleryCount = photoCount + videoCount
    val visibleTabKeys = customization.bottomTabOrder.filter { key ->
        key in com.example.security.VaultCustomizationDefaults.PROTECTED_BOTTOM_TABS ||
            key !in customization.hiddenBottomTabs
    }

    val extras = customization.extras
    val showLabels = extras.showBottomBarLabels
    val barContent: @Composable () -> Unit = {
        NavigationBar(
            containerColor = Color.Transparent,
            windowInsets = WindowInsets(0, 0, 0, 0),
            modifier = Modifier.heightIn(min = if (extras.navBarStyle == com.example.security.NavBarStyle.COMPACT_STRIP) 52.dp else 64.dp)
        ) {
            val tabAppearance = customization.wave2.tabs
            visibleTabKeys.forEach { key ->
                val (labelRes, icon, defaultTag, isSelected, action) = when (key) {
                    "PHOTOS" -> VaultNavTabSpec(
                        R.string.nav_gallery, com.example.ui.screens.settings.resolveCustomTabIcon(key, tabAppearance.customIcons[key]), "tab_gallery",
                        selectedTab == VaultTab.PHOTOS || selectedTab == VaultTab.VIDEOS, onOpenGallery
                    )
                    "FILES" -> VaultNavTabSpec(
                        R.string.nav_files, com.example.ui.screens.settings.resolveCustomTabIcon(key, tabAppearance.customIcons[key]), "tab_files",
                        selectedTab == VaultTab.FILES
                    ) { onSelectTab(VaultTab.FILES) }
                    "ALBUMS" -> VaultNavTabSpec(
                        R.string.nav_albums, com.example.ui.screens.settings.resolveCustomTabIcon(key, tabAppearance.customIcons[key]), "tab_albums",
                        selectedTab == VaultTab.ALBUMS
                    ) { onSelectTab(VaultTab.ALBUMS) }
                    "SETTINGS" -> VaultNavTabSpec(
                        R.string.nav_settings, com.example.ui.screens.settings.resolveCustomTabIcon(key, tabAppearance.customIcons[key]), "tab_settings",
                        selectedTab == VaultTab.SETTINGS
                    ) { onSelectTab(VaultTab.SETTINGS) }
                    else -> VaultNavTabSpec(
                        R.string.nav_home, com.example.ui.screens.settings.resolveCustomTabIcon(key, tabAppearance.customIcons[key]), "tab_home",
                        selectedTab == VaultTab.ALL
                    ) { onSelectTab(VaultTab.ALL) }
                }
                val displayLabel = tabAppearance.customLabels[key] ?: stringResource(labelRes)
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { Haptics.tick(); action() },
                    alwaysShowLabel = showLabels,
                    icon = {
                        if (key == "PHOTOS" && galleryCount > 0 && tabAppearance.navBadgeStyle != com.example.security.NavBadgeStyle.NONE) {
                            BadgedBox(badge = {
                                if (tabAppearance.navBadgeStyle == com.example.security.NavBadgeStyle.DOT) {
                                    Badge(containerColor = VColor.AccentSolid)
                                } else {
                                    Badge(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()) {
                                        Text("$galleryCount", fontFamily = LocalMonoFontFamily.current)
                                    }
                                }
                            }) { Icon(icon, contentDescription = displayLabel) }
                        } else {
                            Icon(icon, contentDescription = displayLabel)
                        }
                    },
                    label = if (showLabels) {
                        {
                            Text(
                                displayLabel,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else null,
                    colors = navColors,
                    modifier = Modifier.testTag(defaultTag)
                )
            }
        }
    }

    when (extras.navBarStyle) {
        com.example.security.NavBarStyle.STANDARD_M3 -> {
            androidx.compose.material3.Surface(
                color = VColor.Surface1,
                border = androidx.compose.foundation.BorderStroke(0.5.dp, VColor.Outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .testTag("vault_floating_bottom_bar")
            ) {
                barContent()
            }
        }
        com.example.security.NavBarStyle.COMPACT_STRIP -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp)
                    .testTag("vault_floating_bottom_bar")
            ) {
                GlassPanel(radius = 20.dp, modifier = Modifier.fillMaxWidth()) { barContent() }
            }
        }
        com.example.security.NavBarStyle.FLOATING_PILL -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp)
                    .testTag("vault_floating_bottom_bar")
            ) {
                GlassPanel(radius = 28.dp, modifier = Modifier.fillMaxWidth()) { barContent() }
            }
        }
    }
}

private data class VaultNavTabSpec(
    val labelRes: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tag: String,
    val selected: Boolean,
    val onClick: () -> Unit
)


@Composable
internal fun CompactFilterBar(
    selectedTab: VaultTab,
    activeFilterCount: Int,
    showSearch: Boolean,
    showFavoritesOnly: Boolean,
    selectedDurationBucket: DurationBucket,
    selectedFolder: String?,
    savedFilterViews: List<SavedFilterViewEntity>,
    hasPhotos: Boolean,
    onOpenFilterSheet: () -> Unit,
    onResetFilters: () -> Unit,
    onToggleSearch: () -> Unit,
    onToggleFavorites: () -> Unit,
    onClearDurationBucket: () -> Unit,
    onStartSlideshow: () -> Unit,
    onClearFolder: () -> Unit,
    onApplySavedView: (SavedFilterViewEntity) -> Unit,
    onDeleteSavedView: (Long) -> Unit,
    currentSort: com.example.viewmodel.SortOption = com.example.viewmodel.SortOption.DATE_DESC,
    onSelectSort: ((com.example.viewmodel.SortOption) -> Unit)? = null
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("compact_filter_bar"),
        contentPadding = PaddingValues(horizontal = Dimens.EdgeMargin),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item {
            FilterChip(
                selected = activeFilterCount > 0,
                onClick = { Haptics.tick(); onOpenFilterSheet() },
                leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = {
                    Text(
                        if (activeFilterCount > 0) stringResource(R.string.filter_btn_count_fmt, activeFilterCount)
                        else stringResource(R.string.filter_btn_label),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                colors = VaultThemeDefaults.filterChipColors(
                    containerColor = VColor.Surface1,
                    labelColor = VColor.TextPrimary,
                    iconColor = VColor.AccentSolid,
                    selectedContainerColor = VColor.AccentSolid
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = activeFilterCount > 0,
                    borderColor = VColor.Outline,
                    selectedBorderColor = VColor.AccentSolid
                ),
                modifier = Modifier.testTag("unified_filter_button")
            )
        }

        if (activeFilterCount > 0) {
            item {
                FilterChip(
                    selected = false,
                    onClick = { Haptics.tick(); onResetFilters() },
                    leadingIcon = { Icon(Icons.Default.RestartAlt, contentDescription = null, tint = VColor.Danger, modifier = Modifier.size(16.dp)) },
                    label = { Text(stringResource(R.string.filter_reset), fontSize = 12.sp, color = VColor.Danger, fontWeight = FontWeight.SemiBold) },
                    colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface1, labelColor = VColor.Danger, iconColor = VColor.Danger),
                    border = FilterChipDefaults.filterChipBorder(enabled = true, selected = false, borderColor = VColor.Danger.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("reset_filters_button")
                )
            }
        }

        item {
            FilterChip(
                selected = showSearch,
                onClick = { Haptics.tick(); onToggleSearch() },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(15.dp)) },
                label = { Text(stringResource(R.string.filter_find), fontSize = 12.sp) },
                colors = VaultThemeDefaults.filterChipColors(
                    containerColor = VColor.Surface1,
                    selectedContainerColor = VColor.AccentSolid
                ),
                border = FilterChipDefaults.filterChipBorder(enabled = true, selected = showSearch, borderColor = VColor.Outline, selectedBorderColor = VColor.AccentSolid),
                modifier = Modifier.testTag("quick_tab_find_chip")
            )
        }

        item {
            FilterChip(
                selected = showFavoritesOnly,
                onClick = { Haptics.tick(); onToggleFavorites() },
                leadingIcon = { Icon(if (showFavoritesOnly) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = null, modifier = Modifier.size(15.dp)) },
                label = { Text(stringResource(R.string.filter_favorites), fontSize = 12.sp) },
                colors = VaultThemeDefaults.filterChipColors(
                    containerColor = VColor.Surface1,
                    selectedContainerColor = VColor.AccentSolid
                ),
                border = FilterChipDefaults.filterChipBorder(enabled = true, selected = showFavoritesOnly, borderColor = VColor.Outline, selectedBorderColor = VColor.AccentSolid),
                modifier = Modifier.testTag("quick_favorites_chip")
            )
        }

        if (onSelectSort != null) {
            val quickSorts = listOf(
                com.example.viewmodel.SortOption.DATE_DESC to R.string.sort_chip_recent,
                com.example.viewmodel.SortOption.SIZE_DESC to R.string.sort_chip_largest,
                com.example.viewmodel.SortOption.NAME_ASC to R.string.sort_chip_name
            )
            items(quickSorts, key = { "qsort_${it.first.name}" }) { (opt, labelRes) ->
                val isSelected = currentSort == opt
                FilterChip(
                    selected = isSelected,
                    onClick = { Haptics.tick(); onSelectSort(opt) },
                    label = { Text(stringResource(labelRes), fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal) },
                    colors = VaultThemeDefaults.filterChipColors(
                        containerColor = VColor.Surface1,
                        selectedContainerColor = VColor.AccentSolid
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = VColor.Outline,
                        selectedBorderColor = VColor.AccentSolid
                    ),
                    modifier = Modifier.testTag("quick_sort_${opt.name.lowercase()}")
                )
            }
        }

        if (selectedTab == VaultTab.VIDEOS && selectedDurationBucket != DurationBucket.ALL) {
            item {
                FilterChip(
                    selected = true,
                    onClick = { Haptics.tick(); onClearDurationBucket() },
                    label = { Text(selectedDurationBucket.label, fontSize = 12.sp) },
                    trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Clear length filter", modifier = Modifier.size(14.dp)) },
                    colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface1, selectedContainerColor = VColor.AccentSolid)
                )
            }
        }

        if (selectedTab == VaultTab.PHOTOS) {
            item {
                FilterChip(
                    selected = false,
                    enabled = hasPhotos,
                    onClick = { Haptics.tick(); onStartSlideshow() },
                    leadingIcon = { Icon(Icons.Default.Slideshow, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(stringResource(R.string.filter_slideshow), fontSize = 12.sp) },
                    colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface1, labelColor = VColor.TextSecondary, iconColor = VColor.AccentSolid),
                    border = FilterChipDefaults.filterChipBorder(enabled = true, selected = false, borderColor = VColor.Outline)
                )
            }
        }

        if (selectedFolder != null) {
            item {
                FilterChip(
                    selected = true,
                    onClick = onClearFolder,
                    leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Clear album", modifier = Modifier.size(14.dp)) },
                    label = { Text(selectedFolder, fontSize = 12.sp) },
                    colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface1, selectedContainerColor = VColor.AccentSolid)
                )
            }
        }

        items(savedFilterViews, key = { "saved_view_${it.id}" }) { preset ->
            FilterChip(
                selected = false,
                onClick = { Haptics.tick(); onApplySavedView(preset) },
                trailingIcon = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.minimumInteractiveComponentSize().size(28.dp).clickable { onDeleteSavedView(preset.id) }
                    ) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_delete_preset_fmt, preset.name), tint = VColor.TextTertiary, modifier = Modifier.size(14.dp))
                    }
                },
                label = { Text(preset.name, fontSize = 12.sp) },
                colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2, labelColor = VColor.TextPrimary),
                border = FilterChipDefaults.filterChipBorder(enabled = true, selected = false, borderColor = VColor.Outline),
                modifier = Modifier.testTag("saved_filter_chip_${preset.id}")
            )
        }
    }
}
