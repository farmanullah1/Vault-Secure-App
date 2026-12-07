package com.example.ui.screens.vault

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults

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
                    icon = Icons.AutoMirrored.Filled.NoteAdd,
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
    isLinkMode: Boolean = false,
    onMoveToFolder: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var customFolder by remember { mutableStateOf("") }
    val availableFolders = (allFolders + listOf("Default", "Personal", "Work", "Archive")).distinct()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isLinkMode) "Link $selectedCount Item(s) to Album" else "Move $selectedCount Item(s) to Album",
                color = VColor.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isLinkMode) "Items stay in their current album and also appear in:" else "Select destination album:",
                    color = VColor.TextSecondary,
                    fontSize = 13.sp
                )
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
                    Text(if (isLinkMode) "Link to New Album" else "Move to New Album", color = VColor.AccentSolid)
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
