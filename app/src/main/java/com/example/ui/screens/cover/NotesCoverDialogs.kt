package com.example.ui.screens.cover

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.SavedDecoyNote
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults

@Composable
internal fun DecoyNoteCard(
    note: SavedDecoyNote,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = SolidColor(
                if (note.isPinned) VColor.AccentSolid.copy(alpha = 0.45f) else VColor.Outline
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = note.title.ifBlank { "Untitled" },
                    color = VColor.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.size(Dimens.Touch)
                ) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = if (note.isPinned) "Unpin" else "Pin",
                        tint = if (note.isPinned) VColor.AccentSolid else VColor.TextTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = note.snippet,
                color = VColor.TextSecondary,
                fontSize = 13.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            val lines = note.snippet.lines()
            val taskTotal = lines.count { it.trimStart().startsWith("- [ ]") || it.trimStart().startsWith("- [x]", ignoreCase = true) }
            val taskDone = lines.count { it.trimStart().startsWith("- [x]", ignoreCase = true) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = note.category,
                        color = VColor.TextTertiary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (taskTotal > 0) {
                        Text(
                            text = "✓ $taskDone/$taskTotal",
                            color = VColor.AccentSolid,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (note.isPinned) {
                        Text(
                            text = "PINNED",
                            color = VColor.AccentSolid,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = note.date,
                    color = VColor.TextTertiary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
internal fun DecoyNoteEditorDialog(
    note: SavedDecoyNote,
    isEditingNewNote: Boolean,
    onDelete: () -> Unit,
    onSave: (title: String, body: String, category: String, isPinned: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var noteTitle by remember(note.id) { mutableStateOf(note.title) }
    var noteBody by remember(note.id) { mutableStateOf(note.snippet) }
    var noteCategory by remember(note.id) { mutableStateOf(note.category) }
    var notePinned by remember(note.id) { mutableStateOf(note.isPinned) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    placeholder = { Text("Note title", color = VColor.TextTertiary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = VColor.TextPrimary,
                        unfocusedTextColor = VColor.TextPrimary,
                        cursorColor = VColor.AccentSolid,
                        focusedPlaceholderColor = VColor.TextTertiary,
                        unfocusedPlaceholderColor = VColor.TextTertiary,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { notePinned = !notePinned },
                    modifier = Modifier.size(Dimens.Touch)
                ) {
                    Icon(
                        Icons.Default.PushPin,
                        contentDescription = "Pin note",
                        tint = if (notePinned) VColor.AccentSolid else VColor.TextTertiary
                    )
                }
                if (!isEditingNewNote) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(Dimens.Touch)
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Delete note",
                            tint = VColor.Danger
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Personal", "Work", "Ideas")) { cat ->
                        FilterChip(
                            selected = noteCategory == cat,
                            onClick = { noteCategory = cat },
                            label = { Text(cat, fontSize = 11.sp) },
                            colors = VaultThemeDefaults.filterChipColors()
                        )
                    }
                    item {
                        AssistChip(
                            onClick = {
                                val prefix = if (noteBody.isEmpty() || noteBody.endsWith("\n")) "" else "\n"
                                noteBody = "$noteBody$prefix- [ ] "
                            },
                            leadingIcon = {
                                Icon(Icons.Default.AddTask, contentDescription = null, modifier = Modifier.size(14.dp), tint = VColor.AccentSolid)
                            },
                            label = { Text("Checklist", fontSize = 11.sp, color = VColor.TextPrimary) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = VColor.Surface2)
                        )
                    }
                }
                OutlinedTextField(
                    value = noteBody,
                    onValueChange = { noteBody = it },
                    placeholder = { Text("Write note...", color = VColor.TextTertiary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = VColor.TextPrimary,
                        unfocusedTextColor = VColor.TextPrimary,
                        cursorColor = VColor.AccentSolid,
                        focusedPlaceholderColor = VColor.TextTertiary,
                        unfocusedPlaceholderColor = VColor.TextTertiary,
                        focusedBorderColor = VColor.Outline,
                        unfocusedBorderColor = VColor.Outline
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(noteTitle, noteBody, noteCategory, notePinned) },
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Save", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Close", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface1
    )
}
