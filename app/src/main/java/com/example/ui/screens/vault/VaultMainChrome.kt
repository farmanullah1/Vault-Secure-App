package com.example.ui.screens.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.LocalReduceBlur
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import com.example.ui.util.formatFileSize
import com.example.viewmodel.VaultTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VaultMainTopBar(
    selectedTab: VaultTab,
    isSelectionMode: Boolean,
    selectedCount: Int,
    selectedBytes: Long = 0L,
    hasSelectedPhotos: Boolean,
    showSearch: Boolean,
    searchQuery: String,
    isIncognito: Boolean,
    hasAlertDot: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onSelectTab: (VaultTab) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onRestoreSelected: () -> Unit,
    onOpenPurgeBatch: () -> Unit,
    onEmptyTrash: () -> Unit,
    onScrubSelectedExif: () -> Unit,
    onOpenBatchTags: () -> Unit,
    onOpenBatchDelete: () -> Unit,
    onOpenBatchRename: () -> Unit,
    onOpenMoveToFolder: () -> Unit,
    onBatchFavorite: () -> Unit,
    onOpenGlobalSearch: () -> Unit,
    onOpenToolsDrawer: () -> Unit,
    onOpenQuickTheme: () -> Unit,
    onLockVault: () -> Unit
) {
    var showSelectionMoreMenu by remember { mutableStateOf(false) }
    var showInPlaceCustomize by remember { mutableStateOf(false) }
    val wave2 = com.example.security.LocalVaultCustomization.current.wave2
    val customTabLabel = when (selectedTab) {
        VaultTab.PHOTOS, VaultTab.VIDEOS -> wave2.tabs.customLabels["PHOTOS"]
        VaultTab.FILES -> wave2.tabs.customLabels["FILES"]
        VaultTab.ALBUMS -> wave2.tabs.customLabels["ALBUMS"]
        VaultTab.SETTINGS -> wave2.tabs.customLabels["SETTINGS"]
        VaultTab.ALL -> wave2.tabs.customLabels["ALL"]
        else -> null
    }

    val reduceBlur = LocalReduceBlur.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (reduceBlur) VColor.Surface1 else VColor.GlassFill)
    ) {
        TopAppBar(
            navigationIcon = {
                if (!isSelectionMode && (selectedTab == VaultTab.AUDIO || selectedTab == VaultTab.DOCS_NOTES || selectedTab == VaultTab.TRASH)) {
                    IconButton(
                        onClick = { onSelectTab(VaultTab.ALL) },
                        modifier = Modifier.size(Dimens.Touch).testTag("secondary_tab_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back_to_home), tint = VColor.TextPrimary)
                    }
                }
            },
            title = {
                when {
                    selectedTab == VaultTab.TRASH -> Text(
                        text = if (isSelectionMode) {
                            stringResource(R.string.top_bar_selected_fmt, selectedCount, formatFileSize(selectedBytes))
                        } else {
                            stringResource(R.string.nav_trash)
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = VColor.Danger,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    isSelectionMode -> Text(
                        text = stringResource(R.string.top_bar_selected_fmt, selectedCount, formatFileSize(selectedBytes)),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    showSearch -> OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text(stringResource(R.string.top_bar_filter_tab_hint)) },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = onCloseSearch, modifier = Modifier.size(Dimens.Touch)) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_close_tab_filter), tint = VColor.TextSecondary)
                            }
                        },
                        colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                        modifier = Modifier.fillMaxWidth().testTag("search_input")
                    )
                    else -> {
                        val headerTitle = when (selectedTab) {
                            VaultTab.PHOTOS, VaultTab.VIDEOS -> stringResource(R.string.nav_gallery)
                            VaultTab.FILES -> stringResource(R.string.nav_files)
                            VaultTab.ALBUMS -> stringResource(R.string.nav_albums)
                            VaultTab.SETTINGS -> stringResource(R.string.nav_settings)
                            VaultTab.AUDIO -> stringResource(R.string.top_bar_audio_voice)
                            VaultTab.DOCS_NOTES -> stringResource(R.string.top_bar_docs_notes)
                            else -> stringResource(R.string.vault_title)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = when (selectedTab) {
                                    VaultTab.PHOTOS, VaultTab.VIDEOS -> Icons.Default.PhotoLibrary
                                    VaultTab.FILES -> Icons.Default.FolderOpen
                                    VaultTab.ALBUMS -> Icons.Default.Folder
                                    VaultTab.SETTINGS -> Icons.Default.Settings
                                    VaultTab.AUDIO -> Icons.Default.Audiotrack
                                    VaultTab.DOCS_NOTES -> Icons.Default.Description
                                    else -> Icons.Default.Lock
                                },
                                contentDescription = null,
                                tint = VColor.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = customTabLabel ?: headerTitle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = VColor.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .let { mod ->
                                        val dt = wave2.disguise.doubleTapTopBarAction
                                        if (dt == com.example.security.GestureAction.NONE) mod
                                        else mod.pointerInput(dt) {
                                            detectTapGestures(
                                                onDoubleTap = {
                                                    Haptics.tick()
                                                    when (dt) {
                                                        com.example.security.GestureAction.OPEN_SEARCH -> onOpenGlobalSearch()
                                                        com.example.security.GestureAction.LOCK_COVER,
                                                        com.example.security.GestureAction.PAUSE_AND_LOCK,
                                                        com.example.security.GestureAction.OPEN_DECOY -> onLockVault()
                                                        com.example.security.GestureAction.NONE -> Unit
                                                    }
                                                }
                                            )
                                        }
                                    }
                            )
                            if (isIncognito) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(Dimens.RadiusChip))
                                        .background(VColor.GlassFill)
                                        .border(1.dp, VColor.GlassBorder, RoundedCornerShape(Dimens.RadiusChip))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .testTag("incognito_chip")
                                ) {
                                    Text(stringResource(R.string.top_bar_incognito), color = VColor.AccentA, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            },
        actions = {
            when {
                selectedTab == VaultTab.TRASH && isSelectionMode -> {
                    IconButton(onClick = onSelectAll, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.SelectAll, contentDescription = stringResource(R.string.action_select_all), tint = VColor.TextPrimary)
                    }
                    IconButton(onClick = onRestoreSelected, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.Restore, contentDescription = stringResource(R.string.trash_restore_selected_cd), tint = VColor.AccentSolid)
                    }
                    IconButton(onClick = onOpenPurgeBatch, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.DeleteForever, contentDescription = stringResource(R.string.trash_delete_forever_cd), tint = VColor.Danger)
                    }
                    IconButton(onClick = onClearSelection, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.selection_close_cd), tint = VColor.TextPrimary)
                    }
                }
                selectedTab == VaultTab.TRASH -> {
                    IconButton(onClick = onEmptyTrash, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.DeleteForever, contentDescription = stringResource(R.string.trash_empty_cd), tint = VColor.Danger)
                    }
                    IconButton(onClick = { onSelectTab(VaultTab.PHOTOS) }, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.trash_exit_cd), tint = VColor.TextPrimary)
                    }
                }
                isSelectionMode -> {
                    if (hasSelectedPhotos) {
                        IconButton(
                            onClick = onScrubSelectedExif,
                            modifier = Modifier.size(Dimens.Touch).testTag("batch_exif_scrub_button")
                        ) {
                            Icon(Icons.Default.LocationOff, contentDescription = stringResource(R.string.selection_strip_exif_cd), tint = VColor.AccentSolid)
                        }
                    }
                    IconButton(
                        onClick = onOpenBatchTags,
                        modifier = Modifier.size(Dimens.Touch).testTag("batch_tags_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Label, contentDescription = stringResource(R.string.selection_edit_tags_cd), tint = VColor.AccentSolid)
                    }
                    IconButton(onClick = onOpenBatchDelete, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.selection_delete_selected_cd), tint = VColor.Danger)
                    }
                    Box {
                        IconButton(onClick = { showSelectionMoreMenu = true }, modifier = Modifier.size(Dimens.Touch)) {
                            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.selection_more_actions_cd), tint = VColor.TextPrimary)
                        }
                        DropdownMenu(
                            expanded = showSelectionMoreMenu,
                            onDismissRequest = { showSelectionMoreMenu = false },
                            modifier = Modifier.background(VColor.Surface1)
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_select_all), color = VColor.TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.SelectAll, contentDescription = null, tint = VColor.TextPrimary) },
                                onClick = { showSelectionMoreMenu = false; onSelectAll() }
                            )
                            if (hasSelectedPhotos) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.selection_strip_exif_location), color = VColor.TextPrimary) },
                                    leadingIcon = { Icon(Icons.Default.LocationOff, contentDescription = null, tint = VColor.AccentSolid) },
                                    onClick = { showSelectionMoreMenu = false; onScrubSelectedExif() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.selection_batch_rename), color = VColor.TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null, tint = VColor.AccentSolid) },
                                onClick = { showSelectionMoreMenu = false; onOpenBatchRename() }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.selection_move_to_album), color = VColor.TextPrimary) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null, tint = VColor.AccentSolid) },
                                onClick = { showSelectionMoreMenu = false; onOpenMoveToFolder() }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.selection_add_to_favorites), color = VColor.TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, tint = VColor.Danger) },
                                onClick = { showSelectionMoreMenu = false; onBatchFavorite() }
                            )
                        }
                    }
                    IconButton(onClick = onClearSelection, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.selection_close_cd), tint = VColor.TextPrimary)
                    }
                }
                else -> {
                    IconButton(
                        onClick = { Haptics.tick(); onOpenGlobalSearch() },
                        modifier = Modifier.size(Dimens.Touch).testTag("global_search_button")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = stringResource(R.string.cd_global_search), tint = VColor.TextPrimary)
                    }
                    IconButton(
                        onClick = { Haptics.tick(); onOpenToolsDrawer() },
                        modifier = Modifier.size(Dimens.Touch).testTag("tools_drawer_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (hasAlertDot) {
                                    Badge(
                                        containerColor = VColor.Warning,
                                        modifier = Modifier.size(8.dp).testTag("tools_alert_dot")
                                    )
                                }
                            }
                        ) {
                            Icon(Icons.Default.Apps, contentDescription = stringResource(R.string.cd_privacy_tools), tint = VColor.TextPrimary)
                        }
                    }
                    if (wave2.tabs.showTopCustomizeButton && selectedTab != VaultTab.SETTINGS) {
                        IconButton(
                            onClick = { Haptics.tick(); showInPlaceCustomize = true },
                            modifier = Modifier.size(Dimens.Touch).testTag("top_customize_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = stringResource(R.string.w2_inplace_title),
                                tint = VColor.AccentSolid
                            )
                        }
                    } else {
                        IconButton(
                            onClick = { Haptics.tick(); onOpenQuickTheme() },
                            modifier = Modifier.size(Dimens.Touch).testTag("quick_theme_toggle_button")
                        ) {
                            Icon(Icons.Default.Palette, contentDescription = stringResource(R.string.cd_quick_appearance), tint = VColor.TextSecondary)
                        }
                    }
                    IconButton(
                        onClick = onLockVault,
                        modifier = Modifier.size(Dimens.Touch).testTag("lock_vault_button")
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = stringResource(R.string.cd_lock_vault), tint = VColor.Danger.copy(alpha = 0.85f))
                    }
                }
            }
        },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                titleContentColor = VColor.TextPrimary,
                actionIconContentColor = VColor.TextPrimary,
                navigationIconContentColor = VColor.TextPrimary
            )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(if (reduceBlur) VColor.Outline.copy(alpha = 0.45f) else VColor.GlassBorder.copy(alpha = 0.55f))
        )
    }
    if (showInPlaceCustomize) {
        com.example.ui.screens.settings.InPlaceCustomizeSheet(
            activeTab = selectedTab,
            onDismiss = { showInPlaceCustomize = false },
            onOpenFullSettings = { onSelectTab(VaultTab.SETTINGS) }
        )
    }
}
