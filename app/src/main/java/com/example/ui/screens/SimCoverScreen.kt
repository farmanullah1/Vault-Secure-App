package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.DiagLog
import com.example.core.findActivity
import com.example.core.findFragmentActivity
import com.example.security.BiometricHelper
import com.example.ui.components.PinKeypadDialog
import com.example.ui.components.PinSetupDialog
import com.example.ui.screens.cover.SimCarrierRow
import com.example.ui.screens.cover.SimPostAuthSheet
import com.example.ui.screens.cover.SimStkUnavailableDialog
import com.example.ui.screens.cover.SimUssdCodesDialog
import com.example.ui.theme.CoverBackground
import com.example.ui.theme.CoverHairline
import com.example.ui.theme.CoverTextPrimary
import com.example.ui.theme.Dimens
import com.example.ui.util.LocalReduceMotion
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

/**
 * Cover screen "SIM Service" (the disguise) — high-contrast pure black system-utility look.
 * Preserves minimal cover surface with post-auth carrier helpline, USSD quick-dial helper,
 * SIM Toolkit launch, and Vault entry.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SimCoverScreen(
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val securityManager = viewModel.securityManager

    var showPinDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showPostAuthSheet by remember { mutableStateOf(false) }
    var showUssdDialog by remember { mutableStateOf(false) }
    var showStkUnavailableDialog by remember { mutableStateOf(false) }
    var activeCarrierName by remember { mutableStateOf("Jazz") }
    var activeHelpline by remember { mutableStateOf(securityManager.jazzHelpline) }

    fun performHapticTick() {
        if (securityManager.isHapticEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    fun launchDialer(number: String) {
        val encoded = Uri.encode(number)
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$encoded"))
        try {
            context.startActivity(dialIntent)
        } catch (e: Exception) {
            DiagLog.w("SimCover", "Dialer activity unavailable: ${e.javaClass.simpleName}")
            viewModel.messenger.show("No dialer application found", isError = true)
        }
    }

    fun triggerAuthentication(carrier: String, helpline: String) {
        activeCarrierName = carrier
        activeHelpline = helpline
        performHapticTick()

        if (!securityManager.isPinSetup) {
            viewModel.navigateTo(Screen.PinEntry)
            return
        }

        val activity = context.findFragmentActivity()
        if (activity != null && securityManager.isBiometricEnabled && BiometricHelper.isBiometricAvailable(context)) {
            BiometricHelper.showBiometricPrompt(
                activity = activity,
                title = context.getString(R.string.auth_confirm_title),
                subtitle = context.getString(R.string.auth_confirm_subtitle),
                onSuccess = {
                    if (securityManager.goStraightToVault) {
                        viewModel.unlockVault()
                    } else {
                        showPostAuthSheet = true
                    }
                },
                onError = {
                    viewModel.navigateTo(Screen.PinEntry)
                },
                onFallbackToPin = {
                    viewModel.navigateTo(Screen.PinEntry)
                }
            )
        } else {
            viewModel.navigateTo(Screen.PinEntry)
        }
    }

    LaunchedEffect(Unit) {
        if (viewModel.consumePendingCoverAction() == "sim_helpline") {
            triggerAuthentication("Jazz", securityManager.jazzHelpline)
        }
    }

    val reduceMotion = LocalReduceMotion.current

    // Spec 8.1 Entry Animation: 150 ms fade-in with 4 dp upward settle (skipped on Reduce Motion)
    val alphaAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val offsetYAnim = remember { Animatable(if (reduceMotion) 0f else 4f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            alphaAnim.snapTo(1f)
            offsetYAnim.snapTo(0f)
        } else {
            alphaAnim.animateTo(1f, animationSpec = tween(150))
        }
    }
    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            offsetYAnim.animateTo(0f, animationSpec = tween(150))
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("sim_cover_screen"),
        color = CoverBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            // Top Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(start = 4.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        performHapticTick()
                        context.findActivity()?.finish()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("cover_back_button")
                        .semantics {
                            role = Role.Button
                            contentDescription = "Back"
                        }
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.back_action),
                        tint = CoverTextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                val customSimTitle = com.example.security.LocalVaultCustomization.current
                    .coverTitleOverrides[com.example.security.DisguiseMode.SIM_SERVICE.name]
                    ?.ifBlank { null }
                Text(
                    text = customSimTitle ?: stringResource(R.string.sim_service_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = CoverTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = Dimens.Touch)
                        .padding(vertical = 12.dp)
                        .testTag("cover_title")
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                triggerAuthentication("Jazz", securityManager.jazzHelpline)
                            }
                        )
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
                    .offset(y = offsetYAnim.value.dp)
                    .alpha(alphaAnim.value)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Row 1: SIM 1 Jazz
                SimCarrierRow(
                    carrierName = stringResource(R.string.sim_1_jazz),
                    simIconRes = R.drawable.ic_sim_slot_1,
                    talkBackDescription = stringResource(R.string.sim_1_talkback),
                    testTag = "carrier_row_jazz",
                    slotSubtitle = "SIM 1 • Active Standby",
                    onClick = {
                        triggerAuthentication("Jazz", securityManager.jazzHelpline)
                    }
                )

                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = CoverHairline,
                    modifier = Modifier.padding(start = 52.dp, end = 4.dp)
                )

                // Row 2: SIM 2 Zong
                SimCarrierRow(
                    carrierName = stringResource(R.string.sim_2_zong),
                    simIconRes = R.drawable.ic_sim_slot_2,
                    talkBackDescription = stringResource(R.string.sim_2_talkback),
                    testTag = "carrier_row_zong",
                    slotSubtitle = "SIM 2 • Active Standby",
                    onClick = {
                        triggerAuthentication("Zong", securityManager.zongHelpline)
                    }
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showPinDialog) {
        PinKeypadDialog(
            securityManager = securityManager,
            onSuccess = {
                showPinDialog = false
                if (securityManager.goStraightToVault) {
                    viewModel.unlockVault()
                } else {
                    showPostAuthSheet = true
                }
            },
            onDismiss = { showPinDialog = false },
            onTriggerBiometric = {
                val activity = context.findFragmentActivity()
                if (activity != null) {
                    BiometricHelper.showBiometricPrompt(
                        activity = activity,
                        title = context.getString(R.string.auth_confirm_title),
                        subtitle = context.getString(R.string.auth_confirm_subtitle),
                        onSuccess = {
                            showPinDialog = false
                            if (securityManager.goStraightToVault) {
                                viewModel.unlockVault()
                            } else {
                                showPostAuthSheet = true
                            }
                        },
                        onError = {},
                        onFallbackToPin = {}
                    )
                }
            }
        )
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            securityManager = securityManager,
            onPinCreated = {
                showPinSetupDialog = false
                viewModel.messenger.show("PIN Created")
                if (securityManager.goStraightToVault) {
                    viewModel.unlockVault()
                } else {
                    showPostAuthSheet = true
                }
            },
            onDismiss = { showPinSetupDialog = false }
        )
    }

    // Post-Auth Panel
    if (showPostAuthSheet) {
        SimPostAuthSheet(
            activeCarrierName = activeCarrierName,
            activeHelpline = activeHelpline,
            onCallHelpline = {
                showPostAuthSheet = false
                launchDialer(activeHelpline)
            },
            onShowUssd = { showUssdDialog = true },
            onOpenSimToolkit = {
                val pm = context.packageManager
                val stkPackages = listOf(
                    "com.android.stk",
                    "com.android.stk2",
                    "com.google.android.stk",
                    "com.sec.android.app.servicemodeapp"
                )
                var launched = false
                for (pkg in stkPackages) {
                    val intent = pm.getLaunchIntentForPackage(pkg)
                    if (intent != null) {
                        try {
                            context.startActivity(intent)
                            launched = true
                            showPostAuthSheet = false
                            break
                        } catch (e: Exception) {
                            DiagLog.w("SimCover", "STK package launch failed: ${e.javaClass.simpleName}")
                        }
                    }
                }
                if (!launched) {
                    showStkUnavailableDialog = true
                }
            },
            onOpenVault = {
                showPostAuthSheet = false
                viewModel.unlockVault()
            },
            onDismiss = { showPostAuthSheet = false }
        )
    }

    if (showUssdDialog) {
        SimUssdCodesDialog(
            activeCarrierName = activeCarrierName,
            onSelectCode = { code ->
                showUssdDialog = false
                launchDialer(code)
            },
            onDismiss = { showUssdDialog = false }
        )
    }

    if (showStkUnavailableDialog) {
        SimStkUnavailableDialog(
            onDismiss = { showStkUnavailableDialog = false }
        )
    }
}
