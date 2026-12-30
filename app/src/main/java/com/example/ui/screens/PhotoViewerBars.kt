package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.VaultMediaItem
import com.example.ui.components.TransientMessenger
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import java.util.Locale

@Composable
internal fun PhotoViewerTopBar(
    visible: Boolean,
    currentPage: Int,
    totalCount: Int,
    isZoomed: Boolean,
    zoomScale: Float,
    isFillScale: Boolean,
    mono: FontFamily,
    currentItem: VaultMediaItem?,
    onBack: () -> Unit,
    onToggleFillScale: () -> Unit,
    onMarkupPhoto: ((VaultMediaItem) -> Unit)?,
    onShowInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Black.copy(alpha = 0.68f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { Haptics.tick(); onBack() },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("photo_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                }
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (totalCount > 0) "${currentPage + 1} / $totalCount" else "",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = mono, fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold
                    )
                    if (isZoomed) {
                        Box(
                            modifier = Modifier.clip(CircleShape).background(VColor.AccentSolid.copy(alpha = 0.85f)).padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${String.format(Locale.US, "%.1f", zoomScale)}×",
                                color = onAccentSolid(), fontFamily = mono, fontSize = 11.sp, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        Haptics.tick()
                        onToggleFillScale()
                    },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("photo_fit_fill_button")
                ) {
                    Icon(
                        Icons.Default.AspectRatio,
                        contentDescription = stringResource(if (isFillScale) R.string.photo_fit_screen_cd else R.string.photo_fill_screen_cd),
                        tint = if (isFillScale) VColor.AccentB else Color.White
                    )
                }
                IconButton(
                    onClick = { Haptics.tick(); currentItem?.let { onMarkupPhoto?.invoke(it) } },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("photo_markup_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.photo_edit_redact_cd), tint = Color.White)
                }
                IconButton(
                    onClick = { Haptics.tick(); onShowInfo() },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("photo_info_button")
                ) {
                    Icon(Icons.Default.Info, contentDescription = stringResource(R.string.photo_info_cd), tint = Color.White)
                }
            }
        }
    }
}

@Composable
internal fun PhotoViewerBottomBar(
    visible: Boolean,
    currentItem: VaultMediaItem?,
    isSlideshow: Boolean,
    hasAlbumActions: Boolean,
    onRotate: () -> Unit,
    onSlideshowClick: () -> Unit,
    onOpenAlbumPicker: () -> Unit,
    onToggleFavorite: (VaultMediaItem) -> Unit,
    onRequestShare: () -> Unit,
    onRestoreFromTrash: ((VaultMediaItem) -> Unit)?,
    onDelete: (VaultMediaItem) -> Unit,
    onRestore: ((VaultMediaItem, Uri) -> Unit)?,
    messenger: TransientMessenger,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Color.Black.copy(alpha = 0.68f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { Haptics.tick(); onRotate() },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = stringResource(R.string.photo_rotate_cd), tint = Color.White)
                }
                IconButton(
                    onClick = { Haptics.tick(); onSlideshowClick() },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Slideshow, contentDescription = stringResource(R.string.photo_slideshow_cd), tint = if (isSlideshow) VColor.AccentB else Color.White)
                }
                if (hasAlbumActions) {
                    IconButton(
                        onClick = { Haptics.tick(); if (currentItem != null) onOpenAlbumPicker() },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("photo_album_button")
                    ) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = stringResource(R.string.photo_move_or_link_album), tint = Color.White)
                    }
                }
                IconButton(
                    onClick = {
                        Haptics.tick()
                        currentItem?.let { item ->
                            onToggleFavorite(item)
                            messenger.show(context.getString(if (item.isFavorite) R.string.photo_fav_removed else R.string.photo_fav_added))
                        }
                    },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = if (currentItem?.isFavorite == true) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = stringResource(R.string.photo_favorite_cd),
                        tint = if (currentItem?.isFavorite == true) Color(0xFFFF5252) else Color.White
                    )
                }
                IconButton(
                    onClick = { Haptics.tick(); if (currentItem != null) onRequestShare() },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = stringResource(R.string.action_share), tint = Color.White)
                }
                if (currentItem?.isTrash == true && onRestoreFromTrash != null) {
                    IconButton(
                        onClick = {
                            Haptics.tick()
                            onRestoreFromTrash(currentItem)
                            messenger.show(context.getString(R.string.photo_restored_bin))
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("photo_restore_trash_button")
                    ) {
                        Icon(Icons.Default.RestoreFromTrash, contentDescription = stringResource(R.string.photo_restore_bin_cd), tint = VColor.AccentB)
                    }
                } else {
                    IconButton(
                        onClick = {
                            Haptics.heavy()
                            currentItem?.let { item ->
                                onDelete(item)
                                messenger.show(context.getString(R.string.photo_moved_trash), context.getString(R.string.action_undo)) { onRestore?.invoke(item, Uri.parse(item.uriString)) }
                            }
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PhotoAlbumAssignDialog(
    availableFolders: List<String>,
    currentFolder: String,
    onMove: (String) -> Unit,
    onLink: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var folderInput by remember { mutableStateOf(currentFolder) }
    val presets = (listOf("Default", "Favorites", "Private") + availableFolders).distinct()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text(stringResource(R.string.photo_move_or_link_album), color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    stringResource(R.string.photo_album_move_link_desc),
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets, key = { it }) { folder ->
                        FilterChip(
                            selected = folderInput.equals(folder, ignoreCase = true),
                            onClick = { folderInput = folder },
                            label = { Text(folder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                }
                OutlinedTextField(
                    value = folderInput,
                    onValueChange = { folderInput = it },
                    label = { Text(stringResource(R.string.photo_album_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { if (folderInput.isNotBlank()) onLink(folderInput.trim()) },
                        enabled = folderInput.isNotBlank(),
                        modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch).testTag("photo_link_album_confirm")
                    ) {
                        Text(stringResource(R.string.photo_action_link), color = VColor.AccentB, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { if (folderInput.isNotBlank()) onMove(folderInput.trim()) },
                        enabled = folderInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                        modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch).testTag("photo_move_album_confirm")
                    ) {
                        Text(stringResource(R.string.photo_action_move), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(stringResource(R.string.action_cancel), color = VColor.TextSecondary)
            }
        }
    )
}
