package com.example.ui.screens.cover

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.prefs.SavedDecoyNote
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.theme.tabular

@Composable
internal fun DecoyNoteCard(
    note: SavedDecoyNote,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit
) {
    com.example.ui.theme.GlassPanel(
        radius = 16.dp,
        glowTint = if (note.isPinned) VColor.AccentSolid else null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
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
                    text = note.title.ifBlank { stringResource(R.string.notes_cover_untitled) },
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
                        contentDescription = stringResource(
                            if (note.isPinned) R.string.notes_cover_unpin_cd else R.string.notes_cover_pin_cd
                        ),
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
            if (taskTotal > 0) {
                LinearProgressIndicator(
                    progress = { (taskDone.toFloat() / taskTotal.toFloat()).coerceIn(0f, 1f) },
                    color = VColor.AccentSolid,
                    trackColor = VColor.Surface3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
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
                            style = MaterialTheme.typography.labelSmall.tabular(LocalMonoFontFamily.current),
                            color = VColor.AccentSolid,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (note.isPinned) {
                        Text(
                            text = stringResource(R.string.notes_cover_pinned_badge),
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
                    placeholder = { Text(stringResource(R.string.notes_cover_title_hint), color = VColor.TextTertiary) },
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
                        contentDescription = stringResource(R.string.notes_cover_pin_cd),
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
                            contentDescription = stringResource(R.string.notes_cover_delete_cd),
                            tint = VColor.Danger
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Personal", "Work", "Ideas"), key = { it }) { cat ->
                        val catLabel = when (cat) {
                            "Personal" -> stringResource(R.string.notes_cover_cat_personal)
                            "Work" -> stringResource(R.string.notes_cover_cat_work)
                            else -> stringResource(R.string.notes_cover_cat_ideas)
                        }
                        FilterChip(
                            selected = noteCategory == cat,
                            onClick = { noteCategory = cat },
                            label = { Text(catLabel, fontSize = 11.sp, maxLines = 1) },
                            colors = VaultThemeDefaults.filterChipColors(),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                    item(key = "checklist_insert") {
                        AssistChip(
                            onClick = {
                                val prefix = if (noteBody.isEmpty() || noteBody.endsWith("\n")) "" else "\n"
                                noteBody = "$noteBody$prefix- [ ] "
                            },
                            leadingIcon = {
                                Icon(Icons.Default.AddTask, contentDescription = null, modifier = Modifier.size(14.dp), tint = VColor.AccentSolid)
                            },
                            label = { Text(stringResource(R.string.notes_cover_checklist), fontSize = 11.sp, color = VColor.TextPrimary, maxLines = 1) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = VColor.Surface2),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                }
                OutlinedTextField(
                    value = noteBody,
                    onValueChange = { noteBody = it },
                    placeholder = { Text(stringResource(R.string.notes_cover_body_hint), color = VColor.TextTertiary) },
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
                Text(stringResource(R.string.save), color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.close), color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface1
    )
}

@Composable
internal fun NotesCoverEmptyState(
    isFiltered: Boolean,
    onClearFilters: () -> Unit,
    onCreateNote: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isFiltered) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(VColor.AccentSolid.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = VColor.AccentSolid,
                    modifier = Modifier.size(30.dp)
                )
            }
        } else {
            Box(contentAlignment = Alignment.Center) {
                com.example.ui.theme.VaultAuroraHalo(
                    pulse = false,
                    modifier = Modifier.size(156.dp)
                )
                com.example.ui.components.VaultArtworkImage(
                    resId = R.drawable.img_empty_notes_minimal_1798368356351,
                    contentDescription = stringResource(R.string.notes_cover_empty_art_cd),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 160.dp, height = 120.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(0.75.dp, VColor.Outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(
                if (isFiltered) R.string.notes_cover_no_matches_title else R.string.notes_cover_empty_title
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = VColor.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(
                if (isFiltered) R.string.notes_cover_no_matches_sub else R.string.notes_cover_empty_sub
            ),
            style = MaterialTheme.typography.bodySmall,
            color = VColor.TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        if (isFiltered) {
            OutlinedButton(
                onClick = onClearFilters,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.notes_cover_clear_filters))
            }
        } else {
            Button(
                onClick = onCreateNote,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.AccentSolid,
                    contentColor = onAccentSolid()
                ),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.notes_cover_create_note))
            }
        }
    }
}
