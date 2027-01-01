package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.findActivity
import com.example.core.findFragmentActivity
import com.example.data.prefs.SavedCalcHistoryEntry
import com.example.security.BiometricHelper
import com.example.security.PinSecurityManager
import com.example.ui.screens.cover.CalculatorHistorySheet
import com.example.ui.screens.cover.CalculatorKeypadGrid
import com.example.ui.screens.cover.CalculatorScientificStrip
import com.example.ui.screens.cover.CalculatorUnitConverterSheet
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.VColor
import com.example.ui.theme.tabular
import com.example.ui.util.CalculatorEngine
import com.example.ui.util.LocalReduceMotion
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CalculatorCoverScreen(
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val securityManager = viewModel.securityManager
    val miniAppStore = viewModel.miniAppStateStore

    var expression by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("0") }
    var isScientific by remember { mutableStateOf(miniAppStore.isCalcScientific) }
    var useRadians by remember { mutableStateOf(miniAppStore.isCalcRadians) }
    var history by remember { mutableStateOf(miniAppStore.getCalcHistory()) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showConverterSheet by remember { mutableStateOf(false) }
    var isCheckingPin by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        when (viewModel.consumePendingCoverAction()) {
            "calc_converter" -> showConverterSheet = true
            "calc_history" -> showHistorySheet = true
        }
    }

    BackHandler {
        when {
            showHistorySheet -> showHistorySheet = false
            showConverterSheet -> showConverterSheet = false
            expression.isNotEmpty() -> {
                expression = ""
                resultText = "0"
            }
            else -> context.findActivity()?.finish()
        }
    }

    fun vibrate() {
        if (securityManager.isHapticEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    fun triggerVaultUnlock() {
        if (!securityManager.isPinSetup) {
            viewModel.navigateTo(Screen.PinEntry)
            return
        }

        val activity = context.findFragmentActivity()
        if (activity != null && securityManager.isBiometricEnabled && BiometricHelper.isBiometricAvailable(context)) {
            BiometricHelper.showBiometricPrompt(
                activity = activity,
                title = "Unlock Private Vault",
                subtitle = "Verify identity to open vault",
                onSuccess = { viewModel.unlockVault() },
                onError = { viewModel.navigateTo(Screen.PinEntry) },
                onFallbackToPin = { viewModel.navigateTo(Screen.PinEntry) }
            )
        } else {
            viewModel.navigateTo(Screen.PinEntry)
        }
    }

    fun tryPreviewEvaluate(expr: String): String? {
        if (expr.isBlank()) return "0"
        val res = CalculatorEngine.evaluate(expr, useRadians)
        return if (res == "Error") null else res
    }

    fun onKeyClick(key: String) {
        vibrate()
        when (key) {
            "C" -> {
                expression = ""
                resultText = "0"
            }
            "⌫" -> {
                if (expression.isNotEmpty()) {
                    expression = expression.dropLast(1)
                    resultText = if (expression.isEmpty()) {
                        "0"
                    } else {
                        tryPreviewEvaluate(expression) ?: resultText
                    }
                }
            }
            "=" -> {
                val exprSnapshot = expression
                fun evaluateMath(expr: String) {
                    if (expr.isNotBlank()) {
                        val evaluated = CalculatorEngine.evaluate(expr, useRadians)
                        resultText = evaluated
                        if (evaluated != "Error" && evaluated != expr) {
                            val updated = (listOf(
                                SavedCalcHistoryEntry(
                                    id = System.currentTimeMillis(),
                                    expression = expr,
                                    result = evaluated
                                )
                            ) + history).take(50)
                            history = updated
                            miniAppStore.saveCalcHistory(updated)
                        }
                    }
                }

                // Check off main thread without incrementing failed attempts or logging intruder alerts
                if (exprSnapshot.length in 4..8 && exprSnapshot.all { it.isDigit() }) {
                    if (isCheckingPin) return
                    isCheckingPin = true
                    scope.launch {
                        val verifyResult = withContext(Dispatchers.Default) {
                            securityManager.verifyPinForUtilityCover(exprSnapshot)
                        }
                        isCheckingPin = false
                        when (verifyResult) {
                            is PinSecurityManager.VerificationResult.Success -> {
                                expression = ""
                                viewModel.unlockVault()
                            }
                            is PinSecurityManager.VerificationResult.DecoySuccess -> {
                                expression = ""
                                viewModel.unlockVault(isDecoy = true)
                            }
                            else -> evaluateMath(exprSnapshot)
                        }
                    }
                    return
                }
                evaluateMath(exprSnapshot)
            }
            else -> {
                expression += key
                tryPreviewEvaluate(expression)?.let { resultText = it }
            }
        }
    }

    val isDark = LocalVaultColors.current.isDark
    val mono = LocalMonoFontFamily.current
    val reduceMotion = LocalReduceMotion.current

    val calcSkin = com.example.security.LocalVaultCustomization.current.wave2.disguise.calculatorSkin
    val calcBg = when (calcSkin) {
        com.example.security.CalculatorSkin.CLASSIC -> VColor.Bg
        com.example.security.CalculatorSkin.MINIMAL_DARK -> Color(0xFF060709)
        com.example.security.CalculatorSkin.PASTEL_SCI -> VColor.AccentContainer.copy(alpha = if (isDark) 0.25f else 0.35f)
        com.example.security.CalculatorSkin.RETRO_LEDGER -> if (isDark) Color(0xFF1A1812) else Color(0xFFF6F1E3)
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(calcBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(Dimens.EdgeMargin)
            .testTag("calculator_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val compactHeight = maxHeight < 580.dp
        val keySpacing = if (compactHeight) 6.dp else 10.dp
        val keypadRatio = if (isScientific) 0.50f else if (compactHeight) 0.54f else 0.56f
        val buttonHeight = ((maxHeight * keypadRatio) - (keySpacing * 4)) / 5f

        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
        ) {
            // Subtle top utility bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Calculator",
                        color = VColor.TextSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                vibrate()
                                useRadians = !useRadians
                                miniAppStore.isCalcRadians = useRadians
                                if (expression.isNotBlank()) {
                                    tryPreviewEvaluate(expression)?.let { resultText = it }
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("calc_deg_rad_toggle")
                    ) {
                        Text(
                            text = if (useRadians) "RAD" else "DEG",
                            color = VColor.AccentSolid,
                            fontFamily = mono,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isScientific) VColor.AccentContainer else Color.Transparent)
                            .clickable {
                                vibrate()
                                isScientific = !isScientific
                                miniAppStore.isCalcScientific = isScientific
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("calc_sci_toggle")
                    ) {
                        Text(
                            text = "SCI",
                            color = if (isScientific) VColor.AccentSolid else VColor.TextTertiary,
                            fontFamily = mono,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            vibrate()
                            showConverterSheet = true
                        },
                        modifier = Modifier
                            .size(Dimens.Touch)
                            .testTag("calc_converter_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Straighten,
                            contentDescription = "Unit Converter",
                            tint = VColor.TextSecondary
                        )
                    }
                    IconButton(
                        onClick = {
                            vibrate()
                            showHistorySheet = true
                        },
                        modifier = Modifier
                            .size(Dimens.Touch)
                            .testTag("calc_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Calculation History",
                            tint = if (history.isNotEmpty()) VColor.AccentSolid else VColor.TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Calculator display
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (compactHeight) 8.dp else 14.dp),
                horizontalAlignment = Alignment.End
            ) {
                if (history.isNotEmpty() && expression.isEmpty()) {
                    Text(
                        text = "${history.first().expression} = ${history.first().result}",
                        color = VColor.TextTertiary,
                        fontFamily = mono,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                expression = history.first().result
                                resultText = history.first().result
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Text(
                    text = expression.ifEmpty { "0" },
                    color = if (expression.isEmpty()) VColor.TextTertiary else VColor.TextSecondary,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = if (compactHeight) 20.sp else if (expression.length > 14) 22.sp else 30.sp
                    ).tabular(mono),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(if (compactHeight) 4.dp else 8.dp))

                Text(
                    text = resultText,
                    color = if (resultText == "Error") VColor.Danger else VColor.TextPrimary,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = if (compactHeight) 34.sp else 46.sp,
                        fontWeight = FontWeight.Bold
                    ).tabular(mono),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_result_display")
                )
            }

            // Optional Scientific Strip
            AnimatedVisibility(
                visible = isScientific,
                enter = if (reduceMotion) EnterTransition.None else fadeIn() + expandVertically(),
                exit = if (reduceMotion) ExitTransition.None else fadeOut() + shrinkVertically()
            ) {
                CalculatorScientificStrip(
                    mono = mono,
                    onTokenClick = ::onKeyClick
                )
            }

            // Keypad Grid (preserves all existing testTags)
            CalculatorKeypadGrid(
                compactHeight = compactHeight,
                keySpacing = keySpacing,
                buttonHeight = buttonHeight,
                isDark = isDark,
                mono = mono,
                onUnlockTrigger = ::triggerVaultUnlock,
                onKeyClick = ::onKeyClick
            )
        }
    }

    if (showHistorySheet) {
        CalculatorHistorySheet(
            history = history,
            onClearHistory = {
                history = emptyList()
                miniAppStore.saveCalcHistory(emptyList())
            },
            onSelectEntry = { entry ->
                expression = entry.expression
                resultText = entry.result
                showHistorySheet = false
            },
            onDismiss = { showHistorySheet = false }
        )
    }

    if (showConverterSheet) {
        CalculatorUnitConverterSheet(
            initialValue = resultText.takeIf { it != "Error" && it.toDoubleOrNull() != null } ?: "1",
            onApplyResult = { value ->
                expression = value
                resultText = value
                showConverterSheet = false
            },
            onDismiss = { showConverterSheet = false }
        )
    }
}
