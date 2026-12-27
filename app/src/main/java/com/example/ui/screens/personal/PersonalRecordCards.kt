package com.example.ui.screens.personal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ExpiryStatus
import com.example.data.model.IdCardKind
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordExpiryEvaluator
import com.example.data.model.PersonalRecordPayload
import com.example.data.model.PersonalRecordType
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.tabular
import com.example.ui.util.Haptics
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun PersonalRecordCardItem(
    record: PersonalRecordEntity,
    warningWindowDays: Long,
    linkedMedia: VaultMediaItem? = null,
    backMedia: VaultMediaItem? = null,
    isIdLocked: Boolean = false,
    onRequestIdUnlock: () -> Unit = {},
    onOpenAttachment: (VaultMediaItem) -> Unit = {},
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleChecklist: (String) -> Unit,
    onCopySensitive: (label: String, secret: String) -> Unit,
    onRequestDial: (phone: String) -> Unit
) {
    val payload = remember(record.id, record.sealedPayload) {
        runCatching { record.unsealPayload() }.getOrDefault(PersonalRecordPayload())
    }
    when (PersonalRecordType.fromId(record.recordType)) {
        PersonalRecordType.JOURNAL -> JournalRecordCard(
            record, payload, linkedMedia, onOpenAttachment, onEdit, onDelete, onTogglePin, onToggleChecklist
        )
        PersonalRecordType.ID_CARD -> IdCardRecordCard(
            record, payload, warningWindowDays, linkedMedia, backMedia, isIdLocked, onRequestIdUnlock, onOpenAttachment,
            onEdit, onDelete, onTogglePin, onCopySensitive
        )
        PersonalRecordType.CONTACT -> ContactRecordCard(record, payload, onEdit, onDelete, onTogglePin, onCopySensitive, onRequestDial)
    }
}

