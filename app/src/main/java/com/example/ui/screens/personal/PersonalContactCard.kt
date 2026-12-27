package com.example.ui.screens.personal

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordPayload
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.tabular
import com.example.ui.util.Haptics

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ContactRecordCard(
    record: PersonalRecordEntity,
    payload: PersonalRecordPayload,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
    onCopySensitive: (label: String, secret: String) -> Unit,
    onRequestDial: (phone: String) -> Unit
) {
    val initials = record.title.trim().split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "?" }
    val copyPhoneLabel = stringResource(R.string.personal_hub_copy_phone)
    val copyEmailLabel = stringResource(R.string.personal_hub_copy_email)
    val dialLabel = stringResource(R.string.personal_hub_dial_number)

    GlassPanel(
        radius = Dimens.RadiusCard,
        glowTint = VColor.AccentB,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("personal_contact_card_${record.id}")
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
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(VColor.AccentB.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = VColor.AccentB
                    )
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
                    val subtitle = listOfNotNull(
                        record.subtitleOrHint.ifBlank { null },
                        payload.organization.ifBlank { null }
                    ).joinToString(" • ")
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                RecordActionRow(record, onTogglePin, onEdit, onDelete)
            }

            if (payload.phones.isNotEmpty() || payload.emails.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    payload.phones.forEach { phone ->
                        Row(
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VColor.Surface2)
                                .border(Dimens.Border, VColor.Outline, RoundedCornerShape(10.dp))
                                .clickable { Haptics.tick(); onCopySensitive(copyPhoneLabel, phone) }
                                .semantics { contentDescription = "$copyPhoneLabel $phone" }
                                .padding(start = 10.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = VColor.AccentB, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(phone, style = MaterialTheme.typography.labelSmall.tabular(LocalMonoFontFamily.current), color = VColor.TextPrimary)
                            IconButton(
                                onClick = { Haptics.tick(); onRequestDial(phone) },
                                modifier = Modifier.semantics { contentDescription = "$dialLabel $phone" }
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = VColor.Success, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    payload.emails.forEach { email ->
                        Row(
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VColor.Surface2)
                                .border(Dimens.Border, VColor.Outline, RoundedCornerShape(10.dp))
                                .clickable { Haptics.tick(); onCopySensitive(copyEmailLabel, email) }
                                .semantics { contentDescription = "$copyEmailLabel $email" }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = VColor.TextSecondary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(email, style = MaterialTheme.typography.labelSmall, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            if (payload.notes.isNotBlank()) {
                Text(
                    text = payload.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
