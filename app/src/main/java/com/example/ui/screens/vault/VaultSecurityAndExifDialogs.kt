package com.example.ui.screens.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.data.repository.BatchExifInspection
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics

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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                errorMsg?.let { msg ->
                    Text(
                        text = msg,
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
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("album_unlock_confirm_button")
            ) {
                Text("Unlock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                errorMsg?.let { msg ->
                    Text(text = msg, color = VColor.Danger, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("album_save_pin_button")
            ) {
                Text("Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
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
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("batch_exif_scrub_dialog")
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

                    if (stats.sampleDetails.isNotEmpty()) {
                        Surface(
                            color = VColor.Surface1,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, VColor.Outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Detected metadata preview", color = VColor.AccentSolid, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                stats.sampleDetails.forEach { (name, exif) ->
                                    val gpsPart = if (exif.hasGps && exif.latitude != null && exif.longitude != null) {
                                        java.lang.String.format(java.util.Locale.US, "GPS %.4f, %.4f", exif.latitude, exif.longitude)
                                    } else {
                                        "No GPS"
                                    }
                                    val camPart = exif.cameraMakeModel ?: exif.dateTime ?: "Embedded tags"
                                    Text(
                                        text = "$name — $gpsPart • $camPart",
                                        color = if (exif.hasGps) VColor.Danger else VColor.TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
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
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("confirm_scrub_exif_button")
            ) {
                Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Scrub EXIF Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2
    )
}