@Composable
private fun LinkedAttachmentPill(
    linkedMedia: VaultMediaItem,
    labelPrefix: String? = null,
    onOpenAttachment: (VaultMediaItem) -> Unit
) {
    val display = if (!labelPrefix.isNullOrBlank()) "$labelPrefix: ${linkedMedia.fileName}" else linkedMedia.fileName
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(VColor.AccentSolid.copy(alpha = 0.14f))
            .clickable { Haptics.tick(); onOpenAttachment(linkedMedia) }
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("personal_linked_attachment_${linkedMedia.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(Icons.Default.AttachFile, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(14.dp))
        Text(
            text = display,
            style = MaterialTheme.typography.labelSmall,
            color = VColor.AccentSolid,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun RecordActionRow(
    record: PersonalRecordEntity,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val pinDesc = stringResource(R.string.personal_hub_pin_record)
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = { Haptics.tick(); onTogglePin() },
            modifier = Modifier.testTag("personal_pin_${record.id}")
        ) {
            Icon(
                imageVector = Icons.Default.PushPin,
                contentDescription = pinDesc,
                tint = if (record.isPinned) VColor.AccentSolid else VColor.TextTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(
            onClick = { Haptics.tick(); onEdit() },
            modifier = Modifier.testTag("personal_edit_${record.id}")
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = stringResource(R.string.personal_hub_edit_journal),
                tint = VColor.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(
            onClick = { Haptics.tick(); onDelete() },
            modifier = Modifier.testTag("personal_delete_${record.id}")
        ) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = stringResource(R.string.personal_hub_delete),
                tint = VColor.Danger,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun JournalRecordCard(
    record: PersonalRecordEntity,
    payload: PersonalRecordPayload,
    linkedMedia: VaultMediaItem?,
    onOpenAttachment: (VaultMediaItem) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleChecklist: (String) -> Unit
) {
    val completedLabel = stringResource(R.string.personal_hub_state_completed)
    val pendingLabel = stringResource(R.string.personal_hub_state_pending)
    GlassPanel(
        radius = Dimens.RadiusCard,
        glowTint = VColor.AccentA,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("personal_journal_card_${record.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(VColor.AccentA.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = VColor.AccentA, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (payload.mood.isNotBlank() || record.subtitleOrHint.isNotBlank()) {
                        Text(
                            text = payload.mood.ifBlank { record.subtitleOrHint },
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.AccentB,
                            maxLines = 1
                        )
                    }
                }
                RecordActionRow(record, onTogglePin, onEdit, onDelete)
            }
            if (payload.journalBody.isNotBlank()) {
                Text(
                    text = payload.journalBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            payload.checklist.take(5).forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            Haptics.tick()
                            onToggleChecklist(item.id)
                        }
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                        .semantics {
                            stateDescription = if (item.isDone) completedLabel else pendingLabel
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (item.isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (item.isDone) VColor.Success else VColor.TextTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodySmall.copy(
                            textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (item.isDone) VColor.TextTertiary else VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (linkedMedia != null) {
                LinkedAttachmentPill(linkedMedia = linkedMedia, onOpenAttachment = onOpenAttachment)
            }
        }
    }
}

@Composable
private fun IdCardRecordCard(
    record: PersonalRecordEntity,
    payload: PersonalRecordPayload,
    warningWindowDays: Long,
    linkedMedia: VaultMediaItem?,
    backMedia: VaultMediaItem?,
    isIdLocked: Boolean,
    onRequestIdUnlock: () -> Unit,
    onOpenAttachment: (VaultMediaItem) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
    onCopySensitive: (label: String, secret: String) -> Unit
) {
    var revealed by remember(record.id, isIdLocked) { mutableStateOf(false) }
    val status = PersonalRecordExpiryEvaluator.evaluate(record.expiryEpochDay, warningWindowDays = warningWindowDays)
    val daysDelta = PersonalRecordExpiryEvaluator.daysUntilExpiry(record.expiryEpochDay)
    val kindLabel = IdCardKind.fromId(payload.idKind).label
    val statusTint = when (status) {
        ExpiryStatus.EXPIRED -> VColor.Danger
        ExpiryStatus.EXPIRING_SOON -> VColor.Warning
        ExpiryStatus.VALID -> VColor.Success
        ExpiryStatus.NO_EXPIRY -> VColor.TextTertiary
    }
    val statusIcon = when (status) {
        ExpiryStatus.EXPIRED -> Icons.Default.ErrorOutline
        ExpiryStatus.EXPIRING_SOON -> Icons.Default.Schedule
        else -> Icons.Default.CheckCircle
    }
    val statusText = when (status) {
        ExpiryStatus.EXPIRED -> stringResource(R.string.personal_hub_status_expired)
        ExpiryStatus.EXPIRING_SOON -> stringResource(R.string.personal_hub_status_expiring_soon)
        ExpiryStatus.VALID -> stringResource(R.string.personal_hub_status_valid)
        ExpiryStatus.NO_EXPIRY -> kindLabel
    }
    val countdownText = when {
        daysDelta == null -> null
        daysDelta == 0L -> stringResource(R.string.personal_hub_expires_today)
        daysDelta > 0L -> stringResource(R.string.personal_hub_days_left_fmt, daysDelta)
        else -> stringResource(R.string.personal_hub_days_ago_fmt, -daysDelta)
    }
    val maskedNumber = if (payload.documentNumber.length > 4) {
        "•••• •••• " + payload.documentNumber.takeLast(4)
    } else {
        "••••"
    }
    val copyLabel = stringResource(R.string.personal_hub_copy_doc_number)

    GlassPanel(
        radius = Dimens.RadiusCard,
        glowTint = statusTint,
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                stateDescription = countdownText?.let { "$statusText, $it" } ?: statusText
            }
            .testTag("personal_id_card_${record.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(statusTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Badge, contentDescription = null, tint = statusTint, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(kindLabel, payload.issuer.ifBlank { null }).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                RecordActionRow(record, onTogglePin, onEdit, onDelete)
            }

            if (payload.documentNumber.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(VColor.Surface2)
                        .border(Dimens.Border, VColor.Outline, RoundedCornerShape(10.dp))
                        .padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (revealed) payload.documentNumber else maskedNumber,
                        style = MaterialTheme.typography.bodyMedium.tabular(LocalMonoFontFamily.current),
                        color = VColor.TextPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(onClick = {
                        Haptics.tick()
                        if (isIdLocked) onRequestIdUnlock() else revealed = !revealed
                    }) {
                        Icon(
                            imageVector = if (revealed && !isIdLocked) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = stringResource(if (revealed && !isIdLocked) R.string.personal_hub_hide else R.string.personal_hub_reveal),
                            tint = VColor.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = {
                        Haptics.tick()
                        if (isIdLocked) onRequestIdUnlock() else onCopySensitive(copyLabel, payload.documentNumber)
                    }) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = copyLabel,
                            tint = VColor.AccentSolid,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(statusTint.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(statusIcon, contentDescription = null, tint = statusTint, modifier = Modifier.size(14.dp))
                    Text(
                        text = countdownText?.let { "$statusText • $it" } ?: statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusTint,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                record.expiryEpochDay?.let { epochDay ->
                    val formatted = remember(epochDay) {
                        LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US))
                    }
                    Text(
                        text = formatted,
                        style = MaterialTheme.typography.labelSmall.tabular(LocalMonoFontFamily.current),
                        color = VColor.TextTertiary
                    )
                }
            }
            if (linkedMedia != null || backMedia != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (linkedMedia != null) {
                        LinkedAttachmentPill(
                            linkedMedia = linkedMedia,
                            labelPrefix = if (backMedia != null) stringResource(R.string.personal_hub_front_scan) else null,
                            onOpenAttachment = onOpenAttachment
                        )
                    }
                    if (backMedia != null) {
                        LinkedAttachmentPill(
                            linkedMedia = backMedia,
                            labelPrefix = stringResource(R.string.personal_hub_back_scan),
                            onOpenAttachment = onOpenAttachment
                        )
                    }
                }
            }
        }
    }
}

