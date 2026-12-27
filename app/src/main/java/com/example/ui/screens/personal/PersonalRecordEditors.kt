package com.example.ui.screens.personal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.IdCardKind
import com.example.data.model.JournalChecklistItem
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordPayload
import com.example.data.model.PersonalRecordType
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun PersonalRecordEditorDialog(
    editingType: PersonalRecordType,
    existing: PersonalRecordEntity?,
    availableMedia: List<VaultMediaItem> = emptyList(),
    onCapturePhoto: () -> Unit = {},
    onScanPdf: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        type: PersonalRecordType,
        title: String,
        subtitle: String,
        tagsCsv: String,
        expiryEpochDay: Long?,
        linkedMediaId: Long?,
        isPinned: Boolean,
        payload: PersonalRecordPayload
    ) -> Unit
) {
    val initialPayload = remember(existing?.id) {
        existing?.let { runCatching { it.unsealPayload() }.getOrNull() } ?: PersonalRecordPayload()
    }
    when (editingType) {
        PersonalRecordType.JOURNAL -> JournalEditorDialog(
            existing, initialPayload, availableMedia, onCapturePhoto, onScanPdf, onDismiss, onSave
        )
        PersonalRecordType.ID_CARD -> IdCardEditorDialog(
            existing, initialPayload, availableMedia, onCapturePhoto, onScanPdf, onDismiss, onSave
        )
        PersonalRecordType.CONTACT -> ContactEditorDialog(existing, initialPayload, onDismiss, onSave)
    }
}

