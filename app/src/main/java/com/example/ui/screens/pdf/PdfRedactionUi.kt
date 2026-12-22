package com.example.ui.screens.pdf

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Square
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import kotlin.math.max
import kotlin.math.min

fun DrawScope.drawPdfPageRedactions(
    edits: PdfPageRedactions?,
    activeTool: PdfRedactionTool,
    dragStart: Offset?,
    dragCurrent: Offset?,
    activeStrokePoints: List<Pair<Float, Float>>,
    accentColor: Color,
    accentBColor: Color = accentColor
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    edits?.boxes.orEmpty().forEach { box ->
        val l = min(box.left, box.right) * w
        val t = min(box.top, box.bottom) * h
        val bw = max(2f, (max(box.left, box.right) - min(box.left, box.right)) * w)
        val bh = max(2f, (max(box.top, box.bottom) - min(box.top, box.bottom)) * h)
        when (box.tool) {
            PdfRedactionTool.BLACKOUT, PdfRedactionTool.INK_PEN -> {
                drawRect(color = Color.Black, topLeft = Offset(l, t), size = Size(bw, bh))
                drawRect(
                    color = Color.White.copy(alpha = 0.45f),
                    topLeft = Offset(l, t),
                    size = Size(bw, bh),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            PdfRedactionTool.PIXELATE -> {
                drawRect(
                    color = Color(0xFF1E293B).copy(alpha = 0.90f),
                    topLeft = Offset(l, t),
                    size = Size(bw, bh)
                )
                val step = 10.dp.toPx()
                var x = l
                while (x < l + bw) {
                    var y = t
                    while (y < t + bh) {
                        val cw = min(step, l + bw - x)
                        val ch = min(step, t + bh - y)
                        drawRect(
                            color = Color.White.copy(alpha = 0.14f),
                            topLeft = Offset(x, y),
                            size = Size(cw, ch),
                            style = Stroke(width = 0.8.dp.toPx())
                        )
                        y += step
                    }
                    x += step
                }
                drawRect(
                    color = accentColor.copy(alpha = 0.7f),
                    topLeft = Offset(l, t),
                    size = Size(bw, bh),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            PdfRedactionTool.BLUR -> {
                drawRect(
                    color = Color(0xFF334155).copy(alpha = 0.82f),
                    topLeft = Offset(l, t),
                    size = Size(bw, bh)
                )
                drawRect(
                    color = accentBColor.copy(alpha = 0.75f),
                    topLeft = Offset(l, t),
                    size = Size(bw, bh),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }
    }

    fun drawStroke(pts: List<Pair<Float, Float>>, colorArgb: Long, widthNorm: Float) {
        if (pts.size < 2) return
        val path = Path().apply {
            moveTo(pts[0].first * w, pts[0].second * h)
            for (i in 1 until pts.size) {
                lineTo(pts[i].first * w, pts[i].second * h)
            }
        }
        val px = max(4f, widthNorm * min(w, h))
        drawPath(
            path = path,
            color = Color(colorArgb),
            style = Stroke(width = px, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    edits?.strokes.orEmpty().forEach { s ->
        drawStroke(s.points, s.colorArgb, s.widthNorm)
    }
    if (activeStrokePoints.size >= 2) {
        drawStroke(activeStrokePoints, 0xFF111827L, 0.012f)
    }

    if (dragStart != null && dragCurrent != null && activeTool != PdfRedactionTool.INK_PEN) {
        val rect = Rect(
            left = min(dragStart.x, dragCurrent.x),
            top = min(dragStart.y, dragCurrent.y),
            right = max(dragStart.x, dragCurrent.x),
            bottom = max(dragStart.y, dragCurrent.y)
        )
        drawRect(
            color = when (activeTool) {
                PdfRedactionTool.BLACKOUT -> Color.Black.copy(alpha = 0.75f)
                PdfRedactionTool.PIXELATE -> accentColor.copy(alpha = 0.45f)
                PdfRedactionTool.BLUR -> accentBColor.copy(alpha = 0.45f)
                PdfRedactionTool.INK_PEN -> Color.Black
            },
            topLeft = rect.topLeft,
            size = rect.size
        )
        drawRect(
            color = Color.White,
            topLeft = rect.topLeft,
            size = rect.size,
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}

@Composable
internal fun PdfRedactionDock(
    activeTool: PdfRedactionTool,
    pageCount: Int = 1,
    currentPageIndex: Int = 0,
    canUndo: Boolean,
    canClearPage: Boolean,
    hasAnyEdits: Boolean,
    isSaving: Boolean,
    onSelectTool: (PdfRedactionTool) -> Unit,
    onApplyTemplateToPages: (PdfRedactionTemplate, Set<Int>) -> Unit = { _, _ -> },
    onApplyPageToPages: (Set<Int>) -> Unit = {},
    onUndo: () -> Unit,
    onClearPage: () -> Unit,
    onOpenSaveDialog: () -> Unit
) {
    Surface(
        color = VColor.Surface1.copy(alpha = 0.98f),
        border = BorderStroke(0.5.dp, VColor.Outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_redaction_dock")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PdfRedactionTemplateStrip(
                enabled = !isSaving,
                pageCount = pageCount,
                currentPageIndex = currentPageIndex,
                canApplyCurrentPageToTargets = canUndo,
                onApplyTemplateToPages = onApplyTemplateToPages,
                onApplyPageToPages = onApplyPageToPages
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolChip(
                    selected = activeTool == PdfRedactionTool.BLACKOUT,
                    label = stringResource(R.string.pdf_redact_blackout),
                    icon = Icons.Default.Square,
                    testTag = "pdf_redact_tool_blackout",
                    onClick = { onSelectTool(PdfRedactionTool.BLACKOUT) }
                )
                ToolChip(
                    selected = activeTool == PdfRedactionTool.PIXELATE,
                    label = stringResource(R.string.pdf_redact_pixelate),
                    icon = Icons.Default.GridOn,
                    testTag = "pdf_redact_tool_pixelate",
                    onClick = { onSelectTool(PdfRedactionTool.PIXELATE) }
                )
                ToolChip(
                    selected = activeTool == PdfRedactionTool.BLUR,
                    label = stringResource(R.string.pdf_redact_blur),
                    icon = Icons.Default.BlurOn,
                    testTag = "pdf_redact_tool_blur",
                    onClick = { onSelectTool(PdfRedactionTool.BLUR) }
                )
                ToolChip(
                    selected = activeTool == PdfRedactionTool.INK_PEN,
                    label = stringResource(R.string.pdf_redact_ink),
                    icon = Icons.Default.Edit,
                    testTag = "pdf_redact_tool_ink",
                    onClick = { onSelectTool(PdfRedactionTool.INK_PEN) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            Haptics.tick()
                            onUndo()
                        },
                        enabled = canUndo && !isSaving,
                        modifier = Modifier
                            .size(Dimens.Touch)
                            .testTag("pdf_redact_undo")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = stringResource(R.string.pdf_redact_undo),
                            tint = if (canUndo) VColor.TextPrimary else VColor.TextTertiary
                        )
                    }
                    IconButton(
                        onClick = {
                            Haptics.tick()
                            onClearPage()
                        },
                        enabled = canClearPage && !isSaving,
                        modifier = Modifier
                            .size(Dimens.Touch)
                            .testTag("pdf_redact_clear_page")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = stringResource(R.string.pdf_redact_clear_page),
                            tint = if (canClearPage) VColor.Warning else VColor.TextTertiary
                        )
                    }
                }

                Button(
                    onClick = {
                        Haptics.tick()
                        onOpenSaveDialog()
                    },
                    enabled = hasAnyEdits && !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = onAccentSolid()
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("pdf_redact_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = onAccentSolid(),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.pdf_redact_saving))
                    } else {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.pdf_redact_save_action), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolChip(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = {
            Haptics.tick()
            onClick()
        },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp)) },
        label = { Text(label, fontSize = 12.sp) },
        colors = VaultThemeDefaults.filterChipColors(
            containerColor = VColor.Surface2,
            selectedContainerColor = VColor.AccentSolid,
            labelColor = VColor.TextSecondary,
            selectedLabelColor = onAccentSolid(),
            iconColor = VColor.AccentSolid,
            selectedIconColor = onAccentSolid()
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = VColor.Outline,
            selectedBorderColor = VColor.AccentSolid
        ),
        modifier = Modifier
            .heightIn(min = Dimens.Touch)
            .testTag(testTag)
    )
}

@Composable
internal fun PdfRedactionSaveDialog(
    editedPageCount: Int,
    totalMarksCount: Int,
    isSaving: Boolean,
    onConfirmSave: (replaceOriginal: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var replaceOriginal by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = VColor.Surface1,
        title = { Text(stringResource(R.string.pdf_redact_save_title), color = VColor.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.pdf_redact_save_summary, editedPageCount, totalMarksCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VColor.TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.Touch),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = replaceOriginal,
                        onCheckedChange = { replaceOriginal = it },
                        colors = CheckboxDefaults.colors(checkedColor = VColor.AccentSolid),
                        modifier = Modifier.testTag("pdf_redact_replace_checkbox")
                    )
                    Text(
                        text = stringResource(R.string.pdf_redact_replace_original),
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextPrimary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmSave(replaceOriginal) },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.AccentSolid,
                    contentColor = onAccentSolid()
                ),
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("pdf_redact_confirm_save")
            ) {
                Text(
                    if (replaceOriginal) stringResource(R.string.pdf_redact_confirm_replace)
                    else stringResource(R.string.pdf_redact_confirm_copy)
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        }
    )
}
