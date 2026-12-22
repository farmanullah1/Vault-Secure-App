package com.example.ui.screens.pdf

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import java.util.Locale

@Composable
internal fun PdfRedactionTemplateStrip(
    enabled: Boolean,
    pageCount: Int,
    currentPageIndex: Int,
    canApplyCurrentPageToTargets: Boolean,
    onApplyTemplateToPages: (PdfRedactionTemplate, Set<Int>) -> Unit,
    onApplyPageToPages: (Set<Int>) -> Unit
) {
    var selectedPreset by remember { mutableStateOf(PdfPageRangePreset.ALL) }
    var useCustomRange by remember { mutableStateOf(false) }
    var customRangeText by remember { mutableStateOf("") }
    var customRangeError by remember { mutableStateOf<PdfPageRangeError?>(null) }

    fun resolveActiveTargets(): Set<Int>? {
        return if (useCustomRange) {
            when (val parsed = PdfPageRangeParser.parseCustom(customRangeText, pageCount)) {
                is PdfPageRangeResult.Valid -> {
                    customRangeError = null
                    parsed.indices
                }
                is PdfPageRangeResult.Invalid -> {
                    customRangeError = parsed.errorKind
                    null
                }
            }
        } else {
            customRangeError = null
            PdfPageRangeParser.resolvePreset(selectedPreset, currentPageIndex, pageCount)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (pageCount > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("pdf_redaction_range_presets"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    PdfPageRangePreset.CURRENT to R.string.pdf_redact_range_current,
                    PdfPageRangePreset.ALL to R.string.pdf_redact_range_all,
                    PdfPageRangePreset.FIRST to R.string.pdf_redact_range_first,
                    PdfPageRangePreset.EVEN to R.string.pdf_redact_range_even,
                    PdfPageRangePreset.ODD to R.string.pdf_redact_range_odd
                ).forEach { (preset, labelRes) ->
                    val isSelected = !useCustomRange && selectedPreset == preset
                    FilterChip(
                        selected = isSelected,
                        enabled = enabled,
                        onClick = {
                            Haptics.tick()
                            useCustomRange = false
                            selectedPreset = preset
                            customRangeError = null
                        },
                        label = { Text(stringResource(labelRes), fontSize = 11.sp) },
                        colors = VaultThemeDefaults.filterChipColors(
                            containerColor = VColor.Surface2,
                            selectedContainerColor = VColor.AccentSolid,
                            labelColor = VColor.TextSecondary,
                            selectedLabelColor = onAccentSolid(),
                            iconColor = VColor.AccentSolid,
                            selectedIconColor = onAccentSolid()
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = enabled,
                            selected = isSelected,
                            borderColor = VColor.Outline,
                            selectedBorderColor = VColor.AccentSolid
                        ),
                        modifier = Modifier
                            .heightIn(min = Dimens.Touch)
                            .testTag("pdf_redact_range_${preset.name.lowercase(Locale.US)}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customRangeText,
                    onValueChange = { next ->
                        customRangeText = next
                        useCustomRange = next.isNotBlank()
                        customRangeError = null
                    },
                    enabled = enabled,
                    singleLine = true,
                    isError = customRangeError != null,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.pdf_redact_range_hint),
                            fontSize = 12.sp
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pdf_redact_custom_range_input")
                )
                OutlinedButton(
                    onClick = {
                        Haptics.tick()
                        val targets = resolveActiveTargets() ?: return@OutlinedButton
                        if (canApplyCurrentPageToTargets) {
                            onApplyPageToPages(targets)
                        }
                    },
                    enabled = enabled && canApplyCurrentPageToTargets,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("pdf_redact_apply_range_button")
                ) {
                    Text(stringResource(R.string.pdf_redact_range_apply), fontSize = 12.sp)
                }
            }

            customRangeError?.let { err ->
                val errorText = when (err) {
                    PdfPageRangeError.EMPTY -> stringResource(R.string.pdf_redact_range_error_empty)
                    PdfPageRangeError.INVALID_FORMAT -> stringResource(R.string.pdf_redact_range_error_invalid)
                    PdfPageRangeError.OUT_OF_BOUNDS -> stringResource(R.string.pdf_redact_range_error_bounds, pageCount)
                }
                Text(
                    text = errorText,
                    color = VColor.Danger,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("pdf_redact_range_error")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("pdf_redaction_template_strip"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (pageCount > 1 && canApplyCurrentPageToTargets) {
                AssistChip(
                    onClick = {
                        Haptics.tick()
                        val targets = resolveActiveTargets() ?: return@AssistChip
                        onApplyPageToPages(targets)
                    },
                    enabled = enabled,
                    leadingIcon = {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                    label = { Text(stringResource(R.string.pdf_redact_apply_all), fontSize = 12.sp) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = VColor.AccentSolid.copy(alpha = 0.16f),
                        labelColor = VColor.AccentSolid,
                        leadingIconContentColor = VColor.AccentSolid
                    ),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("pdf_redact_apply_all")
                )
            }
            listOf(
                PdfRedactionTemplate.HEADER_MASK to R.string.pdf_redact_template_header,
                PdfRedactionTemplate.FOOTER_MASK to R.string.pdf_redact_template_footer,
                PdfRedactionTemplate.TOP_RIGHT_STAMP to R.string.pdf_redact_template_stamp
            ).forEach { (template, labelRes) ->
                AssistChip(
                    onClick = {
                        Haptics.tick()
                        val targets = resolveActiveTargets() ?: return@AssistChip
                        onApplyTemplateToPages(template, targets)
                    },
                    enabled = enabled,
                    leadingIcon = {
                        Icon(Icons.Default.ViewAgenda, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                    label = { Text(stringResource(labelRes), fontSize = 12.sp) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = VColor.Surface2,
                        labelColor = VColor.TextSecondary,
                        leadingIconContentColor = VColor.TextSecondary
                    ),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("pdf_redact_template_${template.name.lowercase(Locale.US)}")
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
    }
}
