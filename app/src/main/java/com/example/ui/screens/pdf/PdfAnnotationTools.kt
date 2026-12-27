package com.example.ui.screens.pdf

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

enum class PdfAnnotationPlacement(
    val labelRes: Int,
    val sigLeft: Float,
    val sigTop: Float,
    val stampX: Float,
    val stampY: Float
) {
    TOP_LEFT(R.string.pdf_annotate_pos_tl, 0.06f, 0.05f, 0.06f, 0.10f),
    TOP_RIGHT(R.string.pdf_annotate_pos_tr, 0.62f, 0.05f, 0.56f, 0.10f),
    CENTER(R.string.pdf_annotate_pos_center, 0.35f, 0.44f, 0.34f, 0.50f),
    BOTTOM_LEFT(R.string.pdf_annotate_pos_bl, 0.06f, 0.80f, 0.08f, 0.88f),
    BOTTOM_RIGHT(R.string.pdf_annotate_pos_br, 0.62f, 0.80f, 0.56f, 0.88f)
}

data class PdfTextStamp(
    val text: String,
    val xNorm: Float = 0.08f,
    val yNorm: Float = 0.88f,
    val colorArgb: Long = 0xFF111827L,
    val sizeNorm: Float = 0.032f
)

data class PdfQuickStampPreset(
    val label: String,
    val text: String,
    val colorArgb: Long
)

object PdfAnnotationRenderer {
    val stampColors: List<Long> = listOf(
        0xFF111827L, // Obsidian Ink
        0xFFB91C1CL, // Crimson Confidential
        0xFF1D4ED8L, // Royal Blue
        0xFF047857L  // Emerald Approved
    )

    val stampSizes: List<Pair<String, Float>> = listOf(
        "S" to 0.024f,
        "M" to 0.034f,
        "L" to 0.048f
    )

    fun clampStampPosition(xNorm: Float, yNorm: Float): Pair<Float, Float> {
        return xNorm.coerceIn(0.02f, 0.90f) to yNorm.coerceIn(0.05f, 0.96f)
    }

    fun quickStampPresets(today: LocalDate = LocalDate.now()): List<PdfQuickStampPreset> {
        val dateStr = today.format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US))
        return listOf(
            PdfQuickStampPreset("APPROVED", "APPROVED", 0xFF047857L),
            PdfQuickStampPreset("CONFIDENTIAL", "CONFIDENTIAL", 0xFFB91C1CL),
            PdfQuickStampPreset("VERIFIED", "VERIFIED", 0xFF1D4ED8L),
            PdfQuickStampPreset("DRAFT", "DRAFT", 0xFF111827L),
            PdfQuickStampPreset("COPY", "COPY", 0xFF111827L),
            PdfQuickStampPreset(dateStr, dateStr, 0xFF1D4ED8L)
        )
    }

    fun drawTextStampsOnCanvas(canvas: Canvas, width: Int, height: Int, stamps: List<PdfTextStamp>) {
        if (stamps.isEmpty() || width <= 0 || height <= 0) return
        val baseDim = min(width, height).toFloat()
        for (stamp in stamps) {
            if (stamp.text.isBlank()) continue
            val textPx = max(14f, stamp.sizeNorm * baseDim)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stamp.colorArgb.toInt()
                textSize = textPx
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val (cx, cy) = clampStampPosition(stamp.xNorm, stamp.yNorm)
            canvas.drawText(stamp.text, cx * width, cy * height, paint)
        }
    }

    fun placeSignatureStroke(
        rawPoints: List<Pair<Float, Float>>,
        targetLeft: Float = 0.62f,
        targetTop: Float = 0.80f,
        targetWidth: Float = 0.30f,
        targetHeight: Float = 0.12f,
        colorArgb: Long = 0xFF0F172AL
    ): PdfInkStroke? {
        if (rawPoints.size < 2) return null
        val mapped = rawPoints.map { (x, y) ->
            (targetLeft + x.coerceIn(0f, 1f) * targetWidth) to
                (targetTop + y.coerceIn(0f, 1f) * targetHeight)
        }
        return PdfInkStroke(points = mapped, colorArgb = colorArgb, widthNorm = 0.0065f)
    }

    fun placeSignatureAt(
        rawPoints: List<Pair<Float, Float>>,
        placement: PdfAnnotationPlacement,
        colorArgb: Long = 0xFF0F172AL
    ): PdfInkStroke? = placeSignatureStroke(
        rawPoints = rawPoints,
        targetLeft = placement.sigLeft,
        targetTop = placement.sigTop,
        colorArgb = colorArgb
    )
}

