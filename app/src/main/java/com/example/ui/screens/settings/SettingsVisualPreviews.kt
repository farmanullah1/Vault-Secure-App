package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.security.AudioStageStyle
import com.example.security.HomeHeroStyle
import com.example.security.NavBadgeStyle
import com.example.security.NotePaperStyle
import com.example.security.TabAppearanceConfig
import com.example.security.VaultCustomizationDefaults
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics

data class DisguiseSkinSwatch<T>(
    val value: T,
    val labelRes: Int,
    val surfaceColor: Color,
    val accentColor: Color,
    val inkColor: Color
)

@Composable
fun LiveBottomBarPreview(
    tabs: TabAppearanceConfig,
    visibleTabKeys: List<String> = VaultCustomizationDefaults.DEFAULT_BOTTOM_TABS
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.w3_nav_live_preview),
            style = MaterialTheme.typography.labelMedium,
            color = VColor.TextSecondary
        )
        Surface(
            color = VColor.Surface2,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, VColor.Outline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("w3_live_nav_preview")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                visibleTabKeys.forEachIndexed { idx, key ->
                    val isActive = idx == 0
                    val defaultLabel = when (key) {
                        "PHOTOS" -> stringResource(R.string.nav_gallery)
                        "FILES" -> stringResource(R.string.nav_files)
                        "ALBUMS" -> stringResource(R.string.nav_albums)
                        "SETTINGS" -> stringResource(R.string.nav_settings)
                        else -> stringResource(R.string.nav_home)
                    }
                    val label = tabs.customLabels[key] ?: defaultLabel
                    val icon = resolveCustomTabIcon(key, tabs.customIcons[key])
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(width = 40.dp, height = 24.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isActive) VColor.AccentSolid.copy(alpha = 0.2f) else Color.Transparent)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (isActive) VColor.AccentSolid else VColor.TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (key == "PHOTOS" && tabs.navBadgeStyle != NavBadgeStyle.NONE) {
                                when (tabs.navBadgeStyle) {
                                    NavBadgeStyle.DOT -> {
                                        Box(
                                            modifier = Modifier
                                                .offset(x = (-6).dp, y = 1.dp)
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(VColor.AccentSolid)
                                        )
                                    }
                                    NavBadgeStyle.COUNT -> {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .offset(x = (-2).dp, y = (-2).dp)
                                                .height(14.dp)
                                                .clip(CircleShape)
                                                .background(VColor.AccentSolid)
                                                .padding(horizontal = 4.dp)
                                        ) {
                                            Text(
                                                text = "12",
                                                color = onAccentSolid(),
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    NavBadgeStyle.NONE -> Unit
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            color = if (isActive) VColor.TextPrimary else VColor.TextTertiary,
                            fontSize = 10.sp,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeHeroVisualSelector(
    selected: HomeHeroStyle,
    onSelect: (HomeHeroStyle) -> Unit
) {
    val options = listOf(
        HomeHeroStyle.FULL to R.string.w2_hero_full,
        HomeHeroStyle.COMPACT_STRIP to R.string.w2_hero_compact,
        HomeHeroStyle.MINIMAL_GREETING to R.string.w2_hero_minimal
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (style, labelRes) ->
            val isSelected = selected == style
            PreviewOptionCard(
                label = stringResource(labelRes),
                isSelected = isSelected,
                onClick = { Haptics.tick(); onSelect(style) },
                testTag = "w3_hero_preview_${style.name.lowercase()}",
                modifier = Modifier.weight(1f)
            ) {
                when (style) {
                    HomeHeroStyle.FULL -> {
                        Box(Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(4.dp)).background(VColor.AccentSolid.copy(alpha = 0.35f)))
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(2.dp)).background(VColor.Surface3))
                            Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(2.dp)).background(VColor.Surface3))
                        }
                    }
                    HomeHeroStyle.COMPACT_STRIP -> {
                        Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(VColor.AccentSolid.copy(alpha = 0.35f)))
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(Modifier.weight(1f).height(16.dp).clip(RoundedCornerShape(3.dp)).background(VColor.Surface3))
                            Box(Modifier.weight(1f).height(16.dp).clip(RoundedCornerShape(3.dp)).background(VColor.Surface3))
                        }
                    }
                    HomeHeroStyle.MINIMAL_GREETING -> {
                        Box(Modifier.fillMaxWidth(0.75f).height(7.dp).clip(RoundedCornerShape(3.dp)).background(VColor.AccentSolid.copy(alpha = 0.45f)))
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.fillMaxWidth(0.45f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(VColor.TextTertiary.copy(alpha = 0.5f)))
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun NotePaperVisualSelector(
    selected: NotePaperStyle,
    onSelect: (NotePaperStyle) -> Unit
) {
    val options = listOf(
        NotePaperStyle.PLAIN to R.string.w2_paper_plain,
        NotePaperStyle.LINED to R.string.w2_paper_lined,
        NotePaperStyle.SEPIA to R.string.w2_paper_sepia,
        NotePaperStyle.DARK_CARBON to R.string.w2_paper_carbon
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { (paper, labelRes) ->
            val isSelected = selected == paper
            val bg = when (paper) {
                NotePaperStyle.SEPIA -> Color(0xFFF3E7D3)
                NotePaperStyle.DARK_CARBON -> Color(0xFF14181F)
                else -> VColor.Surface3
            }
            val lineColor = when (paper) {
                NotePaperStyle.SEPIA -> Color(0xFF9C7A54).copy(alpha = 0.4f)
                NotePaperStyle.DARK_CARBON -> Color.White.copy(alpha = 0.25f)
                else -> VColor.TextSecondary.copy(alpha = 0.35f)
            }
            PreviewOptionCard(
                label = stringResource(labelRes),
                isSelected = isSelected,
                onClick = { Haptics.tick(); onSelect(paper) },
                testTag = "w3_paper_preview_${paper.name.lowercase()}",
                modifier = Modifier.weight(1f)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(bg)
                ) {
                    if (paper == NotePaperStyle.LINED) {
                        for (i in 1..3) {
                            val y = size.height * (i / 4f)
                            drawLine(
                                color = lineColor,
                                start = Offset(4f, y),
                                end = Offset(size.width - 4f, y),
                                strokeWidth = 1.5f
                            )
                        }
                    } else {
                        drawLine(
                            color = lineColor,
                            start = Offset(6f, size.height * 0.35f),
                            end = Offset(size.width * 0.7f, size.height * 0.35f),
                            strokeWidth = 2.5f
                        )
                        drawLine(
                            color = lineColor,
                            start = Offset(6f, size.height * 0.65f),
                            end = Offset(size.width * 0.5f, size.height * 0.65f),
                            strokeWidth = 2f
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AudioStageVisualSelector(
    selected: AudioStageStyle,
    onSelect: (AudioStageStyle) -> Unit
) {
    val options = listOf(
        AudioStageStyle.VINYL_DISC to R.string.w2_audio_vinyl,
        AudioStageStyle.CLEAN_CARD to R.string.w2_audio_card,
        AudioStageStyle.MINIMAL_BAR to R.string.w2_audio_minimal
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (stage, labelRes) ->
            val isSelected = selected == stage
            val accent = VColor.AccentSolid
            val neutral = VColor.TextTertiary
            PreviewOptionCard(
                label = stringResource(labelRes),
                isSelected = isSelected,
                onClick = { Haptics.tick(); onSelect(stage) },
                testTag = "w3_audio_preview_${stage.name.lowercase()}",
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                ) {
                    when (stage) {
                        AudioStageStyle.VINYL_DISC -> {
                            Canvas(modifier = Modifier.size(26.dp)) {
                                drawCircle(color = accent.copy(alpha = 0.25f))
                                drawCircle(color = accent, style = Stroke(width = 2.5f))
                                drawCircle(color = accent, radius = size.minDimension * 0.22f)
                            }
                        }
                        AudioStageStyle.CLEAN_CARD -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(Modifier.size(20.dp).clip(RoundedCornerShape(4.dp)).background(accent.copy(alpha = 0.45f)))
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Box(Modifier.width(24.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(neutral))
                                    Box(Modifier.width(16.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(accent))
                                }
                            }
                        }
                        AudioStageStyle.MINIMAL_BAR -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(VColor.Surface3)
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth(0.55f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(accent)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun <T> DisguiseSkinSwatchRow(
    items: List<DisguiseSkinSwatch<T>>,
    selected: T,
    testTagPrefix: String,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { swatch ->
            val isSelected = selected == swatch.value
            PreviewOptionCard(
                label = stringResource(swatch.labelRes),
                isSelected = isSelected,
                onClick = { Haptics.tick(); onSelect(swatch.value) },
                testTag = "${testTagPrefix}_${swatch.value.toString().lowercase()}",
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(swatch.surfaceColor)
                        .padding(horizontal = 5.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(
                                Modifier
                                    .width(18.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(swatch.inkColor.copy(alpha = 0.8f))
                            )
                            Box(
                                Modifier
                                    .width(12.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(swatch.inkColor.copy(alpha = 0.4f))
                            )
                        }
                        Box(
                            Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(swatch.accentColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewOptionCard(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    previewContent: @Composable () -> Unit
) {
    Surface(
        color = if (isSelected) VColor.AccentSolid.copy(alpha = 0.14f) else VColor.Surface2,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) VColor.AccentSolid else VColor.Outline
        ),
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(12.dp))
            .semantics { selected = isSelected }
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                previewContent()
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) VColor.TextPrimary else VColor.TextSecondary,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
