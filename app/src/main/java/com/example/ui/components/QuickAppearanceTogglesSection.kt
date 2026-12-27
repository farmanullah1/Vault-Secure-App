package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.BlurOff
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics

@Composable
internal fun QuickAppearanceTogglesSection(
    ambientTintEnabled: Boolean,
    onToggleAmbientTint: (Boolean) -> Unit,
    reduceBlurEnabled: Boolean,
    onToggleReduceBlur: (Boolean) -> Unit,
    reduceMotionEnabled: Boolean,
    onToggleReduceMotion: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        QuickAppearanceToggleRow(
            icon = Icons.Default.WaterDrop,
            title = "Ambient Category Tints",
            subtitle = "Soft background wash tinted by active tab or audio artwork",
            checked = ambientTintEnabled,
            onToggle = onToggleAmbientTint,
            testTag = "quick_ambient_tint_switch"
        )
        QuickAppearanceToggleRow(
            icon = Icons.Default.BlurOff,
            title = "Reduce Glass Blur",
            subtitle = "Use solid high-contrast surfaces instead of translucent glass",
            checked = reduceBlurEnabled,
            onToggle = onToggleReduceBlur,
            testTag = "quick_reduce_blur_switch"
        )
        QuickAppearanceToggleRow(
            icon = Icons.Default.Animation,
            title = "Reduce Motion",
            subtitle = "Minimize springs, ambient drift, and transition animations",
            checked = reduceMotionEnabled,
            onToggle = onToggleReduceMotion,
            testTag = "quick_reduce_motion_switch"
        )
    }
}

@Composable
private fun QuickAppearanceToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(VColor.Surface2)
            .clickable {
                Haptics.tick()
                onToggle(!checked)
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = {
                Haptics.tick()
                onToggle(it)
            },
            colors = VaultThemeDefaults.switchColors(),
            modifier = Modifier.testTag(testTag)
        )
    }
}
