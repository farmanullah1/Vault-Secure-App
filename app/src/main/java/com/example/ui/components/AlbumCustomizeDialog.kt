package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.Haptics

fun albumIconVector(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "lock" -> Icons.Default.Lock
    "favorite" -> Icons.Default.Favorite
    "work" -> Icons.Default.Work
    "travel" -> Icons.Default.Flight
    "scan" -> Icons.Default.DocumentScanner
    "receipt" -> Icons.AutoMirrored.Filled.ReceiptLong
    "wallet" -> Icons.Default.Key
    else -> Icons.Default.Folder
}

private val ALBUM_ICON_OPTIONS: List<Pair<String, Int>> = listOf(
    "folder" to R.string.album_icon_folder,
    "lock" to R.string.album_icon_secret,
    "favorite" to R.string.album_icon_favs,
    "work" to R.string.album_icon_work,
    "travel" to R.string.album_icon_travel,
    "scan" to R.string.album_icon_scans,
    "receipt" to R.string.album_icon_docs,
    "wallet" to R.string.album_icon_ids
)

private val ALBUM_ACCENT_OPTIONS: List<Long> = listOf(
    0xFF10B981L,
    0xFF6366F1L,
    0xFF3B82F6L,
    0xFFF59E0BL,
    0xFFEC4899L,
    0xFF06B6D4L
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlbumCustomizeDialog(
    folderName: String,
    existing: VaultAlbumEntity?,
    albumPhotos: List<VaultMediaItem> = emptyList(),
    thumbnailGenerator: ThumbnailGenerator? = null,
    onSave: (
        iconKey: String,
        accentHex: Long,
        isPinned: Boolean,
        description: String,
        isHiddenInMainGallery: Boolean,
        coverMediaUri: String?
    ) -> Unit,
    onManagePinLock: (() -> Unit)? = null,
    onRename: ((String) -> Unit)? = null,
    onDeleteAlbum: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var iconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: "folder") }
    var accentHex by remember(existing) { mutableLongStateOf(existing?.accentHex ?: 0xFF10B981L) }
    var isPinned by remember(existing) { mutableStateOf(existing?.isPinned ?: false) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var isHiddenInMainGallery by remember(existing) { mutableStateOf(existing?.isHiddenInMainGallery ?: false) }
    var coverMediaUri by remember(existing) { mutableStateOf(existing?.coverMediaUri) }
    var showRenameRow by remember { mutableStateOf(false) }
    var renameDraft by remember(folderName) { mutableStateOf(folderName.substringAfterLast('/')) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val isDefaultFolder = folderName.equals("Default", ignoreCase = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.album_customize_title_fmt, folderName.substringAfterLast('/')), color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 140) description = it },
                    label = { Text(stringResource(R.string.album_description_label)) },
                    maxLines = 2,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                    modifier = Modifier.fillMaxWidth().testTag("album_description_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.PushPin, contentDescription = null, tint = Color(accentHex), modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.album_pin_to_top), color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                    Switch(
                        checked = isPinned,
                        onCheckedChange = { isPinned = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(accentHex),
                            checkedBorderColor = Color(accentHex),
                            uncheckedThumbColor = VColor.TextSecondary,
                            uncheckedTrackColor = VColor.Surface3,
                            uncheckedBorderColor = VColor.OutlineStrong
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = VColor.Warning, modifier = Modifier.size(18.dp))
                        Column {
                            Text(stringResource(R.string.album_hide_main_gallery), color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(stringResource(R.string.album_hide_main_gallery_sub), color = VColor.TextSecondary, fontSize = 11.sp)
                        }
                    }
                    Switch(
                        checked = isHiddenInMainGallery,
                        onCheckedChange = { isHiddenInMainGallery = it },
                        modifier = Modifier.testTag("album_hidden_gallery_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = VColor.Warning,
                            checkedBorderColor = VColor.Warning,
                            uncheckedThumbColor = VColor.TextSecondary,
                            uncheckedTrackColor = VColor.Surface3,
                            uncheckedBorderColor = VColor.OutlineStrong
                        )
                    )
                }

                if (albumPhotos.isNotEmpty()) {
                    Text(stringResource(R.string.album_custom_cover_photo), style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "cover_auto") {
                            val selected = coverMediaUri.isNullOrBlank()
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VColor.Surface1)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) Color(accentHex) else VColor.Outline,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { Haptics.tick(); coverMediaUri = null }
                                    .testTag("album_cover_auto_option"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = stringResource(R.string.album_cover_auto_cd), tint = Color(accentHex), modifier = Modifier.size(16.dp))
                                    Text(stringResource(R.string.album_cover_auto), fontSize = 10.sp, color = VColor.TextSecondary)
                                }
                            }
                        }
                        items(albumPhotos.take(8), key = { it.id }) { photo ->
                            val selected = coverMediaUri == photo.uriString
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) Color(accentHex) else VColor.Outline,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { Haptics.tick(); coverMediaUri = photo.uriString }
                            ) {
                                ThumbnailImage(
                                    item = photo,
                                    thumbnailGenerator = thumbnailGenerator,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                if (onManagePinLock != null) {
                    val isLocked = existing?.isLocked == true
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { Haptics.tick(); onManagePinLock() }
                            .testTag("manage_album_pin_lock_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = if (isLocked) VColor.Danger else Color(accentHex), modifier = Modifier.size(18.dp))
                                Column {
                                    Text(stringResource(if (isLocked) R.string.album_pin_lock_active else R.string.album_pin_lock_add), color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(stringResource(if (isLocked) R.string.album_pin_lock_active_sub else R.string.album_pin_lock_add_sub), color = VColor.TextSecondary, fontSize = 11.sp)
                                }
                            }
                            Icon(Icons.Default.Edit, contentDescription = null, tint = VColor.TextTertiary, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Text(stringResource(R.string.album_accent_tint), style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ALBUM_ACCENT_OPTIONS.forEach { hex ->
                        val selected = accentHex == hex
                        Box(
                            modifier = Modifier
                                .size(Dimens.Touch)
                                .clip(CircleShape)
                                .clickable { Haptics.tick(); accentHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(if (selected) 2.5.dp else 0.dp, if (selected) VColor.TextPrimary else Color.Transparent, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) Icon(Icons.Default.Check, contentDescription = stringResource(R.string.album_selected_tint_cd), tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Text(stringResource(R.string.album_icon_label), style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ALBUM_ICON_OPTIONS.forEach { (key, labelRes) ->
                        val selected = iconKey == key
                        FilterChip(
                            selected = selected,
                            onClick = { Haptics.tick(); iconKey = key },
                            leadingIcon = { Icon(albumIconVector(key), contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(stringResource(labelRes), fontSize = 11.sp) },
                            colors = VaultThemeDefaults.filterChipColors(
                                containerColor = VColor.Surface1,
                                selectedContainerColor = Color(accentHex)
                            ),
                            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selected, borderColor = VColor.Outline, selectedBorderColor = Color(accentHex))
                        )
                    }
                }

                if (!isDefaultFolder && (onRename != null || onDeleteAlbum != null)) {
                    if (showRenameRow && onRename != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = renameDraft,
                                onValueChange = { renameDraft = it },
                                label = { Text(stringResource(R.string.album_new_folder_name)) },
                                singleLine = true,
                                colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    val clean = renameDraft.trim()
                                    if (clean.isNotEmpty()) onRename(clean)
                                }
                            ) { Text(stringResource(R.string.action_apply), color = VColor.AccentSolid, fontWeight = FontWeight.Bold) }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (onRename != null) {
                            OutlinedButton(
                                onClick = { showRenameRow = !showRenameRow },
                                border = BorderStroke(1.dp, VColor.Outline),
                                modifier = Modifier.weight(1f).testTag("album_rename_button")
                            ) {
                                Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.action_rename), fontSize = 12.sp)
                            }
                        }
                        if (onDeleteAlbum != null) {
                            OutlinedButton(
                                onClick = { showDeleteConfirm = true },
                                border = BorderStroke(1.dp, VColor.Danger.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f).testTag("album_delete_button")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = VColor.Danger, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.action_delete), fontSize = 12.sp, color = VColor.Danger)
                            }
                        }
                    }
                    if (showDeleteConfirm && onDeleteAlbum != null) {
                        Text(
                            text = stringResource(R.string.album_delete_warning),
                            color = VColor.TextSecondary,
                            fontSize = 11.sp
                        )
                        TextButton(onClick = onDeleteAlbum) {
                            Text(stringResource(R.string.album_confirm_delete), color = VColor.Danger, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                Haptics.tick()
                onSave(iconKey, accentHex, isPinned, description.trim(), isHiddenInMainGallery, coverMediaUri)
            }) {
                Text(stringResource(R.string.album_save_button), color = Color(accentHex), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = VColor.TextSecondary) }
        },
        containerColor = VColor.Surface2
    )
}
