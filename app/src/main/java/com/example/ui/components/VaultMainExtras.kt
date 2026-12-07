package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatchTagsDialog(
    itemCount: Int,
    initialTags: List<String>,
    suggestedTags: List<String>,
    onApply: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val activeTags = remember(initialTags) {
        mutableStateListOf<String>().apply { addAll(initialTags.distinct()) }
    }
    var newTagInput by remember { mutableStateOf("") }
    val allSuggestions = remember(suggestedTags) {
        (suggestedTags + listOf("important", "id", "work", "personal", "receipt", "scan", "travel")).distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Tag $itemCount Selected Item(s)",
                color = VColor.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTagInput,
                        onValueChange = { newTagInput = it },
                        label = { Text("Add tag") },
                        singleLine = true,
                        colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val clean = newTagInput.trim().lowercase()
                            if (clean.isNotEmpty() && !activeTags.any { it.equals(clean, ignoreCase = true) }) {
                                activeTags.add(clean)
                            }
                            newTagInput = ""
                        },
                        modifier = Modifier.size(Dimens.Touch)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Tag", tint = VColor.AccentSolid)
                    }
                }

                if (activeTags.isNotEmpty()) {
                    Text("Applied Tags", style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeTags.forEach { tag ->
                            FilterChip(
                                selected = true,
                                onClick = { activeTags.remove(tag) },
                                label = { Text("#$tag") },
                                trailingIcon = {
                                    Icon(Icons.Default.Close, contentDescription = "Remove $tag", modifier = Modifier.size(14.dp))
                                },
                                colors = VaultThemeDefaults.filterChipColors(
                                    containerColor = VColor.Surface1,
                                    selectedContainerColor = VColor.AccentSolid,
                                    selectedLabelColor = onAccentSolid(),
                                    selectedIconColor = onAccentSolid()
                                )
                            )
                        }
                    }
                }

                Text("Quick Suggestions", style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allSuggestions.forEach { sug ->
                        val isSelected = activeTags.any { it.equals(sug, ignoreCase = true) }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                Haptics.tick()
                                if (isSelected) {
                                    activeTags.removeAll { it.equals(sug, ignoreCase = true) }
                                } else {
                                    activeTags.add(sug)
                                }
                            },
                            label = { Text("#$sug", fontSize = 11.sp) },
                            colors = VaultThemeDefaults.filterChipColors(
                                containerColor = VColor.Surface1,
                                selectedContainerColor = VColor.AccentSolid,
                                selectedLabelColor = onAccentSolid(),
                                selectedIconColor = onAccentSolid()
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = VColor.Outline,
                                selectedBorderColor = VColor.AccentSolid
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                Haptics.tick()
                onApply(activeTags.toList())
            }) {
                Text("Apply Tags", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2
    )
}
