package com.example.ui.screens.personal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.security.BiometricHelper
import com.example.security.PinSecurityManager
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics

/**
 * Per-action PIN / Biometric re-authentication dialog guarding sensitive ID card reveal or viewing
 * when [PinSecurityManager.isSensitiveActionReauthRequired] is enabled.
 */
@Composable
internal fun SensitiveReauthDialog(
    activity: FragmentActivity?,
    securityManager: PinSecurityManager,
    onVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        icon = {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = VColor.AccentSolid,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(stringResource(R.string.personal_hub_reauth_title), color = VColor.TextPrimary)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.personal_hub_reauth_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
                val bioActivity = activity
                if (bioActivity != null && securityManager.isBiometricEnabled && BiometricHelper.isBiometricAvailable(bioActivity)) {
                    OutlinedButton(
                        onClick = {
                            Haptics.tick()
                            BiometricHelper.showBiometricPrompt(
                                activity = bioActivity,
                                onSuccess = onVerified,
                                onError = { _ -> },
                                onFallbackToPin = { }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.Touch)
                            .testTag("personal_reauth_biometric_btn")
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  " + stringResource(R.string.personal_hub_reauth_unlock))
                    }
                }
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        pinInput = it.filter { ch -> ch.isDigit() }.take(8)
                        pinError = false
                    },
                    label = { Text(stringResource(R.string.personal_hub_reauth_pin_fallback)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    isError = pinError,
                    supportingText = if (pinError) {
                        { Text(stringResource(R.string.personal_hub_reauth_pin_wrong), color = VColor.Danger) }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("personal_reauth_pin_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ok = securityManager.verifyPin(pinInput) is PinSecurityManager.VerificationResult.Success
                    if (ok) {
                        Haptics.tick()
                        onVerified()
                    } else {
                        pinError = true
                    }
                },
                enabled = pinInput.length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                modifier = Modifier.testTag("personal_reauth_confirm_btn")
            ) {
                Text(stringResource(R.string.personal_hub_reauth_unlock), color = onAccentSolid())
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.personal_hub_cancel), color = VColor.TextSecondary)
            }
        }
    )
}
