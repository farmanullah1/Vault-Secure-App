package com.example.ui.screens

import android.app.Activity
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.data.prefs.SavedCalcHistoryEntry
import com.example.security.BiometricHelper
import com.example.security.PinSecurityManager
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.CalculatorEngine
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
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
            else -> (context as? Activity)?.finish()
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

        val activity = context as? FragmentActivity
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
                // Check if the current expression matches PIN before evaluating math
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
                        else -> Unit
                    }
                }
                if (expression.isNotBlank()) {
                    val evaluated = CalculatorEngine.evaluate(expression, useRadians)
                    resultText = evaluated
                    if (evaluated != "Error" && evaluated != expression) {
                        val updated = (listOf(
                            SavedCalcHistoryEntry(
                                id = System.currentTimeMillis(),
                                expression = expression,
                                result = evaluated
                            )
                        ) + history).take(50)
                        history = updated
                        miniAppStore.saveCalcHistory(updated)
                    }
                }
            }
            else -> {
                expression += key
                tryPreviewEvaluate(expression)?.let { resultText = it }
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
        val compactHeight = maxHeight < 580.dp
        val keySpacing = if (compactHeight) 6.dp else 10.dp
        val keypadRatio = if (isScientific) 0.50f else if (compactHeight) 0.54f else 0.56f
        val buttonHeight = ((maxHeight * keypadRatio) - (keySpacing * 4)) / 5f

        Column(modifier = Modifier.fillMaxSize()) {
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
                        fontWeight = FontWeight.SemiBold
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
                    fontFamily = mono,
                    fontSize = if (compactHeight) 20.sp else if (expression.length > 14) 22.sp else 30.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(if (compactHeight) 4.dp else 8.dp))

                Text(
                    text = resultText,
                    color = if (resultText == "Error") VColor.Danger else VColor.TextPrimary,
                    fontFamily = mono,
                    fontSize = if (compactHeight) 34.sp else 46.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_result_display")
                )
            }

            // Optional Scientific Strip
            AnimatedVisibility(visible = isScientific) {
                val sciTokens = listOf(
                    "sin(" to "sin",
                    "cos(" to "cos",
                    "tan(" to "tan",
                    "√(" to "√",
                    "ln(" to "ln",
                    "log(" to "log",
                    "^" to "xʸ",
                    "(" to "(",
                    ")" to ")",
                    "π" to "π",
                    "e" to "e"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sciTokens.forEach { (insert, label) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VColor.Surface2,
                            border = androidx.compose.foundation.BorderStroke(1.dp, VColor.Outline),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onKeyClick(insert) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = VColor.TextPrimary,
                                    fontFamily = mono,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Keypad Grid (preserves all existing testTags)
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
                                    .height(buttonHeight.coerceIn(48.dp, 82.dp))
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
                                    fontSize = if (label.length > 1) 19.sp else 23.sp,
                                    fontWeight = if (isOperator || label == "=") FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHistorySheet) {
        VaultModalBottomSheet(onDismissRequest = { showHistorySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Calculation History",
                        style = MaterialTheme.typography.titleLarge,
                        color = VColor.TextPrimary
                    )
                    if (history.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                history = emptyList()
                                miniAppStore.saveCalcHistory(emptyList())
                            },
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        ) {
                            Icon(
                                Icons.Default.DeleteSweep,
                                contentDescription = null,
                                tint = VColor.Danger,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear", color = VColor.Danger)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (history.isEmpty()) {
                    Text(
                        text = "No calculations saved yet. Press = after any expression to record it here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VColor.TextSecondary,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(history, key = { it.id }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = VColor.Surface2,
                                border = androidx.compose.foundation.BorderStroke(1.dp, VColor.Outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        expression = entry.expression
                                        resultText = entry.result
                                        showHistorySheet = false
                                    }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = entry.expression,
                                        fontFamily = mono,
                                        fontSize = 14.sp,
                                        color = VColor.TextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "= ${entry.result}",
                                        fontFamily = mono,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = VColor.TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConverterSheet) {
        UnitConverterSheet(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitConverterSheet(
    initialValue: String,
    onApplyResult: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var category by remember { mutableStateOf(CalculatorEngine.UnitCategory.LENGTH) }
    var fromIndex by remember(category) { mutableIntStateOf(0) }
    var toIndex by remember(category) { mutableIntStateOf(1) }
    var inputText by remember { mutableStateOf(initialValue) }

    val fromUnit = category.units[fromIndex.coerceIn(category.units.indices)]
    val toUnit = category.units[toIndex.coerceIn(category.units.indices)]
    val parsedInput = inputText.toDoubleOrNull()
    val convertedText = if (parsedInput != null) {
        CalculatorEngine.convertUnit(category, parsedInput, fromUnit, toUnit)
    } else {
        "—"
    }

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Unit Converter",
                style = MaterialTheme.typography.titleLarge,
                color = VColor.TextPrimary
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CalculatorEngine.UnitCategory.entries) { cat ->
                    FilterChip(
                        selected = cat == category,
                        onClick = { category = cat },
                        label = { Text(cat.label) },
                        colors = VaultThemeDefaults.filterChipColors(),
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    )
                }
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text("From (${fromUnit.name})") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = VaultThemeDefaults.outlinedTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(category.units.size) { idx ->
                    val u = category.units[idx]
                    FilterChip(
                        selected = idx == fromIndex,
                        onClick = { fromIndex = idx },
                        label = { Text(u.symbol) },
                        colors = VaultThemeDefaults.filterChipColors()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "To (${toUnit.name})",
                    style = MaterialTheme.typography.labelLarge,
                    color = VColor.TextSecondary
                )
                IconButton(
                    onClick = {
                        val tmp = fromIndex
                        fromIndex = toIndex
                        toIndex = tmp
                    },
                    modifier = Modifier.size(Dimens.Touch)
                ) {
                    Icon(Icons.Default.SwapVert, contentDescription = "Swap units", tint = VColor.AccentSolid)
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(category.units.size) { idx ->
                    val u = category.units[idx]
                    FilterChip(
                        selected = idx == toIndex,
                        onClick = { toIndex = idx },
                        label = { Text(u.symbol) },
                        colors = VaultThemeDefaults.filterChipColors()
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VColor.Surface2,
                border = androidx.compose.foundation.BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$convertedText ${toUnit.symbol}",
                        fontFamily = LocalMonoFontFamily.current,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                    Button(
                        onClick = { onApplyResult(convertedText) },
                        enabled = convertedText != "—",
                        colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    ) {
                        Text("Use Result", color = Color.White)
                    }
                }
            }

            HorizontalDivider(color = Color.Transparent, modifier = Modifier.height(8.dp))
        }
    }
}
