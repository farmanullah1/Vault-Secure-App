package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.security.PinSecurityManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import java.io.File
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.SolidColor
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import kotlinx.coroutines.delay

@Composable
fun PinKeypadDialog(
    securityManager: PinSecurityManager,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit,
    onTriggerBiometric: (() -> Unit)? = null
) {
    val view = LocalView.current
    val customization = com.example.security.LocalVaultCustomization.current
    val extras = customization.extras
    var pin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lockoutMs by remember { mutableLongStateOf(securityManager.getLockoutRemainingMs()) }
    val shakeOffset = remember { androidx.compose.animation.core.Animatable(0f) }
    var shakeTrigger by remember { mutableStateOf(0) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0 && extras.wrongPinShakeLevel > 0 && !extras.reduceMotionEnabled) {
            val amp = if (extras.wrongPinShakeLevel == 1) 6f else 14f
            for (v in listOf(-amp, amp, -amp * 0.6f, amp * 0.6f, 0f)) {
                shakeOffset.animateTo(v, androidx.compose.animation.core.tween(45))
            }
        }
    }

    fun submitPin(candidate: String) {
        when (val result = securityManager.verifyPin(candidate)) {
            is PinSecurityManager.VerificationResult.Success,
            is PinSecurityManager.VerificationResult.DecoySuccess -> onSuccess()
            is PinSecurityManager.VerificationResult.Failed -> {
                errorMessage = "Incorrect PIN (${result.attemptsRemainingBeforeLockout} attempts remaining)"
                pin = ""
                shakeTrigger++
            }
            is PinSecurityManager.VerificationResult.LockedOut -> {
                lockoutMs = result.remainingMs
                pin = ""
                shakeTrigger++
            }
            is PinSecurityManager.VerificationResult.NoPinConfigured -> onSuccess()
            is PinSecurityManager.VerificationResult.Error -> {
                errorMessage = result.message
                pin = ""
                shakeTrigger++
            }
        }
    }

    fun performHaptic() {
        if (securityManager.isHapticEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    // Context & helpers for intruder photo capture
    val context = LocalContext.current
    val messenger = LocalTransientMessenger.current
    val privacyDir = remember { File(context.filesDir, "privacy").apply { if (!exists()) mkdirs() } }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            messenger.show("Intruder photo captured.")
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingCaptureUri?.let { uri ->
                takePictureLauncher.launch(uri)
                pendingCaptureUri = null
            }
        } else {
            messenger.show("Camera permission denied – cannot capture intruder photo.")
        }
    }

    LaunchedEffect(lockoutMs) {
        if (lockoutMs > 0) {
            while (lockoutMs > 0) {
                delay(1000L)
                lockoutMs = securityManager.getLockoutRemainingMs()
            }
            errorMessage = null
        }
    }

    // Numbers arrangement (shuffled if enabled)
    val numberKeys = remember(securityManager.isShuffleKeypadEnabled) {
        val base = (1..9).map { it.toString() }
        if (securityManager.isShuffleKeypadEnabled) base.shuffled() else base
    }

    val keys = listOf(
        listOf(numberKeys[0], numberKeys[1], numberKeys[2]),
        listOf(numberKeys[3], numberKeys[4], numberKeys[5]),
        listOf(numberKeys[6], numberKeys[7], numberKeys[8]),
        listOf("bio", "0", "del")
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
            border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(VColor.AccentSolid.copy(alpha = 0.14f))
                        .border(1.dp, VColor.AccentSolid.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Security Lock",
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.security_verification),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary
                )

                Text(
                    text = extras.customLockSubtitle.ifBlank { stringResource(R.string.enter_pin) },
                    fontSize = 13.sp,
                    color = VColor.TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // PIN indicator dots
                val maxDots = securityManager.pinLength
                Box(
                    modifier = Modifier.padding(start = if (shakeOffset.value > 0f) shakeOffset.value.dp else 0.dp, end = if (shakeOffset.value < 0f) (-shakeOffset.value).dp else 0.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (extras.pinDotMaskStyle) {
                        com.example.security.PinDotMaskStyle.HIDDEN_COUNT -> {
                            Text(
                                text = if (pin.isEmpty()) stringResource(R.string.cust_pin_mask_hidden_empty) else "•".repeat(pin.length.coerceAtMost(1)),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (pin.isEmpty()) VColor.TextTertiary else VColor.AccentSolid
                            )
                        }
                        com.example.security.PinDotMaskStyle.RINGS -> {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (i in 0 until maxDots) {
                                    val isFilled = i < pin.length
                                    Box(
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = if (isFilled) 3.dp else 1.5.dp,
                                                color = if (isFilled) VColor.AccentSolid else VColor.OutlineStrong,
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                        com.example.security.PinDotMaskStyle.FILLED_DOTS -> {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (i in 0 until maxDots) {
                                    val isFilled = i < pin.length
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(if (isFilled) VColor.AccentSolid else VColor.OutlineStrong)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Error / Lockout banner
                AnimatedVisibility(visible = lockoutMs > 0 || errorMessage != null) {
                    val text = if (lockoutMs > 0) {
                        "Too many failed attempts. Try again in ${lockoutMs / 1000}s"
                    } else {
                        errorMessage ?: ""
                    }
                    Text(
                        text = text,
                        color = VColor.Danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Numeric Keypad
                val isLockedOut = lockoutMs > 0

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (row in keys) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (key in row) {
                                when (key) {
                                    "bio" -> {
                                        if (onTriggerBiometric != null && securityManager.isBiometricEnabled) {
                                            IconButton(
                                                onClick = {
                                                    performHaptic()
                                                    onTriggerBiometric()
                                                },
                                                enabled = !isLockedOut,
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .testTag("biometric_auth_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Fingerprint,
                                                    contentDescription = "Biometric Unlock",
                                                    tint = if (!isLockedOut) VColor.AccentSolid else VColor.TextSecondary,
                                                    modifier = Modifier.size(32.dp)
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.size(64.dp))
                                        }
                                    }
                                    "del" -> {
                                        IconButton(
                                            onClick = {
                                                performHaptic()
                                                if (pin.isNotEmpty()) {
                                                    pin = pin.dropLast(1)
                                                    errorMessage = null
                                                }
                                            },
                                            enabled = !isLockedOut && pin.isNotEmpty(),
                                            modifier = Modifier
                                                .size(64.dp)
                                                .testTag("pin_delete_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                contentDescription = "Delete digit",
                                                tint = if (pin.isNotEmpty()) VColor.TextPrimary else VColor.TextTertiary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    else -> {
                                        val keyShape = when (extras.keypadStyle) {
                                            com.example.security.KeypadVisualStyle.MINIMAL_CIRCLES -> CircleShape
                                            com.example.security.KeypadVisualStyle.CLASSIC_GRID -> RoundedCornerShape(12.dp)
                                            com.example.security.KeypadVisualStyle.GLASS_TILES -> RoundedCornerShape(18.dp)
                                            com.example.security.KeypadVisualStyle.FLAT_BORDERS -> RoundedCornerShape(8.dp)
                                        }
                                        val keyBg = when (extras.keypadStyle) {
                                            com.example.security.KeypadVisualStyle.GLASS_TILES -> VColor.GlassFill
                                            com.example.security.KeypadVisualStyle.FLAT_BORDERS -> androidx.compose.ui.graphics.Color.Transparent
                                            else -> VColor.Surface2
                                        }
                                        val keyBorder = when (extras.keypadStyle) {
                                            com.example.security.KeypadVisualStyle.GLASS_TILES -> VColor.GlassBorder
                                            com.example.security.KeypadVisualStyle.FLAT_BORDERS -> VColor.OutlineStrong
                                            else -> VColor.Outline
                                        }
                                        val subLetters = if (extras.showKeypadHints) {
                                            when (key) {
                                                "2" -> "ABC"; "3" -> "DEF"; "4" -> "GHI"
                                                "5" -> "JKL"; "6" -> "MNO"; "7" -> "PQRS"
                                                "8" -> "TUV"; "9" -> "WXYZ"; else -> ""
                                            }
                                        } else ""
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(keyShape)
                                                .background(keyBg)
                                                .border(1.dp, keyBorder, keyShape)
                                                .clickable(enabled = !isLockedOut && pin.length < securityManager.pinLength) {
                                                    performHaptic()
                                                    val newPin = pin + key
                                                    pin = newPin
                                                    errorMessage = null
                                                    if (extras.pinAutoSubmit && newPin.length == securityManager.pinLength) {
                                                        submitPin(newPin)
                                                    }
                                                }
                                                .testTag("pin_key_$key"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = key,
                                                    fontSize = 23.sp,
                                                    fontFamily = LocalMonoFontFamily.current,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isLockedOut) VColor.TextTertiary else VColor.TextPrimary
                                                )
                                                if (subLetters.isNotEmpty()) {
                                                    Text(
                                                        text = subLetters,
                                                        fontSize = 8.sp,
                                                        letterSpacing = 0.8.sp,
                                                        color = VColor.TextTertiary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (!extras.pinAutoSubmit) Arrangement.SpaceBetween else Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!extras.pinAutoSubmit) {
                        androidx.compose.material3.Button(
                            enabled = !isLockedOut && pin.length == securityManager.pinLength,
                            onClick = { performHaptic(); submitPin(pin) },
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .testTag("pin_submit_button")
                        ) {
                            Text(stringResource(R.string.cust_pin_unlock_btn))
                        }
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = Dimens.Touch)
                            .testTag("pin_cancel_button")
                    ) {
                        Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
                    }
                }
            }
        }
    }
}
