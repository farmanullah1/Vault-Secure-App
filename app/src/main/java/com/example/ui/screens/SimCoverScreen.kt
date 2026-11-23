package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.core.DiagLog
import com.example.security.BiometricHelper
import com.example.ui.components.PinKeypadDialog
import com.example.ui.components.PinSetupDialog
import com.example.ui.theme.CoverBackground
import com.example.ui.theme.CoverChevron
import com.example.ui.theme.CoverHairline
import com.example.ui.theme.CoverRowPressed
import com.example.ui.theme.CoverTextPrimary
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.PostAuthSheetBackground
import com.example.ui.theme.PostAuthSheetSurface
import com.example.ui.theme.PostAuthTextMuted
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAccentBrush
import com.example.ui.theme.VaultViolet
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

/**
 * Cover screen "SIM Service" (the disguise) — high-contrast pure black system-utility look.
 * Preserves minimal cover surface with post-auth carrier helpline, USSD quick-dial helper,
 * SIM Toolkit launch, and Vault entry.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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

        val activity = context as? FragmentActivity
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

    // Spec 8.1 Entry Animation: 150 ms fade-in with 4 dp upward settle
    val alphaAnim = remember { Animatable(0f) }
    val offsetYAnim = remember { Animatable(4f) }

    LaunchedEffect(Unit) {
        alphaAnim.animateTo(1f, animationSpec = tween(150))
    }
    LaunchedEffect(Unit) {
        offsetYAnim.animateTo(0f, animationSpec = tween(150))
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("sim_cover_screen"),
        color = CoverBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(start = 4.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        performHapticTick()
                        (context as? Activity)?.finish()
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

                Text(
                    text = stringResource(R.string.sim_service_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = CoverTextPrimary,
                    maxLines = 1,
                    modifier = Modifier
                        .testTag("cover_title")
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                triggerAuthentication("Jazz", securityManager.jazzHelpline)
                            }
                        )
                )
            }

            Spacer(modifier = Modifier.weight(0.22f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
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
                    onClick = {
                        triggerAuthentication("Zong", securityManager.zongHelpline)
                    }
                )
            }

            Spacer(modifier = Modifier.weight(0.78f))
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
                val activity = context as? FragmentActivity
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
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        com.example.ui.theme.VaultModalBottomSheet(
            onDismissRequest = { showPostAuthSheet = false },
            sheetState = sheetState,
            containerColor = PostAuthSheetBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
                    .testTag("post_auth_sheet"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = activeCarrierName,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = CoverTextPrimary
                )

                Text(
                    text = stringResource(R.string.identity_confirmed),
                    fontSize = 13.sp,
                    color = PostAuthTextMuted,
                    modifier = Modifier.padding(top = 2.dp, bottom = 20.dp)
                )

                // Action 1: Call Helpline
                OutlinedButton(
                    onClick = {
                        showPostAuthSheet = false
                        launchDialer(activeHelpline)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VColor.OutlineStrong),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PostAuthSheetSurface,
                        contentColor = CoverTextPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = null,
                        tint = VaultViolet,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (activeHelpline.isNotBlank()) stringResource(R.string.call_helpline_format, activeHelpline) else stringResource(R.string.call_helpline),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = CoverTextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Action 2: Carrier USSD Quick Codes
                OutlinedButton(
                    onClick = { showUssdDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VColor.OutlineStrong),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PostAuthSheetSurface,
                        contentColor = CoverTextPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Dialpad,
                        contentDescription = null,
                        tint = PostAuthTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "$activeCarrierName USSD Quick Codes",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = CoverTextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Action 3: Open SIM Toolkit
                OutlinedButton(
                    onClick = {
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VColor.OutlineStrong),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PostAuthSheetSurface,
                        contentColor = CoverTextPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.PhoneAndroid,
                        contentDescription = null,
                        tint = PostAuthTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.open_sim_toolkit),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = CoverTextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Action 4: Open Vault
                Button(
                    onClick = {
                        showPostAuthSheet = false
                        viewModel.unlockVault()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(VaultAccentBrush)
                        .testTag("open_vault_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                ) {
                    Icon(
                        imageVector = Icons.Default.LockOpen,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.open_vault),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(
                    onClick = { showPostAuthSheet = false },
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .padding(bottom = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.close),
                        color = PostAuthTextMuted,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }

    if (showUssdDialog) {
        val ussdCodes = remember(activeCarrierName) {
            if (activeCarrierName == "Zong") {
                listOf(
                    "*222#" to "Check Remaining Balance",
                    "*102#" to "Remaining Data / MBs",
                    "*8#" to "Verify My SIM Number",
                    "*6464#" to "Packages & Bundles Menu"
                )
            } else {
                listOf(
                    "*111#" to "Check Remaining Balance",
                    "*117*47*2#" to "Remaining Internet Data",
                    "*99#" to "Verify My SIM Number",
                    "*444#" to "Bundles & Self-Service"
                )
            }
        }
        AlertDialog(
            onDismissRequest = { showUssdDialog = false },
            containerColor = PostAuthSheetBackground,
            title = {
                Text(
                    text = "$activeCarrierName USSD Codes",
                    color = CoverTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ussdCodes.forEach { (code, desc) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PostAuthSheetSurface,
                            border = BorderStroke(1.dp, VColor.Outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showUssdDialog = false
                                    launchDialer(code)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(desc, color = CoverTextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Text(
                                    code,
                                    color = VaultViolet,
                                    fontFamily = LocalMonoFontFamily.current,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showUssdDialog = false },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text(stringResource(R.string.close), color = PostAuthTextMuted)
                }
            }
        )
    }

    if (showStkUnavailableDialog) {
        AlertDialog(
            onDismissRequest = { showStkUnavailableDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.stk_unavailable_title),
                    color = CoverTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.stk_unavailable_desc),
                    color = PostAuthTextMuted,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { showStkUnavailableDialog = false },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text(stringResource(R.string.ok), color = VaultViolet, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = PostAuthSheetBackground
        )
    }
}

@Composable
private fun SimCarrierRow(
    carrierName: String,
    simIconRes: Int,
    talkBackDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isPressed) CoverRowPressed else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 8.dp)
            .testTag(testTag)
            .semantics {
                role = Role.Button
                contentDescription = talkBackDescription
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = simIconRes),
            contentDescription = null,
            tint = CoverTextPrimary,
            modifier = Modifier.size(width = 20.dp, height = 24.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = carrierName,
            color = CoverTextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )

        Icon(
            painter = painterResource(id = R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = CoverChevron,
            modifier = Modifier.size(20.dp)
        )
    }
}
