package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.media.BatchStudioEngine
import com.example.data.media.GridPdfPreset
import com.example.data.model.VaultMediaItem
import com.example.security.VaultCustomizationStore
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.viewmodel.VaultPrivacyAndStudioDelegate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchStudioSheet(
    selectedPhotos: List<VaultMediaItem>,
    delegate: VaultPrivacyAndStudioDelegate,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val defaults = remember { VaultCustomizationStore.current }
    val isBusy by delegate.batchStudioBusy.collectAsState()
    val progressLabel by delegate.batchStudioProgress.collectAsState()

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Watermark, 1 = Grid PDF
    var wmText by remember { mutableStateOf(defaults.watermarkCustomText) }
    var wmTimestamp by remember { mutableStateOf(defaults.watermarkShowTimestamp) }
    var wmOpacity by remember { mutableFloatStateOf(defaults.watermarkOpacity.coerceIn(0.10f, 0.65f)) }
    var wmAngle by remember { mutableFloatStateOf(defaults.watermarkAngleDeg) }

    var gridPreset by remember { mutableStateOf(GridPdfPreset.GRID_2X2) }
    var pdfTitle by remember { mutableStateOf("ContactSheet") }
    var showCaptions by remember { mutableStateOf(true) }
    var showFooter by remember { mutableStateOf(true) }

    var rawSample by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(selectedPhotos.firstOrNull()?.id) {
        val first = selectedPhotos.firstOrNull() ?: return@LaunchedEffect
        rawSample = delegate.loadDownsampledBitmap(first, 640)
    }

    val previewBitmap = remember(rawSample, wmText, wmTimestamp, wmOpacity, wmAngle) {
        rawSample?.let { base ->
            val stamp = if (wmTimestamp) SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) else null
            BatchStudioEngine.applyWatermarkToBitmap(base, wmText, stamp, wmOpacity, wmAngle)
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isBusy) onDismiss() },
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.EdgeMargin)
                .padding(bottom = 20.dp)
                .testTag("batch_studio_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.studio_sheet_title_fmt, selectedPhotos.size),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = VColor.TextPrimary
            )

            TabRow(
                selectedTabIndex = activeTab,
                containerColor = VColor.Surface2,
                modifier = Modifier.clip(RoundedCornerShape(14.dp))
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(stringResource(R.string.studio_tab_watermark)) },
                    icon = { Icon(Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(stringResource(R.string.studio_tab_grid_pdf)) },
                    icon = { Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            if (activeTab == 0) {
                if (previewBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(0.75.dp, VColor.Outline, RoundedCornerShape(14.dp))
                    ) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.studio_preview_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(170.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = wmText,
                    onValueChange = { wmText = it.take(40) },
                    label = { Text(stringResource(R.string.studio_wm_text_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.studio_wm_timestamp), color = VColor.TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = wmTimestamp, onCheckedChange = { wmTimestamp = it })
                }
                Text(stringResource(R.string.studio_wm_opacity_fmt, (wmOpacity * 100f).roundToInt()), style = MaterialTheme.typography.labelMedium, color = VColor.TextSecondary)
                Slider(value = wmOpacity, onValueChange = { wmOpacity = it }, valueRange = 0.10f..0.65f)
                Text(stringResource(R.string.studio_wm_angle_fmt, wmAngle.roundToInt()), style = MaterialTheme.typography.labelMedium, color = VColor.TextSecondary)
                Slider(value = wmAngle, onValueChange = { wmAngle = it }, valueRange = -45f..45f)

                Button(
                    onClick = {
                        delegate.exportWatermarkedPhotos(
                            items = selectedPhotos,
                            watermarkText = wmText,
                            includeTimestamp = wmTimestamp,
                            opacity = wmOpacity,
                            angleDeg = wmAngle,
                            onComplete = onDismiss
                        )
                    },
                    enabled = !isBusy && selectedPhotos.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch).testTag("studio_save_wm_btn")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = onAccentSolid())
                        Spacer(Modifier.size(8.dp))
                        Text(progressLabel ?: stringResource(R.string.studio_working))
                    } else {
                        Text(stringResource(R.string.studio_save_wm_btn), fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Text(stringResource(R.string.studio_grid_layout_label), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GridPdfPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = gridPreset == preset,
                            onClick = { gridPreset = preset },
                            label = { Text(preset.label) },
                            modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch)
                        )
                    }
                }
                Text(
                    text = stringResource(
                        R.string.studio_pdf_pages_fmt,
                        BatchStudioEngine.pageCount(selectedPhotos.size, gridPreset),
                        selectedPhotos.size
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
                OutlinedTextField(
                    value = pdfTitle,
                    onValueChange = { pdfTitle = it.take(40) },
                    label = { Text(stringResource(R.string.studio_pdf_title_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.studio_pdf_captions), color = VColor.TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = showCaptions, onCheckedChange = { showCaptions = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.studio_pdf_footer), color = VColor.TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = showFooter, onCheckedChange = { showFooter = it })
                }

                Button(
                    onClick = {
                        delegate.exportPhotoGridPdf(
                            items = selectedPhotos,
                            preset = gridPreset,
                            title = pdfTitle,
                            showCaptions = showCaptions,
                            showFooter = showFooter,
                            onComplete = onDismiss
                        )
                    },
                    enabled = !isBusy && selectedPhotos.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch).testTag("studio_save_pdf_btn")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = onAccentSolid())
                        Spacer(Modifier.size(8.dp))
                        Text(progressLabel ?: stringResource(R.string.studio_working))
                    } else {
                        Text(stringResource(R.string.studio_save_pdf_btn), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
