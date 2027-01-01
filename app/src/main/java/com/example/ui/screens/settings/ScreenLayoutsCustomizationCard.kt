package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.AudioStageStyle
import com.example.security.HomeHeroStyle
import com.example.security.NoteEditorFont
import com.example.security.NotePaperStyle
import com.example.security.SettingsHubConfig
import com.example.security.VaultCustomizationStore
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScreenLayoutsCustomizationCard() {
    val state by VaultCustomizationStore.state.collectAsState()
    val sc = state.wave2.screens
    val hub = state.wave2.settingsHub

    SettingsGroupCard(
        title = stringResource(R.string.w2_screens_title),
        icon = Icons.Default.ViewQuilt
    ) {
        Text(stringResource(R.string.w2_home_hero_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        HomeHeroVisualSelector(
            selected = sc.homeHeroStyle,
            onSelect = { style ->
                VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(homeHeroStyle = style)) }
            }
        )
        Spacer(modifier = Modifier.height(6.dp))
        CustomizationSwitchItem(
            title = stringResource(R.string.w3_home_focus_title),
            subtitle = stringResource(R.string.w3_home_focus_sub),
            checked = sc.homeFocusMode,
            onCheckedChange = { on ->
                VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(homeFocusMode = on)) }
            },
            testTag = "w3_home_focus_switch"
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = sc.homeGreetingTemplate,
            onValueChange = { txt ->
                VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(homeGreetingTemplate = txt.take(36))) }
            },
            label = { Text(stringResource(R.string.w2_home_greeting_label)) },
            placeholder = { Text(stringResource(R.string.w2_home_greeting_hint)) },
            singleLine = true,
            colors = VaultThemeDefaults.outlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        CustomizationSwitchItem(
            title = stringResource(R.string.w2_edge_scrub_title),
            subtitle = stringResource(R.string.w2_edge_scrub_sub),
            checked = sc.showEdgeScrubBar,
            onCheckedChange = { on ->
                VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(showEdgeScrubBar = on)) }
            },
            testTag = "w2_edge_scrub_switch"
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(stringResource(R.string.w2_note_font_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                NoteEditorFont.INTER to R.string.w2_font_inter,
                NoteEditorFont.SERIF to R.string.w2_font_serif,
                NoteEditorFont.MONO to R.string.w2_font_mono,
                NoteEditorFont.NASKH to R.string.w2_font_naskh
            ).forEach { (font, resId) ->
                FilterChip(
                    selected = sc.noteEditorFont == font,
                    onClick = { VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(noteEditorFont = font)) } },
                    label = { Text(stringResource(resId)) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = String.format(Locale.US, "%s %.2fx", stringResource(R.string.w2_note_spacing_label), sc.noteLineSpacing),
            style = MaterialTheme.typography.labelMedium,
            color = VColor.TextSecondary
        )
        Slider(
            value = sc.noteLineSpacing,
            onValueChange = { v -> VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(noteLineSpacing = v)) } },
            valueRange = 1.1f..2.0f
        )
        Text(stringResource(R.string.w2_note_paper_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        NotePaperVisualSelector(
            selected = sc.notePaperStyle,
            onSelect = { paper ->
                VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(notePaperStyle = paper)) }
            }
        )
        CustomizationSwitchItem(
            title = stringResource(R.string.w2_note_preview_title),
            subtitle = stringResource(R.string.w2_note_preview_sub),
            checked = sc.noteAutoPreviewMarkdown,
            onCheckedChange = { on ->
                VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(noteAutoPreviewMarkdown = on)) }
            },
            testTag = "w2_note_preview_switch"
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(stringResource(R.string.w2_audio_stage_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        AudioStageVisualSelector(
            selected = sc.audioStageStyle,
            onSelect = { stage ->
                VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(audioStageStyle = stage)) }
            }
        )
        CustomizationSwitchItem(
            title = stringResource(R.string.w2_audio_viz_title),
            subtitle = stringResource(R.string.w2_audio_viz_sub),
            checked = sc.audioShowVisualizer,
            onCheckedChange = { on ->
                VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(audioShowVisualizer = on)) }
            },
            testTag = "w2_audio_viz_switch"
        )
        CustomizationSwitchItem(
            title = stringResource(R.string.w2_audio_tint_title),
            subtitle = stringResource(R.string.w2_audio_tint_sub),
            checked = sc.audioTintUsesCategory,
            onCheckedChange = { on ->
                VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(audioTintUsesCategory = on)) }
            },
            testTag = "w2_audio_tint_switch"
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(stringResource(R.string.w2_settings_hub_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        CustomizationSwitchItem(
            title = stringResource(R.string.w2_set_flat_title),
            subtitle = stringResource(R.string.w2_set_flat_sub),
            checked = hub.flatListLayout,
            onCheckedChange = { on ->
                VaultCustomizationStore.updateWave2 { w -> w.copy(settingsHub = w.settingsHub.copy(flatListLayout = on)) }
            },
            testTag = "w2_set_flat_switch"
        )
        CustomizationSwitchItem(
            title = stringResource(R.string.w2_set_search_title),
            subtitle = stringResource(R.string.w2_set_search_sub),
            checked = hub.showSettingsSearch,
            onCheckedChange = { on ->
                VaultCustomizationStore.updateWave2 { w -> w.copy(settingsHub = w.settingsHub.copy(showSettingsSearch = on)) }
            },
            testTag = "w2_set_search_switch"
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(stringResource(R.string.w2_set_pinned_title), style = MaterialTheme.typography.labelMedium, color = VColor.TextSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                SettingsHubConfig.PIN_PRESETS to R.string.cust_presets_title,
                SettingsHubConfig.PIN_COLOR_STUDIO to R.string.w2_pin_color_studio,
                SettingsHubConfig.PIN_TABS_ICONS to R.string.w2_pin_tabs,
                SettingsHubConfig.PIN_SCREEN_LAYOUTS to R.string.w2_pin_screens,
                SettingsHubConfig.PIN_DISGUISE_SKINS to R.string.w2_pin_disguise
            ).forEach { (id, resId) ->
                val pinned = id in hub.pinnedCardIds
                FilterChip(
                    selected = pinned,
                    onClick = {
                        VaultCustomizationStore.updateWave2 { w ->
                            val next = w.settingsHub.pinnedCardIds.toMutableSet()
                            if (pinned) next.remove(id) else next.add(id)
                            w.copy(settingsHub = w.settingsHub.copy(pinnedCardIds = next))
                        }
                    },
                    label = { Text(stringResource(resId)) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
    }
}
