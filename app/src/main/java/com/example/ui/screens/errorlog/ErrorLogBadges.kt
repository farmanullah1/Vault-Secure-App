package com.example.ui.screens.errorlog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ErrorCause
import com.example.core.ErrorSeverity
import com.example.core.ErrorStatus
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor

@Composable
internal fun EnvLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = VColor.TextPrimary,
            fontFamily = LocalMonoFontFamily.current,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
internal fun SeverityBadge(severity: ErrorSeverity) {
    val tint = when (severity) {
        ErrorSeverity.FATAL -> VColor.Danger
        ErrorSeverity.ERROR -> Color(0xFFF97316)
        ErrorSeverity.WARNING -> VColor.Warning
        ErrorSeverity.INFO -> VColor.AccentSolid
    }
    MetaPill(text = severity.label.uppercase(), tint = tint)
}

@Composable
internal fun CauseBadge(cause: ErrorCause) {
    val tint = when (cause) {
        ErrorCause.APP -> VColor.AccentSolid
        ErrorCause.DEVICE -> VColor.Warning
        ErrorCause.NETWORK -> VColor.AccentB
        ErrorCause.THIRD_PARTY -> VColor.AccentA
        ErrorCause.UNKNOWN -> VColor.TextSecondary
    }
    MetaPill(text = cause.label, tint = tint)
}

@Composable
internal fun StatusBadge(status: ErrorStatus) {
    MetaPill(text = status.label, tint = statusColor(status))
}

@Composable
internal fun statusColor(status: ErrorStatus): Color = when (status) {
    ErrorStatus.OPEN -> VColor.Danger
    ErrorStatus.ACKNOWLEDGED -> VColor.Warning
    ErrorStatus.RESOLVED -> VColor.Success
}

@Composable
internal fun MetaPill(text: String, tint: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
