package com.example.ui.screens.pin

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.BiometricHardwareMode
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.Motion
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAuroraHalo
import com.example.ui.theme.tabular
import kotlin.math.roundToInt

@Composable
internal fun PinEntryTopBar(
    isSetupMode: Boolean,
    onBackClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .size(Dimens.Touch)
                .testTag("pin_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = VColor.TextPrimary
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (isSetupMode) "Security Setup" else "Private Safe",
            color = VColor.TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun PinEntryHeader(
    isSetupMode: Boolean,
    setupStep: Int,
    hardwareMode: BiometricHardwareMode
) {
    Box(
        modifier = Modifier.size(92.dp),
        contentAlignment = Alignment.Center
    ) {
        VaultAuroraHalo(
            modifier = Modifier.size(92.dp),
            pulse = true
        )
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(VColor.AccentSolid.copy(alpha = 0.14f))
                .border(1.dp, VColor.AccentSolid.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isSetupMode) Icons.Default.Shield else Icons.Default.Lock,
                contentDescription = "Security Status",
                tint = VColor.AccentSolid,
                modifier = Modifier.size(30.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    val headerTitle = when {
        isSetupMode && setupStep == 1 -> "Create Master PIN"
        isSetupMode && setupStep == 2 -> "Confirm Master PIN"
        else -> "Enter Master PIN"
    }
    val subtitle = when {
        isSetupMode && setupStep == 1 -> "Choose a 4-digit PIN for your private safe"
        isSetupMode && setupStep == 2 -> "Re-enter the 4-digit PIN to confirm"
        hardwareMode == BiometricHardwareMode.INVALIDATED_NEEDS_PIN ->
            "Biometric enrollment changed • Enter Master PIN to re-enable"
        else -> "Authenticate to access your hidden files"
    }

    Text(
        text = headerTitle,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = VColor.TextPrimary,
        textAlign = TextAlign.Center
    )

    Text(
        text = subtitle,
        fontSize = 13.sp,
        color = VColor.TextSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
internal fun PinDotsAndStatus(
    enteredCount: Int,
    targetLength: Int,
    shakeOffsetPx: Float,
    reduceMotion: Boolean,
    lockoutMs: Long,
    errorMessage: String?,
    isVerifying: Boolean
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .offset { IntOffset(shakeOffsetPx.roundToInt(), 0) }
            .semantics {
                contentDescription = "$enteredCount of $targetLength PIN digits entered"
            }
    ) {
        for (i in 0 until targetLength) {
            val isFilled = i < enteredCount
            val dotScale by animateFloatAsState(
                targetValue = if (isFilled && !reduceMotion) 1.15f else 1f,
                animationSpec = Motion.standard(reduceMotion),
                label = "pin_dot_scale"
            )
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .scale(dotScale)
                    .clip(CircleShape)
                    .background(if (isFilled) VColor.AccentSolid else VColor.Outline)
                    .border(
                        width = 1.dp,
                        color = if (isFilled) VColor.AccentSolid else VColor.OutlineStrong,
                        shape = CircleShape
                    )
            )
        }
    }

    Spacer(modifier = Modifier.height(18.dp))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            isVerifying -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = VColor.AccentSolid,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Verifying…",
                        color = VColor.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            lockoutMs > 0 || errorMessage != null -> {
                val message = if (lockoutMs > 0) {
                    "Too many failed attempts. Try again in ${lockoutMs / 1000}s"
                } else {
                    errorMessage.orEmpty()
                }
                Text(
                    text = message,
                    color = VColor.Danger,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ).tabular(LocalMonoFontFamily.current),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
