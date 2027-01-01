package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.AlbumViewStyle
import com.example.security.AudioStageStyle
import com.example.security.DefaultVaultSort
import com.example.security.HomeHeroStyle
import com.example.security.NavBarStyle
import com.example.security.NoteEditorFont
import com.example.security.NotePaperStyle
import com.example.security.ThumbnailAspectRatio
import com.example.security.VaultCustomizationStore
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.viewmodel.VaultTab

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InPlaceCustomizeSheet(
    activeTab: VaultTab,
    onDismiss: () -> Unit,
    onOpenFullSettings: () -> Unit
) {
    val state by VaultCustomizationStore.state.collectAsState()
    val extras = state.extras
    val wave2 = state.wave2

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        modifier = Modifier.testTag("in_place_customize_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(20.dp))
                    Text(
                        text = stringResource(R.string.w2_inplace_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                }
                TextButton(onClick = { onDismiss(); onOpenFullSettings() }) {
                    Text(stringResource(R.string.w2_inplace_open_all))
                }
            }

            Surface(
                color = VColor.Bg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.w2_inplace_live_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary,
                    modifier = Modifier.padding(12.dp)
                )
            }

            when (activeTab) {
                VaultTab.ALL -> {
                    Text(stringResource(R.string.w2_home_hero_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            HomeHeroStyle.FULL to R.string.w2_hero_full,
                            HomeHeroStyle.COMPACT_STRIP to R.string.w2_hero_compact,
                            HomeHeroStyle.MINIMAL_GREETING to R.string.w2_hero_minimal
                        ).forEach { (style, resId) ->
                            FilterChip(
                                selected = wave2.screens.homeHeroStyle == style,
                                onClick = { VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(homeHeroStyle = style)) } },
                                label = { Text(stringResource(resId)) },
                                colors = VaultThemeDefaults.filterChipColors(),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    CustomizationSwitchItem(
                        title = stringResource(R.string.cust_compact_hero_title),
                        subtitle = stringResource(R.string.cust_compact_hero_sub),
                        checked = extras.compactHomeHero,
                        onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(compactHomeHero = on) } },
                        testTag = "inplace_compact_hero"
                    )
                }
                VaultTab.ALBUMS -> {
                    Text(stringResource(R.string.cust_default_album_view_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AlbumViewStyle.GRID to R.string.cust_album_grid,
                            AlbumViewStyle.LIST to R.string.cust_album_list
                        ).forEach { (style, resId) ->
                            FilterChip(
                                selected = extras.defaultAlbumView == style,
                                onClick = { VaultCustomizationStore.updateExtras { it.copy(defaultAlbumView = style) } },
                                label = { Text(stringResource(resId)) },
                                colors = VaultThemeDefaults.filterChipColors(),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                VaultTab.PHOTOS, VaultTab.VIDEOS -> {
                    Text(stringResource(R.string.cust_thumb_ratio_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThumbnailAspectRatio.SQUARE_1_1 to R.string.cust_ratio_square,
                            ThumbnailAspectRatio.PORTRAIT_3_4 to R.string.cust_ratio_portrait,
                            ThumbnailAspectRatio.LANDSCAPE_4_3 to R.string.cust_ratio_landscape
                        ).forEach { (ratio, resId) ->
                            FilterChip(
                                selected = extras.thumbnailAspectRatio == ratio,
                                onClick = { VaultCustomizationStore.updateExtras { it.copy(thumbnailAspectRatio = ratio) } },
                                label = { Text(stringResource(resId)) },
                                colors = VaultThemeDefaults.filterChipColors(),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Text(stringResource(R.string.cust_default_sort_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            DefaultVaultSort.NEWEST to R.string.cust_sort_newest,
                            DefaultVaultSort.OLDEST to R.string.cust_sort_oldest,
                            DefaultVaultSort.NAME_AZ to R.string.cust_sort_name,
                            DefaultVaultSort.LARGEST to R.string.cust_sort_largest
                        ).forEach { (sort, resId) ->
                            FilterChip(
                                selected = extras.defaultSortOrder == sort,
                                onClick = { VaultCustomizationStore.updateExtras { it.copy(defaultSortOrder = sort) } },
                                label = { Text(stringResource(resId)) },
                                colors = VaultThemeDefaults.filterChipColors(),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    CustomizationSwitchItem(
                        title = stringResource(R.string.cust_show_media_badges_title),
                        subtitle = stringResource(R.string.cust_show_media_badges_sub),
                        checked = extras.showMediaBadges,
                        onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(showMediaBadges = on) } },
                        testTag = "inplace_media_badges"
                    )
                    CustomizationSwitchItem(
                        title = stringResource(R.string.w2_edge_scrub_title),
                        subtitle = stringResource(R.string.w2_edge_scrub_sub),
                        checked = wave2.screens.showEdgeScrubBar,
                        onCheckedChange = { on ->
                            VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(showEdgeScrubBar = on)) }
                        },
                        testTag = "inplace_edge_scrub"
                    )
                }
                VaultTab.AUDIO -> {
                    Text(stringResource(R.string.w2_audio_stage_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AudioStageStyle.VINYL_DISC to R.string.w2_audio_vinyl,
                            AudioStageStyle.CLEAN_CARD to R.string.w2_audio_card,
                            AudioStageStyle.MINIMAL_BAR to R.string.w2_audio_minimal
                        ).forEach { (stage, resId) ->
                            FilterChip(
                                selected = wave2.screens.audioStageStyle == stage,
                                onClick = { VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(audioStageStyle = stage)) } },
                                label = { Text(stringResource(resId)) },
                                colors = VaultThemeDefaults.filterChipColors(),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    CustomizationSwitchItem(
                        title = stringResource(R.string.w2_audio_viz_title),
                        subtitle = stringResource(R.string.w2_audio_viz_sub),
                        checked = wave2.screens.audioShowVisualizer,
                        onCheckedChange = { on ->
                            VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(audioShowVisualizer = on)) }
                        },
                        testTag = "inplace_audio_viz"
                    )
                    CustomizationSwitchItem(
                        title = stringResource(R.string.w2_audio_tint_title),
                        subtitle = stringResource(R.string.w2_audio_tint_sub),
                        checked = wave2.screens.audioTintUsesCategory,
                        onCheckedChange = { on ->
                            VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(audioTintUsesCategory = on)) }
                        },
                        testTag = "inplace_audio_tint"
                    )
                }
                VaultTab.DOCS_NOTES -> {
                    Text(stringResource(R.string.w2_note_font_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            NoteEditorFont.INTER to R.string.w2_font_inter,
                            NoteEditorFont.SERIF to R.string.w2_font_serif,
                            NoteEditorFont.MONO to R.string.w2_font_mono,
                            NoteEditorFont.NASKH to R.string.w2_font_naskh
                        ).forEach { (font, resId) ->
                            FilterChip(
                                selected = wave2.screens.noteEditorFont == font,
                                onClick = { VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(noteEditorFont = font)) } },
                                label = { Text(stringResource(resId)) },
                                colors = VaultThemeDefaults.filterChipColors(),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Text(stringResource(R.string.w2_note_paper_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            NotePaperStyle.PLAIN to R.string.w2_paper_plain,
                            NotePaperStyle.LINED to R.string.w2_paper_lined,
                            NotePaperStyle.SEPIA to R.string.w2_paper_sepia,
                            NotePaperStyle.DARK_CARBON to R.string.w2_paper_carbon
                        ).forEach { (paper, resId) ->
                            FilterChip(
                                selected = wave2.screens.notePaperStyle == paper,
                                onClick = { VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(notePaperStyle = paper)) } },
                                label = { Text(stringResource(resId)) },
                                colors = VaultThemeDefaults.filterChipColors(),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    CustomizationSwitchItem(
                        title = stringResource(R.string.w2_note_preview_title),
                        subtitle = stringResource(R.string.w2_note_preview_sub),
                        checked = wave2.screens.noteAutoPreviewMarkdown,
                        onCheckedChange = { on ->
                            VaultCustomizationStore.updateWave2 { w -> w.copy(screens = w.screens.copy(noteAutoPreviewMarkdown = on)) }
                        },
                        testTag = "inplace_note_preview"
                    )
                    CustomizationSwitchItem(
                        title = stringResource(R.string.cust_show_file_ext_title),
                        subtitle = stringResource(R.string.cust_show_file_ext_sub),
                        checked = extras.showFileExtensions,
                        onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(showFileExtensions = on) } },
                        testTag = "inplace_file_ext"
                    )
                }
                else -> {
                    CustomizationSwitchItem(
                        title = stringResource(R.string.cust_show_file_ext_title),
                        subtitle = stringResource(R.string.cust_show_file_ext_sub),
                        checked = extras.showFileExtensions,
                        onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(showFileExtensions = on) } },
                        testTag = "inplace_file_ext"
                    )
                }
            }

            Text(stringResource(R.string.cust_nav_style_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    NavBarStyle.STANDARD_M3 to R.string.cust_nav_standard,
                    NavBarStyle.FLOATING_PILL to R.string.cust_nav_floating,
                    NavBarStyle.COMPACT_STRIP to R.string.cust_nav_compact
                ).forEach { (style, resId) ->
                    FilterChip(
                        selected = extras.navBarStyle == style,
                        onClick = { VaultCustomizationStore.updateExtras { it.copy(navBarStyle = style) } },
                        label = { Text(stringResource(resId)) },
                        colors = VaultThemeDefaults.filterChipColors(),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            CustomizationSwitchItem(
                title = stringResource(R.string.w2_amoled_title),
                subtitle = stringResource(R.string.w2_amoled_sub),
                checked = wave2.colors.amoledPureBlackOverride,
                onCheckedChange = { on ->
                    VaultCustomizationStore.updateWave2 { w -> w.copy(colors = w.colors.copy(amoledPureBlackOverride = on)) }
                },
                testTag = "inplace_amoled"
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
