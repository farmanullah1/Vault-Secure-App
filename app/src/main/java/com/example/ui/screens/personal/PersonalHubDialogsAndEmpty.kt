package com.example.ui.screens.personal

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAuroraHalo
import com.example.ui.theme.onAccentSolid

@Composable
internal fun PersonalHubEmptyState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                VaultAuroraHalo(
                    primaryTint = VColor.AccentSolid,
                    pulse = false,
                    modifier = Modifier.size(160.dp)
                )
                com.example.ui.components.VaultArtworkImage(
                    resId = R.drawable.img_empty_notes_minimal_1798368356351,
                    contentDescription = stringResource(R.string.personal_hub_empty_title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(128.dp)
                        .clip(RoundedCornerShape(22.dp))
                )
            }
            Text(
                text = stringResource(R.string.personal_hub_empty_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = VColor.TextPrimary
            )
            Text(
                text = stringResource(R.string.personal_hub_empty_desc),
                style = MaterialTheme.typography.bodySmall,
                color = VColor.TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun PersonalHubDeleteDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text(stringResource(R.string.personal_hub_delete_confirm_title), color = VColor.TextPrimary) },
        text = { Text(stringResource(R.string.personal_hub_delete_confirm_body), color = VColor.TextSecondary) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger)
            ) {
                Text(stringResource(R.string.personal_hub_delete), color = Color.White)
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
internal fun PersonalHubDialDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text(stringResource(R.string.personal_hub_call_confirm_title), color = VColor.TextPrimary) },
        text = { Text(stringResource(R.string.personal_hub_call_confirm_body), color = VColor.TextSecondary) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid)
            ) {
                Text(stringResource(R.string.personal_hub_open_dialer), color = onAccentSolid())
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.personal_hub_cancel), color = VColor.TextSecondary)
            }
        }
    )
}
