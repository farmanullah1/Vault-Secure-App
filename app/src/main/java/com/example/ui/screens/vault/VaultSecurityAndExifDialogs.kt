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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.data.repository.BatchExifInspection
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import java.util.Locale

@Composable
fun AlbumUnlockPinDialog(
    album: VaultAlbumEntity,
    onVerifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = VColor.AccentSolid)
                Text(stringResource(R.string.sec_dlg_unlock_album_fmt, album.leafName()), color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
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
                    text = stringResource(R.string.sec_dlg_unlock_album_body),
                    color = VColor.TextSecondary,
                    fontSize = 13.sp
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { next ->
                        pin = next.filter { it.isDigit() }.take(8)
                        errorMsg = null
                    },
                    label = { Text(stringResource(R.string.sec_dlg_album_pin_label)) },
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
                        errorMsg = context.getString(R.string.sec_dlg_err_min_digits)
                    } else if (onVerifyPin(pin)) {
                        Haptics.tick()
                        onUnlocked()
                    } else {
                        errorMsg = context.getString(R.string.sec_dlg_err_wrong_pin)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("album_unlock_confirm_button")
            ) {
                Text(stringResource(R.string.sec_dlg_unlock))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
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
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isCurrentlyLocked) {
                    stringResource(R.string.sec_dlg_manage_pin_fmt, folderName)
                } else {
                    stringResource(R.string.sec_dlg_set_pin_title)
                },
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
                    text = stringResource(R.string.sec_dlg_set_pin_body),
                    color = VColor.TextSecondary,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter { c -> c.isDigit() }.take(8)
                        errorMsg = null
                    },
                    label = { Text(stringResource(R.string.sec_dlg_new_pin_label)) },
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
                    label = { Text(stringResource(R.string.sec_dlg_confirm_pin_label)) },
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
                        modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch)
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.sec_dlg_remove_pin))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin.length < 4 -> errorMsg = context.getString(R.string.sec_dlg_err_pin_short)
                        pin != confirmPin -> errorMsg = context.getString(R.string.sec_dlg_err_pin_mismatch)
                        else -> {
                            Haptics.tick()
                            onSetPin(pin)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("album_save_pin_button")
            ) {
                Text(stringResource(R.string.sec_dlg_save_pin))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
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
                Text(stringResource(R.string.sec_dlg_exif_title), color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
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
                        Text(stringResource(R.string.sec_dlg_exif_inspecting_fmt, selectedPhotos.size), color = VColor.TextSecondary, fontSize = 13.sp)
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
                                Text(stringResource(R.string.sec_dlg_exif_scanned), color = VColor.TextSecondary, fontSize = 12.sp)
                                Text("${stats.totalPhotos}", color = VColor.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.LocationOff, contentDescription = null, tint = if (stats.photosWithGps > 0) VColor.Danger else VColor.Success, modifier = Modifier.size(14.dp))
                                    Text(stringResource(R.string.sec_dlg_exif_with_gps), color = VColor.TextSecondary, fontSize = 12.sp)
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
                                    Text(stringResource(R.string.sec_dlg_exif_with_camera), color = VColor.TextSecondary, fontSize = 12.sp)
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
                        val noGpsText = stringResource(R.string.sec_dlg_exif_no_gps)
                        val embeddedText = stringResource(R.string.sec_dlg_exif_embedded_tags)
                        Surface(
                            color = VColor.Surface1,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, VColor.Outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(stringResource(R.string.sec_dlg_exif_preview_header), color = VColor.AccentSolid, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                stats.sampleDetails.forEach { (name, exif) ->
                                    val gpsPart = if (exif.hasGps && exif.latitude != null && exif.longitude != null) {
                                        String.format(Locale.US, "GPS %.4f, %.4f", exif.latitude, exif.longitude)
                                    } else {
                                        noGpsText
                                    }
                                    val camPart = exif.cameraMakeModel ?: exif.dateTime ?: embeddedText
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
                        text = stringResource(R.string.sec_dlg_exif_footer),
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
                Text(stringResource(R.string.sec_dlg_exif_scrub_now))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2
    )
}
