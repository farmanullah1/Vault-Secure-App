package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.player.RecordingQualityPreset
import com.example.ui.player.VoiceRecorderManager
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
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
    val waveform by recorderManager.waveformHistory.collectAsState()

    var quality by remember { mutableStateOf(RecordingQualityPreset.STANDARD) }
    var previewFile by remember { mutableStateOf<File?>(null) }
    var isPreviewPlaying by remember { mutableStateOf(false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun releasePreviewPlayer() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        isPreviewPlaying = false
    }

    fun discardPreviewFile() {
        releasePreviewPlayer()
        previewFile?.delete()
        previewFile = null
    }

    fun togglePreviewPlayback() {
        val file = previewFile ?: return
        if (isPreviewPlaying) {
            releasePreviewPlayer()
            return
        }
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    isPreviewPlaying = false
                    it.release()
                    mediaPlayer = null
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            isPreviewPlaying = true
        }.onFailure {
            releasePreviewPlayer()
        }
    }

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
            if (!recorderManager.startRecording(quality)) {
                messenger.show(context.getString(R.string.w4_voice_start_error), isError = true)
            }
        } else {
            messenger.show(context.getString(R.string.w4_voice_perm_needed))
        }
    }

    val stamp = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date()) }
    val defaultTitle = remember { "Voice Memo $stamp" }
    var noteTitle by remember { mutableStateOf(defaultTitle) }

    DisposableEffect(Unit) {
        onDispose {
            releasePreviewPlayer()
            recorderManager.stopRecording(discard = true)
            previewFile?.delete()
        }
    }

    val canSave = (isRecording && durationSeconds > 0) || (previewFile != null && previewFile!!.exists())

    AlertDialog(
        onDismissRequest = {
            discardPreviewFile()
            recorderManager.stopRecording(discard = true)
            onDismiss()
        },
        containerColor = VColor.Surface1,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Mic, contentDescription = null, tint = VColor.AccentB, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.w4_voice_title), color = VColor.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live waveform visualizer
                VoiceWaveformBar(
                    bars = waveform,
                    isActive = isRecording && !isPaused,
                    isPreview = previewFile != null
                )

                val timeFormatted = String.format(Locale.US, "%02d:%02d", durationSeconds / 60, durationSeconds % 60)
                Text(
                    text = timeFormatted,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isRecording && !isPaused) VColor.Danger else VColor.TextPrimary
                )

                // Quality preset chips (editable before recording)
                if (!isRecording && previewFile == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            RecordingQualityPreset.COMPACT to R.string.w4_voice_quality_compact,
                            RecordingQualityPreset.STANDARD to R.string.w4_voice_quality_standard,
                            RecordingQualityPreset.HIGH_CLARITY to R.string.w4_voice_quality_high
                        ).forEach { (preset, resId) ->
                            FilterChip(
                                selected = quality == preset,
                                onClick = { Haptics.tick(); quality = preset },
                                label = { Text(stringResource(resId), fontSize = 11.sp) },
                                colors = VaultThemeDefaults.filterChipColors(),
                                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("voice_quality_${preset.name.lowercase()}")
                            )
                        }
                    }
                }

                // Quick memo title tag chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        R.string.w4_voice_tag_idea,
                        R.string.w4_voice_tag_meeting,
                        R.string.w4_voice_tag_reminder,
                        R.string.w4_voice_tag_note
                    ).forEach { tagRes ->
                        val label = stringResource(tagRes)
                        FilterChip(
                            selected = noteTitle.startsWith(label),
                            onClick = {
                                Haptics.tick()
                                noteTitle = "$label $stamp"
                            },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                }

                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    label = { Text(stringResource(R.string.w4_voice_label_title)) },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier.fillMaxWidth().testTag("voice_note_title_input")
                )

                // Control buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when {
                        previewFile != null -> {
                            OutlinedButton(
                                onClick = { Haptics.tick(); togglePreviewPlayback() },
                                shape = RoundedCornerShape(Dimens.RadiusButton),
                                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("voice_preview_play_button")
                            ) {
                                Icon(
                                    imageVector = if (isPreviewPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = stringResource(
                                        if (isPreviewPlaying) R.string.w4_voice_pause_preview else R.string.w4_voice_play_preview
                                    ),
                                    tint = VColor.AccentSolid
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(if (isPreviewPlaying) R.string.w4_voice_pause else R.string.w4_voice_done_preview),
                                    color = VColor.AccentSolid
                                )
                            }
                            IconButton(
                                onClick = {
                                    Haptics.tick()
                                    discardPreviewFile()
                                    if (hasPermission && !recorderManager.startRecording(quality)) {
                                        messenger.show(context.getString(R.string.w4_voice_start_error), isError = true)
                                    }
                                },
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(VColor.Surface2).testTag("voice_retake_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.w4_voice_rerecord), tint = VColor.TextPrimary)
                            }
                        }
                        !isRecording -> {
                            Button(
                                onClick = {
                                    if (hasPermission) {
                                        Haptics.tick()
                                        if (!recorderManager.startRecording(quality)) {
                                            messenger.show(context.getString(R.string.w4_voice_start_error), isError = true)
                                        }
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger, contentColor = Color.White),
                                shape = RoundedCornerShape(Dimens.RadiusButton),
                                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("voice_record_start_button")
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.w4_voice_record), fontWeight = FontWeight.Bold)
                            }
                        }
                        else -> {
                            IconButton(
                                onClick = {
                                    Haptics.tick()
                                    if (isPaused) recorderManager.resumeRecording() else recorderManager.pauseRecording()
                                },
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(VColor.Surface2).testTag("voice_record_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = stringResource(if (isPaused) R.string.w4_voice_resume else R.string.w4_voice_pause),
                                    tint = VColor.AccentB
                                )
                            }
                            IconButton(
                                onClick = {
                                    Haptics.tick()
                                    val finalized = recorderManager.stopRecording(discard = false)
                                    if (finalized != null) previewFile = finalized
                                    else messenger.show(context.getString(R.string.w4_voice_no_audio))
                                },
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(VColor.Surface2).testTag("voice_record_stop_preview_button")
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = stringResource(R.string.w4_voice_done_preview), tint = VColor.AccentSolid)
                            }
                            IconButton(
                                onClick = { Haptics.tick(); recorderManager.stopRecording(discard = true) },
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(VColor.Surface2).testTag("voice_record_discard_button")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.w4_voice_discard), tint = VColor.Danger)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    releasePreviewPlayer()
                    val file = previewFile ?: recorderManager.stopRecording(discard = false)
                    previewFile = null
                    if (file != null && file.exists()) {
                        Haptics.tick()
                        onSaveRecording(file, noteTitle.trim().ifBlank { defaultTitle })
                    } else {
                        messenger.show(context.getString(R.string.w4_voice_no_audio))
                    }
                    onDismiss()
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.AccentSolid,
                    contentColor = onAccentSolid(),
                    disabledContainerColor = VColor.Surface3,
                    disabledContentColor = VColor.TextTertiary
                ),
                shape = RoundedCornerShape(Dimens.RadiusButton),
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("voice_record_save_button")
            ) {
                Text(stringResource(R.string.w4_voice_save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    discardPreviewFile()
                    recorderManager.stopRecording(discard = true)
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.btn_cancel), color = VColor.TextSecondary)
            }
        }
    )
}

@Composable
private fun VoiceWaveformBar(bars: List<Float>, isActive: Boolean, isPreview: Boolean) {
    val activeColor = if (isActive) VColor.Danger else if (isPreview) VColor.AccentSolid else VColor.TextTertiary
    val idleColor = VColor.Surface3
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(VColor.Surface2)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Default.GraphicEq, contentDescription = null, tint = activeColor, modifier = Modifier.size(18.dp))
        Canvas(modifier = Modifier.weight(1f).height(34.dp)) {
            val totalBars = 32
            val gap = 4f
            val barWidth = ((size.width - gap * (totalBars - 1)) / totalBars).coerceAtLeast(2f)
            val offsetStart = (totalBars - bars.size).coerceAtLeast(0)
            for (i in 0 until totalBars) {
                val sample = if (i >= offsetStart) bars[i - offsetStart] else 0.08f
                val barHeight = (sample.coerceIn(0.08f, 1f) * size.height)
                val x = i * (barWidth + gap)
                val y = (size.height - barHeight) / 2f
                drawRoundRect(
                    color = if (i >= offsetStart) activeColor else idleColor,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }
    }
}
