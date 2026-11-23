package com.example.ui.screens.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.data.repository.BatchExifInspection
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics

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

@Composable
fun VaultFabActionDialog(
    isDecoyActive: Boolean,
    onImportPhotosVideos: () -> Unit,
    onImportDocuments: () -> Unit,
    onWriteSecretNote: () -> Unit,
    onCreateAlbum: () -> Unit,
    onRecordVoiceNote: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenWallet: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Private Safe", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FabActionOptionCard(
                    icon = Icons.Default.Image,
                    title = "Import Photos & Videos",
                    subtitle = "Select from device gallery or internal storage",
                    onClick = onImportPhotosVideos
                )
                FabActionOptionCard(
                    icon = Icons.Default.Description,
                    title = "Import Files & Documents",
                    subtitle = "PDFs, archives, confidential office docs",
                    onClick = onImportDocuments
                )
                FabActionOptionCard(
                    icon = Icons.Default.NoteAdd,
                    title = "Write Secret Note",
                    subtitle = "Private passwords, text records, thoughts",
                    onClick = onWriteSecretNote
                )
                FabActionOptionCard(
                    icon = Icons.Default.CreateNewFolder,
                    title = "Create New Album",
                    subtitle = "Organize media into folders & nested subfolders",
                    onClick = onCreateAlbum
                )
                FabActionOptionCard(
                    icon = Icons.Default.Mic,
                    title = "Record Voice Note",
                    subtitle = "Confidential voice memo with live waveform",
                    onClick = onRecordVoiceNote
                )
                FabActionOptionCard(
                    icon = Icons.Default.DocumentScanner,
                    title = "Private Camera & Scan PDF",
                    subtitle = "Shoot photos & scan documents straight to vault",
                    onClick = onOpenCamera
                )
                FabActionOptionCard(
                    icon = Icons.Default.Language,
                    title = "Private Browser",
                    subtitle = "Incognito web browsing & direct downloads",
                    onClick = onOpenBrowser
                )
                if (!isDecoyActive) {
                    FabActionOptionCard(
                        icon = Icons.Default.Key,
                        title = "Secret Wallet",
                        subtitle = "Encrypted logins, cards & TOTP authenticator",
                        onClick = onOpenWallet
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2
    )
}

@Composable
private fun FabActionOptionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = VColor.AccentSolid)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(subtitle, color = VColor.TextSecondary, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun CreateSecretNoteDialog(
    onSave: (title: String, body: String) -> Unit,
    onDismiss: () -> Unit
) {
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Secret Note", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    label = { Text("Title") },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteBody,
                    onValueChange = { noteBody = it },
                    label = { Text("Note Content") },
                    minLines = 4,
                    maxLines = 8,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(noteTitle.ifBlank { "Untitled Note" }, noteBody) }) {
                Text("Save to Vault", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2
    )
}

