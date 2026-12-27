package com.example.ui.screens.pdf

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid

@Composable
internal fun SignatureCaptureDialog(
    onPlaceSignature: (PdfInkStroke) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val store = remember(context) { PdfSavedSignatureStore(context) }
    var savedEntries by remember { mutableStateOf(store.loadSignatures()) }
    var placement by remember { mutableStateOf(PdfAnnotationPlacement.BOTTOM_RIGHT) }
    var saveForReuse by remember { mutableStateOf(false) }
    var signatureLabel by remember { mutableStateOf("") }

    val strokes = remember { mutableStateListOf<List<Pair<Float, Float>>>() }
    var currentStroke by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var padSize by remember { mutableStateOf(IntSize(1, 1)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text(stringResource(R.string.pdf_annotate_sign_title), color = VColor.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.pdf_annotate_sign_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
                if (savedEntries.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.pdf_annotate_saved_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.Success
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        savedEntries.forEach { entry ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    PdfAnnotationRenderer.placeSignatureAt(entry.points, placement)?.let(onPlaceSignature)
                                },
                                label = { Text(entry.label) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.pdf_annotate_forget_saved),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(16.dp)
                                            .clickable {
                                                store.deleteSignature(entry.id)
                                                savedEntries = store.loadSignatures()
                                            }
                                    )
                                },
                                modifier = Modifier.testTag("pdf_saved_sig_chip_${entry.id}")
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, VColor.Outline, RoundedCornerShape(12.dp))
                        .onSizeChanged { padSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val nx = (offset.x / padSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (offset.y / padSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    currentStroke = listOf(nx to ny)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val nx = (change.position.x / padSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (change.position.y / padSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    currentStroke = currentStroke + (nx to ny)
                                },
                                onDragEnd = {
                                    if (currentStroke.size >= 2) strokes.add(currentStroke)
                                    currentStroke = emptyList()
                                },
                                onDragCancel = { currentStroke = emptyList() }
                            )
                        }
                        .testTag("pdf_signature_pad")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val allStrokes = if (currentStroke.size >= 2) strokes + listOf(currentStroke) else strokes.toList()
                        allStrokes.forEach { pts ->
                            if (pts.size >= 2) {
                                val path = Path().apply {
                                    moveTo(pts[0].first * size.width, pts[0].second * size.height)
                                    for (i in 1 until pts.size) {
                                        lineTo(pts[i].first * size.width, pts[i].second * size.height)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = Color(0xFF0F172A),
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }
                }
                PlacementChipRow(selected = placement, onSelect = { placement = it })
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch)
                ) {
                    Checkbox(
                        checked = saveForReuse,
                        onCheckedChange = { saveForReuse = it },
                        colors = CheckboxDefaults.colors(checkedColor = VColor.AccentSolid)
                    )
                    Text(
                        text = stringResource(R.string.pdf_annotate_save_sig),
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextPrimary
                    )
                }
                if (saveForReuse) {
                    OutlinedTextField(
                        value = signatureLabel,
                        onValueChange = { signatureLabel = it.take(28) },
                        label = { Text(stringResource(R.string.pdf_annotate_sig_label_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pdf_signature_label_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val flattened = strokes.flatten()
                    if (saveForReuse && flattened.size >= 2) {
                        store.saveNamedSignature(signatureLabel, flattened)
                    }
                    PdfAnnotationRenderer.placeSignatureAt(flattened, placement)?.let(onPlaceSignature)
                },
                enabled = strokes.any { it.size >= 2 },
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                modifier = Modifier.testTag("pdf_signature_place_btn")
            ) {
                Text(stringResource(R.string.pdf_annotate_place), color = onAccentSolid())
            }
        },
        dismissButton = {
            TextButton(onClick = { strokes.clear(); currentStroke = emptyList() }) {
                Text(stringResource(R.string.pdf_annotate_clear), color = VColor.TextSecondary)
            }
        }
    )
}
