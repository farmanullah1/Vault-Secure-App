package com.example.ui.screens.diagnostics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DiagLog
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.contrastingOnColor

@Composable
fun DiagnosticsLogSection(
    onExportLog: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DIAGNOSTIC LOG (SCRUBBED)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = VColor.TextTertiary,
                letterSpacing = 1.sp
            )
            TextButton(
                onClick = onExportLog,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Icon(Icons.Default.FileDownload, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Export Log", color = VColor.AccentSolid, fontSize = 12.sp)
            }
        }

        val lines = remember { DiagLog.snapshot().takeLast(120).reversed() }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Dimens.RadiusCard),
            colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
            border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Ring buffer contains up to 500 recent events. All URIs, absolute paths, and secrets are stripped.",
                    color = VColor.TextTertiary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                val mono = LocalMonoFontFamily.current
                if (lines.isEmpty()) {
                    Text(
                        text = "Log buffer is currently empty.",
                        color = VColor.TextSecondary,
                        fontSize = 12.sp,
                        fontFamily = mono,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    lines.forEach { line ->
                        Text(
                            text = line,
                            color = VColor.TextSecondary,
                            fontSize = 11.sp,
                            fontFamily = mono,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DiagnosticsRestoreDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Restore Database Backup?",
                color = VColor.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "Library data returns to the selected snapshot. Current library pointers and tags will be replaced. The app will restart immediately.",
                color = VColor.TextSecondary,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.Danger,
                    contentColor = contrastingOnColor(VColor.Danger)
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Restore & Restart", color = contrastingOnColor(VColor.Danger), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Cancel", color = VColor.TextPrimary)
            }
        },
        containerColor = VColor.Surface1
    )
}

@Composable
internal fun DiagnosticsMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = VColor.TextSecondary, fontSize = 13.sp)
        Text(
            text = value,
            color = VColor.TextPrimary,
            fontSize = 13.sp,
            fontFamily = LocalMonoFontFamily.current,
            fontWeight = FontWeight.Medium
        )
    }
}
