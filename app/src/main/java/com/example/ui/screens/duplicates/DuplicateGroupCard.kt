package com.example.ui.screens.duplicates

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.duplicate.DuplicateFinder
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.formatFileSize
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DuplicateGroupCard(
    group: DuplicateFinder.DuplicateGroup,
    keepItemId: Long,
    thumbnailGenerator: ThumbnailGenerator?,
    onSelectKeep: (Long) -> Unit,
    onKeepOldest: () -> Unit,
    onKeepNewest: () -> Unit,
    onTrashDuplicates: () -> Unit,
    onComparePhotos: ((com.example.data.model.VaultMediaItem, com.example.data.model.VaultMediaItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.US) }
    val duplicatesCount = (group.items.size - 1).coerceAtLeast(0)

    GlassPanel(
        modifier = modifier
            .fillMaxWidth()
            .border(Dimens.Border, VColor.Outline, RoundedCornerShape(Dimens.RadiusCard)),
        radius = Dimens.RadiusCard
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.duplicates_group_title_fmt, group.items.size),
                        color = VColor.TextPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.duplicates_group_sub_fmt, formatFileSize(group.sizeBytes), formatFileSize(group.potentialReclaimBytes)),
                        color = VColor.TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onKeepOldest,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, VColor.OutlineStrong),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    ) {
                        Text(androidx.compose.ui.res.stringResource(com.example.R.string.duplicates_keep_oldest), color = VColor.AccentSolid, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = onKeepNewest,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, VColor.OutlineStrong),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    ) {
                        Text(androidx.compose.ui.res.stringResource(com.example.R.string.duplicates_keep_newest), color = VColor.AccentSolid, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            group.items.forEachIndexed { itemIndex, item ->
                val isKeep = (item.id == keepItemId)
                val isOldest = (itemIndex == 0)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isKeep) VColor.Surface2 else Color.Transparent)
                        .clickable { onSelectKeep(item.id) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isKeep,
                        onClick = { onSelectKeep(item.id) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = VColor.AccentSolid,
                            unselectedColor = VColor.OutlineStrong
                        ),
                        modifier = Modifier.size(Dimens.Touch)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(VColor.Surface3)
                    ) {
                        ThumbnailImage(
                            item = item,
                            thumbnailGenerator = thumbnailGenerator,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.fileName,
                                color = VColor.TextPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isKeep) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            if (isKeep) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(VColor.AccentSolid.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = androidx.compose.ui.res.stringResource(
                                            if (isOldest) com.example.R.string.duplicates_badge_keep_oldest
                                            else com.example.R.string.duplicates_badge_keep
                                        ),
                                        color = VColor.AccentSolid,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = dateFormat.format(Date(item.dateAdded)),
                                color = VColor.TextSecondary,
                                style = MaterialTheme.typography.labelSmall
                            )
                            if (item.sourceId.isNotBlank()) {
                                Text(
                                    text = " · ${item.sourceId}",
                                    color = VColor.TextSecondary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            if (item.folderName.isNotBlank() && item.folderName != "Default") {
                                Text(
                                    text = " · ${item.folderName}",
                                    color = VColor.TextSecondary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            var showCompare by remember { androidx.compose.runtime.mutableStateOf(false) }
            com.example.ui.components.ExpandableDetailSection(
                label = androidx.compose.ui.res.stringResource(com.example.R.string.duplicates_compare_details),
                expanded = showCompare,
                onToggle = { showCompare = !showCompare },
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(VColor.Surface2.copy(alpha = 0.65f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    group.items.forEachIndexed { idx, copy ->
                        val mp = com.example.data.health.MediaDetailFormatter.megapixelsLabel(copy.width, copy.height)
                        val encText = if (copy.isEncryptedInternal) "AES-256" else copy.sourceId.ifBlank { "SAF" }
                        val dimsText = if (copy.width > 0 && copy.height > 0) "${copy.width}×${copy.height}" else ""
                        val metaLine = listOfNotNull(
                            dimsText.takeIf { it.isNotEmpty() },
                            mp,
                            encText,
                            copy.originalDirectory.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "#${idx + 1} · ${copy.fileName}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (copy.id == keepItemId) VColor.AccentSolid else VColor.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = metaLine.ifBlank { dateFormat.format(Date(copy.dateAdded)) },
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.TextTertiary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (onComparePhotos != null && group.items.count { it.mediaType == com.example.data.model.MediaType.PHOTO.name } >= 2) {
                val photoPair = group.items.filter { it.mediaType == com.example.data.model.MediaType.PHOTO.name }.take(2)
                OutlinedButton(
                    onClick = { onComparePhotos(photoPair[0], photoPair[1]) },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, VColor.OutlineStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .heightIn(min = Dimens.Touch)
                ) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.compare_open_btn),
                        color = VColor.AccentSolid,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onTrashDuplicates,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.Surface2,
                    contentColor = VColor.Danger
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.Touch),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = VColor.Danger,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = androidx.compose.ui.res.stringResource(com.example.R.string.duplicates_move_trash_fmt, duplicatesCount),
                    color = VColor.Danger,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
