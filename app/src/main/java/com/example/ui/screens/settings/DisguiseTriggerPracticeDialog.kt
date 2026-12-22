package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.DisguiseMode
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.theme.tabular
import com.example.ui.util.Haptics

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DisguiseTriggerPracticeDialog(
    disguiseMode: DisguiseMode,
    onCompleted: () -> Unit,
    onDismiss: () -> Unit
) {
    var clockTaps by remember(disguiseMode) { mutableIntStateOf(0) }
    var practiced by remember(disguiseMode) { mutableStateOf(false) }

    val hintText = when (disguiseMode) {
        DisguiseMode.CALCULATOR -> stringResource(R.string.recovery_hint_calculator)
        DisguiseMode.NOTES -> stringResource(R.string.recovery_hint_notes)
        DisguiseMode.WEATHER -> stringResource(R.string.recovery_hint_weather)
        DisguiseMode.CLOCK -> stringResource(R.string.recovery_hint_clock)
        DisguiseMode.SIM_SERVICE -> stringResource(R.string.recovery_hint_sim)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            Text(
                text = stringResource(R.string.recovery_practice_title),
                color = VColor.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (practiced) VColor.Success.copy(alpha = 0.16f) else VColor.Surface2,
                    border = BorderStroke(
                        Dimens.Border,
                        if (practiced) VColor.Success else VColor.AccentSolid.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .testTag("disguise_practice_pad")
                        .combinedClickable(
                            onClick = {
                                if (practiced) return@combinedClickable
                                when (disguiseMode) {
                                    DisguiseMode.CLOCK -> {
                                        clockTaps++
                                        Haptics.tick()
                                        if (clockTaps >= 4) {
                                            practiced = true
                                        }
                                    }
                                    DisguiseMode.SIM_SERVICE, DisguiseMode.CALCULATOR -> {
                                        Haptics.tick()
                                        practiced = true
                                    }
                                    DisguiseMode.NOTES, DisguiseMode.WEATHER -> {
                                        Haptics.tick()
                                    }
                                }
                            },
                            onLongClick = {
                                if (disguiseMode == DisguiseMode.NOTES || disguiseMode == DisguiseMode.WEATHER) {
                                    Haptics.tick()
                                    practiced = true
                                }
                            }
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (practiced) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = VColor.Success
                                )
                                Text(
                                    text = stringResource(R.string.recovery_practice_success),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VColor.Success,
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            val ctaLabel = when (disguiseMode) {
                                DisguiseMode.SIM_SERVICE -> stringResource(R.string.recovery_practice_sim_cta)
                                DisguiseMode.CALCULATOR -> stringResource(R.string.recovery_practice_calc_cta)
                                DisguiseMode.NOTES -> stringResource(R.string.recovery_practice_notes_cta)
                                DisguiseMode.WEATHER -> stringResource(R.string.recovery_practice_weather_cta)
                                DisguiseMode.CLOCK -> stringResource(R.string.recovery_practice_clock_cta, clockTaps)
                            }
                            Text(
                                text = ctaLabel,
                                style = MaterialTheme.typography.titleSmall.tabular(LocalMonoFontFamily.current),
                                color = VColor.AccentSolid,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onCompleted,
                enabled = practiced,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.AccentSolid,
                    contentColor = onAccentSolid()
                ),
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("disguise_practice_confirm")
            ) {
                Text(stringResource(R.string.recovery_confirm_drill))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        }
    )
}
