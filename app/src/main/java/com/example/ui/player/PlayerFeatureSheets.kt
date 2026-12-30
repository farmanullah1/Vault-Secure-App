package com.example.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MediaBookmarkEntity
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.formatDuration
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerEqualizerSheet(
    state: EqUiState,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (index: Int, value: Float) -> Unit,
    onToggleLoudnessBoost: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    VaultModalBottomSheet(onDismissRequest = onDismiss, containerColor = VColor.Surface1) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.EdgeMargin, vertical = 10.dp)
                .testTag("player_equalizer_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = VColor.AccentSolid)
                Text(stringResource(R.string.player_eq_title), style = MaterialTheme.typography.titleLarge, color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EqPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = state.preset == preset,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(preset.title) },
                        colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                        modifier = Modifier.heightIn(min = Dimens.Touch).testTag("eq_preset_${preset.id}")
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = VColor.AccentB)
                        Column {
                            Text(stringResource(R.string.player_eq_boost_title), color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.player_eq_boost_sub), style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                        }
                    }
                    Switch(
                        checked = state.loudnessBoostEnabled,
                        onCheckedChange = onToggleLoudnessBoost,
                        colors = VaultThemeDefaults.switchColors()
                    )
                }
            }

            HorizontalDivider(color = VColor.Outline.copy(alpha = 0.5f))

            if (!state.hardwareEqSupported) {
                Text(
                    stringResource(R.string.player_eq_hw_fallback),
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.TextSecondary
                )
            }

            state.bandNormalized.forEachIndexed { idx, value ->
                val dbApprox = (value * 12f).roundToInt()
                val labelHz = state.bandLabelsHz.getOrElse(idx) { "Band ${idx + 1}" }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = labelHz,
                        style = MaterialTheme.typography.labelMedium,
                        color = VColor.TextPrimary,
                        modifier = Modifier.width(56.dp)
                    )
                    Slider(
                        value = value,
                        onValueChange = { onBandChange(idx, it) },
                        valueRange = -1f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = VColor.AccentSolid,
                            activeTrackColor = VColor.AccentSolid,
                            inactiveTrackColor = VColor.Surface2
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${if (dbApprox >= 0) "+" else ""}${dbApprox}dB",
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.AccentB,
                        modifier = Modifier.width(44.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerBookmarksSheet(
    currentPositionMs: Long,
    bookmarks: List<MediaBookmarkEntity>,
    onAddBookmark: (positionMs: Long, label: String) -> Unit,
    onSeekTo: (positionMs: Long) -> Unit,
    onDeleteBookmark: (bookmarkId: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val mono = LocalMonoFontFamily.current
    var labelInput by remember { mutableStateOf("") }

    VaultModalBottomSheet(onDismissRequest = onDismiss, containerColor = VColor.Surface1) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 10.dp)
                .testTag("player_bookmarks_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val defaultMarkFmt = stringResource(R.string.player_bm_default_fmt, formatDuration(currentPositionMs))
            Text(
                stringResource(R.string.player_bm_title),
                style = MaterialTheme.typography.titleLarge,
                color = VColor.TextPrimary,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { labelInput = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.player_bm_placeholder), color = VColor.TextTertiary) },
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier.weight(1f).testTag("bookmark_label_input")
                )
                Button(
                    onClick = {
                        val finalLabel = labelInput.trim().ifBlank { defaultMarkFmt }
                        onAddBookmark(currentPositionMs, finalLabel)
                        labelInput = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                    modifier = Modifier.heightIn(min = Dimens.Touch).testTag("bookmark_add_button")
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(formatDuration(currentPositionMs))
                }
            }

            if (bookmarks.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VColor.Surface2,
                    border = BorderStroke(1.dp, VColor.Outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.BookmarkBorder, contentDescription = null, tint = VColor.TextTertiary, modifier = Modifier.size(32.dp))
                        Text(stringResource(R.string.player_bm_empty_title), color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.player_bm_empty_sub), style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(bookmarks, key = { it.id }) { bm ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VColor.Surface2,
                            border = BorderStroke(1.dp, VColor.Outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSeekTo(bm.positionMs)
                                    onDismiss()
                                }
                                .testTag("bookmark_item_${bm.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.label, color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(formatDuration(bm.positionMs), fontFamily = mono, style = MaterialTheme.typography.labelSmall, color = VColor.AccentB)
                                }
                                IconButton(
                                    onClick = { onDeleteBookmark(bm.id) },
                                    modifier = Modifier.size(Dimens.Touch)
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.player_bm_delete_cd), tint = VColor.Danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AbLoopControlPill(
    aMs: Long,
    bMs: Long,
    onSetA: () -> Unit,
    onSetB: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = VColor.Surface1.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.55f)),
        modifier = modifier.testTag("ab_loop_control_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.Repeat, contentDescription = null, tint = VColor.AccentB, modifier = Modifier.size(16.dp))
            TextButton(onClick = onSetA, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(if (aMs >= 0L) "A ${formatDuration(aMs)}" else stringResource(R.string.player_ab_set_a), color = VColor.AccentA, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onSetB, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(if (bMs > aMs && bMs >= 0L) "B ${formatDuration(bMs)}" else stringResource(R.string.player_ab_set_b), color = VColor.AccentB, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onClear, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.player_ab_exit_cd), tint = VColor.TextSecondary)
            }
        }
    }
}
