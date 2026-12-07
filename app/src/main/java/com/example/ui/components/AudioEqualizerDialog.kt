package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics

enum class AudioProfile(
    val id: String,
    val title: String,
    val description: String,
    val gainMb: Int
) {
    BALANCED("balanced", "Balanced (Flat)", "Clean studio response with zero coloration", 0),
    BASS_BOOST("bass_boost", "Bass Boost (+6dB)", "Enhanced low frequencies for deeper resonance", 600),
    VOCAL_CLEAR("vocal_clear", "Vocal Clarity", "Boosts dialog, podcasts and voice memos", 400),
    NIGHT_SOUND("night_sound", "Night Sound / Warm", "Smooth compressed acoustics for quiet bed listening", 250),
    MAX_LOUDNESS("max_loudness", "Maximum Loudness (+12dB)", "Maximum output for quiet audio recordings", 1200)
}

@Composable
fun AudioEqualizerDialog(
    currentProfile: AudioProfile,
    onSelectProfile: (AudioProfile) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = null,
                    tint = VColor.AccentSolid,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Sound Profiles & Equalizer",
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Select an audio DSP profile for playback enhancement:",
                    color = VColor.TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))

                AudioProfile.values().forEach { profile ->
                    val isSelected = currentProfile == profile
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = 1.dp,
                                color = if (isSelected) VColor.AccentSolid else VColor.Outline,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectProfile(profile) }
                            .testTag("audio_profile_${profile.id}"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) VColor.AccentSolid.copy(alpha = 0.12f) else VColor.Surface2
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { Haptics.tick(); onSelectProfile(profile) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = VColor.AccentSolid,
                                    unselectedColor = VColor.OutlineStrong
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.title,
                                    color = if (isSelected) VColor.AccentSolid else VColor.TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = profile.description,
                                    color = VColor.TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("audio_equalizer_done_button")
            ) {
                Text("Done", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = VColor.Surface1,
        shape = RoundedCornerShape(20.dp)
    )
}
