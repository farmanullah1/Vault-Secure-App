package com.example.ui.screens.vault

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.ui.components.EmptyArtworkVaultState
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.formatFileSize

@Composable
fun TrashScreenContent(
    trashList: List<VaultMediaItem>,
    selectedItemIds: Set<Long>,
    isSelectionMode: Boolean,
    thumbnailGenerator: ThumbnailGenerator? = null,
    onToggleSelection: (Long) -> Unit,
    onRestoreItem: (VaultMediaItem) -> Unit,
    onDeleteItem: (VaultMediaItem) -> Unit,
    onEmptyTrashClick: () -> Unit,
    onRestoreAllClick: (() -> Unit)? = null,
    retentionDays: Int = 30,
    modifier: Modifier = Modifier
) {
    if (trashList.isEmpty()) {
        EmptyArtworkVaultState(
            title = androidx.compose.ui.res.stringResource(R.string.trash_empty_title),
            subtitle = androidx.compose.ui.res.stringResource(R.string.trash_empty_subtitle_fmt, retentionDays),
            artworkResId = R.drawable.img_empty_trash_minimal_1798557784731
        )
    } else {
        val totalRecoverableBytes = remember(trashList) { trashList.sumOf { it.fileSizeBytes } }
        var pendingPermanentDelete by remember { androidx.compose.runtime.mutableStateOf<VaultMediaItem?>(null) }
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Surface(
                color = VColor.Surface1,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.75.dp, VColor.Outline.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = null,
                                tint = VColor.Danger,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = androidx.compose.ui.res.stringResource(R.string.trash_header_summary_fmt, trashList.size, formatFileSize(totalRecoverableBytes)),
                                color = VColor.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = androidx.compose.ui.res.stringResource(R.string.trash_header_retention_fmt, retentionDays),
                            color = VColor.TextSecondary,
                            fontSize = 11.sp
                        )
                    }

                    if (!isSelectionMode) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (onRestoreAllClick != null) {
                                TextButton(
                                    onClick = onRestoreAllClick,
                                    colors = ButtonDefaults.textButtonColors(contentColor = VColor.AccentSolid),
                                    modifier = Modifier.testTag("trash_restore_all_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Restore,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(androidx.compose.ui.res.stringResource(R.string.trash_restore_all), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            TextButton(
                                onClick = onEmptyTrashClick,
                                colors = ButtonDefaults.textButtonColors(contentColor = VColor.Danger),
                                modifier = Modifier.testTag("trash_empty_bin_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteForever,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(androidx.compose.ui.res.stringResource(R.string.trash_empty_bin), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(trashList, key = { it.id }) { item ->
                    val isSelected = selectedItemIds.contains(item.id)
                    TrashListItem(
                        item = item,
                        retentionDays = retentionDays,
                        isSelected = isSelected,
                        isSelectionMode = isSelectionMode,
                        thumbnailGenerator = thumbnailGenerator,
                        onClick = {
                            if (isSelectionMode) {
                                onToggleSelection(item.id)
                            }
                        },
                        onLongClick = {
                            onToggleSelection(item.id)
                        },
                        onRestore = { onRestoreItem(item) },
                        onDeleteForever = {
                            if (com.example.security.VaultCustomizationStore.current.confirmTrashPermanentDelete) {
                                pendingPermanentDelete = item
                            } else {
                                onDeleteItem(item)
                            }
                        }
                    )
                }
            }
        }
        pendingPermanentDelete?.let { target ->
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { pendingPermanentDelete = null },
                title = {
                    Text(
                        androidx.compose.ui.res.stringResource(R.string.trash_confirm_delete_title),
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        androidx.compose.ui.res.stringResource(R.string.trash_confirm_delete_body_fmt, target.fileName),
                        color = VColor.TextSecondary
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingPermanentDelete = null
                            onDeleteItem(target)
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = VColor.Danger),
                        modifier = Modifier.testTag("trash_confirm_delete_btn")
                    ) {
                        Text(androidx.compose.ui.res.stringResource(R.string.trash_delete_forever_btn), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingPermanentDelete = null }) {
                        Text(androidx.compose.ui.res.stringResource(R.string.cancel), color = VColor.TextSecondary)
                    }
                },
                containerColor = VColor.Surface2
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrashListItem(
    item: VaultMediaItem,
    retentionDays: Int = 30,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    thumbnailGenerator: ThumbnailGenerator? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val context = LocalContext.current
    val safeRetention = retentionDays.coerceAtLeast(1)
    val elapsedDays = if (item.trashTimestamp > 0L) {
        (System.currentTimeMillis() - item.trashTimestamp) / (1000L * 60 * 60 * 24)
    } else {
        0L
    }
    val daysRemaining = maxOf(0L, safeRetention.toLong() - elapsedDays)
    val countdownFraction = (daysRemaining.toFloat() / safeRetention.toFloat()).coerceIn(0f, 1f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .border(
                width = if (isSelected) 2.dp else 0.dp,
                color = if (isSelected) VColor.AccentSolid else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("trash_item_${item.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline.copy(alpha = 0.55f)))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) VColor.AccentSolid else VColor.Surface3.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = com.example.ui.theme.onAccentSolid(), modifier = Modifier.size(15.dp))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
            }

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(VColor.Surface2),
                contentAlignment = Alignment.Center
            ) {
                when (item.mediaType) {
                    MediaType.PHOTO.name, MediaType.VIDEO.name -> {
                        if (thumbnailGenerator != null) {
                            ThumbnailImage(
                                item = item,
                                thumbnailGenerator = thumbnailGenerator,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(Uri.parse(item.uriString))
                                    .crossfade(true)
                                    .build(),
                                contentDescription = item.fileName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (item.mediaType == MediaType.VIDEO.name) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.35f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Movie,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    MediaType.AUDIO.name -> {
                        Icon(
                            imageVector = Icons.Default.Audiotrack,
                            contentDescription = null,
                            tint = VColor.AccentSolid,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = VColor.TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = VColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatFileSize(item.fileSizeBytes),
                        fontSize = 11.sp,
                        color = VColor.TextSecondary
                    )
                    Text(
                        text = " • ",
                        fontSize = 11.sp,
                        color = VColor.TextSecondary
                    )
                    Text(
                        text = if (daysRemaining <= 1) {
                            androidx.compose.ui.res.stringResource(R.string.trash_expires_today)
                        } else {
                            androidx.compose.ui.res.stringResource(R.string.trash_expires_in_fmt, daysRemaining.toInt())
                        },
                        fontSize = 11.sp,
                        color = if (daysRemaining <= 3) VColor.Danger else VColor.TextSecondary,
                        fontWeight = if (daysRemaining <= 3) FontWeight.Bold else FontWeight.Normal
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { countdownFraction },
                    color = if (daysRemaining <= 3) VColor.Danger else VColor.AccentSolid,
                    trackColor = VColor.Surface3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }

            if (!isSelectionMode) {
                IconButton(
                    onClick = onRestore,
                    modifier = Modifier.size(Dimens.Touch)
                ) {
                    Icon(
                        imageVector = Icons.Default.Restore,
                        contentDescription = androidx.compose.ui.res.stringResource(R.string.trash_cd_restore),
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onDeleteForever,
                    modifier = Modifier.size(Dimens.Touch)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = androidx.compose.ui.res.stringResource(R.string.trash_cd_delete_forever),
                        tint = VColor.Danger,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
