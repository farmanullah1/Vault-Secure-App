package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.core.DiagLog
import com.example.core.findActivity
import com.example.core.findFragmentActivity
import com.example.data.model.IntruderEntryPoint
import com.example.security.BiometricCryptoManager
import com.example.security.BiometricHardwareMode
import com.example.security.BiometricHelper
import com.example.security.PinSecurityManager
import com.example.ui.screens.pin.PinDotsAndStatus
import com.example.ui.screens.pin.PinEntryHeader
import com.example.ui.screens.pin.PinEntryKeypad
import com.example.ui.screens.pin.PinEntryTopBar
import com.example.ui.screens.pin.PinLengthSelector
import com.example.ui.theme.CoverBackground
import com.example.ui.util.LocalReduceMotion
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Full-screen PIN Entry screen that intercepts app launch or cover navigation
 * and strictly gates access to core vault functionality upon successful validation.
 */
@Composable
fun PinEntryScreen(
    viewModel: VaultViewModel,
    onBackToCover: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val securityManager = viewModel.securityManager
    val scope = rememberCoroutineScope()

    val isPinAlreadySet = securityManager.isPinSetup
    var isSetupMode by remember { mutableStateOf(!isPinAlreadySet) }
    var setupStep by remember { mutableIntStateOf(1) } // 1 = Enter new PIN, 2 = Confirm new PIN
    var firstEnteredPin by remember { mutableStateOf("") }

    val hardwareMode = remember { BiometricHelper.getHardwareMode(context) }
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lockoutMs by remember { mutableLongStateOf(securityManager.getLockoutRemainingMs()) }
    var isVerifying by remember { mutableStateOf(false) }
    val reduceMotion = LocalReduceMotion.current
    val shakeOffset = remember { Animatable(0f) }

    var setupPinLength by remember { mutableIntStateOf(4) }
    val targetLength = if (isSetupMode) setupPinLength else securityManager.pinLength

    LaunchedEffect(errorMessage, reduceMotion) {
        if (errorMessage != null && !reduceMotion) {
            for (delta in listOf(-18f, 18f, -12f, 12f, -6f, 0f)) {
                shakeOffset.animateTo(delta, animationSpec = tween(42))
            }
        } else {
            shakeOffset.snapTo(0f)
        }
    }

    fun performHaptic() {
        if (securityManager.isHapticEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    BackHandler {
        if (onBackToCover != null) {
            onBackToCover()
        } else {
            context.findActivity()?.finish()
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

    LaunchedEffect(Unit) {
        val autoPrompt = com.example.security.VaultCustomizationStore.current.autoPromptBiometric
        if (!isSetupMode && securityManager.isBiometricEnabled && autoPrompt && lockoutMs <= 0) {
            val activity = context.findFragmentActivity()
            if (activity != null && BiometricHelper.isBiometricAvailable(context)) {
                BiometricHelper.showBiometricPrompt(
                    activity = activity,
                    title = context.getString(R.string.auth_confirm_title),
                    subtitle = context.getString(R.string.auth_confirm_subtitle),
                    onSuccess = { viewModel.unlockVault() },
                    onError = {
                        if (securityManager.isCaptureOnBiometricFailureEnabled) {
                            viewModel.intruderCaptureManager.onAuthFailure(
                                lifecycleOwner = lifecycleOwner,
                                attemptNumber = 1,
                                entryPoint = IntruderEntryPoint.BIOMETRIC,
                                isDeviceLocked = false
                            )
                        }
                    },
                    onFallbackToPin = { /* stays on PIN keypad */ }
                )
            }
        }
    }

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

    fun handleDigitPress(digit: String) {
        if (lockoutMs > 0 || isVerifying) return
        performHaptic()
        errorMessage = null

        if (enteredPin.length < targetLength) {
            val newPin = enteredPin + digit
            enteredPin = newPin

            if (newPin.length == targetLength) {
                if (isSetupMode) {
                    if (setupStep == 1) {
                        firstEnteredPin = newPin
                        enteredPin = ""
                        setupStep = 2
                    } else if (newPin == firstEnteredPin) {
                        isVerifying = true
                        scope.launch {
                            val success = withContext(Dispatchers.Default) {
                                securityManager.setPin(newPin)
                            }
                            isVerifying = false
                            if (success) {
                                viewModel.messenger.show(context.getString(R.string.pin_created_success))
                                isSetupMode = false
                                viewModel.unlockVault()
                            } else {
                                errorMessage = context.getString(R.string.pin_store_failed)
                                enteredPin = ""
                                setupStep = 1
                            }
                        }
                    } else {
                        errorMessage = context.getString(R.string.pin_mismatch)
                        enteredPin = ""
                        setupStep = 1
                    }
                } else {
                    isVerifying = true
                    scope.launch {
                        val result = withContext(Dispatchers.Default) {
                            securityManager.verifyPin(newPin)
                        }
                        isVerifying = false
                        when (result) {
                            is PinSecurityManager.VerificationResult.Success -> {
                                if (hardwareMode == BiometricHardwareMode.INVALIDATED_NEEDS_PIN) {
                                    BiometricCryptoManager.resetKeyAfterPinVerification(context)
                                    viewModel.messenger.show("Biometric Keystore key re-bound")
                                }
                                viewModel.unlockVault()
                            }
                            is PinSecurityManager.VerificationResult.DecoySuccess -> {
                                viewModel.unlockVault(isDecoy = true)
                            }
                            is PinSecurityManager.VerificationResult.Failed -> {
                                val attempts = 5 - result.attemptsRemainingBeforeLockout
                                DiagLog.w("PinEntry", "PIN verification failed attempt=$attempts")
                                viewModel.intruderCaptureManager.onAuthFailure(
                                    lifecycleOwner = lifecycleOwner,
                                    attemptNumber = attempts,
                                    entryPoint = IntruderEntryPoint.COVER,
                                    isDeviceLocked = false
                                )
                                errorMessage = context.getString(R.string.pin_incorrect_fmt, result.attemptsRemainingBeforeLockout)
                                enteredPin = ""
                            }
                            is PinSecurityManager.VerificationResult.LockedOut -> {
                                DiagLog.w("PinEntry", "PIN lockout activated")
                                viewModel.intruderCaptureManager.onAuthFailure(
                                    lifecycleOwner = lifecycleOwner,
                                    attemptNumber = 5,
                                    entryPoint = IntruderEntryPoint.COVER,
                                    isDeviceLocked = false
                                )
                                lockoutMs = result.remainingMs
                                errorMessage = context.getString(R.string.pin_too_many_attempts)
                                enteredPin = ""
                            }
                            is PinSecurityManager.VerificationResult.NoPinConfigured -> {
                                isSetupMode = true
                                setupStep = 1
                                enteredPin = ""
                            }
                            is PinSecurityManager.VerificationResult.Error -> {
                                DiagLog.e("PinEntry", "PIN verification error")
                                errorMessage = result.message
                                enteredPin = ""
                            }
                        }
                    }
                }
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("pin_entry_screen"),
        color = CoverBackground
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PinEntryTopBar(
                    isSetupMode = isSetupMode,
                    onBackClick = {
                        if (onBackToCover != null) {
                            onBackToCover()
                        } else {
                            context.findActivity()?.finish()
                        }
                    }
                )

                Spacer(modifier = Modifier.height(20.dp))

                PinEntryHeader(
                    isSetupMode = isSetupMode,
                    setupStep = setupStep,
                    targetLength = targetLength,
                    hardwareMode = hardwareMode
                )

                if (isSetupMode && setupStep == 1) {
                    Spacer(modifier = Modifier.height(14.dp))
                    PinLengthSelector(
                        selectedLength = setupPinLength,
                        onSelectLength = { newLen ->
                            if (newLen != setupPinLength) {
                                setupPinLength = newLen
                                enteredPin = ""
                                firstEnteredPin = ""
                                errorMessage = null
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                PinDotsAndStatus(
                    enteredCount = enteredPin.length,
                    targetLength = targetLength,
                    shakeOffsetPx = shakeOffset.value,
                    reduceMotion = reduceMotion,
                    lockoutMs = lockoutMs,
                    errorMessage = errorMessage,
                    isVerifying = isVerifying
                )

                Spacer(modifier = Modifier.height(16.dp))

                PinEntryKeypad(
                    keys = keys,
                    isSetupMode = isSetupMode,
                    isBiometricEnabled = securityManager.isBiometricEnabled,
                    isLockedOut = lockoutMs > 0 || isVerifying,
                    canBackspace = enteredPin.isNotEmpty() && !isVerifying,
                    onDigitPress = ::handleDigitPress,
                    onBiometricClick = {
                        performHaptic()
                        val activity = context.findFragmentActivity()
                        if (activity != null) {
                            BiometricHelper.showBiometricPrompt(
                                activity = activity,
                                title = context.getString(R.string.auth_confirm_title),
                                subtitle = context.getString(R.string.auth_confirm_subtitle),
                                onSuccess = { viewModel.unlockVault() },
                                onError = { /* stay on keypad */ },
                                onFallbackToPin = { /* stay on keypad */ }
                            )
                        }
                    },
                    onBackspaceClick = {
                        performHaptic()
                        if (enteredPin.isNotEmpty() && !isVerifying) {
                            enteredPin = enteredPin.dropLast(1)
                            errorMessage = null
                        }
                    }
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
