package com.example.ui.screens.cover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.SavedClockAlarm
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorBottomSheet(
    sheetAlarm: SavedClockAlarm,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onDelete: (Int) -> Unit,
    onSave: (SavedClockAlarm) -> Unit
) {
    var hour by remember(sheetAlarm.id) { mutableIntStateOf(sheetAlarm.hour24) }
    var minute by remember(sheetAlarm.id) { mutableIntStateOf(sheetAlarm.minute) }
    var label by remember(sheetAlarm.id) { mutableStateOf(sheetAlarm.label) }
    var days by remember(sheetAlarm.id) { mutableStateOf(sheetAlarm.days) }

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isNew) "New Alarm" else "Edit Alarm",
                style = MaterialTheme.typography.titleLarge,
                color = VColor.TextPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Hour", fontSize = 12.sp, color = VColor.TextSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { hour = (hour + 23) % 24 },
                            modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                        ) {
                            Text("−", fontSize = 20.sp, color = VColor.AccentSolid)
                        }
                        Text(
                            text = String.format(Locale.US, "%02d", hour),
                            fontFamily = LocalMonoFontFamily.current,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary
                        )
                        TextButton(
                            onClick = { hour = (hour + 1) % 24 },
                            modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                        ) {
                            Text("+", fontSize = 20.sp, color = VColor.AccentSolid)
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Minute", fontSize = 12.sp, color = VColor.TextSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { minute = (minute + 55) % 60 },
                            modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                        ) {
                            Text("−", fontSize = 20.sp, color = VColor.AccentSolid)
                        }
                        Text(
                            text = String.format(Locale.US, "%02d", minute),
                            fontFamily = LocalMonoFontFamily.current,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary
                        )
                        TextButton(
                            onClick = { minute = (minute + 5) % 60 },
                            modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                        ) {
                            Text("+", fontSize = 20.sp, color = VColor.AccentSolid)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Label") },
                singleLine = true,
                colors = VaultThemeDefaults.outlinedTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            val dayPresets = listOf("Every day", "Mon–Fri", "Sat, Sun", "Once")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dayPresets, key = { it }) { preset ->
                    FilterChip(
                        selected = days == preset,
                        onClick = { days = preset },
                        label = { Text(preset, maxLines = 1) },
                        colors = VaultThemeDefaults.filterChipColors(),
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isNew) {
                    OutlinedButton(
                        onClick = { onDelete(sheetAlarm.id) },
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = VColor.Danger)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", color = VColor.Danger, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            sheetAlarm.copy(
                                hour24 = hour,
                                minute = minute,
                                label = label.trim().ifBlank { "Alarm" },
                                days = days,
                                isEnabled = true
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = onAccentSolid()
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                ) {
                    Text("Save Alarm", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = Color.Transparent, modifier = Modifier.height(8.dp))
        }
    }
}
