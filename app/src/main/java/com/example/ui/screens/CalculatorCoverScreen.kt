package com.example.ui.screens

import android.app.Activity
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.security.BiometricHelper
import com.example.security.PinSecurityManager
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.VColor
import com.example.viewmodel.VaultViewModel

@Composable
fun CalculatorCoverScreen(
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val securityManager = viewModel.securityManager

    var expression by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("0") }

    BackHandler {
        if (expression.isNotEmpty()) {
            expression = ""
            resultText = "0"
        } else {
            (context as? Activity)?.finish()
        }
    }

    fun vibrate() {
        if (securityManager.isHapticEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    fun triggerVaultUnlock() {
        if (!securityManager.isPinSetup) {
            viewModel.navigateTo(com.example.viewmodel.Screen.PinEntry)
            return
        }

        val activity = context as? FragmentActivity
        if (activity != null && securityManager.isBiometricEnabled && BiometricHelper.isBiometricAvailable(context)) {
            BiometricHelper.showBiometricPrompt(
                activity = activity,
                title = "Unlock Private Vault",
                subtitle = "Verify identity to open vault",
                onSuccess = { viewModel.unlockVault() },
                onError = { viewModel.navigateTo(com.example.viewmodel.Screen.PinEntry) },
                onFallbackToPin = { viewModel.navigateTo(com.example.viewmodel.Screen.PinEntry) }
            )
        } else {
            viewModel.navigateTo(com.example.viewmodel.Screen.PinEntry)
        }
    }

    fun evaluateMath(expr: String): String {
        return try {
            val sanitized = expr.replace("×", "*").replace("÷", "/")
            val parts = sanitized.split(Regex("(?<=[-+*/%])|(?=[-+*/%])")).map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.isEmpty()) return "0"
            if (parts.size == 1) return parts[0]

            var current = parts[0].toDoubleOrNull() ?: return "Error"
            var i = 1
            while (i < parts.size) {
                val op = parts[i]
                val next = if (i + 1 < parts.size) parts[i + 1].toDoubleOrNull() else null
                if (next != null) {
                    when (op) {
                        "+" -> current += next
                        "-" -> current -= next
                        "*" -> current *= next
                        "/" -> if (next != 0.0) current /= next else return "Error"
                        "%" -> current %= next
                    }
                    i += 2
                } else {
                    break
                }
            }
            if (current % 1.0 == 0.0) current.toLong().toString() else "%.4f".format(current).trimEnd('0').trimEnd('.')
        } catch (e: Exception) {
            "Error"
        }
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
                    resultText = if (expression.isEmpty()) "0" else evaluateMath(expression)
                }
            }
            "=" -> {
                // Check if the current expression matches PIN
                if (expression.length in 4..8 && expression.all { it.isDigit() }) {
                    val verifyResult = securityManager.verifyPin(expression)
                    when (verifyResult) {
                        is PinSecurityManager.VerificationResult.Success -> {
                            expression = ""
                            viewModel.unlockVault()
                            return
                        }
                        is PinSecurityManager.VerificationResult.DecoySuccess -> {
                            expression = ""
                            viewModel.unlockVault(isDecoy = true)
                            return
                        }
                        else -> {
                            // Proceed as math
                        }
                    }
                }
                resultText = evaluateMath(expression)
            }
            else -> {
                expression += key
                if (key.all { it.isDigit() } || key == ".") {
                    resultText = evaluateMath(expression)
                }
            }
        }
    }

    val isDark = LocalVaultColors.current.isDark
    val mono = LocalMonoFontFamily.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(VColor.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(Dimens.EdgeMargin)
            .testTag("calculator_screen")
    ) {
        val compactHeight = maxHeight < 560.dp
        val keySpacing = if (compactHeight) 8.dp else 12.dp
        val buttonHeight = ((maxHeight * if (compactHeight) 0.56f else 0.58f) - (keySpacing * 4)) / 5f

        Column(modifier = Modifier.fillMaxSize()) {
            // Subtle top disguise bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Calculator",
                    color = VColor.TextTertiary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                        .clip(CircleShape)
                        .clickable {
                            vibrate()
                            expression = ""
                            resultText = "0"
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "DEG",
                        color = VColor.TextTertiary,
                        fontFamily = mono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Calculator display
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (compactHeight) 10.dp else 20.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = expression.ifEmpty { "0" },
                    color = if (expression.isEmpty()) VColor.TextTertiary else VColor.TextSecondary,
                    fontFamily = mono,
                    fontSize = if (compactHeight) 22.sp else if (expression.length > 12) 24.sp else 32.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(if (compactHeight) 4.dp else 10.dp))

                Text(
                    text = resultText,
                    color = VColor.TextPrimary,
                    fontFamily = mono,
                    fontSize = if (compactHeight) 36.sp else 48.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Keypad Grid
            val buttonRows = listOf(
                listOf("C", "%", "⌫", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "( )", "=")
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(keySpacing)
            ) {
                buttonRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(keySpacing)
                    ) {
                        row.forEach { label ->
                            val isOperator = label in listOf("÷", "×", "-", "+", "=")
                            val isAction = label in listOf("C", "%", "⌫", "( )")

                            val bgColor = when {
                                label == "=" -> VColor.AccentSolid
                                isOperator -> VColor.AccentSolid.copy(alpha = if (isDark) 0.24f else 0.14f)
                                isAction -> VColor.Surface2
                                else -> VColor.Surface1
                            }

                            val textColor = when {
                                label == "=" -> Color.White
                                isOperator -> if (isDark) VColor.AccentB else VColor.AccentSolid
                                isAction -> VColor.TextSecondary
                                else -> VColor.TextPrimary
                            }

                            val keyShape = if (compactHeight) RoundedCornerShape(18.dp) else CircleShape
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(buttonHeight.coerceIn(48.dp, 84.dp))
                                    .clip(keyShape)
                                    .background(bgColor)
                                    .then(
                                        if (!isOperator && !isAction) Modifier.border(1.dp, VColor.Outline, keyShape)
                                        else Modifier
                                    )
                                    .clickable {
                                        if (label == "( )") {
                                            triggerVaultUnlock()
                                        } else {
                                            onKeyClick(label)
                                        }
                                    }
                                    .testTag("calc_btn_$label"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = textColor,
                                    fontFamily = mono,
                                    fontSize = if (label.length > 1) 20.sp else 24.sp,
                                    fontWeight = if (isOperator || label == "=") FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
