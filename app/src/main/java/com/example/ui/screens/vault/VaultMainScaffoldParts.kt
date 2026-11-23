package com.example.ui.screens.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DurationBucket
import com.example.data.model.SavedFilterViewEntity
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.pressable
import com.example.ui.util.Haptics
import com.example.viewmodel.VaultTab

@Composable
internal fun VaultNavigationRail(
    selectedTab: VaultTab,
    photoCount: Int,
    videoCount: Int,
    audioCount: Int,
    docsNotesCount: Int,
    isDecoyActive: Boolean,
    onSelectTab: (VaultTab) -> Unit,
    onOpenWallet: () -> Unit
) {
    NavigationRail(
        containerColor = VColor.Surface1,
        modifier = Modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .border(Dimens.Border, VColor.Outline)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        val railColors = NavigationRailItemDefaults.colors(
            selectedIconColor = VColor.AccentSolid,
            selectedTextColor = VColor.AccentSolid,
            indicatorColor = VColor.AccentSolid.copy(alpha = 0.16f),
            unselectedIconColor = VColor.TextSecondary,
            unselectedTextColor = VColor.TextSecondary
        )
        NavigationRailItem(
            selected = selectedTab == VaultTab.ALL,
            onClick = { Haptics.tick(); onSelectTab(VaultTab.ALL) },
            icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
            label = { Text("Home", fontSize = 11.sp) },
            colors = railColors,
            modifier = Modifier.testTag("tab_home")
        )
        NavigationRailItem(
            selected = selectedTab == VaultTab.PHOTOS,
            onClick = { Haptics.tick(); onSelectTab(VaultTab.PHOTOS) },
            icon = {
                BadgedBox(badge = { if (photoCount > 0) Badge(containerColor = VColor.AccentSolid, contentColor = Color.White) { Text("$photoCount") } }) {
                    Icon(Icons.Default.Image, contentDescription = "Photos")
                }
            },
            label = { Text("Photos", fontSize = 11.sp) },
            colors = railColors,
            modifier = Modifier.testTag("tab_photos")
        )
        NavigationRailItem(
            selected = selectedTab == VaultTab.VIDEOS,
            onClick = { Haptics.tick(); onSelectTab(VaultTab.VIDEOS) },
            icon = {
                BadgedBox(badge = { if (videoCount > 0) Badge(containerColor = VColor.AccentSolid, contentColor = Color.White) { Text("$videoCount") } }) {
                    Icon(Icons.Default.Movie, contentDescription = "Videos")
                }
            },
            label = { Text("Videos", fontSize = 11.sp) },
            colors = railColors,
            modifier = Modifier.testTag("tab_videos")
        )
        NavigationRailItem(
            selected = selectedTab == VaultTab.AUDIO,
            onClick = { Haptics.tick(); onSelectTab(VaultTab.AUDIO) },
            icon = {
                BadgedBox(badge = { if (audioCount > 0) Badge(containerColor = VColor.AccentSolid, contentColor = Color.White) { Text("$audioCount") } }) {
                    Icon(Icons.Default.Audiotrack, contentDescription = "Audio")
                }
            },
            label = { Text("Audio", fontSize = 11.sp) },
            colors = railColors,
            modifier = Modifier.testTag("tab_audio")
        )
        NavigationRailItem(
            selected = selectedTab == VaultTab.DOCS_NOTES,
            onClick = { Haptics.tick(); onSelectTab(VaultTab.DOCS_NOTES) },
            icon = {
                BadgedBox(badge = { if (docsNotesCount > 0) Badge(containerColor = VColor.AccentSolid, contentColor = Color.White) { Text("$docsNotesCount") } }) {
                    Icon(Icons.Default.Description, contentDescription = "Docs & Notes")
                }
            },
            label = { Text("Docs", fontSize = 11.sp) },
            colors = railColors,
            modifier = Modifier.testTag("tab_docs_notes")
        )
        NavigationRailItem(
            selected = selectedTab == VaultTab.ALBUMS,
            onClick = { Haptics.tick(); onSelectTab(VaultTab.ALBUMS) },
            icon = { Icon(Icons.Default.Folder, contentDescription = "Albums") },
            label = { Text("Albums", fontSize = 11.sp) },
            colors = railColors,
            modifier = Modifier.testTag("tab_albums")
        )
        if (!isDecoyActive) {
            NavigationRailItem(
                selected = false,
                onClick = { Haptics.tick(); onOpenWallet() },
                icon = { Icon(Icons.Default.Key, contentDescription = "Secret Wallet") },
                label = { Text("Wallet", fontSize = 11.sp) },
                colors = railColors,
                modifier = Modifier.testTag("nav_rail_wallet")
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        NavigationRailItem(
            selected = selectedTab == VaultTab.SETTINGS,
            onClick = { Haptics.tick(); onSelectTab(VaultTab.SETTINGS) },
            icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
            label = { Text("Settings", fontSize = 11.sp) },
            colors = railColors,
            modifier = Modifier.testTag("tab_settings")
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
internal fun VaultFloatingBottomBar(
    selectedTab: VaultTab,
    photoCount: Int,
    videoCount: Int,
    onSelectTab: (VaultTab) -> Unit
) {
    val navColors = NavigationBarItemDefaults.colors(
        selectedIconColor = VColor.AccentSolid,
        selectedTextColor = VColor.AccentSolid,
        indicatorColor = VColor.AccentSolid.copy(alpha = 0.16f),
        unselectedIconColor = VColor.TextSecondary,
        unselectedTextColor = VColor.TextSecondary
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp)
    ) {
        GlassPanel(radius = 28.dp, modifier = Modifier.fillMaxWidth()) {
            NavigationBar(
                containerColor = Color.Transparent,
                windowInsets = WindowInsets(0, 0, 0, 0),
                modifier = Modifier.heightIn(min = 64.dp)
            ) {
                NavigationBarItem(
                    selected = selectedTab == VaultTab.ALL,
                    onClick = { Haptics.tick(); onSelectTab(VaultTab.ALL) },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    colors = navColors,
                    modifier = Modifier.testTag("tab_home")
                )
                NavigationBarItem(
                    selected = selectedTab == VaultTab.PHOTOS,
                    onClick = { Haptics.tick(); onSelectTab(VaultTab.PHOTOS) },
                    icon = {
                        BadgedBox(badge = { if (photoCount > 0) Badge(containerColor = VColor.AccentSolid, contentColor = Color.White) { Text("$photoCount") } }) {
                            Icon(Icons.Default.Image, contentDescription = "Photos")
                        }
                    },
                    label = { Text("Photos", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    colors = navColors,
                    modifier = Modifier.testTag("tab_photos")
                )
                NavigationBarItem(
                    selected = selectedTab == VaultTab.VIDEOS,
                    onClick = { Haptics.tick(); onSelectTab(VaultTab.VIDEOS) },
                    icon = {
                        BadgedBox(badge = { if (videoCount > 0) Badge(containerColor = VColor.AccentSolid, contentColor = Color.White) { Text("$videoCount") } }) {
                            Icon(Icons.Default.Movie, contentDescription = "Videos")
                        }
                    },
                    label = { Text("Videos", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    colors = navColors,
                    modifier = Modifier.testTag("tab_videos")
                )
                NavigationBarItem(
                    selected = selectedTab == VaultTab.ALBUMS,
                    onClick = { Haptics.tick(); onSelectTab(VaultTab.ALBUMS) },
                    icon = { Icon(Icons.Default.Folder, contentDescription = "Albums") },
                    label = { Text("Albums", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    colors = navColors,
                    modifier = Modifier.testTag("tab_albums")
                )
                NavigationBarItem(
                    selected = selectedTab == VaultTab.SETTINGS,
                    onClick = { Haptics.tick(); onSelectTab(VaultTab.SETTINGS) },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    colors = navColors,
                    modifier = Modifier.testTag("tab_settings")
                )
            }
        }
    }
}

@Composable
internal fun MiniAudioBar(
    fileName: String,
    isPlaying: Boolean,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    onClose: () -> Unit
) {
    GlassPanel(
        radius = Dimens.radiusMiniPlayer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp)
            .pressable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(VColor.AccentSolid.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Audiotrack, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(fileName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Now Playing • Tap for full player", fontSize = 11.sp, color = VColor.TextSecondary)
            }
            IconButton(onClick = onTogglePlay) {
                Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Toggle Play", tint = VColor.AccentSolid)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Close Audio", tint = VColor.TextSecondary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
internal fun StorageOfflineBanner(onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Danger.copy(alpha = 0.15f)),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Danger.copy(alpha = 0.5f)))
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = VColor.Danger)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("SD card not available", color = VColor.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Insert the card and try again.", color = VColor.TextSecondary, fontSize = 12.sp)
            }
            TextButton(onClick = onRetry) {
                Text("Retry", color = VColor.AccentSolid, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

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
    onDeleteSavedView: (Long) -> Unit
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
                label = { Text(if (activeFilterCount > 0) "Filters • $activeFilterCount" else "Filters", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                colors = VaultThemeDefaults.filterChipColors(
                    containerColor = VColor.Surface1,
                    labelColor = VColor.TextPrimary,
                    iconColor = VColor.AccentSolid,
                    selectedContainerColor = VColor.AccentSolid,
                    selectedLabelColor = Color.White,
                    selectedIconColor = Color.White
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
                    label = { Text("Reset", fontSize = 12.sp, color = VColor.Danger, fontWeight = FontWeight.SemiBold) },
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
                label = { Text("Find", fontSize = 12.sp) },
                colors = VaultThemeDefaults.filterChipColors(
                    containerColor = VColor.Surface1,
                    selectedContainerColor = VColor.AccentSolid,
                    selectedLabelColor = Color.White,
                    selectedIconColor = Color.White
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
                label = { Text("Favorites", fontSize = 12.sp) },
                colors = VaultThemeDefaults.filterChipColors(
                    containerColor = VColor.Surface1,
                    selectedContainerColor = VColor.AccentSolid,
                    selectedLabelColor = Color.White,
                    selectedIconColor = Color.White
                ),
                border = FilterChipDefaults.filterChipBorder(enabled = true, selected = showFavoritesOnly, borderColor = VColor.Outline, selectedBorderColor = VColor.AccentSolid),
                modifier = Modifier.testTag("quick_favorites_chip")
            )
        }

        if (selectedTab == VaultTab.VIDEOS && selectedDurationBucket != DurationBucket.ALL) {
            item {
                FilterChip(
                    selected = true,
                    onClick = { Haptics.tick(); onClearDurationBucket() },
                    label = { Text(selectedDurationBucket.label, fontSize = 12.sp) },
                    trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Clear length filter", modifier = Modifier.size(14.dp)) },
                    colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface1, selectedContainerColor = VColor.AccentSolid, selectedLabelColor = Color.White, selectedIconColor = Color.White)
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
                    label = { Text("Slideshow", fontSize = 12.sp) },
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
                    colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface1, selectedContainerColor = VColor.AccentSolid, selectedLabelColor = Color.White, selectedIconColor = Color.White)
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
                        modifier = Modifier.size(28.dp).minimumInteractiveComponentSize().clickable { onDeleteSavedView(preset.id) }
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Delete preset ${preset.name}", tint = VColor.TextTertiary, modifier = Modifier.size(14.dp))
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
