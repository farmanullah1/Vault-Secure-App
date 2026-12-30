package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.health.VaultActivityHeatmap
import com.example.data.health.VaultYearMonth
import com.example.data.model.IntruderEventEntity
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityCalendarSheet(
    allMedia: List<VaultMediaItem>,
    intruderEvents: List<IntruderEventEntity>,
    isDecoy: Boolean,
    onOpenMedia: (VaultMediaItem) -> Unit,
    onOpenIntruderLogs: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var currentMonth by remember { mutableStateOf(VaultYearMonth.fromEpochMs(System.currentTimeMillis())) }
    var selectedDay by remember { mutableStateOf<Int?>(null) }

    val summary = remember(currentMonth, allMedia, intruderEvents, isDecoy) {
        VaultActivityHeatmap.summarizeMonth(currentMonth, allMedia, intruderEvents, isDecoy)
    }
    val dayMedia = remember(currentMonth, selectedDay, allMedia) {
        selectedDay?.let { VaultActivityHeatmap.mediaForDay(currentMonth, it, allMedia) }.orEmpty()
    }
    val dayEvents = remember(currentMonth, selectedDay, intruderEvents, isDecoy) {
        selectedDay?.let { VaultActivityHeatmap.securityEventsForDay(currentMonth, it, intruderEvents, isDecoy) }.orEmpty()
    }

    val monthNames = remember { DateFormatSymbols.getInstance().months }
    val monthTitle = "${monthNames.getOrElse(currentMonth.monthOneBased - 1) { "" }} ${currentMonth.year}"
    val weekdayLabels = remember {
        val short = DateFormatSymbols.getInstance().shortWeekdays
        listOf(short[1], short[2], short[3], short[4], short[5], short[6], short[7]).map { it.take(2) }
    }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VColor.Surface1,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .navigationBarsPadding()
                .padding(horizontal = Dimens.EdgeMargin)
                .padding(bottom = 16.dp)
                .testTag("activity_calendar_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(VColor.AccentContainer)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cal_sheet_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.cal_summary_fmt, summary.activeDays, summary.totalMedia + summary.totalNotes),
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
            }

            // Month switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VColor.Surface2)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        Haptics.tick()
                        currentMonth = currentMonth.plusMonths(-1)
                        selectedDay = null
                    },
                    modifier = Modifier.testTag("cal_prev_month")
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.cal_prev_month_cd), tint = VColor.TextPrimary)
                }
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = VColor.TextPrimary
                )
                IconButton(
                    onClick = {
                        Haptics.tick()
                        currentMonth = currentMonth.plusMonths(1)
                        selectedDay = null
                    },
                    modifier = Modifier.testTag("cal_next_month")
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.cal_next_month_cd), tint = VColor.TextPrimary)
                }
            }

            // Weekday row
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayLabels.forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextTertiary
                    )
                }
            }

            // Calendar grid
            val offset = remember(currentMonth) { currentMonth.firstDayOfWeekOffset() }
            val totalDays = remember(currentMonth) { currentMonth.daysInMonth() }
            val rows = (offset + totalDays + 6) / 7

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (c in 0 until 7) {
                            val cellIndex = r * 7 + c
                            val dayNum = cellIndex - offset + 1
                            if (dayNum in 1..totalDays) {
                                val activity = summary.days[dayNum]
                                val tier = activity?.intensityTier ?: 0
                                val isSelected = selectedDay == dayNum
                                val bgColor = when (tier) {
                                    1 -> VColor.AccentSolid.copy(alpha = 0.24f)
                                    2 -> VColor.AccentSolid.copy(alpha = 0.45f)
                                    3 -> VColor.AccentSolid.copy(alpha = 0.70f)
                                    4 -> VColor.AccentSolid
                                    else -> VColor.Surface2.copy(alpha = 0.65f)
                                }
                                val textColor = if (tier >= 3) VColor.Bg else VColor.TextPrimary
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bgColor)
                                        .border(
                                            width = if (isSelected) 2.dp else 0.dp,
                                            color = if (isSelected) VColor.TextPrimary else Color.Transparent,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            Haptics.tick()
                                            selectedDay = dayNum
                                        }
                                        .testTag("cal_day_$dayNum")
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "$dayNum",
                                            fontSize = 12.sp,
                                            fontWeight = if (tier > 0 || isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = textColor
                                        )
                                        if ((activity?.securityEventCount ?: 0) > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(VColor.Danger)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Selected day feed
            if (selectedDay != null) {
                Text(
                    text = stringResource(R.string.cal_selected_day_fmt, selectedDay ?: 1, monthTitle),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = VColor.TextPrimary
                )
                if (dayMedia.isEmpty() && dayEvents.isEmpty()) {
                    Text(
                        text = stringResource(R.string.cal_no_activity_day),
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextTertiary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(dayEvents, key = { "sec_${it.id}" }) { ev ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Dimens.Touch)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(VColor.Danger.copy(alpha = 0.12f))
                                    .clickable {
                                        onDismiss()
                                        onOpenIntruderLogs()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = VColor.Danger, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.cal_security_event_label),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = VColor.Danger
                                    )
                                    Text(
                                        text = "${stringResource(R.string.settings_intruder_threshold_fmt, ev.attemptNumber)} • ${timeFmt.format(Date(ev.timestamp))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VColor.TextSecondary
                                    )
                                }
                            }
                        }
                        items(dayMedia, key = { "media_${it.id}" }) { item ->
                            val (icon, tint) = when (item.mediaType) {
                                MediaType.PHOTO.name -> Icons.Default.Image to VColor.Photos
                                MediaType.VIDEO.name -> Icons.Default.Videocam to VColor.Videos
                                MediaType.AUDIO.name -> Icons.Default.MusicNote to VColor.Audio
                                else -> Icons.Default.Description to VColor.Files
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Dimens.Touch)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(VColor.Surface2)
                                    .clickable {
                                        onDismiss()
                                        onOpenMedia(item)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.fileName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = VColor.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.folderName} • ${timeFmt.format(Date(item.dateAdded))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VColor.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.cal_tap_day_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
