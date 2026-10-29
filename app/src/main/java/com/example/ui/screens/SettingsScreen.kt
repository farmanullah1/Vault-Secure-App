package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LockPerson
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.example.ui.theme.Dimens
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SimCard
import com.example.security.DisguiseMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.BiometricHelper
import com.example.security.PinSecurityManager
import com.example.ui.components.PinChangeDialog
import com.example.ui.theme.DarkCarbon
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextDim
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.VaultEmerald
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

@Composable
fun SettingsScreen(
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val securityManager = viewModel.securityManager
    val hasNoMedia by viewModel.hasNoMedia.collectAsState()

    var showSafeResetDialog by remember { mutableStateOf(false) }
    var showHelplineDialog by remember { mutableStateOf(false) }
    var showAboutPrivacyDialog by remember { mutableStateOf(false) }
    var showAutoLockDialog by remember { mutableStateOf(false) }
    var showPinChangeDialog by remember { mutableStateOf(false) }
    var showDecoyPinDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var biometricEnabled by remember { mutableStateOf(securityManager.isBiometricEnabled) }
    var flagSecureEnabled by remember { mutableStateOf(securityManager.isFlagSecureEnabled) }
    var goStraightToVault by remember { mutableStateOf(securityManager.goStraightToVault) }
    var hapticEnabled by remember { mutableStateOf(securityManager.isHapticEnabled) }
    var shuffleKeypadEnabled by remember { mutableStateOf(securityManager.isShuffleKeypadEnabled) }
    var currentAutoLock by remember { mutableIntStateOf(securityManager.autoLockSeconds) }
    var showDisguiseDialog by remember { mutableStateOf(false) }
    var experimentalCoversEnabled by remember { mutableStateOf(securityManager.isExperimentalCoversEnabled) }
    var currentDisguise by remember { mutableStateOf(securityManager.disguiseMode) }
    var flipToLockEnabled by remember { mutableStateOf(securityManager.isFlipToLockEnabled) }
    var lockOnScreenOff by remember { mutableStateOf(securityManager.isLockOnScreenOffEnabled) }
    var directPinLaunch by remember { mutableStateOf(securityManager.isDirectPinLaunchEnabled) }
    var shakeToLock by remember { mutableStateOf(securityManager.isShakeToLockEnabled) }
    var sensitiveActionReauth by remember { mutableStateOf(securityManager.isSensitiveActionReauthRequired) }

    // Spec 32: Intruder Photo Settings State
    var intruderPhotoEnabled by remember { mutableStateOf(securityManager.isIntruderPhotoEnabled) }
    var intruderThreshold by remember { mutableIntStateOf(securityManager.intruderThreshold) }
    var captureOnBiometricFailure by remember { mutableStateOf(securityManager.isCaptureOnBiometricFailureEnabled) }
    var intruderRetention by remember { mutableIntStateOf(securityManager.intruderRetentionCount) }
    var showThresholdDialog by remember { mutableStateOf(false) }
    var showRetentionDialog by remember { mutableStateOf(false) }
    var isTestingCapture by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    val unseenIntruderCount by viewModel.unseenIntruderCount.collectAsState()

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            intruderPhotoEnabled = true
            securityManager.isIntruderPhotoEnabled = true
            viewModel.messenger.show("Intruder photo enabled")
        } else {
            intruderPhotoEnabled = false
            securityManager.isIntruderPhotoEnabled = false
            viewModel.messenger.show("Camera permission denied; attempts logged without photo", isError = true)
        }
    }

    // Spec 33: Playback Privacy Settings State
    var stopOnHeadphoneDisconnect by remember { mutableStateOf(securityManager.isStopOnHeadphoneDisconnectEnabled) }
    var setVolumeZeroOnDisconnect by remember { mutableStateOf(securityManager.isSetVolumeZeroOnDisconnectEnabled) }
    var showResumeBanner by remember { mutableStateOf(securityManager.isShowResumeBannerEnabled) }
    var pauseAudioOnLock by remember { mutableStateOf(securityManager.isPauseAudioOnLockEnabled) }
    var autoResumeAfterUnlock by remember { mutableStateOf(securityManager.isAutoResumeAfterUnlockEnabled) }
    var defaultLoopMode by remember { mutableIntStateOf(securityManager.defaultLoopMode) }
    var showLoopDialog by remember { mutableStateOf(false) }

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

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        viewModel.messenger.show(if (isGranted) "Notification permission granted" else "Permission denied", isError = !isGranted)
    }

    val autoLockOptions = listOf(
        Pair(PinSecurityManager.AUTO_LOCK_IMMEDIATE, stringResource(R.string.auto_lock_immediate)),
        Pair(PinSecurityManager.AUTO_LOCK_1_MIN, stringResource(R.string.auto_lock_1_min)),
        Pair(PinSecurityManager.AUTO_LOCK_2_MIN, stringResource(R.string.auto_lock_2_min)),
        Pair(PinSecurityManager.AUTO_LOCK_5_MIN, stringResource(R.string.auto_lock_5_min)),
        Pair(PinSecurityManager.AUTO_LOCK_30_MIN, stringResource(R.string.auto_lock_30_min)),
        Pair(PinSecurityManager.AUTO_LOCK_ON_APP_CLOSE, stringResource(R.string.auto_lock_until_closed))
    )

    fun getAutoLockLabel(seconds: Int): String {
        return when (seconds) {
            PinSecurityManager.AUTO_LOCK_IMMEDIATE -> context.getString(R.string.auto_lock_immediate)
            PinSecurityManager.AUTO_LOCK_1_MIN -> context.getString(R.string.auto_lock_1_min)
            PinSecurityManager.AUTO_LOCK_2_MIN -> context.getString(R.string.auto_lock_2_min)
            PinSecurityManager.AUTO_LOCK_5_MIN -> context.getString(R.string.auto_lock_5_min)
            PinSecurityManager.AUTO_LOCK_30_MIN -> context.getString(R.string.auto_lock_30_min)
            PinSecurityManager.AUTO_LOCK_ON_APP_CLOSE -> context.getString(R.string.auto_lock_until_closed)
            else -> "$seconds seconds"
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.setVaultFolder(uri)
            viewModel.messenger.show("Vault folder configured")
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Search Header (Spec v6 §5.7)
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_search_input"),
                placeholder = { Text("Search settings (PIN, auto-lock, volume...)", color = TextMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VaultEmerald,
                    unfocusedBorderColor = SurfaceBorder,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite,
                    cursorColor = VaultEmerald
                )
            )
        }

        // Vault Storage Configuration
        item {
            Text(
                text = "STORAGE & PROTECTION",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextDim,
                letterSpacing = 1.sp
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(SurfaceBorder))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VaultEmerald.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.Folder, contentDescription = null, tint = VaultEmerald)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Vault Folder", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextWhite)
                            val folderUri = viewModel.repository.getVaultFolderUri()
                            val pathText = folderUri?.lastPathSegment ?: "Not configured (Default Internal)"
                            Text(text = pathText, fontSize = 12.sp, color = TextMuted, maxLines = 1)
                        }
                        Button(
                            onClick = { folderPicker.launch(null) },
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Change", color = TextWhite, fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (hasNoMedia) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (hasNoMedia) VaultEmerald else DangerRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (hasNoMedia) ".nomedia Active (Hidden from Gallery)" else ".nomedia Missing",
                                fontSize = 13.sp,
                                color = if (hasNoMedia) VaultEmerald else DangerRed,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        if (!hasNoMedia) {
                            TextButton(onClick = { viewModel.ensureNoMedia() }) {
                                Text("Fix Now", color = VaultEmerald)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { viewModel.navigateTo(Screen.GalleryChecklist) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_checklist_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DarkCarbon)
                    ) {
                        Icon(imageVector = Icons.Default.FactCheck, contentDescription = null, tint = VaultEmerald)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Gallery Visibility Checklist", color = TextWhite, fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = { viewModel.navigateTo(Screen.Duplicates) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_duplicates_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DarkCarbon)
                    ) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = VaultEmerald)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Find & Remove Duplicates", color = TextWhite, fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = {
                            viewModel.syncFolder()
                            viewModel.messenger.show("Vault synced with storage")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_folder_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DarkCarbon)
                    ) {
                        Icon(imageVector = Icons.Default.Sync, contentDescription = null, tint = TextMuted)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Rescan & Sync Media Files", color = TextMuted, fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = { viewModel.navigateTo(Screen.Diagnostics) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_diagnostics_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DarkCarbon)
                    ) {
                        Icon(imageVector = Icons.Default.BugReport, contentDescription = null, tint = VaultEmerald)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("System Diagnostics & Logs", color = TextWhite, fontSize = 13.sp)
                    }
                }
            }
        }

        // Permissions Live Status Section (Spec 9.8 & 16)
        item {
            Text(
                text = "PERMISSIONS & ACCESS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextDim,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(SurfaceBorder))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Item 1: Folder Access
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Folder, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Folder Access (SAF)", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                val folderUri = securityManager.vaultFolderUri
                                Text(
                                    if (folderUri != null) "Granted: ${Uri.parse(folderUri).lastPathSegment}" else "Missing • Select vault folder",
                                    fontSize = 12.sp,
                                    color = if (folderUri != null) VaultEmerald else DangerRed
                                )
                            }
                        }
                        Button(
                            onClick = { folderPicker.launch(null) },
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceBorder),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(if (securityManager.vaultFolderUri != null) "Change" else "Grant", color = TextWhite, fontSize = 12.sp)
                        }
                    }

                    // Item 2: Notifications
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Notifications", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text(
                                    if (hasNotificationPermission) "Granted • Background audio & scan ETA" else "Not granted • Optional",
                                    fontSize = 12.sp,
                                    color = if (hasNotificationPermission) VaultEmerald else TextMuted
                                )
                            }
                        }
                        if (!hasNotificationPermission) {
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        hasNotificationPermission = true
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SurfaceBorder),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Grant", color = TextWhite, fontSize = 12.sp)
                            }
                        }
                    }

                    // Item 3: Biometrics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Fingerprint, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Biometrics Status", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                val available = BiometricHelper.isBiometricAvailable(context)
                                Text(
                                    if (available) "Hardware enrolled & ready" else "Hardware unavailable or not enrolled",
                                    fontSize = 12.sp,
                                    color = TextMuted
                                )
                            }
                        }
                    }

                    // Review Full Permissions Setup
                    Button(
                        onClick = { viewModel.navigateTo(Screen.FirstTimePermissions) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DarkCarbon)
                    ) {
                        Icon(imageVector = Icons.Default.FactCheck, contentDescription = null, tint = VaultEmerald)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Re-open Permissions Setup Wizard", color = TextWhite, fontSize = 13.sp)
                    }
                }
            }
        }

        // Security Preferences & Auto-Lock Options
        item {
            Text(
                text = "SECURITY & AUTO-LOCK",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextDim,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(SurfaceBorder))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Auto-Lock Timing Option (Immediate, 1m, 2m, 5m, 30m, On App Close)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAutoLockDialog = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.LockClock, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Auto-Lock Timeout", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Tap to change lock timeout behavior", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Text(
                            text = getAutoLockLabel(currentAutoLock),
                            color = VaultEmerald,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("auto_lock_label")
                        )
                    }

                    // Change Master PIN
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPinChangeDialog = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.LockReset, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Change Master PIN", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Update your 4-6 digit master vault code", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Button(
                            onClick = { showPinChangeDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceBorder),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Update", color = TextWhite, fontSize = 12.sp)
                        }
                    }

                    // Decoy PIN Setup
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDecoyPinDialog = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.VisibilityOff, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Decoy PIN Safe", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text(
                                    if (securityManager.isDecoyPinSetup) "Decoy PIN Active • Opens empty safe" else "Configure secondary decoy PIN",
                                    fontSize = 12.sp,
                                    color = TextMuted
                                )
                            }
                        }
                        Button(
                            onClick = { showDecoyPinDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceBorder),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(if (securityManager.isDecoyPinSetup) "Manage" else "Set Up", color = TextWhite, fontSize = 12.sp)
                        }
                    }

                    // Biometric Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Fingerprint, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Biometric Authentication", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Fingerprint / Face unlock prompt", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Switch(
                            checked = biometricEnabled,
                            onCheckedChange = {
                                biometricEnabled = it
                                securityManager.isBiometricEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // FLAG_SECURE Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Screen Privacy (FLAG_SECURE)", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Blocks screenshots & hides recent app preview", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Switch(
                            checked = flagSecureEnabled,
                            onCheckedChange = {
                                flagSecureEnabled = it
                                securityManager.isFlagSecureEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Direct Vault Entry Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Visibility, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Go Straight to Vault", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Skip carrier action panel after authentication", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Switch(
                            checked = goStraightToVault,
                            onCheckedChange = {
                                goStraightToVault = it
                                securityManager.goStraightToVault = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Haptic Feedback Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Vibration, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Haptic Feedback", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Tactile response on PIN keypad taps", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Switch(
                            checked = hapticEnabled,
                            onCheckedChange = {
                                hapticEnabled = it
                                securityManager.isHapticEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Keypad Shuffle Switch (Anti-shoulder surfing)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Shuffle, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Shuffle Keypad Numbers", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Randomizes digit positions to prevent smudge guessing", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Switch(
                            checked = shuffleKeypadEnabled,
                            onCheckedChange = {
                                shuffleKeypadEnabled = it
                                securityManager.isShuffleKeypadEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Cover Disguise Selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDisguiseDialog = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = when (currentDisguise) {
                                    DisguiseMode.CALCULATOR -> Icons.Default.Calculate
                                    DisguiseMode.NOTES -> Icons.Default.EditNote
                                    else -> Icons.Default.SimCard
                                },
                                contentDescription = null,
                                tint = VaultEmerald
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Cover Disguise Style", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text(
                                    when (currentDisguise) {
                                        DisguiseMode.CALCULATOR -> "Calculator • Math tool disguise"
                                        DisguiseMode.NOTES -> "My Notes • Daily scratchpad & checklist"
                                        else -> "SIM Service • Carrier utility disguise"
                                    },
                                    fontSize = 12.sp,
                                    color = TextMuted
                                )
                            }
                        }
                        Button(
                            onClick = { showDisguiseDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceBorder),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Switch", color = TextWhite, fontSize = 12.sp)
                        }
                    }

                    // Flip-to-Lock Panic
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.ScreenRotation, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Flip-to-Lock Panic", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Instantly lock vault when phone is turned face down", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Switch(
                            checked = flipToLockEnabled,
                            onCheckedChange = {
                                flipToLockEnabled = it
                                securityManager.isFlipToLockEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Lock on Screen-Off
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Lock on Screen-Off", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Automatically lock vault when power button or screen turns off", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Switch(
                            checked = lockOnScreenOff,
                            onCheckedChange = {
                                lockOnScreenOff = it
                                securityManager.isLockOnScreenOffEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Direct PIN Launch Intercept
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Password, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Direct PIN Launch Intercept", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Intercept app launch with PIN entry screen directly", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Switch(
                            checked = directPinLaunch,
                            onCheckedChange = {
                                directPinLaunch = it
                                securityManager.isDirectPinLaunchEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Shake-to-Lock Panic
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Vibration, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Shake-to-Lock Panic", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Instantly return to cover and lock on rapid shake", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Switch(
                            checked = shakeToLock,
                            onCheckedChange = {
                                shakeToLock = it
                                securityManager.isShakeToLockEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Sensitive Action Re-Auth
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Sensitive Action Re-Auth", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Require PIN verification for permanent deletion & export", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Switch(
                            checked = sensitiveActionReauth,
                            onCheckedChange = {
                                sensitiveActionReauth = it
                                securityManager.isSensitiveActionReauthRequired = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Intruder Logs Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.navigateTo(Screen.IntruderLogs) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Shield, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Intruder Attempt Log", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                val intruderCount = securityManager.getIntruderLogs().size
                                Text(
                                    if (intruderCount > 0) "$intruderCount unauthorized attempt(s) recorded" else "Clean • No break-in attempts detected",
                                    fontSize = 12.sp,
                                    color = if (intruderCount > 0) DangerRed else TextMuted
                                )
                            }
                        }
                        Button(
                            onClick = { viewModel.navigateTo(Screen.IntruderLogs) },
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceBorder),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("View", color = TextWhite, fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(
                        onClick = {
                            securityManager.autoLockSeconds = PinSecurityManager.AUTO_LOCK_1_MIN
                            currentAutoLock = PinSecurityManager.AUTO_LOCK_1_MIN
                            securityManager.isShuffleKeypadEnabled = true
                            shuffleKeypadEnabled = true
                            securityManager.isBiometricEnabled = true
                            biometricEnabled = true
                            securityManager.isFlipToLockEnabled = true
                            flipToLockEnabled = true
                            securityManager.isShakeToLockEnabled = true
                            shakeToLock = true
                            viewModel.messenger.show("Security settings reset to defaults")
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = VaultEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset this section", color = VaultEmerald, fontSize = 12.sp)
                    }
                }
            }
        }

        // Spec 32: Intruder Photo & Front Camera Security
        item {
            Text(
                text = "INTRUDER PHOTO & FRONT CAMERA (SPEC 32)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextDim,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(SurfaceBorder))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Intruder Photo Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.CameraAlt, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Intruder Front-Camera Photo", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Capture front-camera photo on failed PIN attempts", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Switch(
                            checked = intruderPhotoEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        intruderPhotoEnabled = true
                                        securityManager.isIntruderPhotoEnabled = true
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                } else {
                                    intruderPhotoEnabled = false
                                    securityManager.isIntruderPhotoEnabled = false
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Honest Privacy Disclaimer (Spec 32.2)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(DarkCarbon)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Transparency Notice: Android 12+ displays a system privacy dot when the camera is accessed. This app cannot hide system indicators or shutter sounds.",
                            fontSize = 11.sp,
                            color = TextDim,
                            lineHeight = 15.sp
                        )
                    }

                    // Capture Trigger Threshold
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showThresholdDialog = true }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Capture Trigger", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                            Text("Number of wrong attempts before photo", fontSize = 12.sp, color = TextMuted)
                        }
                        Text(
                            text = "After $intruderThreshold attempt(s)",
                            color = VaultEmerald,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Capture on Biometric Failure
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Capture on Fingerprint Mismatch", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                            Text("Also capture when biometric scan fails", fontSize = 12.sp, color = TextMuted)
                        }
                        Switch(
                            checked = captureOnBiometricFailure,
                            onCheckedChange = {
                                captureOnBiometricFailure = it
                                securityManager.isCaptureOnBiometricFailureEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Photo Retention Limit
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showRetentionDialog = true }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Photo Retention", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                            Text("Auto-prunes oldest captures beyond limit", fontSize = 12.sp, color = TextMuted)
                        }
                        Text(
                            text = if (intruderRetention == 0) "Unlimited" else "Latest $intruderRetention",
                            color = VaultEmerald,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Action Buttons: Test Photo & View Logs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                isTestingCapture = true
                                viewModel.intruderCaptureManager.testCapture(lifecycleOwner) { success, msg ->
                                    isTestingCapture = false
                                    viewModel.messenger.show(
                                        if (success) "Sample photo captured successfully!" else "Capture failed: $msg",
                                        isError = !success
                                    )
                                }
                            },
                            enabled = !isTestingCapture,
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.CameraAlt, contentDescription = null, tint = VaultEmerald, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isTestingCapture) "Capturing..." else "Test Photo", color = TextWhite, fontSize = 12.sp)
                        }

                        Button(
                            onClick = { viewModel.navigateTo(Screen.IntruderLogs) },
                            colors = ButtonDefaults.buttonColors(containerColor = if (unseenIntruderCount > 0) DangerRed.copy(alpha = 0.8f) else DarkCarbon),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Shield, contentDescription = null, tint = if (unseenIntruderCount > 0) TextWhite else VaultEmerald, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (unseenIntruderCount > 0) "Logs ($unseenIntruderCount New)" else "View Logs",
                                color = TextWhite,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Spec 33: Playback Rules: Loop, Headphone Disconnect, Phone Lock
        item {
            Text(
                text = "PLAYBACK & PRIVACY RULES (SPEC 33)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextDim,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(SurfaceBorder))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Headphone Disconnect Pause
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Headphones, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Stop on Headphone Disconnect", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Immediately pause playback when earphones unplug", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Switch(
                            checked = stopOnHeadphoneDisconnect,
                            onCheckedChange = {
                                stopOnHeadphoneDisconnect = it
                                securityManager.isStopOnHeadphoneDisconnectEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Set Volume to 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.VolumeMute, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Also Set Media Volume to 0", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Prevents media suddenly blasting out of phone speaker", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Switch(
                            checked = setVolumeZeroOnDisconnect,
                            onCheckedChange = {
                                setVolumeZeroOnDisconnect = it
                                securityManager.isSetVolumeZeroOnDisconnectEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Show Resume Banner
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show Resume Banner on Disconnect", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                            Text("Presents on-screen resume prompt after disconnect", fontSize = 12.sp, color = TextMuted)
                        }
                        Switch(
                            checked = showResumeBanner,
                            onCheckedChange = {
                                showResumeBanner = it
                                securityManager.isShowResumeBannerEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Pause Video on Phone Lock (Always on info per Spec 33.3)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pause Video on Phone Lock", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                            Text("Always on: Videos and slideshows pause when screen locks", fontSize = 12.sp, color = TextMuted)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(VaultEmerald.copy(alpha = 0.2f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Active", color = VaultEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Also Pause Audio on Lock (Spec 33.3)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Also Pause Music Audio on Lock", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                            Text("By default, music keeps playing; enable for strict privacy", fontSize = 12.sp, color = TextMuted)
                        }
                        Switch(
                            checked = pauseAudioOnLock,
                            onCheckedChange = {
                                pauseAudioOnLock = it
                                securityManager.isPauseAudioOnLockEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Auto-Resume After Unlock
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Resume After Unlock", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                            Text("Automatically continue playback after unlock", fontSize = 12.sp, color = TextMuted)
                        }
                        Switch(
                            checked = autoResumeAfterUnlock,
                            onCheckedChange = {
                                autoResumeAfterUnlock = it
                                securityManager.isAutoResumeAfterUnlockEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCarbon,
                                checkedTrackColor = VaultEmerald
                            )
                        )
                    }

                    // Default Loop Mode (Spec 33.1)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLoopDialog = true }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Repeat, contentDescription = null, tint = VaultEmerald)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Default Repeat Mode", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                                Text("Initial loop mode for video and audio players", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Text(
                            text = when (defaultLoopMode) {
                                1 -> "Loop One"
                                2 -> "Loop All"
                                else -> "Repeat Off"
                            },
                            color = VaultEmerald,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(
                        onClick = {
                            securityManager.isStopOnHeadphoneDisconnectEnabled = true
                            stopOnHeadphoneDisconnect = true
                            securityManager.isSetVolumeZeroOnDisconnectEnabled = true
                            setVolumeZeroOnDisconnect = true
                            securityManager.isPauseAudioOnLockEnabled = true
                            pauseAudioOnLock = true
                            securityManager.isShowResumeBannerEnabled = true
                            showResumeBanner = true
                            viewModel.messenger.show("Playback settings reset to defaults")
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = VaultEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset this section", color = VaultEmerald, fontSize = 12.sp)
                    }
                }
            }
        }

        // Carrier Helplines
        item {
            Text(
                text = "CARRIER DISGUISE HELPLINES",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextDim,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(SurfaceBorder))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Helpline Numbers", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                            Text("Jazz: ${securityManager.jazzHelpline} • Zong: ${securityManager.zongHelpline}", fontSize = 12.sp, color = TextMuted)
                        }
                        Button(
                            onClick = { showHelplineDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Edit", color = TextWhite, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // About & Honest Privacy Disclosure
        item {
            Text(
                text = "HONEST PRIVACY DISCLOSURE",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextDim,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAboutPrivacyDialog = true },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(SurfaceBorder))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = VaultEmerald)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("About Hidden Mode vs. Encryption", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextWhite)
                        Text("Important facts regarding .nomedia and storage visibility", fontSize = 12.sp, color = TextMuted)
                    }
                }
            }
        }

        // Danger Zone: Safe Reset
        item {
            Text(
                text = "RESET & DATA SAFETY",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = DangerRed,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DangerRedContainer.copy(alpha = 0.3f)),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(DangerRed.copy(alpha = 0.4f)))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Safe Reset App", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = DangerRed)
                    Text(
                        text = "Clears master PIN, security credentials, and app database. All media files in your storage folder remain completely untouched on disk.",
                        fontSize = 12.sp,
                        color = TextMuted,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                    Button(
                        onClick = { showSafeResetDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .testTag("safe_reset_button")
                    ) {
                        Icon(imageVector = Icons.Default.RestartAlt, contentDescription = null, tint = TextWhite)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reset Master PIN & App Data", color = TextWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Auto-Lock Option Picker Dialog
    if (showAutoLockDialog) {
        AlertDialog(
            onDismissRequest = { showAutoLockDialog = false },
            title = { Text("Auto-Lock Timeout", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    autoLockOptions.forEach { (seconds, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    currentAutoLock = seconds
                                    securityManager.autoLockSeconds = seconds
                                    showAutoLockDialog = false
                                    viewModel.messenger.show("Auto-lock updated: ${getAutoLockLabel(seconds)}")
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentAutoLock == seconds,
                                onClick = {
                                    currentAutoLock = seconds
                                    securityManager.autoLockSeconds = seconds
                                    showAutoLockDialog = false
                                    viewModel.messenger.show("Auto-lock updated: ${getAutoLockLabel(seconds)}")
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = VaultEmerald)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = label, color = TextWhite, fontSize = 13.sp)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAutoLockDialog = false }) {
                    Text(stringResource(R.string.cancel), color = TextMuted)
                }
            },
            containerColor = SurfaceElevated
        )
    }

    // Change Master PIN Dialog
    if (showPinChangeDialog) {
        PinChangeDialog(
            securityManager = securityManager,
            isDecoyMode = false,
            onSuccess = {
                showPinChangeDialog = false
                viewModel.messenger.show("Master PIN updated successfully")
            },
            onDismiss = { showPinChangeDialog = false }
        )
    }

    // Decoy PIN Dialog
    if (showDecoyPinDialog) {
        PinChangeDialog(
            securityManager = securityManager,
            isDecoyMode = true,
            onSuccess = {
                showDecoyPinDialog = false
                viewModel.messenger.show("Decoy PIN configured successfully")
            },
            onDismiss = { showDecoyPinDialog = false }
        )
    }

    // Honest Privacy Disclosure Dialog
    if (showAboutPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showAboutPrivacyDialog = false },
            title = { Text("About Privacy & Storage Model", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "• Hidden Mode vs. Encryption:\nThis app hides media from Android's MediaStore gallery indexing using standard .nomedia markers. It does NOT encrypt the files on disk. Anyone with a file manager or PC USB cable can still read the files in the directory.",
                        color = TextWhite,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "• Cloud Backups:\nPhotos previously synced to Google Photos stay in your cloud library until deleted there.",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "• Carrier Disguise:\nThis utility is not affiliated with or endorsed by Jazz, Zong, or any telecommunications carrier.",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "• Zero Network Permissions:\nThis app does not request or possess the INTERNET permission. No data ever leaves your device.",
                        color = VaultEmerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutPrivacyDialog = false }) {
                    Text("Understood", color = VaultEmerald)
                }
            },
            containerColor = SurfaceCard
        )
    }

    // Safe Reset Confirmation Dialog
    if (showSafeResetDialog) {
        AlertDialog(
            onDismissRequest = { showSafeResetDialog = false },
            title = { Text("Safe Reset Application?", color = TextWhite) },
            text = {
                Text(
                    "This will clear the app's master PIN and local media database index.\n\nIMPORTANT: Your actual photos, videos, and music files on the SD card/storage will NOT be deleted or altered.",
                    color = TextMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSafeResetDialog = false
                        viewModel.safeResetApp()
                        viewModel.messenger.show("App reset completed. Files intact on storage.")
                    }
                ) {
                    Text("Confirm Reset", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSafeResetDialog = false }) {
                    Text("Cancel", color = TextWhite)
                }
            },
            containerColor = SurfaceCard
        )
    }

    // Edit Helpline Numbers Dialog
    if (showHelplineDialog) {
        var jazzNum by remember { mutableStateOf(securityManager.jazzHelpline) }
        var zongNum by remember { mutableStateOf(securityManager.zongHelpline) }

        AlertDialog(
            onDismissRequest = { showHelplineDialog = false },
            title = { Text("Edit Carrier Helplines", color = TextWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = jazzNum,
                        onValueChange = { jazzNum = it },
                        label = { Text("Jazz Helpline") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = VaultEmerald
                        )
                    )
                    OutlinedTextField(
                        value = zongNum,
                        onValueChange = { zongNum = it },
                        label = { Text("Zong Helpline") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = VaultEmerald
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        securityManager.jazzHelpline = jazzNum
                        securityManager.zongHelpline = zongNum
                        showHelplineDialog = false
                    }
                ) {
                    Text("Save", color = VaultEmerald)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHelplineDialog = false }) {
                    Text(stringResource(R.string.cancel), color = TextMuted)
                }
            },
            containerColor = SurfaceCard
        )
    }

    // Cover Disguise Style Dialog
    if (showDisguiseDialog) {
        AlertDialog(
            onDismissRequest = { showDisguiseDialog = false },
            title = { Text("Select Cover Disguise", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Choose the decoy interface displayed whenever the app launches or locks.",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    // SIM Service Option (Sole Active Production Cover per R-07)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                currentDisguise = DisguiseMode.SIM_SERVICE
                                securityManager.disguiseMode = DisguiseMode.SIM_SERVICE
                                showDisguiseDialog = false
                                viewModel.messenger.show("Cover disguise set to SIM Service")
                            }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentDisguise == DisguiseMode.SIM_SERVICE,
                            onClick = {
                                currentDisguise = DisguiseMode.SIM_SERVICE
                                securityManager.disguiseMode = DisguiseMode.SIM_SERVICE
                                showDisguiseDialog = false
                                viewModel.messenger.show("Cover disguise set to SIM Service")
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = VaultEmerald)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("SIM Service (Active Cover)", color = TextWhite, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Carrier utility with Jazz & Zong rows", color = TextMuted, fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Experimental Covers Toggle (R-07)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkCarbon)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Experimental Covers", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text("Show Calculator & Notes covers", color = TextMuted, fontSize = 11.sp)
                            }
                            Switch(
                                checked = experimentalCoversEnabled,
                                onCheckedChange = {
                                    experimentalCoversEnabled = it
                                    securityManager.isExperimentalCoversEnabled = it
                                    if (!it) {
                                        currentDisguise = DisguiseMode.SIM_SERVICE
                                        securityManager.disguiseMode = DisguiseMode.SIM_SERVICE
                                    }
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = VaultEmerald, checkedTrackColor = VaultEmerald.copy(alpha = 0.5f))
                            )
                        }
                    }

                    if (experimentalCoversEnabled) {
                        // Calculator Option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    currentDisguise = DisguiseMode.CALCULATOR
                                    securityManager.disguiseMode = DisguiseMode.CALCULATOR
                                    showDisguiseDialog = false
                                    viewModel.messenger.show("Cover disguise set to Calculator")
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentDisguise == DisguiseMode.CALCULATOR,
                                onClick = {
                                    currentDisguise = DisguiseMode.CALCULATOR
                                    securityManager.disguiseMode = DisguiseMode.CALCULATOR
                                    showDisguiseDialog = false
                                    viewModel.messenger.show("Cover disguise set to Calculator")
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = VaultEmerald)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Calculator (Experimental)", color = TextWhite, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("Working calculator; enter PIN followed by '='", color = TextMuted, fontSize = 12.sp)
                            }
                        }

                        // Notes Disguise Option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    currentDisguise = DisguiseMode.NOTES
                                    securityManager.disguiseMode = DisguiseMode.NOTES
                                    showDisguiseDialog = false
                                    viewModel.messenger.show("Cover disguise set to My Notes")
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentDisguise == DisguiseMode.NOTES,
                                onClick = {
                                    currentDisguise = DisguiseMode.NOTES
                                    securityManager.disguiseMode = DisguiseMode.NOTES
                                    showDisguiseDialog = false
                                    viewModel.messenger.show("Cover disguise set to My Notes")
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = VaultEmerald)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("My Notes (Experimental)", color = TextWhite, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("Everyday note list; long-press title to unlock", color = TextMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDisguiseDialog = false }) {
                    Text("Done", color = VaultEmerald)
                }
            },
            containerColor = SurfaceCard
        )
    }

    // Intruder Threshold Dialog (Spec 32.1)
    if (showThresholdDialog) {
        AlertDialog(
            onDismissRequest = { showThresholdDialog = false },
            title = { Text("Capture Trigger Threshold", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        1 to "After 1 wrong attempt (Default)",
                        2 to "After 2 wrong attempts",
                        3 to "After 3 wrong attempts"
                    ).forEach { (count, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    intruderThreshold = count
                                    securityManager.intruderThreshold = count
                                    showThresholdDialog = false
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = intruderThreshold == count,
                                onClick = {
                                    intruderThreshold = count
                                    securityManager.intruderThreshold = count
                                    showThresholdDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = VaultEmerald)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label, color = TextWhite, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThresholdDialog = false }) {
                    Text("Close", color = VaultEmerald)
                }
            },
            containerColor = SurfaceCard
        )
    }

    // Intruder Retention Limit Dialog (Spec 32.3)
    if (showRetentionDialog) {
        AlertDialog(
            onDismissRequest = { showRetentionDialog = false },
            title = { Text("Photo Retention Limit", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        25 to "Keep latest 25 captures",
                        50 to "Keep latest 50 captures (Default)",
                        100 to "Keep latest 100 captures",
                        0 to "Unlimited (no auto-purge)"
                    ).forEach { (count, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    intruderRetention = count
                                    securityManager.intruderRetentionCount = count
                                    showRetentionDialog = false
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = intruderRetention == count,
                                onClick = {
                                    intruderRetention = count
                                    securityManager.intruderRetentionCount = count
                                    showRetentionDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = VaultEmerald)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label, color = TextWhite, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRetentionDialog = false }) {
                    Text("Close", color = VaultEmerald)
                }
            },
            containerColor = SurfaceCard
        )
    }

    // Playback Loop Default Dialog (Spec 33.1)
    if (showLoopDialog) {
        AlertDialog(
            onDismissRequest = { showLoopDialog = false },
            title = { Text("Default Repeat Mode", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        0 to "Repeat Off (Default)",
                        1 to "Loop One (Seamless Single Item Repeat)",
                        2 to "Loop All (Repeat Entire Queue / Folder)"
                    ).forEach { (mode, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    defaultLoopMode = mode
                                    securityManager.defaultLoopMode = mode
                                    showLoopDialog = false
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = defaultLoopMode == mode,
                                onClick = {
                                    defaultLoopMode = mode
                                    securityManager.defaultLoopMode = mode
                                    showLoopDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = VaultEmerald)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label, color = TextWhite, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLoopDialog = false }) {
                    Text("Close", color = VaultEmerald)
                }
            },
            containerColor = SurfaceCard
        )
    }
}