@Composable
private fun JournalEditorDialog(
    existing: PersonalRecordEntity?,
    initialPayload: PersonalRecordPayload,
    availableMedia: List<VaultMediaItem>,
    onCapturePhoto: () -> Unit,
    onScanPdf: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (Long, PersonalRecordType, String, String, String, Long?, Long?, Boolean, PersonalRecordPayload) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var mood by remember { mutableStateOf(initialPayload.mood) }
    var body by remember { mutableStateOf(initialPayload.journalBody) }
    var newChecklistText by remember { mutableStateOf("") }
    var linkedMediaId by remember { mutableStateOf(existing?.linkedMediaId) }
    var showAttachmentPicker by remember { mutableStateOf(false) }
    var isPinned by remember { mutableStateOf(existing?.isPinned ?: false) }
    val checklist = remember { mutableStateListOf<JournalChecklistItem>().apply { addAll(initialPayload.checklist) } }
    val linkedMedia = remember(linkedMediaId, availableMedia) {
        linkedMediaId?.let { id -> availableMedia.firstOrNull { it.id == id } }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            Text(
                stringResource(if (existing == null) R.string.personal_hub_new_journal else R.string.personal_hub_edit_journal),
                color = VColor.TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.personal_hub_field_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("personal_editor_title")
                )
                OutlinedTextField(
                    value = mood,
                    onValueChange = { mood = it },
                    label = { Text(stringResource(R.string.personal_hub_field_mood)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(stringResource(R.string.personal_hub_field_body)) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("personal_editor_body")
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = newChecklistText,
                        onValueChange = { newChecklistText = it },
                        label = { Text(stringResource(R.string.personal_hub_field_checklist_hint)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("personal_checklist_input")
                    )
                    IconButton(
                        onClick = {
                            val trimmed = newChecklistText.trim()
                            if (trimmed.isNotEmpty()) {
                                checklist.add(JournalChecklistItem(text = trimmed))
                                newChecklistText = ""
                            }
                        },
                        modifier = Modifier.testTag("personal_checklist_add")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.personal_hub_checklist_add), tint = VColor.AccentSolid)
                    }
                }
                checklist.forEachIndexed { idx, item ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(item.text, style = MaterialTheme.typography.bodySmall, color = VColor.TextPrimary, modifier = Modifier.weight(1f))
                        IconButton(onClick = { checklist.removeAt(idx) }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.personal_hub_checklist_remove), tint = VColor.TextTertiary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                LinkedAttachmentRow(
                    linkedMedia = linkedMedia,
                    onPickAttachment = { showAttachmentPicker = true },
                    onClearAttachment = { linkedMediaId = null }
                )
                PinSwitchRow(isPinned = isPinned, onChange = { isPinned = it })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val payload = initialPayload.copy(
                        journalBody = body.trim(),
                        mood = mood.trim(),
                        checklist = checklist.toList()
                    )
                    onSave(
                        existing?.id ?: 0L,
                        PersonalRecordType.JOURNAL,
                        title.trim(),
                        mood.trim(),
                        mood.trim(),
                        null,
                        linkedMediaId,
                        isPinned,
                        payload
                    )
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                modifier = Modifier.testTag("personal_editor_save")
            ) {
                Text(stringResource(R.string.personal_hub_save), color = onAccentSolid())
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.personal_hub_cancel), color = VColor.TextSecondary)
            }
        }
    )

    if (showAttachmentPicker) {
        VaultAttachmentPickerDialog(
            mediaItems = availableMedia,
            onSelect = { item ->
                linkedMediaId = item.id
                showAttachmentPicker = false
            },
            onCapturePhoto = { showAttachmentPicker = false; onCapturePhoto() },
            onScanPdf = { showAttachmentPicker = false; onScanPdf() },
            onDismiss = { showAttachmentPicker = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IdCardEditorDialog(
    existing: PersonalRecordEntity?,
    initialPayload: PersonalRecordPayload,
    availableMedia: List<VaultMediaItem>,
    onCapturePhoto: () -> Unit,
    onScanPdf: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (Long, PersonalRecordType, String, String, String, Long?, Long?, Boolean, PersonalRecordPayload) -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US) }
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var selectedKind by remember { mutableStateOf(IdCardKind.fromId(initialPayload.idKind)) }
    var holder by remember { mutableStateOf(initialPayload.holderName) }
    var issuer by remember { mutableStateOf(initialPayload.issuer) }
    var docNumber by remember { mutableStateOf(initialPayload.documentNumber) }
    var expiryText by remember {
        mutableStateOf(existing?.expiryEpochDay?.let { LocalDate.ofEpochDay(it).format(formatter) }.orEmpty())
    }
    var notes by remember { mutableStateOf(initialPayload.notes) }
    var linkedMediaId by remember { mutableStateOf(existing?.linkedMediaId) }
    var backMediaId by remember { mutableStateOf(initialPayload.backMediaId) }
    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var isPinned by remember { mutableStateOf(existing?.isPinned ?: false) }
    val linkedMedia = remember(linkedMediaId, availableMedia) {
        linkedMediaId?.let { id -> availableMedia.firstOrNull { it.id == id } }
    }
    val backMedia = remember(backMediaId, availableMedia) {
        backMediaId?.let { id -> availableMedia.firstOrNull { it.id == id } }
    }

    val parsedExpiryDay = remember(expiryText) {
        val clean = expiryText.trim()
        if (clean.isEmpty()) null
        else runCatching { LocalDate.parse(clean, formatter).toEpochDay() }.getOrNull()
    }
    val expiryInvalid = expiryText.isNotBlank() && parsedExpiryDay == null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            Text(
                stringResource(if (existing == null) R.string.personal_hub_new_id_card else R.string.personal_hub_edit_id_card),
                color = VColor.TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IdCardKind.entries.forEach { kind ->
                        FilterChip(
                            selected = selectedKind == kind,
                            onClick = { selectedKind = kind },
                            label = { Text(kind.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.personal_hub_field_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("personal_editor_title")
                )
                OutlinedTextField(
                    value = holder,
                    onValueChange = { holder = it },
                    label = { Text(stringResource(R.string.personal_hub_field_holder)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = issuer,
                    onValueChange = { issuer = it },
                    label = { Text(stringResource(R.string.personal_hub_field_issuer)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = docNumber,
                    onValueChange = { docNumber = it },
                    label = { Text(stringResource(R.string.personal_hub_field_doc_number)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("personal_editor_doc_number")
                )
                OutlinedTextField(
                    value = expiryText,
                    onValueChange = { expiryText = it },
                    isError = expiryInvalid,
                    supportingText = if (expiryInvalid) {
                        { Text(stringResource(R.string.personal_hub_field_expiry_invalid), color = VColor.Danger) }
                    } else null,
                    label = { Text(stringResource(R.string.personal_hub_field_expiry_date)) },
                    singleLine = true,
                    trailingIcon = if (expiryText.isNotEmpty()) {
                        {
                            TextButton(onClick = { expiryText = "" }) {
                                Text(stringResource(R.string.personal_hub_field_clear_expiry))
                            }
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth().testTag("personal_editor_expiry")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.personal_hub_field_memo)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                LinkedAttachmentRow(
                    linkedMedia = linkedMedia,
                    label = stringResource(R.string.personal_hub_front_scan),
                    tagSuffix = "front",
                    onPickAttachment = { pickerTarget = "front" },
                    onClearAttachment = { linkedMediaId = null }
                )
                LinkedAttachmentRow(
                    linkedMedia = backMedia,
                    label = stringResource(R.string.personal_hub_back_scan),
                    tagSuffix = "back",
                    onPickAttachment = { pickerTarget = "back" },
                    onClearAttachment = { backMediaId = null }
                )
                PinSwitchRow(isPinned = isPinned, onChange = { isPinned = it })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val payload = initialPayload.copy(
                        idKind = selectedKind.id,
                        holderName = holder.trim(),
                        issuer = issuer.trim(),
                        documentNumber = docNumber.trim(),
                        notes = notes.trim(),
                        backMediaId = backMediaId
                    )
                    onSave(
                        existing?.id ?: 0L,
                        PersonalRecordType.ID_CARD,
                        title.trim(),
                        issuer.trim().ifBlank { selectedKind.label },
                        selectedKind.id,
                        parsedExpiryDay,
                        linkedMediaId,
                        isPinned,
                        payload
                    )
                },
                enabled = title.isNotBlank() && !expiryInvalid,
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                modifier = Modifier.testTag("personal_editor_save")
            ) {
                Text(stringResource(R.string.personal_hub_save), color = onAccentSolid())
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.personal_hub_cancel), color = VColor.TextSecondary)
            }
        }
    )

    if (pickerTarget != null) {
        VaultAttachmentPickerDialog(
            mediaItems = availableMedia,
            onSelect = { item ->
                if (pickerTarget == "back") backMediaId = item.id else linkedMediaId = item.id
                pickerTarget = null
            },
            onCapturePhoto = { pickerTarget = null; onCapturePhoto() },
            onScanPdf = { pickerTarget = null; onScanPdf() },
            onDismiss = { pickerTarget = null }
        )
    }
}
