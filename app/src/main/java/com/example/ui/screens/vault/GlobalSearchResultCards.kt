package com.example.ui.screens.vault

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.MediaType
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordType
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.components.albumIconVector
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import com.example.ui.util.formatRelativeTime

@Composable
internal fun GlobalSearchSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = VColor.TextTertiary,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
internal fun GlobalSearchAlbumRow(
    folder: String,
    meta: VaultAlbumEntity?,
    onClick: () -> Unit
) {
    val tint = meta?.let { Color(it.accentHex) } ?: VColor.AccentSolid
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                Haptics.tick()
                onClick()
            },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = albumIconVector(meta?.iconKey ?: "folder"),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = folder,
                color = VColor.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.global_search_open_album),
                style = MaterialTheme.typography.labelSmall,
                color = tint
            )
        }
    }
}

@Composable
internal fun GlobalSearchWalletRow(
    entry: SecretWalletEntry,
    payload: SecretWalletPayload,
    onOpenWallet: () -> Unit,
    onCopyWalletSecret: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                Haptics.tick()
                onOpenWallet()
            },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (entry.category == "CARD") Icons.Default.CreditCard else Icons.Default.Key,
                contentDescription = null,
                tint = VColor.AccentSolid,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = listOf(entry.usernameOrHint, payload.websiteOrIssuer)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (payload.primarySecret.isNotBlank()) {
                IconButton(
                    onClick = {
                        Haptics.tick()
                        onCopyWalletSecret()
                    },
                    modifier = Modifier.size(Dimens.Touch)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.global_search_copy_secret_fmt, entry.title),
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun GlobalSearchBookmarkRow(
    bookmark: BrowserBookmarkEntity,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                Haptics.tick()
                onClick()
            },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Public,
                contentDescription = null,
                tint = VColor.AccentB,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bookmark.title.ifBlank { bookmark.url },
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = bookmark.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.Bookmark,
                contentDescription = null,
                tint = VColor.TextTertiary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
internal fun GlobalSearchNoteRow(
    noteItem: VaultMediaItem,
    snippet: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                Haptics.tick()
                onClick()
            },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = null,
                tint = VColor.AccentSolid,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = noteItem.fileName,
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = snippet.ifBlank { "${noteItem.folderName} • ${formatRelativeTime(noteItem.dateAdded)}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun GlobalSearchMediaRow(
    item: VaultMediaItem,
    onClick: () -> Unit
) {
    val typeIcon = when (item.mediaType) {
        MediaType.PHOTO.name -> Icons.Default.Image
        MediaType.VIDEO.name -> Icons.Default.Movie
        MediaType.AUDIO.name -> Icons.Default.Audiotrack
        else -> Icons.Default.Description
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                Haptics.tick()
                onClick()
            },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(typeIcon, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.folderName} • ${formatRelativeTime(item.dateAdded)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun GlobalSearchPersonalRow(
    record: PersonalRecordEntity,
    snippet: String,
    onClick: () -> Unit
) {
    val (icon, tint) = when (PersonalRecordType.fromId(record.recordType)) {
        PersonalRecordType.JOURNAL -> Icons.AutoMirrored.Filled.MenuBook to VColor.AccentA
        PersonalRecordType.ID_CARD -> Icons.Default.Badge to VColor.Warning
        PersonalRecordType.CONTACT -> Icons.Default.Person to VColor.AccentB
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                Haptics.tick()
                onClick()
            },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.title,
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (snippet.isNotBlank()) {
                    Text(
                        text = snippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = stringResource(R.string.global_search_open_hub),
                style = MaterialTheme.typography.labelSmall,
                color = tint
            )
        }
    }
}
