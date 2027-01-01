package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Masks
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.CalculatorSkin
import com.example.security.ClockCoverSkin
import com.example.security.GestureAction
import com.example.security.NotesCoverSkin
import com.example.security.VaultCustomizationStore
import com.example.security.WeatherCoverSkin
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisguiseSkinsAndGesturesCard(isDecoyActive: Boolean) {
    val state by VaultCustomizationStore.state.collectAsState()
    val d = state.wave2.disguise
    val decoy = state.wave2.decoyTheme

    SettingsGroupCard(
        title = stringResource(R.string.w2_disguise_title),
        icon = Icons.Default.Masks
    ) {
        Text(stringResource(R.string.w2_skin_calc_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        DisguiseSkinSwatchRow(
            items = listOf(
                DisguiseSkinSwatch(CalculatorSkin.CLASSIC, R.string.w2_calc_classic, Color(0xFF1E222A), Color(0xFFFF9800), Color.White),
                DisguiseSkinSwatch(CalculatorSkin.MINIMAL_DARK, R.string.w2_calc_minimal, Color(0xFF0C0E12), Color(0xFF94A3B8), Color.White),
                DisguiseSkinSwatch(CalculatorSkin.PASTEL_SCI, R.string.w2_calc_pastel, Color(0xFFEAF2F8), Color(0xFF6366F1), Color(0xFF1E293B)),
                DisguiseSkinSwatch(CalculatorSkin.RETRO_LEDGER, R.string.w2_calc_retro, Color(0xFFEDE6D6), Color(0xFF2F6F4E), Color(0xFF292524))
            ),
            selected = d.calculatorSkin,
            testTagPrefix = "w3_calc_skin",
            onSelect = { skin -> VaultCustomizationStore.updateWave2 { w -> w.copy(disguise = w.disguise.copy(calculatorSkin = skin)) } }
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text(stringResource(R.string.w2_skin_notes_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        DisguiseSkinSwatchRow(
            items = listOf(
                DisguiseSkinSwatch(NotesCoverSkin.PAPER, R.string.w2_notes_paper, Color(0xFFF6EFE2), Color(0xFFB45309), Color(0xFF292524)),
                DisguiseSkinSwatch(NotesCoverSkin.DARK, R.string.w2_notes_dark, Color(0xFF141820), Color(0xFF60A5FA), Color.White),
                DisguiseSkinSwatch(NotesCoverSkin.CHECKLIST, R.string.w2_notes_checklist, Color(0xFFEBF5EE), Color(0xFF16A34A), Color(0xFF14532D))
            ),
            selected = d.notesCoverSkin,
            testTagPrefix = "w3_notes_skin",
            onSelect = { skin -> VaultCustomizationStore.updateWave2 { w -> w.copy(disguise = w.disguise.copy(notesCoverSkin = skin)) } }
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text(stringResource(R.string.w2_skin_weather_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        DisguiseSkinSwatchRow(
            items = listOf(
                DisguiseSkinSwatch(WeatherCoverSkin.SKY_GLASS, R.string.w2_weather_sky, Color(0xFF2563EB), Color(0xFFFDE047), Color.White),
                DisguiseSkinSwatch(WeatherCoverSkin.MINIMALIST, R.string.w2_weather_minimal, Color(0xFF181C24), Color(0xFF38BDF8), Color.White)
            ),
            selected = d.weatherCoverSkin,
            testTagPrefix = "w3_weather_skin",
            onSelect = { skin -> VaultCustomizationStore.updateWave2 { w -> w.copy(disguise = w.disguise.copy(weatherCoverSkin = skin)) } }
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text(stringResource(R.string.w2_skin_clock_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        DisguiseSkinSwatchRow(
            items = listOf(
                DisguiseSkinSwatch(ClockCoverSkin.ANALOG, R.string.w2_clock_analog, Color(0xFF1E293B), Color(0xFFF59E0B), Color.White),
                DisguiseSkinSwatch(ClockCoverSkin.DIGITAL_OLED, R.string.w2_clock_digital, Color(0xFF000000), Color(0xFF10B981), Color(0xFFD1FAE5)),
                DisguiseSkinSwatch(ClockCoverSkin.FLIP_DESK, R.string.w2_clock_flip, Color(0xFF262626), Color(0xFFE5E5E5), Color.White)
            ),
            selected = d.clockCoverSkin,
            testTagPrefix = "w3_clock_skin",
            onSelect = { skin -> VaultCustomizationStore.updateWave2 { w -> w.copy(disguise = w.disguise.copy(clockCoverSkin = skin)) } }
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(stringResource(R.string.w2_gesture_dt_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                GestureAction.NONE to R.string.w2_gest_none,
                GestureAction.LOCK_COVER to R.string.w2_gest_lock,
                GestureAction.PAUSE_AND_LOCK to R.string.w2_gest_pause_lock,
                GestureAction.OPEN_SEARCH to R.string.w2_gest_search
            ).let { base ->
                if (isDecoyActive) base else base + (GestureAction.OPEN_DECOY to R.string.w2_gest_decoy)
            }.forEach { (action, resId) ->
                FilterChip(
                    selected = d.doubleTapTopBarAction == action,
                    onClick = { VaultCustomizationStore.updateWave2 { w -> w.copy(disguise = w.disguise.copy(doubleTapTopBarAction = action)) } },
                    label = { Text(stringResource(resId)) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        if (!isDecoyActive) {
            Spacer(modifier = Modifier.height(12.dp))
            CustomizationSwitchItem(
                title = stringResource(R.string.w2_decoy_theme_title),
                subtitle = stringResource(R.string.w2_decoy_theme_sub),
                checked = decoy.separateThemeEnabled,
                onCheckedChange = { on ->
                    VaultCustomizationStore.updateWave2 { w ->
                        w.copy(decoyTheme = w.decoyTheme.copy(separateThemeEnabled = on))
                    }
                },
                testTag = "w2_decoy_theme_switch"
            )
            if (decoy.separateThemeEnabled) {
                val preview = Color(android.graphics.Color.HSVToColor(floatArrayOf(decoy.decoyAccentHueDegrees, 0.58f, 0.85f)))
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    stringResource(R.string.w2_decoy_hue_fmt, decoy.decoyAccentHueDegrees.toInt()),
                    style = MaterialTheme.typography.labelMedium,
                    color = VColor.TextSecondary
                )
                Slider(
                    value = decoy.decoyAccentHueDegrees,
                    onValueChange = { h ->
                        VaultCustomizationStore.updateWave2 { w -> w.copy(decoyTheme = w.decoyTheme.copy(decoyAccentHueDegrees = h)) }
                    },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(thumbColor = preview, activeTrackColor = preview)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        null to R.string.w2_decoy_pol_follow,
                        true to R.string.w2_decoy_pol_dark,
                        false to R.string.w2_decoy_pol_light
                    ).forEach { (pol, resId) ->
                        FilterChip(
                            selected = decoy.decoyForceDark == pol,
                            onClick = {
                                VaultCustomizationStore.updateWave2 { w -> w.copy(decoyTheme = w.decoyTheme.copy(decoyForceDark = pol)) }
                            },
                            label = { Text(stringResource(resId)) },
                            colors = VaultThemeDefaults.filterChipColors(),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }
    }
}