@Composable
internal fun TextStampDialog(
    onPlaceStamp: (PdfTextStamp) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val presetStore = remember(context) { PdfSavedStampPresetStore(context) }
    var customPresets by remember { mutableStateOf(presetStore.loadPresets()) }
    var stampText by remember { mutableStateOf("") }
    var placement by remember { mutableStateOf(PdfAnnotationPlacement.BOTTOM_LEFT) }
    var selectedColor by remember { mutableLongStateOf(PdfAnnotationRenderer.stampColors.first()) }
    var selectedSize by remember { mutableFloatStateOf(PdfAnnotationRenderer.stampSizes[1].second) }
    val presets = remember { PdfAnnotationRenderer.quickStampPresets() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text(stringResource(R.string.pdf_annotate_text_title), color = VColor.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.pdf_annotate_presets_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = stampText.equals(preset.text, ignoreCase = true),
                            onClick = {
                                stampText = preset.text
                                selectedColor = preset.colorArgb
                            },
                            label = { Text(preset.label) },
                            modifier = Modifier.testTag("pdf_stamp_preset_${preset.label.lowercase(Locale.US)}")
                        )
                    }
                }
                if (customPresets.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.pdf_stamp_custom_saved_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.Success
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        customPresets.forEach { saved ->
                            FilterChip(
                                selected = stampText.equals(saved.label, ignoreCase = true),
                                onClick = {
                                    stampText = saved.label
                                    selectedColor = saved.colorArgb
                                    selectedSize = saved.sizeNorm
                                },
                                label = { Text(saved.label) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.pdf_stamp_edit_delete),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(16.dp)
                                            .clickable {
                                                presetStore.deletePreset(saved.id)
                                                customPresets = presetStore.loadPresets()
                                            }
                                    )
                                },
                                modifier = Modifier.testTag("pdf_custom_stamp_chip_${saved.id}")
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = stampText,
                    onValueChange = { stampText = it.take(80) },
                    label = { Text(stringResource(R.string.pdf_annotate_text_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pdf_text_stamp_input")
                )
                PlacementChipRow(selected = placement, onSelect = { placement = it })
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pdf_annotate_color_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextSecondary
                    )
                    PdfAnnotationRenderer.stampColors.forEach { argb ->
                        val isSel = selectedColor == argb
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(if (isSel) 30.dp else 26.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (isSel) 2.5.dp else 1.dp,
                                    color = if (isSel) VColor.AccentSolid else VColor.Outline,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = argb }
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pdf_annotate_size_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextSecondary
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    PdfAnnotationRenderer.stampSizes.forEach { (label, sizeNorm) ->
                        FilterChip(
                            selected = selectedSize == sizeNorm,
                            onClick = { selectedSize = sizeNorm },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onPlaceStamp(
                        PdfTextStamp(
                            text = stampText.trim(),
                            xNorm = placement.stampX,
                            yNorm = placement.stampY,
                            colorArgb = selectedColor,
                            sizeNorm = selectedSize
                        )
                    )
                },
                enabled = stampText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("pdf_text_stamp_place_btn")
            ) {
                Text(stringResource(R.string.pdf_annotate_place), color = onAccentSolid())
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        presetStore.savePreset(stampText, selectedColor, selectedSize)
                        customPresets = presetStore.loadPresets()
                    },
                    enabled = stampText.isNotBlank(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("pdf_stamp_save_preset_btn")
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.pdf_stamp_save_preset), color = VColor.AccentSolid)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text(stringResource(R.string.personal_hub_cancel), color = VColor.TextSecondary)
                }
            }
        }
    )
}

@Composable
internal fun PlacementChipRow(
    selected: PdfAnnotationPlacement,
    onSelect: (PdfAnnotationPlacement) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.pdf_annotate_pos_label),
            style = MaterialTheme.typography.labelSmall,
            color = VColor.TextSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PdfAnnotationPlacement.entries.forEach { pos ->
                FilterChip(
                    selected = selected == pos,
                    onClick = { onSelect(pos) },
                    label = { Text(stringResource(pos.labelRes)) }
                )
            }
        }
    }
}
