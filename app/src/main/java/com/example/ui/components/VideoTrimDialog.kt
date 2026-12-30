package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.formatDuration
import com.example.ui.util.formatFileSize

@Composable
fun VideoTrimDialog(
    item: VaultMediaItem,
    totalDurationMs: Long,
    onDismiss: () -> Unit,
    onSaveClip: (startMs: Long, endMs: Long, clipName: String) -> Unit
) {
    val maxDuration = if (totalDurationMs > 0) totalDurationMs else (item.durationMs.coerceAtLeast(1000L))
    var sliderRange by remember(maxDuration) {
        val initialEnd = (maxDuration.toFloat()).coerceAtLeast(1000f)
        mutableStateOf(0f..initialEnd)
    }

    val defaultClipName = remember(item.fileName) {
        val base = item.fileName.substringBeforeLast('.')
        "${base}_trimmed.mp4"
    }
    var clipName by remember { mutableStateOf(defaultClipName) }

    val startMs = sliderRange.start.toLong().coerceAtLeast(0L)
    val endMs = sliderRange.endInclusive.toLong().coerceAtMost(maxDuration)
    val trimmedDurationMs = (endMs - startMs).coerceAtLeast(0L)

    val estimatedBytes = remember(trimmedDurationMs, item.fileSizeBytes, maxDuration) {
        if (maxDuration > 0) {
            ((trimmedDurationMs.toDouble() / maxDuration) * item.fileSizeBytes).toLong().coerceAtLeast(1024L)
        } else {
            item.fileSizeBytes
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.ContentCut,
                    contentDescription = null,
                    tint = VColor.AccentSolid,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.trim_dialog_title),
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = item.fileName,
                    color = VColor.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Range readout card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.trim_start_fmt, formatDuration(startMs)), color = VColor.AccentSolid, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.trim_end_fmt, formatDuration(endMs)), color = VColor.AccentSolid, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.trim_duration_fmt, formatDuration(trimmedDurationMs)), color = VColor.TextPrimary, fontSize = 12.sp)
                            Text(stringResource(R.string.trim_est_size_fmt, formatFileSize(estimatedBytes)), color = VColor.TextSecondary, fontSize = 12.sp)
                        }
                    }
                }

                // Range slider handles
                Column {
                    Text(
                        text = stringResource(R.string.trim_drag_hint),
                        color = VColor.TextSecondary,
                        fontSize = 12.sp
                    )
                    RangeSlider(
                        value = sliderRange,
                        onValueChange = { range ->
                            val minGap = (maxDuration * 0.02f).coerceAtLeast(500f)
                            if (range.endInclusive - range.start >= minGap) {
                                sliderRange = range
                            }
                        },
                        valueRange = 0f..maxDuration.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = VColor.AccentSolid,
                            activeTrackColor = VColor.AccentSolid,
                            inactiveTrackColor = VColor.OutlineStrong
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_trim_range_slider")
                    )
                }

                // Clip file name
                OutlinedTextField(
                    value = clipName,
                    onValueChange = { clipName = it },
                    label = { Text(stringResource(R.string.trim_clip_filename_label)) },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_trim_filename_input")
                )
            }
        },
        confirmButton = {
                val accentContent = onAccentSolid()
                Button(
                    onClick = {
                        val finalName = if (clipName.isNotBlank()) clipName.trim() else defaultClipName
                        onSaveClip(startMs, endMs, finalName)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = accentContent
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("video_trim_save_button")
                ) {
                    Icon(imageVector = Icons.Default.Save, contentDescription = null, tint = accentContent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.trim_save_clip), color = accentContent, fontWeight = FontWeight.Bold)
                }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("video_trim_cancel_button")
            ) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface1,
        shape = RoundedCornerShape(20.dp)
    )
}
