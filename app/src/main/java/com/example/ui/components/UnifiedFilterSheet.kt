package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DurationBucket
import com.example.data.model.SmartTagEngine
import com.example.data.model.SourceEntity
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.viewmodel.SortOption
import com.example.viewmodel.TimelineGroupingMode

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun UnifiedFilterSheet(
    sortOption: SortOption,
    onSelectSort: (SortOption) -> Unit,
    favoritesOnly: Boolean,
    onToggleFavorites: () -> Unit,
    sources: List<SourceEntity>,
    selectedSourceId: String?,
    onSelectSource: (String?) -> Unit,
    folders: List<String>,
    selectedFolder: String?,
    onSelectFolder: (String?) -> Unit,
    activeFilterChip: String,
    userTags: List<String>,
    onSelectFilterChip: (String) -> Unit,
    showVideoLengthControls: Boolean,
    selectedDurationBucket: DurationBucket,
    onSelectDurationBucket: (DurationBucket) -> Unit,
    isGroupByLength: Boolean,
    onToggleGroupByLength: () -> Unit,
    showLayoutControls: Boolean,
    gridColumns: Int,
    onSetGridColumns: (Int) -> Unit,
    isMasonryGrid: Boolean,
    onToggleMasonryGrid: () -> Unit,
    showTimelineHeaders: Boolean,
    onToggleTimelineHeaders: () -> Unit,
    timelineGroupingMode: TimelineGroupingMode = TimelineGroupingMode.DAY,
    onSelectTimelineGroupingMode: (TimelineGroupingMode) -> Unit = {},
    showGridFilenames: Boolean = false,
    onToggleGridFilenames: () -> Unit = {},
    onResetAll: () -> Unit,
    onSaveFilterView: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var saveViewName by remember { mutableStateOf("") }

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.EdgeMargin)
                .padding(bottom = 24.dp)
                .testTag("unified_filter_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.FilterList, contentDescription = null, tint = VColor.AccentSolid)
                    Text(
                        text = stringResource(R.string.filter_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                }
                TextButton(
                    onClick = onResetAll,
                    modifier = Modifier.testTag("filter_sheet_reset_all")
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.filter_reset), color = VColor.AccentSolid)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sort Options
            Text(stringResource(R.string.filter_sort_order), style = MaterialTheme.typography.labelLarge, color = VColor.TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val sorts = listOf(
                    SortOption.DATE_DESC to stringResource(R.string.sort_newest),
                    SortOption.DATE_ASC to stringResource(R.string.sort_oldest),
                    SortOption.NAME_ASC to stringResource(R.string.sort_name_az),
                    SortOption.SIZE_DESC to stringResource(R.string.sort_largest),
                    SortOption.DURATION_DESC to stringResource(R.string.sort_longest),
                    SortOption.DURATION_ASC to stringResource(R.string.sort_shortest)
                )
                sorts.forEach { (option, label) ->
                    val selected = sortOption == option
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectSort(option) },
                        label = { Text(label) },
                        colors = unifiedFilterChipColors(),
                        modifier = Modifier.testTag("filter_sort_${option.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Flags & Sources
            Text(stringResource(R.string.filter_quick_sources), style = MaterialTheme.typography.labelLarge, color = VColor.TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = onToggleFavorites,
                    label = { Text(stringResource(R.string.filter_favorites_only)) },
                    leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = unifiedFilterChipColors(),
                    modifier = Modifier.testTag("filter_favorites_toggle")
                )
                FilterChip(
                    selected = activeFilterChip == "LARGE",
                    onClick = { onSelectFilterChip(if (activeFilterChip == "LARGE") "ALL" else "LARGE") },
                    label = { Text(stringResource(R.string.filter_large_50mb)) },
                    colors = unifiedFilterChipColors(),
                    modifier = Modifier.testTag("filter_large_toggle")
                )
                if (sources.isNotEmpty()) {
                    FilterChip(
                        selected = selectedSourceId == null,
                        onClick = { onSelectSource(null) },
                        label = { Text(stringResource(R.string.filter_all_sources)) },
                        colors = unifiedFilterChipColors()
                    )
                    sources.forEach { src ->
                        FilterChip(
                            selected = selectedSourceId == src.label,
                            onClick = { onSelectSource(if (selectedSourceId == src.label) null else src.label) },
                            label = { Text(src.label) },
                            colors = unifiedFilterChipColors(),
                            modifier = Modifier.testTag("filter_source_${src.label}")
                        )
                    }
                }
            }

            // Albums
            if (folders.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(stringResource(R.string.filter_album_heading), style = MaterialTheme.typography.labelLarge, color = VColor.TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = selectedFolder == null,
                        onClick = { onSelectFolder(null) },
                        label = { Text(stringResource(R.string.filter_all_albums)) },
                        leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = unifiedFilterChipColors()
                    )
                    folders.forEach { folder ->
                        FilterChip(
                            selected = selectedFolder.equals(folder, ignoreCase = true),
                            onClick = { onSelectFolder(if (selectedFolder.equals(folder, ignoreCase = true)) null else folder) },
                            label = { Text(folder) },
                            colors = unifiedFilterChipColors()
                        )
                    }
                }
            }

            // Smart & User Tags
            val smartTags = remember { SmartTagEngine.getAllAvailableFilters() }
            Spacer(modifier = Modifier.height(14.dp))
            Text(stringResource(R.string.filter_tags_smart_categories), style = MaterialTheme.typography.labelLarge, color = VColor.TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (userTags + smartTags).distinct().forEach { tag ->
                    val token = "TAG:$tag"
                    val selected = activeFilterChip.equals(token, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilterChip(if (selected) "ALL" else token) },
                        label = { Text("#$tag") },
                        colors = unifiedFilterChipColors()
                    )
                }
            }

            // Video Duration Buckets
            if (showVideoLengthControls) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(stringResource(R.string.filter_video_duration), style = MaterialTheme.typography.labelLarge, color = VColor.TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DurationBucket.entries.forEach { bucket ->
                        FilterChip(
                            selected = selectedDurationBucket == bucket,
                            onClick = { onSelectDurationBucket(bucket) },
                            label = { Text(bucket.label) },
                            colors = unifiedFilterChipColors()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.filter_group_videos_duration), style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                    Switch(
                        checked = isGroupByLength,
                        onCheckedChange = { onToggleGroupByLength() },
                        colors = VaultThemeDefaults.switchColors()
                    )
                }
            }

            // Grid Density & Layout Toggles
            if (showLayoutControls) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(stringResource(R.string.filter_grid_density_view), style = MaterialTheme.typography.labelLarge, color = VColor.TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4, 5).forEach { cols ->
                        FilterChip(
                            selected = gridColumns == cols,
                            onClick = { onSetGridColumns(cols) },
                            label = { Text(stringResource(R.string.filter_col_count_fmt, cols)) },
                            colors = unifiedFilterChipColors(),
                            modifier = Modifier.testTag("filter_cols_$cols")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.filter_masonry_grid), style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                    Switch(
                        checked = isMasonryGrid,
                        onCheckedChange = { onToggleMasonryGrid() },
                        colors = VaultThemeDefaults.switchColors()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.filter_show_filenames), style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                    Switch(
                        checked = showGridFilenames,
                        onCheckedChange = { onToggleGridFilenames() },
                        colors = VaultThemeDefaults.switchColors(),
                        modifier = Modifier.testTag("filter_show_filenames_switch")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.filter_timeline_headers), style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                    Switch(
                        checked = showTimelineHeaders,
                        onCheckedChange = { onToggleTimelineHeaders() },
                        colors = VaultThemeDefaults.switchColors()
                    )
                }
                if (showTimelineHeaders) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimelineGroupingMode.entries.forEach { mode ->
                            val label = when (mode) {
                                TimelineGroupingMode.DAY -> stringResource(R.string.filter_timeline_day)
                                TimelineGroupingMode.MONTH -> stringResource(R.string.filter_timeline_month)
                                TimelineGroupingMode.YEAR -> stringResource(R.string.filter_timeline_year)
                            }
                            FilterChip(
                                selected = timelineGroupingMode == mode,
                                onClick = { onSelectTimelineGroupingMode(mode) },
                                label = { Text(label) },
                                colors = unifiedFilterChipColors(),
                                modifier = Modifier.testTag("timeline_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = VColor.Outline)
            Spacer(modifier = Modifier.height(14.dp))

            // Save Current Filter View
            Text(stringResource(R.string.filter_save_preset_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = saveViewName,
                    onValueChange = { saveViewName = it },
                    placeholder = { Text(stringResource(R.string.filter_save_preset_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_filter_view_input")
                )
                Button(
                    onClick = {
                        if (saveViewName.isNotBlank()) {
                            onSaveFilterView(saveViewName)
                            saveViewName = ""
                            onDismiss()
                        }
                    },
                    enabled = saveViewName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = com.example.ui.theme.onAccentSolid(),
                        disabledContainerColor = VColor.Surface3,
                        disabledContentColor = VColor.TextTertiary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("save_filter_view_button")
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}

@Composable
private fun unifiedFilterChipColors() = VaultThemeDefaults.filterChipColors(
    containerColor = VColor.Surface2,
    selectedContainerColor = VColor.AccentSolid
)
