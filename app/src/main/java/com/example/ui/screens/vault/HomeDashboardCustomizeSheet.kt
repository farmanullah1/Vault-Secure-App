package com.example.ui.screens.vault

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics

object DashboardSectionKeys {
    const val SECURITY_STATUS = "security_status"
    const val QUICK_ACTIONS = "quick_actions"
    const val FAR_GALLERY = "far_gallery"
    const val STORAGE_HERO = "storage_hero"
    const val PINNED_ALBUMS = "pinned_albums"
    const val CONTINUE_WATCHING = "continue_watching"
    const val RECENT_ACTIVITY = "recent_activity"
    const val FAVORITES = "favorites"
    const val CATEGORIES = "categories"
    const val RECENT_MEDIA = "recent_media"

    val ALL = listOf(
        SECURITY_STATUS to "Security Status",
        QUICK_ACTIONS to "Quick Actions Bar",
        FAR_GALLERY to "Far-Gallery Sync Card",
        STORAGE_HERO to "Storage Summary & Duplicates",
        PINNED_ALBUMS to "Pinned Albums",
        CONTINUE_WATCHING to "Continue Watching & Reading",
        RECENT_ACTIVITY to "Recent Activity",
        FAVORITES to "Favorites Strip",
        CATEGORIES to "Media Categories",
        RECENT_MEDIA to "Recently Added Carousel"
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardCustomizeSheet(
    hiddenSections: Set<String>,
    onToggleSection: (String) -> Unit,
    onResetAll: () -> Unit,
    onDismiss: () -> Unit
) {
    VaultModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("home_customize_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Customize Home", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                    Text("Choose which dashboard sections appear", style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                }
                TextButton(
                    onClick = { Haptics.tick(); onResetAll() },
                    colors = ButtonDefaults.textButtonColors(contentColor = VColor.AccentSolid),
                    modifier = Modifier.heightIn(min = Dimens.Touch).testTag("home_customize_reset")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset")
                }
            }
            DashboardSectionKeys.ALL.forEach { (key, label) ->
                val isVisible = key !in hiddenSections
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(12.dp))
                        .background(VColor.Surface2)
                        .clickable { Haptics.tick(); onToggleSection(key) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("home_section_toggle_$key"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = isVisible,
                        onCheckedChange = { Haptics.tick(); onToggleSection(key) },
                        colors = VaultThemeDefaults.switchColors()
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
