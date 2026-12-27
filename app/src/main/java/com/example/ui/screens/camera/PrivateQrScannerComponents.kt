package com.example.ui.screens.camera

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.TotpConfig
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid

@Composable
fun QrScannerReticleOverlay(
    hintText: String,
    modifier: Modifier = Modifier
) {
    val accent = VColor.AccentB
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            val boxSize = (minOf(size.width, size.height) * 0.62f).coerceIn(220f, 680f)
            val left = (size.width - boxSize) / 2f
            val top = (size.height - boxSize) / 2f
            drawRect(Color.Black.copy(alpha = 0.56f))
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(left, top),
                size = Size(boxSize, boxSize),
                cornerRadius = CornerRadius(28f, 28f),
                blendMode = BlendMode.Clear
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(left, top),
                size = Size(boxSize, boxSize),
                cornerRadius = CornerRadius(28f, 28f),
                style = Stroke(width = 6f)
            )
        }

        Surface(
            color = Color.Black.copy(alpha = 0.72f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 148.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun ScannedQr2FaConfirmDialog(
    rawPayload: String,
    parsedConfig: TotpConfig,
    onDismiss: () -> Unit,
    onConfirmSave: (title: String, account: String, issuer: String, totpRaw: String) -> Unit
) {
    var title by remember(rawPayload) {
        mutableStateOf(parsedConfig.issuer.ifBlank { parsedConfig.accountLabel }.ifBlank { "2FA Account" })
    }
    var account by remember(rawPayload) { mutableStateOf(parsedConfig.accountLabel) }
    var issuer by remember(rawPayload) { mutableStateOf(parsedConfig.issuer) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Key, contentDescription = null, tint = VColor.AccentSolid)
                Text("2FA Authenticator Detected", color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Confirm details below to seal this TOTP authenticator secret inside Secret Wallet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.qr_entry_title)) },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier.fillMaxWidth().testTag("qr_2fa_title_input")
                )
                OutlinedTextField(
                    value = account,
                    onValueChange = { account = it },
                    label = { Text(stringResource(R.string.qr_account_email)) },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = issuer,
                    onValueChange = { issuer = it },
                    label = { Text(stringResource(R.string.qr_service_issuer)) },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${parsedConfig.digits}-digit • ${parsedConfig.periodSeconds}s TOTP",
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.AccentB
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmSave(title.trim().ifBlank { "2FA Account" }, account.trim(), issuer.trim(), rawPayload) },
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("qr_2fa_save_button")
            ) {
                Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.qr_save_to_wallet))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.qr_scan_again), color = VColor.TextSecondary)
            }
        }
    )
}
