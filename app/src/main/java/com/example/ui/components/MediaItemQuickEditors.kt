package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.VColor

/** Ambient flag indicating whether the currently active vault session is a decoy session. */
val LocalDecoySessionActive = compositionLocalOf { false }

/**
 * Convenience host wrapping [VaultMediaDetailsSheet] with working inline Rename
 * and Edit Tags dialogs so any viewer or list row gets complete metadata inspection
 * and quick editing in a single call.
 */
@Composable
fun VaultMediaDetailsWithQuickActionsHost(
    item: VaultMediaItem?,
    linkedAlbums: List<String> = emptyList(),
    pageCount: Int? = null,
    onRenameItem: ((VaultMediaItem, String) -> Unit)? = null,
    onUpdateTags: ((Long, List<String>) -> Unit)? = null,
    suggestedTags: List<String> = emptyList(),
    expiryRemainingLabel: String? = null,
    isDecoy: Boolean = LocalDecoySessionActive.current,
    onDismiss: () -> Unit
) {
    if (item == null) return

    var showRenameDialog by remember(item.id) { mutableStateOf(false) }
    var showTagsDialog by remember(item.id) { mutableStateOf(false) }
    val schedules by com.example.security.VaultExpiryStore.schedulesFor(isDecoy).collectAsState()
    val resolvedExpiryLabel = expiryRemainingLabel ?: schedules[item.id]?.let {
        com.example.security.VaultExpiryFormatter.remainingCompactLabel(it, System.currentTimeMillis())
    }

    if (!showRenameDialog && !showTagsDialog) {
        VaultMediaDetailsSheet(
            item = item,
            linkedAlbums = linkedAlbums,
            pageCount = pageCount,
            onRenameClick = if (onRenameItem != null) {
                { showRenameDialog = true }
            } else null,
            onEditTagsClick = if (onUpdateTags != null) {
                { showTagsDialog = true }
            } else null,
            suggestedTags = suggestedTags,
            onQuickToggleTag = if (onUpdateTags != null) {
                { tag ->
                    val current = item.parsedUserTags()
                    val next = if (current.any { it.equals(tag, ignoreCase = true) }) {
                        current.filterNot { it.equals(tag, ignoreCase = true) }
                    } else {
                        current + tag
                    }
                    onUpdateTags(item.id, next)
                }
            } else null,
            expiryRemainingLabel = resolvedExpiryLabel,
            onDismiss = onDismiss
        )
    }

    if (showRenameDialog && onRenameItem != null) {
        InlineMediaRenameDialog(
            initialName = item.fileName,
            onConfirm = { newName ->
                showRenameDialog = false
                onRenameItem(item, newName)
                onDismiss()
            },
            onDismiss = {
                showRenameDialog = false
                onDismiss()
            }
        )
    }

    if (showTagsDialog && onUpdateTags != null) {
        InlineMediaTagsDialog(
            initialTags = item.parsedUserTags(),
            onConfirm = { tags ->
                showTagsDialog = false
                onUpdateTags(item.id, tags)
                onDismiss()
            },
            onDismiss = {
                showTagsDialog = false
                onDismiss()
            }
        )
    }
}

@Composable
fun InlineMediaRenameDialog(
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(initialName) { mutableStateOf(initialName) }
    val trimmed = draft.trim()
    val canSave = trimmed.isNotEmpty() && trimmed != initialName

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface2,
        title = {
            Text(
                text = stringResource(R.string.media_rename_dialog_title),
                color = VColor.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                singleLine = true,
                label = { Text(stringResource(R.string.media_detail_filename)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("media_inline_rename_input")
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (canSave) onConfirm(trimmed) },
                enabled = canSave,
                colors = ButtonDefaults.textButtonColors(contentColor = VColor.AccentSolid),
                modifier = Modifier.testTag("media_inline_rename_save")
            ) {
                Text(stringResource(R.string.save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        }
    )
}

@Composable
fun InlineMediaTagsDialog(
    initialTags: List<String>,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(initialTags) { mutableStateOf(initialTags.joinToString(", ")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface2,
        title = {
            Text(
                text = stringResource(R.string.media_tags_dialog_title),
                color = VColor.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.media_tags_dialog_hint),
                    color = VColor.TextSecondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = false,
                    maxLines = 3,
                    label = { Text(stringResource(R.string.media_detail_tags)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("media_inline_tags_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = draft.split(",", ";", "\n")
                        .map { it.trim().take(24) }
                        .filter { it.isNotEmpty() }
                        .distinctBy { it.lowercase() }
                        .take(12)
                    onConfirm(parsed)
                },
                colors = ButtonDefaults.textButtonColors(contentColor = VColor.AccentSolid),
                modifier = Modifier.testTag("media_inline_tags_save")
            ) {
                Text(stringResource(R.string.save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        }
    )
}
