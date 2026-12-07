package com.example.ui.screens.pin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor

@Composable
internal fun PinEntryKeypad(
    keys: List<List<String>>,
    isSetupMode: Boolean,
    isBiometricEnabled: Boolean,
    isLockedOut: Boolean,
    canBackspace: Boolean,
    onDigitPress: (String) -> Unit,
    onBiometricClick: () -> Unit,
    onBackspaceClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        for (row in keys) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (key in row) {
                    when (key) {
                        "bio" -> {
                            if (!isSetupMode && isBiometricEnabled) {
                                IconButton(
                                    onClick = onBiometricClick,
                                    enabled = !isLockedOut,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .testTag("pin_biometric_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Fingerprint,
                                        contentDescription = "Biometric Unlock",
                                        tint = if (!isLockedOut) VColor.AccentSolid else VColor.TextSecondary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.size(72.dp))
                            }
                        }
                        "del" -> {
                            IconButton(
                                onClick = onBackspaceClick,
                                enabled = !isLockedOut && canBackspace,
                                modifier = Modifier
                                    .size(72.dp)
                                    .testTag("pin_backspace_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = "Delete",
                                    tint = if (canBackspace) VColor.TextPrimary else VColor.TextTertiary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(VColor.Surface1)
                                    .border(1.dp, VColor.Outline, CircleShape)
                                    .clickable(enabled = !isLockedOut, role = Role.Button) { onDigitPress(key) }
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = "Digit $key"
                                    }
                                    .testTag("pin_screen_key_$key"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = key,
                                    fontSize = 26.sp,
                                    fontFamily = LocalMonoFontFamily.current,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isLockedOut) VColor.TextTertiary else VColor.TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
