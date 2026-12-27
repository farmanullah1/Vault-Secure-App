package com.example.ui.screens.personal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordPayload
import com.example.data.model.PersonalRecordType
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid

@Composable
internal fun ContactEditorDialog(
    existing: PersonalRecordEntity?,
    initialPayload: PersonalRecordPayload,
    onDismiss: () -> Unit,
    onSave: (Long, PersonalRecordType, String, String, String, Long?, Long?, Boolean, PersonalRecordPayload) -> Unit
) {
    var name by remember { mutableStateOf(existing?.title.orEmpty()) }
    var relationship by remember { mutableStateOf(existing?.subtitleOrHint.orEmpty()) }
    var organization by remember { mutableStateOf(initialPayload.organization) }
    var phonesText by remember { mutableStateOf(initialPayload.phones.joinToString(", ")) }
    var emailsText by remember { mutableStateOf(initialPayload.emails.joinToString(", ")) }
    var address by remember { mutableStateOf(initialPayload.address) }
    var memo by remember { mutableStateOf(initialPayload.notes) }
    var isPinned by remember { mutableStateOf(existing?.isPinned ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            Text(
                stringResource(if (existing == null) R.string.personal_hub_new_contact else R.string.personal_hub_edit_contact),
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
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.personal_hub_field_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("personal_editor_title")
                )
                OutlinedTextField(
                    value = relationship,
                    onValueChange = { relationship = it },
                    label = { Text(stringResource(R.string.personal_hub_field_relationship)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = organization,
                    onValueChange = { organization = it },
                    label = { Text(stringResource(R.string.personal_hub_field_org)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phonesText,
                    onValueChange = { phonesText = it },
                    label = { Text(stringResource(R.string.personal_hub_field_phones)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("personal_editor_phones")
                )
                OutlinedTextField(
                    value = emailsText,
                    onValueChange = { emailsText = it },
                    label = { Text(stringResource(R.string.personal_hub_field_emails)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(stringResource(R.string.personal_hub_field_address)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = memo,
                    onValueChange = { memo = it },
                    label = { Text(stringResource(R.string.personal_hub_field_memo)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                PinSwitchRow(isPinned = isPinned, onChange = { isPinned = it })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val phones = phonesText.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    val emails = emailsText.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    val payload = initialPayload.copy(
                        organization = organization.trim(),
                        phones = phones,
                        emails = emails,
                        address = address.trim(),
                        notes = memo.trim()
                    )
                    onSave(
                        existing?.id ?: 0L,
                        PersonalRecordType.CONTACT,
                        name.trim(),
                        relationship.trim(),
                        relationship.trim(),
                        null,
                        existing?.linkedMediaId,
                        isPinned,
                        payload
                    )
                },
                enabled = name.isNotBlank(),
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
}

@Composable
internal fun PinSwitchRow(isPinned: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            stringResource(R.string.personal_hub_pin_record),
            style = MaterialTheme.typography.bodyMedium,
            color = VColor.TextPrimary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = isPinned, onCheckedChange = onChange, colors = VaultThemeDefaults.switchColors())
    }
}
