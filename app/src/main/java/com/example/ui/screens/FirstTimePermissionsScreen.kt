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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.DiagLog
import com.example.data.health.ErrorCategory
import com.example.security.BiometricHelper
import com.example.ui.components.VaultErrorBanner
import com.example.ui.screens.onboarding.OnboardingAppearanceCard
import com.example.ui.screens.onboarding.PermissionItemCard
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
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
            modifier = Modifier.fillMaxSize(),
            content = {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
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
                                .widthIn(max = 420.dp)
                                .fillMaxWidth()
                                .height(138.dp)
                                .clip(RoundedCornerShape(Dimens.RadiusCard))
                                .border(0.75.dp, VColor.Outline.copy(alpha = 0.65f), RoundedCornerShape(Dimens.RadiusCard))
                        ) {
                            com.example.ui.components.VaultArtworkImage(
                                resId = R.drawable.img_onboarding_shield_minimal_1798279076694,
                                contentDescription = "Private Safe crystalline shield",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, VColor.Bg.copy(alpha = 0.65f))
                                        )
                                    )
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = androidx.compose.ui.res.stringResource(R.string.onboarding_title),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary,
                            modifier = Modifier.semantics { heading() }
                        )

                        Text(
                            text = androidx.compose.ui.res.stringResource(R.string.onboarding_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary,
                            textAlign = TextAlign.Center,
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
                        border = BorderStroke(Dimens.Border, VColor.Outline)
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
                                text = androidx.compose.ui.res.stringResource(R.string.onboarding_offline_guarantee),
                                style = MaterialTheme.typography.bodySmall,
                                color = VColor.TextPrimary
                            )
                        }
                    }
                }

                // Inside Your Vault Tour Card
                item {
                    com.example.ui.screens.onboarding.OnboardingVaultTourCard()
                }

                // Interactive Appearance & Comfort Card
                item {
                    OnboardingAppearanceCard(
                        themeMode = themeMode,
                        darkSurfaceStyle = darkSurfaceStyle,
                        lightSurfaceStyle = lightSurfaceStyle,
                        textScalePreset = textScalePreset,
                        coverThemePolicy = coverThemePolicy,
                        onSelectThemeMode = viewModel::selectThemeMode,
                        onSelectDarkSurfaceStyle = viewModel::selectDarkSurfaceStyle,
                        onSelectLightSurfaceStyle = viewModel::selectLightSurfaceStyle,
                        onSelectTextScalePreset = viewModel::selectTextScalePreset,
                        onSelectCoverThemePolicy = viewModel::selectCoverThemePolicy
                    )
                }

                // 1. Vault Storage Folder (SAF)
                item {
                    PermissionItemCard(
                        icon = Icons.Default.Folder,
                        title = androidx.compose.ui.res.stringResource(R.string.onboarding_folder_title),
                        badge = androidx.compose.ui.res.stringResource(
                            if (selectedFolderUri != null) R.string.onboarding_badge_configured else R.string.onboarding_badge_recommended
                        ),
                        isGranted = selectedFolderUri != null,
                        description = androidx.compose.ui.res.stringResource(R.string.onboarding_folder_desc),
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
                                    text = androidx.compose.ui.res.stringResource(
                                        if (selectedFolderUri != null) R.string.onboarding_action_change else R.string.onboarding_action_choose_folder
                                    ),
                                    color = if (selectedFolderUri != null) VColor.TextPrimary else onAccentSolid(),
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
                        title = androidx.compose.ui.res.stringResource(R.string.onboarding_notifications_title),
                        badge = androidx.compose.ui.res.stringResource(
                            if (hasNotificationPermission) R.string.onboarding_badge_granted else R.string.onboarding_badge_recommended
                        ),
                        isGranted = hasNotificationPermission,
                        description = androidx.compose.ui.res.stringResource(R.string.onboarding_notifications_desc),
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
                                    Text(androidx.compose.ui.res.stringResource(R.string.onboarding_action_allow), color = onAccentSolid(), style = MaterialTheme.typography.labelMedium)
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VColor.Success, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(androidx.compose.ui.res.stringResource(R.string.onboarding_action_active), color = VColor.Success, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    )
                }

                // 3. Biometric Authentication
                item {
                    PermissionItemCard(
                        icon = Icons.Default.Fingerprint,
                        title = androidx.compose.ui.res.stringResource(R.string.onboarding_biometric_title),
                        badge = androidx.compose.ui.res.stringResource(
                            if (biometricEnabled && isBiometricAvailable) R.string.onboarding_badge_enabled else R.string.onboarding_badge_optional
                        ),
                        isGranted = biometricEnabled && isBiometricAvailable,
                        description = androidx.compose.ui.res.stringResource(R.string.onboarding_biometric_desc),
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
                        title = androidx.compose.ui.res.stringResource(R.string.onboarding_battery_title),
                        badge = androidx.compose.ui.res.stringResource(
                            if (isBatteryOptimizedIgnored) R.string.onboarding_badge_unrestricted else R.string.onboarding_badge_optional
                        ),
                        isGranted = isBatteryOptimizedIgnored,
                        description = androidx.compose.ui.res.stringResource(R.string.onboarding_battery_desc),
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
                                Text(androidx.compose.ui.res.stringResource(R.string.onboarding_action_review), color = VColor.TextPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    )
                }

                // 5. Guided Disguise & Recovery Readiness Check
                item {
                    var recoveryVerified by remember { mutableStateOf(securityManager.isRecoveryVerified) }
                    val lastBackupTs by viewModel.lastBackupTimestampMs.collectAsState()
                    com.example.ui.screens.settings.RecoveryReadinessCard(
                        hasBackup = lastBackupTs > 0L,
                        isRecoveryVerified = recoveryVerified,
                        disguiseMode = securityManager.disguiseMode,
                        onMarkVerified = {
                            securityManager.isRecoveryVerified = true
                            recoveryVerified = true
                            viewModel.messenger.show("Unlock gesture & recovery note confirmed")
                        }
                    )
                }

                // Complete Button
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = {
                            Haptics.tick()
                            viewModel.ensureNoMedia()
                            viewModel.completeFirstTimeOnboarding()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(VColor.Accent)
                            .testTag("continue_to_vault_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                    ) {
                        Text(
                            text = androidx.compose.ui.res.stringResource(R.string.onboarding_enter_vault),
                            color = onAccentSolid(),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
                    }
                }
            }
        )
    }
}
