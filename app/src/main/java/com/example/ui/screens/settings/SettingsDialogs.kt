package com.example.ui.screens.settings

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.DisguiseLauncherManager
import com.example.security.DisguiseMode
import com.example.security.PinSecurityManager
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics

@Composable
fun AutoLockDialog(
    options: List<Pair<Int, String>>,
    selectedSeconds: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_dlg_autolock_title), color = VColor.TextPrimary, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEach { (seconds, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.Touch)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                Haptics.tick()
                                onSelect(seconds)
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedSeconds == seconds,
                            onClick = {
                                Haptics.tick()
                                onSelect(seconds)
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = VColor.AccentSolid,
                                unselectedColor = VColor.OutlineStrong
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, color = VColor.TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2
    )
}

@Composable
fun PrivacyDisclosureDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_dlg_privacy_model_title), color = VColor.TextPrimary, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_dlg_privacy_hidden_body),
                    color = VColor.TextPrimary,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(R.string.settings_dlg_privacy_cloud_body),
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(R.string.settings_dlg_privacy_carrier_body),
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(R.string.settings_dlg_privacy_network_body),
                    color = VColor.AccentSolid,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.settings_dlg_understood), color = VColor.AccentSolid)
            }
        },
        containerColor = VColor.Surface2
    )
}

@Composable
fun SafeResetDialog(
    onConfirmReset: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_dlg_reset_title), color = VColor.TextPrimary, style = MaterialTheme.typography.titleLarge) },
        text = {
            Text(
                stringResource(R.string.settings_dlg_reset_body),
                color = VColor.TextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    Haptics.heavy()
                    onConfirmReset()
                },
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.settings_dlg_confirm_reset), color = VColor.Danger, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.cancel), color = VColor.TextPrimary)
            }
        },
        containerColor = VColor.Surface2
    )
}

@Composable
fun HelplineDialog(
    initialJazz: String,
    initialZong: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var jazzNum by remember { mutableStateOf(initialJazz) }
    var zongNum by remember { mutableStateOf(initialZong) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_dlg_helplines_title), color = VColor.TextPrimary, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = jazzNum,
                    onValueChange = { jazzNum = it },
                    label = { Text(stringResource(R.string.settings_dlg_helpline_jazz)) },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1)
                )
                OutlinedTextField(
                    value = zongNum,
                    onValueChange = { zongNum = it },
                    label = { Text(stringResource(R.string.settings_dlg_helpline_zong)) },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    Haptics.tick()
                    onSave(jazzNum, zongNum)
                },
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.settings_dlg_save), color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2
    )
}

@Composable
fun DisguisePickerDialog(
    context: Context,
    securityManager: PinSecurityManager,
    currentDisguise: DisguiseMode,
    experimentalCoversEnabled: Boolean,
    onToggleExperimental: (Boolean) -> Unit,
    onSelectDisguise: (DisguiseMode, String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_dlg_cover_disguise_title), color = VColor.TextPrimary, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val simName = stringResource(R.string.settings_dlg_disguise_sim_name)
                val calcName = stringResource(R.string.settings_dlg_disguise_calc_title)
                val notesName = stringResource(R.string.settings_dlg_disguise_notes_title)
                val weatherName = stringResource(R.string.settings_dlg_disguise_weather_title)
                val clockName = stringResource(R.string.settings_dlg_disguise_clock_name)

                Text(
                    stringResource(R.string.settings_dlg_disguise_desc),
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(4.dp))

                DisguiseOptionRow(
                    title = stringResource(R.string.settings_dlg_disguise_sim_title),
                    subtitle = stringResource(R.string.settings_dlg_disguise_sim_sub),
                    selected = currentDisguise == DisguiseMode.SIM_SERVICE,
                    onClick = {
                        DisguiseLauncherManager.applyDisguise(context, DisguiseMode.SIM_SERVICE)
                        onSelectDisguise(DisguiseMode.SIM_SERVICE, simName)
                    }
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = VColor.Surface1)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.settings_dlg_additional_covers), color = VColor.TextPrimary, style = MaterialTheme.typography.labelLarge)
                            Text(stringResource(R.string.settings_dlg_additional_covers_sub), color = VColor.TextSecondary, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = experimentalCoversEnabled,
                            onCheckedChange = {
                                Haptics.tick()
                                onToggleExperimental(it)
                            },
                            colors = VaultThemeDefaults.switchColors()
                        )
                    }
                }

                if (experimentalCoversEnabled) {
                    DisguiseOptionRow(
                        title = calcName,
                        subtitle = stringResource(R.string.settings_dlg_disguise_calc_sub),
                        selected = currentDisguise == DisguiseMode.CALCULATOR,
                        onClick = {
                            DisguiseLauncherManager.applyDisguise(context, DisguiseMode.CALCULATOR)
                            onSelectDisguise(DisguiseMode.CALCULATOR, calcName)
                        }
                    )
                    DisguiseOptionRow(
                        title = notesName,
                        subtitle = stringResource(R.string.settings_dlg_disguise_notes_sub),
                        selected = currentDisguise == DisguiseMode.NOTES,
                        onClick = {
                            DisguiseLauncherManager.applyDisguise(context, DisguiseMode.NOTES)
                            onSelectDisguise(DisguiseMode.NOTES, notesName)
                        }
                    )
                    DisguiseOptionRow(
                        title = weatherName,
                        subtitle = stringResource(R.string.settings_dlg_disguise_weather_sub),
                        selected = currentDisguise == DisguiseMode.WEATHER,
                        onClick = {
                            DisguiseLauncherManager.applyDisguise(context, DisguiseMode.WEATHER)
                            onSelectDisguise(DisguiseMode.WEATHER, weatherName)
                        }
                    )
                    DisguiseOptionRow(
                        title = stringResource(R.string.settings_dlg_disguise_clock_title),
                        subtitle = stringResource(R.string.settings_dlg_disguise_clock_sub),
                        selected = currentDisguise == DisguiseMode.CLOCK,
                        onClick = {
                            DisguiseLauncherManager.applyDisguise(context, DisguiseMode.CLOCK)
                            onSelectDisguise(DisguiseMode.CLOCK, clockName)
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.settings_dlg_done), color = VColor.AccentSolid)
            }
        },
        containerColor = VColor.Surface2
    )
}

@Composable
private fun DisguiseOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.Touch)
            .clip(RoundedCornerShape(10.dp))
            .clickable {
                Haptics.tick()
                onClick()
            }
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = {
                Haptics.tick()
                onClick()
            },
            colors = RadioButtonDefaults.colors(
                selectedColor = VColor.AccentSolid,
                unselectedColor = VColor.OutlineStrong
            )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(title, color = VColor.TextPrimary, style = MaterialTheme.typography.labelLarge)
            Text(subtitle, color = VColor.TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun RadioOptionDialog(
    title: String,
    description: String? = null,
    options: List<Pair<Int, String>>,
    selectedValue: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = VColor.TextPrimary, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (description != null) {
                    Text(description, color = VColor.TextSecondary, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(4.dp))
                }
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.Touch)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                Haptics.tick()
                                onSelect(value)
                            }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedValue == value,
                            onClick = {
                                Haptics.tick()
                                onSelect(value)
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = VColor.AccentSolid,
                                unselectedColor = VColor.OutlineStrong
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(label, color = VColor.TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.settings_dlg_close), color = VColor.AccentSolid)
            }
        },
        containerColor = VColor.Surface2
    )
}
