package com.example.ui.screens.vault

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.LocalReduceBlur
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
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
    onOpenGallery: () -> Unit,
    onOpenWallet: () -> Unit
) {
    val reduceBlur = LocalReduceBlur.current
    val galleryCount = photoCount + videoCount
    val isGallerySelected = selectedTab == VaultTab.PHOTOS || selectedTab == VaultTab.VIDEOS
    NavigationRail(
        containerColor = if (reduceBlur) VColor.Surface1 else VColor.GlassFill,
        modifier = Modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .border(Dimens.Border, if (reduceBlur) VColor.Outline else VColor.GlassBorder)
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
            icon = { Icon(Icons.Default.Home, contentDescription = stringResource(R.string.nav_home)) },
            label = { Text(stringResource(R.string.nav_home), fontSize = 11.sp) },
            colors = railColors,
            modifier = Modifier.testTag("tab_home")
        )
        NavigationRailItem(
            selected = isGallerySelected,
            onClick = { Haptics.tick(); onOpenGallery() },
            icon = {
                BadgedBox(
                    badge = {
                        if (galleryCount > 0) {
                            Badge(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()) {
                                Text("$galleryCount", fontFamily = LocalMonoFontFamily.current)
                            }
                        }
                    }
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = stringResource(R.string.nav_gallery))
                }
            },
            label = { Text(stringResource(R.string.nav_gallery), fontSize = 11.sp) },
            colors = railColors,
            modifier = Modifier.testTag("tab_gallery")
        )
        NavigationRailItem(
            selected = selectedTab == VaultTab.FILES,
            onClick = { Haptics.tick(); onSelectTab(VaultTab.FILES) },
            icon = { Icon(Icons.Default.FolderOpen, contentDescription = stringResource(R.string.nav_files)) },
            label = { Text(stringResource(R.string.nav_files), fontSize = 11.sp) },
            colors = railColors,
            modifier = Modifier.testTag("tab_files")
        )
        NavigationRailItem(
            selected = selectedTab == VaultTab.ALBUMS,
            onClick = { Haptics.tick(); onSelectTab(VaultTab.ALBUMS) },
            icon = { Icon(Icons.Default.Folder, contentDescription = stringResource(R.string.nav_albums)) },
            label = { Text(stringResource(R.string.nav_albums), fontSize = 11.sp) },
            colors = railColors,
            modifier = Modifier.testTag("tab_albums")
        )
        NavigationRailItem(
            selected = selectedTab == VaultTab.AUDIO,
            onClick = { Haptics.tick(); onSelectTab(VaultTab.AUDIO) },
            icon = {
                BadgedBox(
                    badge = {
                        if (audioCount > 0) {
                            Badge(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()) {
                                Text("$audioCount", fontFamily = LocalMonoFontFamily.current)
                            }
                        }
                    }
                ) {
                    Icon(Icons.Default.Audiotrack, contentDescription = stringResource(R.string.nav_audio))
                }
            },
            label = { Text(stringResource(R.string.nav_audio), fontSize = 11.sp) },
            colors = railColors,
            modifier = Modifier.testTag("tab_audio")
        )
        NavigationRailItem(
            selected = selectedTab == VaultTab.DOCS_NOTES,
            onClick = { Haptics.tick(); onSelectTab(VaultTab.DOCS_NOTES) },
            icon = {
                BadgedBox(
                    badge = {
                        if (docsNotesCount > 0) {
                            Badge(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()) {
                                Text("$docsNotesCount", fontFamily = LocalMonoFontFamily.current)
                            }
                        }
                    }
                ) {
                    Icon(Icons.Default.Description, contentDescription = stringResource(R.string.nav_docs_notes))
                }
            },
            label = { Text(stringResource(R.string.nav_docs), fontSize = 11.sp) },
            colors = railColors,
            modifier = Modifier.testTag("tab_docs_notes")
        )
        if (!isDecoyActive) {
            NavigationRailItem(
                selected = false,
                onClick = { Haptics.tick(); onOpenWallet() },
                icon = { Icon(Icons.Default.Key, contentDescription = stringResource(R.string.secret_wallet_title)) },
                label = { Text(stringResource(R.string.nav_wallet), fontSize = 11.sp) },
                colors = railColors,
                modifier = Modifier.testTag("nav_rail_wallet")
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        NavigationRailItem(
            selected = selectedTab == VaultTab.SETTINGS,
            onClick = { Haptics.tick(); onSelectTab(VaultTab.SETTINGS) },
            icon = { Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.nav_settings)) },
            label = { Text(stringResource(R.string.nav_settings), fontSize = 11.sp) },
            colors = railColors,
            modifier = Modifier.testTag("tab_settings")
        )
        Spacer(modifier = Modifier.height(12.dp))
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
                Text(stringResource(R.string.vault_sd_unavailable_title), color = VColor.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(stringResource(R.string.vault_sd_unavailable_sub), color = VColor.TextSecondary, fontSize = 12.sp)
            }
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.retry), color = VColor.AccentSolid, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
