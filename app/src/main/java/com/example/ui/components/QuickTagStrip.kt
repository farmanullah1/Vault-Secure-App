package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics

/**
 * Compact scrollable row of quick-toggle tag chips for Photo, Video, and Note viewers.
 */
@Composable
fun QuickTagStrip(
    itemTags: List<String>,
    suggestedTags: List<String>,
    onToggleTag: (String) -> Unit,
    onAddCustomTagClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSet = itemTags.map { it.lowercase() }.toSet()
    val merged = (itemTags + suggestedTags).distinctBy { it.lowercase() }.take(8)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("viewer_quick_tag_strip"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        merged.forEach { tag ->
            val selected = tag.lowercase() in activeSet
            FilterChip(
                selected = selected,
                onClick = {
                    Haptics.tick()
                    onToggleTag(tag)
                },
                label = { Text("#$tag", fontSize = 12.sp) },
                leadingIcon = if (selected) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = VColor.AccentContainer,
                    selectedLabelColor = VColor.AccentSolid,
                    selectedLeadingIconColor = VColor.AccentSolid
                ),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            )
        }
        AssistChip(
            onClick = {
                Haptics.tick()
                onAddCustomTagClick()
            },
            label = { Text(stringResource(R.string.quick_tag_add), fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
            modifier = Modifier.heightIn(min = Dimens.Touch).testTag("viewer_quick_tag_add")
        )
    }
}
