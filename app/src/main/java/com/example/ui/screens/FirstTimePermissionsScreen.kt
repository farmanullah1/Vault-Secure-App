package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.core.DiagLog
import com.example.data.health.ErrorCategory
import com.example.security.BiometricHelper
import com.example.ui.components.VaultErrorBanner
import com.example.ui.theme.CoverThemePolicy
import com.example.ui.theme.DarkSurfaceStyle
import com.example.ui.theme.Dimens
import com.example.ui.theme.LightSurfaceStyle
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.pressable
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

/**
 * First-Time Interactive Onboarding: Theme Comfort, Privacy Guarantee, and Core Permissions.
 */
@Composable
fun FirstTimePermissionsScreen(
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val securityManager = viewModel.securityManager

    val themeMode by viewModel.themeMode.collectAsState()
    val darkSurfaceStyle by viewModel.darkSurfaceStyle.collectAsState()
    val lightSurfaceStyle by viewModel.lightSurfaceStyle.collectAsState()
    val textScalePreset by viewModel.textScalePreset.collectAsState()
    val coverThemePolicy by viewModel.coverThemePolicy.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()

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

    var biometricEnabled by remember {
        mutableStateOf(securityManager.isBiometricEnabled)
    }

    val isBiometricAvailable = remember {
        BiometricHelper.isBiometricAvailable(context)
    }

    val isBatteryOptimizedIgnored = remember {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false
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
            viewModel.messenger.show("Vault folder configured")
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("first_time_permissions_screen"),
        color = VColor.Bg
    ) {
        VaultAmbientBackground(
            tintColor = VColor.AccentSolid,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (errorBanner != null) {
                    item {
                        VaultErrorBanner(
                            error = errorBanner,
                            onRetry = { viewModel.retryLastError() },
                            onDismiss = { viewModel.dismissError() }
                        )
                    }
                }
                // Header
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(VColor.AccentSolid.copy(alpha = 0.14f))
                                .border(1.dp, VColor.AccentSolid.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Shield",
                                tint = VColor.AccentSolid,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Set Up Private Safe",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary
                        )

                        Text(
                            text = "Tailor your visual comfort, cover stealth, and storage permissions before entering.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary,
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                        )
                    }
                }

                // Zero-Internet Guarantee Banner
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Dimens.RadiusCard),
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = VColor.Success,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "100% Offline Vault: Private Safe never asks for internet, contacts, or location.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VColor.TextPrimary
                            )
                        }
                    }
                }

                // Interactive Appearance & Comfort Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_appearance_card"),
                        shape = RoundedCornerShape(Dimens.RadiusCard),
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(VColor.AccentSolid.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Palette, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(20.dp))
                                }
                                Column {
                                    Text(
                                        text = "Appearance & Comfort",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = VColor.TextPrimary
                                    )
                                    Text(
                                        text = "Pick Light, Dark, Midnight Dusk, or Warm Sepia look",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VColor.TextSecondary
                                    )
                                }
                            }

                            // Theme polarity chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    val selected = themeMode == mode
                                    val modeIcon = when (mode) {
                                        ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                        ThemeMode.DARK -> Icons.Default.DarkMode
                                        ThemeMode.LIGHT -> Icons.Default.LightMode
                                        ThemeMode.SCHEDULED -> Icons.Default.Schedule
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) VColor.AccentSolid else VColor.Surface2)
                                            .border(
                                                1.dp,
                                                if (selected) VColor.AccentSolid else VColor.Outline,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .pressable(onClick = {
                                                Haptics.tick()
                                                viewModel.selectThemeMode(mode)
                                            })
                                            .padding(horizontal = 4.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = modeIcon,
                                            contentDescription = null,
                                            tint = if (selected) Color.White else VColor.TextSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) Color.White else VColor.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Comfort finish quick row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val duskSelected = darkSurfaceStyle == DarkSurfaceStyle.MIDNIGHT_DUSK
                                val sepiaSelected = lightSurfaceStyle == LightSurfaceStyle.WARM_SEPIA
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = Dimens.Touch)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (duskSelected) VColor.Surface3 else VColor.Surface2)
                                        .border(
                                            1.dp,
                                            if (duskSelected) VColor.AccentSolid else VColor.Outline,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            Haptics.tick()
                                            viewModel.selectThemeMode(ThemeMode.DARK)
                                            viewModel.selectDarkSurfaceStyle(
                                                if (duskSelected) DarkSurfaceStyle.AMOLED else DarkSurfaceStyle.MIDNIGHT_DUSK
                                            )
                                        }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (duskSelected) "Midnight Dusk ✓" else "AMOLED / Dusk",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VColor.TextPrimary,
                                        maxLines = 1
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = Dimens.Touch)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sepiaSelected) VColor.Surface3 else VColor.Surface2)
                                        .border(
                                            1.dp,
                                            if (sepiaSelected) VColor.AccentSolid else VColor.Outline,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            Haptics.tick()
                                            viewModel.selectThemeMode(ThemeMode.LIGHT)
                                            viewModel.selectLightSurfaceStyle(
                                                if (sepiaSelected) LightSurfaceStyle.DAYLIGHT else LightSurfaceStyle.WARM_SEPIA
                                            )
                                        }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (sepiaSelected) "Warm Sepia ✓" else "Daylight / Sepia",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VColor.TextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }

                            // Text size & cover policy strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TextScalePreset.entries.forEach { preset ->
                                    val selected = textScalePreset == preset
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = Dimens.Touch)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) VColor.AccentSolid else VColor.Surface2)
                                            .border(
                                                1.dp,
                                                if (selected) VColor.AccentSolid else VColor.Outline,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                Haptics.tick()
                                                viewModel.selectTextScalePreset(preset)
                                            }
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) Color.White else VColor.TextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // Cover theme policy mini row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CoverThemePolicy.entries.forEach { policy ->
                                    val selected = coverThemePolicy == policy
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = Dimens.Touch)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) VColor.Surface3 else VColor.Surface2)
                                            .border(
                                                1.dp,
                                                if (selected) VColor.AccentSolid else VColor.Outline,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                Haptics.tick()
                                                viewModel.selectCoverThemePolicy(policy)
                                            }
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = policy.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) VColor.AccentSolid else VColor.TextSecondary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 1. Vault Storage Folder (SAF)
                item {
                    PermissionItemCard(
                        icon = Icons.Default.Folder,
                        title = "Vault Storage Folder",
                        badge = if (selectedFolderUri != null) "Configured" else "Recommended",
                        isGranted = selectedFolderUri != null,
                        description = "Choose where secured files live. A hidden .nomedia file keeps private media out of public galleries.",
                        actionButton = {
                            Button(
                                onClick = { Haptics.tick(); folderPicker.launch(null) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selectedFolderUri != null) VColor.Surface3 else VColor.AccentSolid
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("setup_folder_button")
                            ) {
                                Text(
                                    text = if (selectedFolderUri != null) "Change" else "Choose Folder",
                                    color = if (selectedFolderUri != null) VColor.TextPrimary else Color.White,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    )
                }

                // 2. Notifications Permission (Android 13+)
                item {
                    PermissionItemCard(
                        icon = Icons.Default.Notifications,
                        title = "Notifications",
                        badge = if (hasNotificationPermission) "Granted" else "Recommended",
                        isGranted = hasNotificationPermission,
                        description = "Lets Android show import progress and background audio player controls in your status bar.",
                        actionButton = {
                            if (!hasNotificationPermission) {
                                Button(
                                    onClick = {
                                        Haptics.tick()
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            hasNotificationPermission = true
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("setup_notifications_button")
                                ) {
                                    Text("Allow", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VColor.Success, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Active", color = VColor.Success, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    )
                }

                // 3. Biometric Authentication
                item {
                    PermissionItemCard(
                        icon = Icons.Default.Fingerprint,
                        title = "Fingerprint / Face Unlock",
                        badge = if (biometricEnabled && isBiometricAvailable) "Enabled" else "Optional",
                        isGranted = biometricEnabled && isBiometricAvailable,
                        description = "Unlock quickly with your fingerprint or face while keeping your master PIN as fallback.",
                        actionButton = {
                            Switch(
                                checked = biometricEnabled && isBiometricAvailable,
                                onCheckedChange = {
                                    Haptics.tick()
                                    if (isBiometricAvailable) {
                                        biometricEnabled = it
                                        securityManager.isBiometricEnabled = it
                                    } else {
                                        viewModel.messenger.show("Biometric hardware not enrolled on device", isError = true)
                                    }
                                },
                                colors = VaultThemeDefaults.switchColors(),
                                modifier = Modifier.testTag("setup_biometric_switch")
                            )
                        }
                    )
                }

                // 4. Battery Optimization Exemption
                item {
                    PermissionItemCard(
                        icon = if (isBatteryOptimizedIgnored) Icons.Default.BatteryChargingFull else Icons.Default.BatteryAlert,
                        title = "Unrestricted Background",
                        badge = if (isBatteryOptimizedIgnored) "Unrestricted" else "Optional",
                        isGranted = isBatteryOptimizedIgnored,
                        description = "Keeps long file imports and encrypted audio playback running reliably when the screen turns off.",
                        actionButton = {
                            Button(
                                onClick = {
                                    Haptics.tick()
                                    try {
                                        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        DiagLog.w("Onboarding", "Battery optimization settings unavailable: ${e.javaClass.simpleName}")
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_SETTINGS))
                                        }.onFailure { fallbackErr ->
                                            DiagLog.e("Onboarding", "System settings fallback unavailable", fallbackErr)
                                            viewModel.reportError(
                                                title = "Settings Unavailable",
                                                message = "Could not open device battery settings automatically.",
                                                category = ErrorCategory.GENERAL
                                            )
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = VColor.Surface3),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("setup_battery_button")
                            ) {
                                Text("Review", color = VColor.TextPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    )
                }

                // Complete Button
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = {
                            Haptics.tick()
                            securityManager.isFirstTimeSetupDone = true
                            viewModel.ensureNoMedia()
                            viewModel.navigateTo(Screen.VaultMain)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(VColor.Accent)
                            .testTag("continue_to_vault_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                    ) {
                        Text(
                            text = "Enter Private Safe",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun PermissionItemCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    badge: String,
    isGranted: Boolean,
    description: String,
    actionButton: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isGranted) VColor.AccentSolid.copy(alpha = 0.16f) else VColor.Surface2),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isGranted) VColor.AccentSolid else VColor.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isGranted) VColor.Success else VColor.TextTertiary
                    )
                }

                actionButton()
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = VColor.TextSecondary
            )
        }
    }
}
