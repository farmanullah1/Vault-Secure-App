package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.security.ImageFitMode
import com.example.security.SlideshowTransition
import com.example.security.VaultCustomizationExtras
import com.example.security.VaultCustomizationStore
import com.example.security.VideoAspectMode
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MediaViewerAndPlayerDefaultsCard() {
    val state by VaultCustomizationStore.state.collectAsState()
    val e = state.extras

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("viewer_player_defaults_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(color = VColor.Outline, thickness = 1.dp)

        // Photo Viewer Defaults
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(R.string.cust_photo_viewer_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = VColor.AccentSolid
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Slideshow, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.cust_slideshow_interval_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            VaultCustomizationExtras.ALLOWED_SLIDESHOW_SEC.forEach { sec ->
                FilterChip(
                    selected = e.slideshowIntervalSec == sec,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.updateExtras { it.copy(slideshowIntervalSec = sec) }
                    },
                    label = { Text(stringResource(R.string.cust_seconds_short_fmt, sec)) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("slideshow_sec_$sec")
                )
            }
        }

        Text(stringResource(R.string.cust_slideshow_trans_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SlideshowTransition.entries.forEach { tr ->
                val label = stringResource(
                    when (tr) {
                        SlideshowTransition.CROSSFADE -> R.string.cust_trans_crossfade
                        SlideshowTransition.SLIDE -> R.string.cust_trans_slide
                        SlideshowTransition.INSTANT -> R.string.cust_trans_instant
                    }
                )
                FilterChip(
                    selected = e.slideshowTransition == tr,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.updateExtras { it.copy(slideshowTransition = tr) }
                    },
                    label = { Text(label) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("slideshow_trans_${tr.id}")
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.FitScreen, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.cust_image_fit_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ImageFitMode.entries.forEach { mode ->
                val label = stringResource(
                    if (mode == ImageFitMode.FIT_SCREEN) R.string.cust_fit_screen else R.string.cust_fit_crop
                )
                FilterChip(
                    selected = e.defaultImageFit == mode,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.updateExtras { it.copy(defaultImageFit = mode) }
                    },
                    label = { Text(label) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("image_fit_${mode.id}")
                )
            }
        }

        Text(stringResource(R.string.cust_viewer_hide_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            VaultCustomizationExtras.ALLOWED_VIEWER_HIDE_SEC.forEach { sec ->
                val label = if (sec == 0) stringResource(R.string.cust_never) else stringResource(R.string.cust_seconds_short_fmt, sec)
                FilterChip(
                    selected = e.viewerBarsAutoHideSec == sec,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.updateExtras { it.copy(viewerBarsAutoHideSec = sec) }
                    },
                    label = { Text(label) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("viewer_hide_$sec")
                )
            }
        }

        CustomizationSwitchItem(
            title = stringResource(R.string.cust_tap_edge_title),
            subtitle = stringResource(R.string.cust_tap_edge_sub),
            checked = e.tapEdgeToNavigate,
            onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(tapEdgeToNavigate = on) } },
            icon = Icons.Default.TouchApp,
            testTag = "tap_edge_switch"
        )
        CustomizationSwitchItem(
            title = stringResource(R.string.cust_keep_awake_title),
            subtitle = stringResource(R.string.cust_keep_awake_sub),
            checked = e.keepScreenAwakeViewer,
            onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(keepScreenAwakeViewer = on) } },
            icon = Icons.Default.WbSunny,
            testTag = "keep_awake_switch"
        )

        HorizontalDivider(color = VColor.Outline, thickness = 1.dp)

        // Video & Audio Player Defaults
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Speed, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(R.string.cust_player_speed_title),
                style = MaterialTheme.typography.labelLarge,
                color = VColor.TextPrimary
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            VaultCustomizationExtras.ALLOWED_SPEEDS.forEach { spd ->
                val label = if (spd % 1f == 0f) "${spd.toInt()}.0×" else String.format(Locale.US, "%.2g×", spd)
                FilterChip(
                    selected = kotlin.math.abs(e.defaultPlaybackSpeed - spd) < 0.01f,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.updateExtras { it.copy(defaultPlaybackSpeed = spd) }
                    },
                    label = { Text(label) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("player_speed_${(spd * 100).toInt()}")
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.FastForward, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.cust_double_tap_skip_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            VaultCustomizationExtras.ALLOWED_SKIP_SEC.forEach { sec ->
                FilterChip(
                    selected = e.doubleTapSkipSec == sec,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.updateExtras { it.copy(doubleTapSkipSec = sec) }
                    },
                    label = { Text(stringResource(R.string.cust_seconds_short_fmt, sec)) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("double_tap_skip_$sec")
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.AspectRatio, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.cust_video_aspect_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            VideoAspectMode.entries.forEach { mode ->
                val label = stringResource(
                    when (mode) {
                        VideoAspectMode.FIT -> R.string.cust_aspect_fit
                        VideoAspectMode.ZOOM -> R.string.cust_aspect_zoom
                        VideoAspectMode.STRETCH -> R.string.cust_aspect_stretch
                    }
                )
                FilterChip(
                    selected = e.defaultVideoAspect == mode,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.updateExtras { it.copy(defaultVideoAspect = mode) }
                    },
                    label = { Text(label) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("video_aspect_${mode.id}")
                )
            }
        }

        Text(stringResource(R.string.cust_player_hide_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            VaultCustomizationExtras.ALLOWED_PLAYER_HIDE_SEC.forEach { sec ->
                val label = if (sec == 0) stringResource(R.string.cust_never) else stringResource(R.string.cust_seconds_short_fmt, sec)
                FilterChip(
                    selected = e.playerControlsHideSec == sec,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.updateExtras { it.copy(playerControlsHideSec = sec) }
                    },
                    label = { Text(label) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("player_hide_$sec")
                )
            }
        }

        CustomizationSwitchItem(
            title = stringResource(R.string.cust_swipe_bv_title),
            subtitle = stringResource(R.string.cust_swipe_bv_sub),
            checked = e.swipeBrightnessVolumeEnabled,
            onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(swipeBrightnessVolumeEnabled = on) } },
            testTag = "swipe_bv_switch"
        )
        CustomizationSwitchItem(
            title = stringResource(R.string.cust_autoplay_next_title),
            subtitle = stringResource(R.string.cust_autoplay_next_sub),
            checked = e.autoPlayNextItem,
            onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(autoPlayNextItem = on) } },
            icon = Icons.Default.SkipNext,
            testTag = "autoplay_next_switch"
        )
    }
}
