package com.example.ui.screens.cover

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.prefs.SavedCalcHistoryEntry
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.theme.pressable
import com.example.ui.util.CalculatorEngine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorHistorySheet(
    history: List<SavedCalcHistoryEntry>,
    onClearHistory: () -> Unit,
    onSelectEntry: (SavedCalcHistoryEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val mono = LocalMonoFontFamily.current
    VaultModalBottomSheet(onDismissRequest = onDismiss) {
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
                        onClick = onClearHistory,
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    ) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = null,
                            tint = VColor.Danger,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.cover_clear), color = VColor.Danger)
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
                            border = BorderStroke(1.dp, VColor.Outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectEntry(entry) }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorUnitConverterSheet(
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Unit Converter",
                style = MaterialTheme.typography.titleLarge,
                color = VColor.TextPrimary
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CalculatorEngine.UnitCategory.entries, key = { it.name }) { cat ->
                    FilterChip(
                        selected = cat == category,
                        onClick = { category = cat },
                        label = { Text(cat.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                items(category.units.size, key = { idx -> "from_${category.name}_$idx" }) { idx ->
                    val u = category.units[idx]
                    FilterChip(
                        selected = idx == fromIndex,
                        onClick = { fromIndex = idx },
                        label = { Text(u.symbol, maxLines = 1) },
                        colors = VaultThemeDefaults.filterChipColors(),
                        modifier = Modifier.heightIn(min = Dimens.Touch)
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
                    color = VColor.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val tmp = fromIndex
                        fromIndex = toIndex
                        toIndex = tmp
                    },
                    modifier = Modifier.size(Dimens.Touch)
                ) {
                    Icon(Icons.Default.SwapVert, contentDescription = stringResource(R.string.cover_swap_units_cd), tint = VColor.AccentSolid)
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(category.units.size, key = { idx -> "to_${category.name}_$idx" }) { idx ->
                    val u = category.units[idx]
                    FilterChip(
                        selected = idx == toIndex,
                        onClick = { toIndex = idx },
                        label = { Text(u.symbol, maxLines = 1) },
                        colors = VaultThemeDefaults.filterChipColors(),
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VColor.Surface2,
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$convertedText ${toUnit.symbol}",
                        fontFamily = LocalMonoFontFamily.current,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onApplyResult(convertedText) },
                        enabled = convertedText != "—",
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VColor.AccentSolid,
                            contentColor = onAccentSolid()
                        ),
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    ) {
                        Text(stringResource(R.string.cover_use_result), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            HorizontalDivider(color = Color.Transparent, modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
internal fun CalculatorScientificStrip(
    mono: FontFamily,
    onTokenClick: (String) -> Unit
) {
    val sciTokens = remember {
        listOf(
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
    }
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
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onTokenClick(insert) }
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

@Composable
internal fun CalculatorKeypadGrid(
    compactHeight: Boolean,
    keySpacing: Dp,
    buttonHeight: Dp,
    isDark: Boolean,
    mono: FontFamily,
    onUnlockTrigger: () -> Unit,
    onKeyClick: (String) -> Unit
) {
    val buttonRows = remember {
        listOf(
            listOf("C", "%", "⌫", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "( )", "=")
        )
    }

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
                        label == "=" -> onAccentSolid()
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
                            .pressable(
                                onClick = {
                                    if (label == "( )") {
                                        onUnlockTrigger()
                                    } else {
                                        onKeyClick(label)
                                    }
                                }
                            )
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