@Composable
fun CreateAlbumOrSubfolderDialog(
    initialParentFolder: String?,
    availableParents: List<String>,
    onCreate: (parentFolder: String?, leafName: String) -> Unit,
    onDismiss: () -> Unit
) {
    var albumName by remember { mutableStateOf("") }
    var selectedParent by remember(initialParentFolder) {
        mutableStateOf(initialParentFolder?.takeIf { it.isNotBlank() && it != "Default" })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (selectedParent != null) "Create Subfolder in $selectedParent" else "Create New Album",
                color = VColor.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = albumName,
                    onValueChange = { albumName = it },
                    label = { Text("Album Name") },
                    placeholder = { Text("e.g. Travel, Receipts, 2026") },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                    modifier = Modifier.fillMaxWidth().testTag("create_album_name_input")
                )

                Text("Parent Folder (Optional Nesting)", style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedParent == null,
                        onClick = { selectedParent = null },
                        label = { Text("Root", fontSize = 11.sp) },
                        colors = VaultThemeDefaults.filterChipColors(
                            containerColor = VColor.Surface1,
                            selectedContainerColor = VColor.AccentSolid,
                            selectedLabelColor = Color.White
                        )
                    )
                    availableParents.filter { it != "Default" }.take(3).forEach { parent ->
                        FilterChip(
                            selected = selectedParent == parent,
                            onClick = { selectedParent = parent },
                            label = { Text(parent.substringAfterLast('/'), fontSize = 11.sp) },
                            colors = VaultThemeDefaults.filterChipColors(
                                containerColor = VColor.Surface1,
                                selectedContainerColor = VColor.AccentSolid,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val clean = albumName.trim()
                    if (clean.isNotBlank()) {
                        onCreate(selectedParent, clean)
                    }
                },
                modifier = Modifier.testTag("confirm_create_album_button")
            ) {
                Text("Create", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2
    )
}

@Composable
fun MoveToAlbumDialog(
    selectedCount: Int,
    allFolders: List<String>,
    onMoveToFolder: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var customFolder by remember { mutableStateOf("") }
    val availableFolders = (allFolders + listOf("Default", "Personal", "Work", "Archive")).distinct()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Move $selectedCount Item(s) to Album", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Select destination album:", color = VColor.TextSecondary, fontSize = 13.sp)
                availableFolders.forEach { folderName ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onMoveToFolder(folderName) },
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Folder, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(folderName, color = VColor.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = customFolder,
                    onValueChange = { customFolder = it },
                    placeholder = { Text("Or type path e.g. Work/Taxes...") },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            if (customFolder.isNotBlank()) {
                TextButton(onClick = { onMoveToFolder(customFolder.trim()) }) {
                    Text("Move to New Album", color = VColor.AccentSolid)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2
    )
}

@Composable
fun AlbumUnlockPinDialog(
    album: VaultAlbumEntity,
    onVerifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = VColor.AccentSolid)
                Text("Unlock \"${album.leafName()}\"", color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter the 4–8 digit album PIN to view its files and subfolders.",
                    color = VColor.TextSecondary,
                    fontSize = 13.sp
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { next ->
                        pin = next.filter { it.isDigit() }.take(8)
                        errorMsg = null
                    },
                    label = { Text("Album PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                    modifier = Modifier.fillMaxWidth().testTag("album_unlock_pin_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = VColor.Danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pin.length < 4) {
                        errorMsg = "Enter at least 4 digits"
                    } else if (onVerifyPin(pin)) {
                        Haptics.tick()
                        onUnlocked()
                    } else {
                        errorMsg = "Incorrect album PIN"
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
                modifier = Modifier.testTag("album_unlock_confirm_button")
            ) {
                Text("Unlock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2
    )
}

@Composable
fun AlbumPinLockConfigDialog(
    folderName: String,
    isCurrentlyLocked: Boolean,
    onSetPin: (String) -> Unit,
    onRemovePin: () -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isCurrentlyLocked) "Manage PIN Lock: $folderName" else "Set Album PIN Lock",
                color = VColor.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Requires a 4–8 digit PBKDF2-HMAC-SHA256 PIN before opening this album or previewing its thumbnails.",
                    color = VColor.TextSecondary,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter { c -> c.isDigit() }.take(8)
                        errorMsg = null
                    },
                    label = { Text("New Album PIN (4–8 digits)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                    modifier = Modifier.fillMaxWidth().testTag("album_set_pin_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        confirmPin = it.filter { c -> c.isDigit() }.take(8)
                        errorMsg = null
                    },
                    label = { Text("Confirm Album PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(text = errorMsg!!, color = VColor.Danger, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                if (isCurrentlyLocked) {
                    OutlinedButton(
                        onClick = {
                            Haptics.tick()
                            onRemovePin()
                        },
                        border = BorderStroke(1.dp, VColor.Danger.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = VColor.Danger),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Remove Album PIN Lock")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin.length < 4 -> errorMsg = "PIN must be at least 4 digits"
                        pin != confirmPin -> errorMsg = "PIN entries do not match"
                        else -> {
                            Haptics.tick()
                            onSetPin(pin)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
                modifier = Modifier.testTag("album_save_pin_button")
            ) {
                Text("Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2
    )
}

@Composable
fun BatchExifScrubDialog(
    selectedPhotos: List<VaultMediaItem>,
    onInspect: suspend (List<VaultMediaItem>) -> BatchExifInspection,
    onScrub: (List<VaultMediaItem>) -> Unit,
    onDismiss: () -> Unit
) {
    var inspection by remember { mutableStateOf<BatchExifInspection?>(null) }

    LaunchedEffect(selectedPhotos) {
        inspection = onInspect(selectedPhotos)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.LocationOff, contentDescription = null, tint = VColor.AccentSolid)
                Text("Strip EXIF Metadata", color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("batch_exif_scrub_dialog")
            ) {
                val stats = inspection
                if (stats == null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = VColor.AccentSolid)
                        Text("Inspecting ${selectedPhotos.size} selected photo(s)...", color = VColor.TextSecondary, fontSize = 13.sp)
                    }
                } else {
                    Surface(
                        color = VColor.Surface1,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VColor.Outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Photos scanned", color = VColor.TextSecondary, fontSize = 12.sp)
                                Text("${stats.totalPhotos}", color = VColor.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.LocationOff, contentDescription = null, tint = if (stats.photosWithGps > 0) VColor.Danger else VColor.Success, modifier = Modifier.size(14.dp))
                                    Text("With GPS coordinates", color = VColor.TextSecondary, fontSize = 12.sp)
                                }
                                Text(
                                    text = "${stats.photosWithGps}",
                                    color = if (stats.photosWithGps > 0) VColor.Danger else VColor.Success,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(14.dp))
                                    Text("With camera / device tags", color = VColor.TextSecondary, fontSize = 12.sp)
                                }
                                Text(
                                    text = "${stats.photosWithCameraTags}",
                                    color = VColor.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    Text(
                        text = "Scrubbing strips GPS coordinates, camera make/model, timestamps, and serial metadata from JPEG photos and re-seals internal blobs seamlessly.",
                        color = VColor.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    Haptics.tick()
                    onScrub(selectedPhotos)
                },
                enabled = inspection != null && selectedPhotos.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_scrub_exif_button")
            ) {
                Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Scrub EXIF Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2
    )
}
