package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.VColor
import com.example.ui.theme.contrastingOnColor
import com.example.ui.util.Haptics
import com.example.viewmodel.VaultViewModel

@Composable
fun FirstTimeSetupDialog(
    viewModel: VaultViewModel,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val securityManager = viewModel.securityManager

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    var selectedFolderUri by remember {
        mutableStateOf(securityManager.vaultFolderUri)
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (isGranted) {
            viewModel.messenger.show("Notification permission granted")
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.setVaultFolder(uri)
            selectedFolderUri = uri.toString()
            viewModel.messenger.show("Vault storage folder selected")
        }
    }

    Dialog(
        onDismissRequest = {}, // Do not dismiss on click outside
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .testTag("first_time_setup_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(VColor.AccentSolid.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Shield",
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Welcome to Private Safe",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary
                )

                Text(
                    text = "Pick your comfort theme, grant status notifications, and choose a folder on your device.",
                    fontSize = 13.sp,
                    color = VColor.TextSecondary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
                )

                // Quick Light / Dark / Sepia / Dusk preset strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        Triple("AMOLED", com.example.ui.theme.ThemeMode.DARK) {
                            viewModel.selectDarkSurfaceStyle(com.example.ui.theme.DarkSurfaceStyle.AMOLED)
                        },
                        Triple("Dusk", com.example.ui.theme.ThemeMode.DARK) {
                            viewModel.selectDarkSurfaceStyle(com.example.ui.theme.DarkSurfaceStyle.MIDNIGHT_DUSK)
                        },
                        Triple("Daylight", com.example.ui.theme.ThemeMode.LIGHT) {
                            viewModel.selectLightSurfaceStyle(com.example.ui.theme.LightSurfaceStyle.DAYLIGHT)
                        },
                        Triple("Sepia", com.example.ui.theme.ThemeMode.LIGHT) {
                            viewModel.selectLightSurfaceStyle(com.example.ui.theme.LightSurfaceStyle.WARM_SEPIA)
                        }
                    ).forEach { (label, mode, applySurface) ->
                        OutlinedButton(
                            onClick = {
                                Haptics.tick()
                                viewModel.selectThemeMode(mode)
                                applySurface()
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, VColor.OutlineStrong),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = VColor.TextPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Text(label, fontSize = 11.sp, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                // Requirement 1: Notification Permission (Android 13+)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (hasNotificationPermission) Icons.Default.CheckCircle else Icons.Default.Notifications,
                            contentDescription = null,
                            tint = if (hasNotificationPermission) VColor.AccentSolid else VColor.TextSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notifications", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary)
                            Text("Shows import progress and music player controls", fontSize = 11.sp, color = VColor.TextSecondary)
                        }
                        if (!hasNotificationPermission) {
                            OutlinedButton(
                                onClick = {
                                    Haptics.tick()
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        hasNotificationPermission = true
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, VColor.OutlineStrong),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = VColor.AccentSolid),
                                modifier = Modifier
                                    .heightIn(min = Dimens.Touch)
                                    .testTag("grant_notification_button")
                            ) {
                                Text("Allow", fontSize = 12.sp, color = VColor.AccentSolid, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Text("Granted", fontSize = 12.sp, color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Requirement 2: Storage Folder (SAF with .nomedia)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(VColor.Outline))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (selectedFolderUri != null) Icons.Default.CheckCircle else Icons.Default.Folder,
                            contentDescription = null,
                            tint = if (selectedFolderUri != null) VColor.AccentSolid else VColor.TextSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Vault Storage Folder", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary)
                            val pathPreview = selectedFolderUri?.let { Uri.parse(it).lastPathSegment } ?: "Pick folder on SD card or phone"
                            Text(pathPreview, fontSize = 11.sp, color = VColor.TextSecondary, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { Haptics.tick(); folderPicker.launch(null) },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, VColor.OutlineStrong),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = VColor.AccentSolid),
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .testTag("select_vault_folder_button")
                        ) {
                            Text(if (selectedFolderUri != null) "Change" else "Choose", fontSize = 12.sp, color = VColor.AccentSolid, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Enter Vault Button
                val onAccent = contrastingOnColor(LocalVaultColors.current.accentA)
                Button(
                    onClick = {
                        Haptics.tick()
                        securityManager.isFirstTimeSetupDone = true
                        viewModel.ensureNoMedia()
                        onComplete()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(VColor.Accent)
                        .testTag("finish_first_time_setup_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                ) {
                    Text(
                        text = "Enter Private Safe",
                        color = onAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
