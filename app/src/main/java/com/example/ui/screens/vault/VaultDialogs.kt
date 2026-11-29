package com.example.ui.screens.vault

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VColor

@Composable
fun VaultImportChoiceDialog(
    onSelectMode: (isMove: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import to Private Safe", color = VColor.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Choose how you would like to secure the selected media files:",
                    color = VColor.TextSecondary,
                    fontSize = 13.sp
                )
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectMode(false) },
                    colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                    border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Copy to Safe", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                        Text("Duplicates file into the vault folder. Original remains in gallery.", color = VColor.TextSecondary, fontSize = 12.sp)
                    }
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectMode(true) },
                    colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                    border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Move to Safe (Recommended)", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                        Text("Moves file to safe and deletes original, removing it from gallery index.", color = VColor.TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2
    )
}

@Composable
fun BatchDeleteConfirmDialog(
    count: Int,
    retentionDays: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Move $count Items to Trash?", color = VColor.TextPrimary) },
        text = {
            Text(
                "Selected items will be moved to the Recycle Bin and can be restored within $retentionDays days.",
                color = VColor.TextSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Move to Trash", color = VColor.Danger, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface1
    )
}

@Composable
fun EmptyTrashConfirmDialog(
    secureShred: Boolean,
    onSecureShredChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Empty Recycle Bin?", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "All files in the Recycle Bin will be permanently removed. This action cannot be undone.",
                    color = VColor.TextSecondary,
                    fontSize = 13.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSecureShredChange(!secureShred) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = secureShred,
                        onCheckedChange = onSecureShredChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = VColor.Danger,
                            uncheckedColor = VColor.OutlineStrong,
                            checkmarkColor = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text("Secure Shred", color = VColor.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Overwrite file contents with random bytes before deletion", color = VColor.TextSecondary, fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Permanently Delete All", color = VColor.Danger, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface1
    )
}

@Composable
fun SinglePurgeConfirmDialog(
    fileName: String,
    secureShred: Boolean,
    onSecureShredChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Permanently Delete?", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Permanently delete \"$fileName\"? This cannot be recovered.", color = VColor.TextSecondary, fontSize = 13.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSecureShredChange(!secureShred) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = secureShred,
                        onCheckedChange = onSecureShredChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = VColor.Danger,
                            uncheckedColor = VColor.OutlineStrong,
                            checkmarkColor = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Secure Shred (Zero-fill overwrite)", color = VColor.TextPrimary, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete Forever", color = VColor.Danger, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface1
    )
}

@Composable
fun BatchPurgeConfirmDialog(
    count: Int,
    secureShred: Boolean,
    onSecureShredChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete $count Items Forever?", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("These files will be permanently deleted and cannot be recovered.", color = VColor.TextSecondary, fontSize = 13.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSecureShredChange(!secureShred) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = secureShred,
                        onCheckedChange = onSecureShredChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = VColor.Danger,
                            uncheckedColor = VColor.OutlineStrong,
                            checkmarkColor = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Secure Shred (Zero-fill overwrite)", color = VColor.TextPrimary, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete Forever", color = VColor.Danger, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface1
    )
}
