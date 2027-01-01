package com.example.ui.screens.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults

@Composable
internal fun PresetSaveDialog(
    nameInput: String,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface2,
        title = {
            Text(
                stringResource(R.string.cust_preset_save_dialog_title),
                color = VColor.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { onNameChange(it.take(32)) },
                label = { Text(stringResource(R.string.cust_preset_name_hint)) },
                singleLine = true,
                colors = VaultThemeDefaults.outlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("preset_name_input")
            )
        },
        confirmButton = {
            Button(
                enabled = nameInput.trim().isNotEmpty(),
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.cust_preset_save_btn))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        }
    )
}

@Composable
internal fun PresetRenameDialog(
    nameInput: String,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface2,
        title = {
            Text(
                stringResource(R.string.action_rename),
                color = VColor.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { onNameChange(it.take(32)) },
                label = { Text(stringResource(R.string.cust_preset_name_hint)) },
                singleLine = true,
                colors = VaultThemeDefaults.outlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("preset_rename_input")
            )
        },
        confirmButton = {
            Button(
                enabled = nameInput.trim().isNotEmpty(),
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("preset_rename_confirm")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        }
    )
}
