package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.security.PinSecurityManager
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor

@Composable
fun PinSetupDialog(
    securityManager: PinSecurityManager,
    onPinCreated: () -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember { mutableStateOf(1) } // 1: Enter, 2: Confirm
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val currentPin = if (step == 1) firstPin else confirmPin

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
            border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(VColor.AccentSolid.copy(alpha = 0.14f))
                        .border(1.dp, VColor.AccentSolid.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Security Setup",
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (step == 1) "Create Vault PIN" else "Confirm Your PIN",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary
                )

                Text(
                    text = if (step == 1) "Enter a 4-6 digit master security code" else "Re-enter the code to confirm",
                    fontSize = 13.sp,
                    color = VColor.TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // PIN indicator dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val maxDots = 6
                    for (i in 0 until maxDots) {
                        val isFilled = i < currentPin.length
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (isFilled) VColor.AccentSolid else VColor.OutlineStrong)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedVisibility(visible = errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        color = VColor.Danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Numeric Keypad
                val keys = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("", "0", "del")
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (row in keys) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (key in row) {
                                when (key) {
                                    "" -> Spacer(modifier = Modifier.size(64.dp))
                                    "del" -> {
                                        IconButton(
                                            onClick = {
                                                if (step == 1 && firstPin.isNotEmpty()) {
                                                    firstPin = firstPin.dropLast(1)
                                                    errorMessage = null
                                                } else if (step == 2 && confirmPin.isNotEmpty()) {
                                                    confirmPin = confirmPin.dropLast(1)
                                                    errorMessage = null
                                                }
                                            },
                                            modifier = Modifier
                                                .size(64.dp)
                                                .testTag("setup_pin_delete")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                contentDescription = "Delete digit",
                                                tint = VColor.TextPrimary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    else -> {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(VColor.Surface2)
                                                .border(1.dp, VColor.Outline, CircleShape)
                                                .clickable {
                                                    errorMessage = null
                                                    if (step == 1) {
                                                        if (firstPin.length < 6) {
                                                            firstPin += key
                                                            if (firstPin.length >= 4) {
                                                                // Allow stepping to confirm once 4+ digits
                                                            }
                                                        }
                                                    } else {
                                                        if (confirmPin.length < 6) {
                                                            confirmPin += key
                                                            if (confirmPin.length == firstPin.length) {
                                                                if (confirmPin == firstPin) {
                                                                    securityManager.setPin(firstPin)
                                                                    onPinCreated()
                                                                } else {
                                                                    errorMessage = "PINs do not match. Try again."
                                                                    confirmPin = ""
                                                                    step = 1
                                                                    firstPin = ""
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                .testTag("setup_pin_key_$key"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = key,
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = VColor.TextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    ) {
                        Text("Cancel", color = VColor.TextSecondary)
                    }

                    if (step == 1 && firstPin.length >= 4) {
                        TextButton(
                            onClick = {
                                step = 2
                                errorMessage = null
                            },
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .testTag("setup_pin_next")
                        ) {
                            Text("Next", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
