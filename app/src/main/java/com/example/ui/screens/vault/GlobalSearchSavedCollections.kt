package com.example.ui.screens.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.security.SmartCollectionsStore
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics

private const val LARGE_BYTES = 10L * 1024L * 1024L

private data class SmartCollectionSpec(
    val id: String,
    val labelRes: Int,
    val query: String,
    val count: Int,
    val icon: ImageVector,
    val tint: Color
)

@Composable
internal fun GlobalSearchSmartCollectionsRow(
    allMedia: List<VaultMediaItem>,
    onApplyQuery: (String) -> Unit
) {
    val date7d = remember { GlobalSearchFilterBuilder.dateDaysAgo(7) }
    val cutoff7d = remember { System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L }

    val dangerTint = VColor.Danger
    val accentTint = VColor.AccentSolid
    val warningTint = VColor.Warning
    val filesTint = VColor.Files
    val audioTint = VColor.Audio
    val collections = remember(allMedia, date7d, dangerTint, accentTint, warningTint, filesTint, audioTint) {
        listOf(
            SmartCollectionSpec(
                id = "favorites",
                labelRes = R.string.w4_smart_col_favorites,
                query = "fav:true",
                count = allMedia.count { it.isFavorite },
                icon = Icons.Default.Favorite,
                tint = dangerTint
            ),
            SmartCollectionSpec(
                id = "recent",
                labelRes = R.string.w4_smart_col_recent,
                query = "after:$date7d",
                count = allMedia.count { it.dateAdded >= cutoff7d },
                icon = Icons.Default.CalendarMonth,
                tint = accentTint
            ),
            SmartCollectionSpec(
                id = "large",
                labelRes = R.string.w4_smart_col_large,
                query = "large:true",
                count = allMedia.count { it.fileSizeBytes >= LARGE_BYTES },
                icon = Icons.Default.Storage,
                tint = warningTint
            ),
            SmartCollectionSpec(
                id = "notes",
                labelRes = R.string.w4_smart_col_notes,
                query = "type:note",
                count = allMedia.count { it.mediaType == MediaType.NOTE.name },
                icon = Icons.Default.Description,
                tint = filesTint
            ),
            SmartCollectionSpec(
                id = "audio",
                labelRes = R.string.w4_smart_col_audio,
                query = "type:audio",
                count = allMedia.count { it.mediaType == MediaType.AUDIO.name },
                icon = Icons.Default.Audiotrack,
                tint = audioTint
            )
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.w4_smart_collections_title),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = VColor.TextTertiary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            collections.forEach { col ->
                Surface(
                    color = VColor.Surface2,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VColor.Outline),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            Haptics.tick()
                            onApplyQuery(col.query)
                        }
                        .testTag("smart_col_${col.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(col.icon, contentDescription = null, tint = col.tint, modifier = Modifier.size(16.dp))
                        Text(
                            text = stringResource(col.labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            color = VColor.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = col.count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextTertiary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GlobalSearchSavedFiltersSection(
    query: String,
    isDecoyActive: Boolean,
    onApplyQuery: (String) -> Unit
) {
    val savedFilters by SmartCollectionsStore.filtersFlow(isDecoyActive).collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val messenger = com.example.ui.components.LocalTransientMessenger.current
    var showSaveDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (query.isNotBlank()) {
            val alreadySaved = savedFilters.any { it.query.equals(query.trim(), ignoreCase = true) }
            if (!alreadySaved) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = { Haptics.tick(); showSaveDialog = true },
                        modifier = Modifier
                            .heightIn(min = Dimens.Touch)
                            .testTag("w4_save_filter_button")
                    ) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.w4_save_filter_action), color = VColor.AccentSolid, fontSize = 12.sp)
                    }
                }
            }
        } else if (savedFilters.isNotEmpty()) {
            Text(
                text = stringResource(R.string.w4_saved_filters_title),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = VColor.TextTertiary
            )
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                savedFilters.forEach { saved ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            Haptics.tick()
                            onApplyQuery(saved.query)
                        },
                        label = { Text(saved.name, fontSize = 12.sp) },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    Haptics.tick()
                                    SmartCollectionsStore.removeFilter(saved.id, isDecoyActive)
                                },
                                modifier = Modifier.testTag("w4_delete_saved_filter_${saved.id}")
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = stringResource(R.string.w4_save_filter_delete_cd),
                                    tint = VColor.TextTertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = false,
                            borderColor = VColor.Outline
                        ),
                        modifier = Modifier
                            .heightIn(min = Dimens.Touch)
                            .testTag("w4_saved_filter_${saved.id}")
                    )
                }
            }
        }
    }

    if (showSaveDialog) {
        var nameInput by remember(query) {
            mutableStateOf(query.trim().take(20))
        }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = VColor.Surface1,
            title = { Text(stringResource(R.string.w4_save_filter_dialog_title), color = VColor.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it.take(24) },
                    label = { Text(stringResource(R.string.w4_save_filter_name_hint)) },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("w4_save_filter_name_input")
                )
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text(stringResource(R.string.btn_cancel)) }
            },
            confirmButton = {
                TextButton(
                    enabled = nameInput.trim().isNotEmpty(),
                    onClick = {
                        val saved = SmartCollectionsStore.saveFilter(nameInput, query, isDecoyActive)
                        if (saved != null) {
                            messenger.show(context.getString(R.string.w4_save_filter_saved_fmt, saved.name))
                        }
                        showSaveDialog = false
                    },
                    modifier = Modifier.testTag("w4_save_filter_confirm")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        )
    }
}
