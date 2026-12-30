package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.ExpiryPreset
import com.example.security.VaultExpiryFormatter
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelfDestructPickerSheet(
    itemCount: Int,
    currentExpireAtMs: Long?,
    onSelectPreset: (ExpiryPreset) -> Unit,
    onClearTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                .padding(bottom = 20.dp)
                .testTag("self_destruct_picker_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = VColor.Warning, modifier = Modifier.size(22.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.expiry_sheet_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = if (currentExpireAtMs != null) {
                            stringResource(
                                R.string.expiry_current_fmt,
                                VaultExpiryFormatter.remainingCompactLabel(currentExpireAtMs, System.currentTimeMillis())
                            )
                        } else {
                            stringResource(R.string.expiry_sheet_sub_fmt, itemCount)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
            }

            ExpiryPreset.entries.forEach { preset ->
                val labelRes = when (preset) {
                    ExpiryPreset.ONE_DAY -> R.string.expiry_preset_24h
                    ExpiryPreset.SEVEN_DAYS -> R.string.expiry_preset_7d
                    ExpiryPreset.THIRTY_DAYS -> R.string.expiry_preset_30d
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(14.dp))
                        .background(VColor.Surface2)
                        .clickable {
                            Haptics.tick()
                            onSelectPreset(preset)
                            onDismiss()
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("expiry_preset_${preset.labelKey}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(labelRes), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = VColor.TextPrimary)
                    Text(preset.labelKey, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = VColor.Warning)
                }
            }

            if (currentExpireAtMs != null || itemCount > 1) {
                OutlinedButton(
                    onClick = {
                        Haptics.tick()
                        onClearTimer()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch).testTag("expiry_clear_btn")
                ) {
                    Icon(Icons.Default.TimerOff, contentDescription = null, tint = VColor.TextSecondary, modifier = Modifier.size(18.dp))
                    Text("  " + stringResource(R.string.expiry_clear_timer), color = VColor.TextPrimary)
                }
            }
        }
    }
}
