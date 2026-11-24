package com.example.ui.screens.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.VaultMediaItem
import com.example.security.PinSecurityManager
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.pressable
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.Haptics
import com.example.ui.util.formatDuration
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

@Composable
fun VaultStorageHeroCard(
    totalCount: Int,
    photoCount: Int,
    videoCount: Int,
    audioCount: Int,
    docCount: Int,
    usedSpace: Long,
    totalSpace: Long,
    usedRatio: Float,
    onOpenDuplicates: () -> Unit
) {
    GlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .border(Dimens.Border, VColor.Accent, RoundedCornerShape(Dimens.RadiusCard)),
        radius = Dimens.RadiusCard
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { usedRatio },
                    modifier = Modifier.size(64.dp),
                    color = VColor.AccentSolid,
                    trackColor = VColor.Surface3,
                    strokeWidth = 6.dp
                )
                Icon(
                    imageVector = Icons.Default.Storage,
                    contentDescription = null,
                    tint = VColor.AccentB,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                val mono = LocalMonoFontFamily.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Vault Storage",
                        color = VColor.TextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(VColor.Success.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "$totalCount TOTAL",
                            fontFamily = mono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = VColor.Success
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${formatFileSize(usedSpace)} used of ${formatFileSize(totalSpace)}",
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = mono,
                        fontFeatureSettings = "tnum"
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "$photoCount photos · $videoCount videos · $audioCount audio · $docCount docs",
                    color = VColor.AccentSolid,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = mono,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(8.dp))
                        .background(VColor.Surface2)
                        .clickable { onOpenDuplicates() }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = VColor.AccentB,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Find & Remove Duplicates",
                        color = VColor.AccentB,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = VColor.TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ContinueWatchingCarousel(
    continueVideos: List<VaultMediaItem>,
    playbackMemory: Map<Long, PlaybackMemoryEntity>,
    thumbnailGenerator: ThumbnailGenerator,
    onOpenMedia: (VaultMediaItem) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Continue Watching",
                color = VColor.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${continueVideos.size} items",
                color = VColor.TextSecondary,
                style = MaterialTheme.typography.labelSmall
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(continueVideos, key = { it.id }) { videoItem ->
                val mem = playbackMemory[videoItem.id]
                val pos = mem?.positionMs ?: 0L
                val dur = if ((mem?.durationMs ?: 0L) > 0) mem!!.durationMs else videoItem.durationMs
                val progressFrac = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f

                Box(
                    modifier = Modifier
                        .width(160.dp)
                        .clip(RoundedCornerShape(Dimens.RadiusCard))
                        .background(VColor.Surface1)
                        .border(Dimens.Border, VColor.Outline, RoundedCornerShape(Dimens.RadiusCard))
                        .pressable(onClick = {
                            Haptics.tick()
                            onOpenMedia(videoItem)
                        })
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(topStart = Dimens.RadiusCard, topEnd = Dimens.RadiusCard))
                                .background(VColor.Surface2)
                        ) {
                            ThumbnailImage(
                                item = videoItem,
                                thumbnailGenerator = thumbnailGenerator,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progressFrac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .height(3.dp),
                                color = VColor.AccentB,
                                trackColor = Color.Black.copy(alpha = 0.5f)
                            )
                        }

                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = videoItem.fileName,
                                color = VColor.TextPrimary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = VColor.AccentB,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Resume ${formatDuration(pos)}",
                                    color = VColor.AccentSolid,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = LocalMonoFontFamily.current,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecentlyAddedCarousel(
    recentItems: List<VaultMediaItem>,
    thumbnailGenerator: ThumbnailGenerator,
    onOpenMedia: (VaultMediaItem) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Recently Added",
            color = VColor.TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(recentItems, key = { "recent_${it.id}" }) { item ->
                Box(
                    modifier = Modifier
                        .width(114.dp)
                        .clip(RoundedCornerShape(Dimens.RadiusCard))
                        .background(VColor.Surface1)
                        .border(Dimens.Border, VColor.Outline, RoundedCornerShape(Dimens.RadiusCard))
                        .pressable(onClick = {
                            Haptics.tick()
                            onOpenMedia(item)
                        })
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .clip(RoundedCornerShape(topStart = Dimens.RadiusCard, topEnd = Dimens.RadiusCard))
                                .background(VColor.Surface2)
                        ) {
                            ThumbnailImage(
                                item = item,
                                thumbnailGenerator = thumbnailGenerator,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = item.fileName,
                                color = VColor.TextPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatFileSize(item.fileSizeBytes)} • ${formatRelativeTime(item.dateAdded)}",
                                color = VColor.TextSecondary,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = LocalMonoFontFamily.current,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryCard(
    title: String,
    count: Int,
    icon: ImageVector,
    tintColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = modifier.pressable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(tintColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tintColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = VColor.TextPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "$count items",
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = LocalMonoFontFamily.current,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}

private data class ChecklistStep(
    val id: Int,
    val title: String,
    val description: String,
    val isCompleted: Boolean,
    val onClick: () -> Unit
)

@Composable
fun FirstRunChecklistCard(
    viewModel: VaultViewModel,
    allMedia: List<VaultMediaItem>,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sec = viewModel.securityManager
    var isDismissed by remember { mutableStateOf(sec.isChecklistDismissed) }

    val isPinSet = sec.isPinSetup
    val isBiometricEnabled = sec.isBiometricEnabled
    val isFolderPicked = !sec.vaultFolderUri.isNullOrBlank()
    val isFirstScanDone = allMedia.isNotEmpty()
    val isResumeConfigured = sec.isShowResumeBannerEnabled || sec.isAutoResumeAfterUnlockEnabled

    val steps = listOf(
        ChecklistStep(1, "Set Access PIN", "Protect your safe with a master unlock code", isPinSet) {
            viewModel.navigateTo(Screen.PinEntry)
        },
        ChecklistStep(2, "Enable Fingerprint Unlock", "Unlock quickly with fingerprint or face scan", isBiometricEnabled) {
            viewModel.selectTab(VaultTab.SETTINGS)
        },
        ChecklistStep(3, "Pick Vault Folder", "Choose where your private media stays hidden", isFolderPicked, onImportClick),
        ChecklistStep(4, "Import Your First Files", "Securely store photos, videos, audio, or notes", isFirstScanDone) {
            if (isFolderPicked) viewModel.syncFolder() else onImportClick()
        },
        ChecklistStep(5, "Headphone & Resume Guard", "Auto-pause when unplugged and resume neatly", isResumeConfigured) {
            viewModel.selectTab(VaultTab.SETTINGS)
        }
    )

    val completedCount = steps.count { it.isCompleted }
    if (isDismissed || completedCount == steps.size) return

    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = modifier
            .fillMaxWidth()
            .border(Dimens.Border, VColor.AccentA.copy(alpha = 0.4f), RoundedCornerShape(Dimens.RadiusCard))
            .testTag("first_run_checklist_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Setup Checklist",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = "$completedCount of 5 steps completed",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
                TextButton(
                    onClick = {
                        sec.isChecklistDismissed = true
                        isDismissed = true
                    },
                    modifier = Modifier.testTag("dismiss_checklist_button")
                ) {
                    Text("Dismiss", color = VColor.TextTertiary, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { completedCount / 5f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = VColor.AccentA,
                trackColor = VColor.Surface2
            )

            Spacer(modifier = Modifier.height(14.dp))

            steps.forEach { step ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Dimens.RadiusButton))
                        .clickable(enabled = !step.isCompleted, onClick = step.onClick)
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag("checklist_step_${step.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step.isCompleted) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Completed",
                            tint = VColor.AccentA,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .border(2.dp, VColor.TextTertiary, CircleShape)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (step.isCompleted) VColor.TextSecondary else VColor.TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = step.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!step.isCompleted) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = VColor.TextTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeGreetingBanner(
    greeting: String,
    statusLabel: String,
    autoLockSeconds: Int,
    onCycleAutoLock: () -> Unit,
    onGlobalSearchClick: () -> Unit
) {
    val timerLabel = when (autoLockSeconds) {
        PinSecurityManager.AUTO_LOCK_IMMEDIATE -> "Lock: Now"
        PinSecurityManager.AUTO_LOCK_ON_APP_CLOSE -> "Lock: Exit"
        in 1..59 -> "Lock: ${autoLockSeconds}s"
        else -> "Lock: ${autoLockSeconds / 60}m"
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = greeting.ifBlank { "Private Safe" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("home_greeting_title")
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.AccentB
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .clip(RoundedCornerShape(999.dp))
                    .background(VColor.Surface2)
                    .border(Dimens.Border, VColor.Outline, RoundedCornerShape(999.dp))
                    .pressable(onClick = { Haptics.tick(); onCycleAutoLock() })
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("home_lock_timer_pill")
            ) {
                Text(
                    text = timerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = VColor.AccentSolid
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(VColor.Surface1)
                .border(Dimens.Border, VColor.Outline, RoundedCornerShape(14.dp))
                .pressable(onClick = {
                    Haptics.tick()
                    onGlobalSearchClick()
                })
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("home_global_search_trigger"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = VColor.TextSecondary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Search files, notes, tags & Secret Wallet...",
                style = MaterialTheme.typography.bodyMedium,
                color = VColor.TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun QuickPrivacyToolsGrid(
    walletCount: Int,
    isDecoy: Boolean,
    onOpenWallet: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenBrowser: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Privacy Suite Tools",
            color = VColor.TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrivacyToolMiniCard(
                title = "Secret Wallet",
                subtitle = if (isDecoy) "0 items" else "$walletCount sealed",
                icon = Icons.Default.Key,
                tint = VColor.AccentB,
                onClick = { Haptics.tick(); onOpenWallet() },
                modifier = Modifier.weight(1f).testTag("tool_secret_wallet")
            )
            PrivacyToolMiniCard(
                title = "Camera & Scan",
                subtitle = "Photo / PDF",
                icon = Icons.Default.CameraAlt,
                tint = VColor.Photos,
                onClick = { Haptics.tick(); onOpenCamera() },
                modifier = Modifier.weight(1f).testTag("tool_private_camera")
            )
            PrivacyToolMiniCard(
                title = "Private Web",
                subtitle = "Incognito",
                icon = Icons.Default.Public,
                tint = VColor.Audio,
                onClick = { Haptics.tick(); onOpenBrowser() },
                modifier = Modifier.weight(1f).testTag("tool_private_browser")
            )
        }
    }
}

@Composable
fun PrivacyToolMiniCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = modifier.pressable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = VColor.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = VColor.TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun FeatureCoachCard(
    title: String,
    description: String,
    onDismiss: () -> Unit
) {
    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(Dimens.Border, VColor.AccentB.copy(alpha = 0.45f), RoundedCornerShape(Dimens.RadiusCard))
            .testTag("feature_coach_card")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.TipsAndUpdates,
                contentDescription = null,
                tint = VColor.AccentB,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
            }
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("coach_tip_dismiss")) {
                Text("Got it", color = VColor.AccentB)
            }
        }
    }
}
