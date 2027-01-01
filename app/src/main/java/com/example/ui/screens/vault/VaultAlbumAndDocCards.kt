package com.example.ui.screens.vault

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.VColor
import com.example.ui.util.countWords
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DocNoteListItem(
    item: VaultMediaItem,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenDetails: (() -> Unit)? = null,
    isPinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null
) {
    val kind = remember(item.id, item.fileName, item.mimeType, item.mediaType) {
        com.example.data.files.FileFormatHelper.classify(item)
    }
    val isNote = kind == com.example.data.files.FileKind.NOTE

    val badgeColor = when (kind) {
        com.example.data.files.FileKind.NOTE -> VColor.Warning
        com.example.data.files.FileKind.MARKDOWN,
        com.example.data.files.FileKind.JSON,
        com.example.data.files.FileKind.XML -> VColor.AccentB
        com.example.data.files.FileKind.PDF -> VColor.Danger
        com.example.data.files.FileKind.ZIP,
        com.example.data.files.FileKind.ARCHIVE_OTHER -> VColor.Warning
        com.example.data.files.FileKind.APK,
        com.example.data.files.FileKind.CSV -> VColor.Success
        else -> VColor.AccentSolid
    }

    val typeLabel = kind.shortLabel

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) VColor.AccentSolid else VColor.Outline,
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("doc_note_item_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) VColor.AccentSolid else VColor.Surface3.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(badgeColor.copy(alpha = 0.14f))
                        .border(1.dp, badgeColor.copy(alpha = 0.25f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isNote) Icons.Default.Edit else Icons.Default.Description,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = typeLabel,
                            color = badgeColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.w4_note_pinned_badge),
                            tint = VColor.AccentSolid,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatRelativeTime(item.dateAdded),
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextTertiary
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                val notePreviewText = remember(item.id, item.noteContent) { item.unsealedNoteText() }
                if (isNote && notePreviewText.isNotBlank()) {
                    Text(
                        text = notePreviewText.trim().replace(Regex("\\s+"), " "),
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val words = countWords(notePreviewText)
                    val checklistProgress = remember(notePreviewText) {
                        com.example.ui.screens.notes.NoteChecklistHelper.countProgress(notePreviewText)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (checklistProgress.second > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(VColor.Success.copy(alpha = 0.16f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = androidx.compose.ui.res.stringResource(
                                        com.example.R.string.w4_note_checklist_fmt,
                                        checklistProgress.first,
                                        checklistProgress.second
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VColor.Success,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (words == 1) {
                                        androidx.compose.ui.res.stringResource(com.example.R.string.w4_word_one)
                                    } else {
                                        androidx.compose.ui.res.stringResource(com.example.R.string.w4_words_fmt, words)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = item.folderName,
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(VColor.Surface2)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = formatFileSize(item.fileSizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.TextSecondary
                            )
                        }
                        Text(
                            text = item.folderName,
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary
                        )
                    }
                }
                val docTags = remember(item.tagsCsv) { item.parsedUserTags().take(2) }
                if (docTags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = docTags.joinToString(" · ") { "#$it" },
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.AccentSolid,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (onTogglePin != null && !isSelectionMode) {
                androidx.compose.material3.IconButton(
                    onClick = { com.example.ui.util.Haptics.tick(); onTogglePin() },
                    modifier = Modifier.testTag("doc_pin_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = androidx.compose.ui.res.stringResource(
                            if (isPinned) com.example.R.string.w4_note_unpin_cd else com.example.R.string.w4_note_pin_cd
                        ),
                        tint = if (isPinned) VColor.AccentSolid else VColor.TextTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (onOpenDetails != null && !isSelectionMode) {
                androidx.compose.material3.IconButton(
                    onClick = onOpenDetails,
                    modifier = Modifier.testTag("doc_details_${item.id}")
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.Info,
                        contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.media_details_title),
                        tint = VColor.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (item.isFavorite) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.filter_favorites),
                    tint = VColor.Danger,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
