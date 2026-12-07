package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DurationBucket
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor

/**
 * LengthChips horizontal row for video duration filtering per Code Pack E4 and Spec Section 6.1 (R-18).
 * Shows live item counts per bucket: All, < 1 min, 1–5 min, 5–20 min, 20–60 min, > 60 min, and Unknown (if any exist).
 */
@Composable
fun LengthChips(
    selected: DurationBucket,
    counts: Map<DurationBucket, Int>,
    onSelect: (DurationBucket) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleBuckets = DurationBucket.values().filter { b ->
        b != DurationBucket.UNKNOWN || (counts[b] ?: 0) > 0
    }

    LazyRow(
        contentPadding = PaddingValues(horizontal = Dimens.EdgeMargin, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.testTag("length_chips_row")
    ) {
        items(visibleBuckets, key = { it.name }) { b ->
            val isSelected = b == selected
            val count = counts[b] ?: 0

            Row(
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .clip(RoundedCornerShape(Dimens.RadiusChip))
                    .background(if (isSelected) VColor.Surface3 else VColor.Surface1)
                    .border(
                        width = if (isSelected) Dimens.BorderStrong else Dimens.Border,
                        color = if (isSelected) VColor.AccentSolid else VColor.Outline,
                        shape = RoundedCornerShape(Dimens.RadiusChip)
                    )
                    .clickable { onSelect(b) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("length_chip_${b.name}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = b.label,
                    color = if (isSelected) VColor.TextPrimary else VColor.TextSecondary,
                    fontSize = 12.sp,
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = "  $count",
                    color = if (isSelected) VColor.TextSecondary else VColor.TextTertiary,
                    fontSize = 11.sp,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}
