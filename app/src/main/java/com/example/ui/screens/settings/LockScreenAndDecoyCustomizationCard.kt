package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.security.KeypadVisualStyle
import com.example.security.PinDotMaskStyle
import com.example.security.VaultCustomizationStore
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LockScreenAndDecoyCustomizationCard(
    isDecoyActive: Boolean
) {
    val state by VaultCustomizationStore.state.collectAsState()
    val e = state.extras

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lock_decoy_customization_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(color = VColor.Outline, thickness = 1.dp)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Dialpad, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(R.string.cust_lock_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = VColor.AccentSolid
            )
        }

        // Live keypad & PIN dot preview
        Surface(
            shape = RoundedCornerShape(state.cornerProfile.cardRadius),
            color = VColor.Surface2,
            border = BorderStroke(1.dp, VColor.Outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (e.customLockSubtitle.isNotBlank()) {
                    Text(
                        text = e.customLockSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextSecondary
                    )
                }
                PinDotsPreview(maskStyle = e.pinDotMaskStyle)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("1" to "", "2" to "ABC", "3" to "DEF").forEach { (digit, letters) ->
                        KeypadTilePreview(
                            digit = digit,
                            letters = if (e.showKeypadHints) letters else "",
                            style = e.keypadStyle
                        )
                    }
                }
            }
        }

        // Keypad visual style
        Text(stringResource(R.string.cust_keypad_style_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            KeypadVisualStyle.entries.forEach { style ->
                val label = stringResource(
                    when (style) {
                        KeypadVisualStyle.CLASSIC_GRID -> R.string.cust_keypad_classic
                        KeypadVisualStyle.MINIMAL_CIRCLES -> R.string.cust_keypad_circles
                        KeypadVisualStyle.GLASS_TILES -> R.string.cust_keypad_glass
                        KeypadVisualStyle.FLAT_BORDERS -> R.string.cust_keypad_flat
                    }
                )
                FilterChip(
                    selected = e.keypadStyle == style,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.updateExtras { it.copy(keypadStyle = style) }
                    },
                    label = { Text(label) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("keypad_style_${style.id}")
                )
            }
        }

        // PIN dot mask style
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Password, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.cust_pin_mask_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PinDotMaskStyle.entries.forEach { mask ->
                val label = stringResource(
                    when (mask) {
                        PinDotMaskStyle.FILLED_DOTS -> R.string.cust_pin_mask_dots
                        PinDotMaskStyle.RINGS -> R.string.cust_pin_mask_rings
                        PinDotMaskStyle.HIDDEN_COUNT -> R.string.cust_pin_mask_hidden
                    }
                )
                FilterChip(
                    selected = e.pinDotMaskStyle == mask,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.updateExtras { it.copy(pinDotMaskStyle = mask) }
                    },
                    label = { Text(label) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("pin_mask_${mask.id}")
                )
            }
        }

        CustomizationSwitchItem(
            title = stringResource(R.string.cust_keypad_hints_title),
            subtitle = stringResource(R.string.cust_keypad_hints_sub),
            checked = e.showKeypadHints,
            onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(showKeypadHints = on) } },
            testTag = "keypad_hints_switch"
        )
        CustomizationSwitchItem(
            title = stringResource(R.string.cust_pin_autosubmit_title),
            subtitle = stringResource(R.string.cust_pin_autosubmit_sub),
            checked = e.pinAutoSubmit,
            onCheckedChange = { on -> VaultCustomizationStore.updateExtras { it.copy(pinAutoSubmit = on) } },
            testTag = "pin_autosubmit_switch"
        )

        // Wrong-PIN shake strength
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Vibration, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.cust_wrong_pin_shake_title), style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                0 to R.string.cust_shake_off,
                1 to R.string.cust_shake_soft,
                2 to R.string.cust_shake_strong
            ).forEach { (level, resId) ->
                FilterChip(
                    selected = e.wrongPinShakeLevel == level,
                    onClick = {
                        Haptics.tick()
                        VaultCustomizationStore.updateExtras { it.copy(wrongPinShakeLevel = level) }
                    },
                    label = { Text(stringResource(resId)) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("wrong_pin_shake_$level")
                )
            }
        }

        OutlinedTextField(
            value = e.customLockSubtitle,
            onValueChange = { txt -> VaultCustomizationStore.updateExtras { it.copy(customLockSubtitle = txt) } },
            label = { Text(stringResource(R.string.cust_lock_subtitle_label)) },
            placeholder = { Text(stringResource(R.string.cust_lock_subtitle_hint)) },
            singleLine = true,
            colors = VaultThemeDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_lock_subtitle_input")
        )

        // Strictly hide decoy greeting editor inside decoy session to prevent leaking decoy existence
        if (!isDecoyActive) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = VColor.Warning, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.cust_decoy_greeting_note), style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
            }
            OutlinedTextField(
                value = e.decoyWelcomeGreeting,
                onValueChange = { txt -> VaultCustomizationStore.updateExtras { it.copy(decoyWelcomeGreeting = txt) } },
                label = { Text(stringResource(R.string.cust_decoy_greeting_label)) },
                placeholder = { Text(stringResource(R.string.cust_decoy_greeting_hint)) },
                singleLine = true,
                colors = VaultThemeDefaults.outlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("decoy_welcome_greeting_input")
            )
        }
    }
}

@Composable
private fun PinDotsPreview(maskStyle: PinDotMaskStyle) {
    when (maskStyle) {
        PinDotMaskStyle.HIDDEN_COUNT -> {
            Text(
                text = stringResource(R.string.cust_pin_mask_hidden_preview),
                style = MaterialTheme.typography.labelMedium,
                color = VColor.AccentSolid,
                fontWeight = FontWeight.SemiBold
            )
        }
        PinDotMaskStyle.FILLED_DOTS -> {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(4) { idx ->
                    val filled = idx < 2
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(if (filled) VColor.AccentSolid else Color.Transparent)
                            .border(1.5.dp, if (filled) VColor.AccentSolid else VColor.OutlineStrong, CircleShape)
                    )
                }
            }
        }
        PinDotMaskStyle.RINGS -> {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(4) { idx ->
                    val filled = idx < 2
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .border(
                                width = if (filled) 3.dp else 1.5.dp,
                                color = if (filled) VColor.AccentSolid else VColor.OutlineStrong,
                                shape = CircleShape
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadTilePreview(
    digit: String,
    letters: String,
    style: KeypadVisualStyle
) {
    val shape = when (style) {
        KeypadVisualStyle.MINIMAL_CIRCLES -> CircleShape
        KeypadVisualStyle.CLASSIC_GRID -> RoundedCornerShape(10.dp)
        KeypadVisualStyle.GLASS_TILES -> RoundedCornerShape(16.dp)
        KeypadVisualStyle.FLAT_BORDERS -> RoundedCornerShape(6.dp)
    }
    val bg = when (style) {
        KeypadVisualStyle.GLASS_TILES -> VColor.GlassFill
        KeypadVisualStyle.FLAT_BORDERS -> Color.Transparent
        else -> VColor.Surface3
    }
    val borderColor = when (style) {
        KeypadVisualStyle.GLASS_TILES -> VColor.GlassBorder
        KeypadVisualStyle.FLAT_BORDERS -> VColor.OutlineStrong
        else -> VColor.Outline
    }
    Box(
        modifier = Modifier
            .width(56.dp)
            .height(52.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(digit, color = VColor.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            if (letters.isNotEmpty()) {
                Text(letters, color = VColor.TextTertiary, fontSize = 8.sp, letterSpacing = 0.8.sp)
            }
        }
    }
}
