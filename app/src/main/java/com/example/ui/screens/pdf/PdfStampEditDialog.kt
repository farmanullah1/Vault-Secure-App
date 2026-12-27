package com.example.ui.screens.pdf

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid

@Composable
internal fun PdfStampEditDialog(
    stamp: PdfTextStamp,
    onSave: (PdfTextStamp) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(stamp) { mutableStateOf(stamp.text) }
    var selectedColor by remember(stamp) { mutableLongStateOf(stamp.colorArgb) }
    var selectedSize by remember(stamp) { mutableFloatStateOf(stamp.sizeNorm) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text(stringResource(R.string.pdf_stamp_edit_title), color = VColor.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(80) },
                    label = { Text(stringResource(R.string.pdf_annotate_text_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_stamp_edit_input")
                )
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
                            selected = kotlin.math.abs(selectedSize - sizeNorm) < 0.004f,
                            onClick = { selectedSize = sizeNorm },
                            label = { Text(label) },
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .testTag("pdf_stamp_edit_size_$label")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        stamp.copy(
                            text = text.trim(),
                            colorArgb = selectedColor,
                            sizeNorm = selectedSize
                        )
                    )
                },
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("pdf_stamp_edit_save_btn")
            ) {
                Text(stringResource(R.string.pdf_stamp_edit_save), color = onAccentSolid())
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("pdf_stamp_edit_delete_btn")
                ) {
                    Text(stringResource(R.string.pdf_stamp_edit_delete), color = VColor.Danger)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
                }
            }
        }
    )
}
