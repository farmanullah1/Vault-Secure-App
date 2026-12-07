package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.player.VoiceRecorderManager
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VoiceRecorderDialog(
    onDismiss: () -> Unit,
    onSaveRecording: (file: File, title: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messenger = LocalTransientMessenger.current

    val recorderManager = remember { VoiceRecorderManager(context, scope) }
    val isRecording by recorderManager.isRecording.collectAsState()
    val isPaused by recorderManager.isPaused.collectAsState()
    val durationSeconds by recorderManager.durationSeconds.collectAsState()
    val amplitude by recorderManager.amplitude.collectAsState()

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            recorderManager.startRecording()
        } else {
            messenger.show("Microphone permission required for voice notes")
        }
    }

    val defaultTitle = remember {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        "Voice Note ${sdf.format(Date())}"
    }
    var noteTitle by remember { mutableStateOf(defaultTitle) }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rec_pulse"
    )

    DisposableEffect(Unit) {
        onDispose {
            recorderManager.stopRecording(discard = true)
        }
    }

    AlertDialog(
        onDismissRequest = {
            recorderManager.stopRecording(discard = true)
            onDismiss()
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Mic, contentDescription = null, tint = VColor.AccentB, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Private Voice Note", color = VColor.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Audio Wave Visualizer & Record Indicator
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(
                            if (isRecording && !isPaused) {
                                Brush.radialGradient(
                                    listOf(
                                        Color(0xFFEF4444).copy(alpha = 0.35f + amplitude * 0.45f),
                                        Color.Transparent
                                    )
                                )
                            } else {
                                Brush.radialGradient(
                                    listOf(
                                        VColor.AccentSolid.copy(alpha = 0.2f),
                                        Color.Transparent
                                    )
                                )
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .graphicsLayer {
                                if (isRecording && !isPaused) {
                                    scaleX = pulseScale + amplitude * 0.3f
                                    scaleY = pulseScale + amplitude * 0.3f
                                }
                            }
                            .clip(CircleShape)
                            .background(
                                if (isRecording && !isPaused) Color(0xFFEF4444) else VColor.Surface3
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            tint = if (isRecording && !isPaused) Color.White else VColor.TextPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Timer display
                val mins = durationSeconds / 60
                val secs = durationSeconds % 60
                val timeFormatted = String.format(Locale.US, "%02d:%02d", mins, secs)
                Text(
                    text = timeFormatted,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isRecording && !isPaused) Color(0xFFEF4444) else VColor.TextPrimary
                )

                // Editable Title
                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    label = { Text("Note Title") },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_note_title_input")
                )

                // Recording Control Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isRecording) {
                        // Start Record Button
                        Button(
                            onClick = {
                                if (hasPermission) {
                                    Haptics.tick()
                                    recorderManager.startRecording()
                                } else {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFEF4444),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(Dimens.RadiusButton),
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .testTag("voice_record_start_button")
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Record", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        // Pause / Resume Button
                        IconButton(
                            onClick = {
                                Haptics.tick()
                                if (isPaused) {
                                    recorderManager.resumeRecording()
                                } else {
                                    recorderManager.pauseRecording()
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(VColor.Surface2)
                                .testTag("voice_record_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (isPaused) "Resume" else "Pause",
                                tint = VColor.AccentB
                            )
                        }

                        // Stop & Discard Button
                        IconButton(
                            onClick = {
                                Haptics.tick()
                                recorderManager.stopRecording(discard = true)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(VColor.Surface2)
                                .testTag("voice_record_discard_button")
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "Discard", tint = VColor.Danger)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val file = recorderManager.stopRecording(discard = false)
                    if (file != null && file.exists()) {
                        Haptics.tick()
                        onSaveRecording(file, noteTitle.trim().ifBlank { defaultTitle })
                    } else {
                        messenger.show("No audio recorded")
                    }
                    onDismiss()
                },
                enabled = isRecording && durationSeconds > 0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.AccentSolid,
                    contentColor = Color.White,
                    disabledContainerColor = VColor.Surface3,
                    disabledContentColor = VColor.TextTertiary
                ),
                shape = RoundedCornerShape(Dimens.RadiusButton),
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("voice_record_save_button")
            ) {
                Text("Save to Safe", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    recorderManager.stopRecording(discard = true)
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface1,
        shape = RoundedCornerShape(18.dp)
    )
}
