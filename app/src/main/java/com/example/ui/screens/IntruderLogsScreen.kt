package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.core.DiagLog
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.IntruderEventEntity
import com.example.ui.components.VaultScreenScaffold
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Intruder Logs Screen displaying recorded unauthorized access attempts with front-camera photos.
 */
@Composable
fun IntruderLogsScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val events by viewModel.allIntruderEvents.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy  hh:mm:ss a", Locale.getDefault()) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val db = remember { VaultDatabase.getInstance(context) }

    var selectedPhotoForEnlarge by remember { mutableStateOf<String?>(null) }
    var showSecurityTimeline by remember { mutableStateOf(false) }
    val securityAuditEvents by viewModel.securityAuditEvents.collectAsState()

    BackHandler {
        if (selectedPhotoForEnlarge != null) {
            selectedPhotoForEnlarge = null
        } else {
            onBack()
        }
    }

    VaultScreenScaffold(
        title = "Intruder Attempt Log",
        subtitle = if (events.isEmpty()) "No break-in attempts detected" else "${events.size} recorded event(s)",
        onBack = onBack,
        errorBanner = errorBanner,
        onRetryError = viewModel::retryLastError,
        onDismissError = viewModel::dismissError,
        topActions = {
            IconButton(
                onClick = { showSecurityTimeline = true },
                modifier = Modifier
                    .size(Dimens.Touch)
                    .testTag("intruder_security_timeline_button")
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = "Offline Security Timeline",
                    tint = VColor.AccentSolid
                )
            }
            if (events.isNotEmpty()) {
                IconButton(
                    onClick = { viewModel.deleteIntruderPhotos() },
                    modifier = Modifier
                        .size(Dimens.Touch)
                        .testTag("clear_intruder_logs_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Clear All Logs",
                        tint = VColor.Danger
                    )
                }
            }
        }
    ) {
        if (events.isEmpty()) {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(Dimens.screenEdgeExpanded),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(VColor.AccentSolid.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(modifier = Modifier.height(Dimens.space4))
                Text(
                    text = "No Intrusion Attempts",
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(Dimens.space2))
                Text(
                    text = "No unauthorized PIN entries or break-in attempts have been detected on this device.",
                    color = VColor.TextSecondary,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Dimens.EdgeMargin,
                    end = Dimens.EdgeMargin,
                    top = 12.dp,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.itemGapLarge)
            ) {
                item {
                    Text(
                        text = "${events.size} unauthorized attempt(s) recorded:",
                        color = VColor.Danger,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = Dimens.space1)
                    )
                }

                items(events, key = { it.id }) { event ->
                    IntruderEventCard(
                        event = event,
                        dateFormat = dateFormat,
                        onPhotoClick = { uri -> selectedPhotoForEnlarge = uri },
                        onDeleteClick = {
                            coroutineScope.launch {
                                try {
                                    withContext(Dispatchers.IO) {
                                        event.photoUri?.let { uriStr ->
                                            val f = File(Uri.parse(uriStr).path ?: "")
                                            if (f.exists() && !f.delete()) {
                                                DiagLog.w("Intruder", "Could not remove snapshot file")
                                            }
                                        }
                                        db.intruderEventDao().deleteEvent(event.id)
                                    }
                                } catch (e: Exception) {
                                    DiagLog.e("Intruder", "Failed deleting intruder entry", e)
                                    viewModel.reportError(
                                        title = "Could not delete intruder record",
                                        message = e.message ?: "Unable to delete log entry.",
                                        category = ErrorCategory.STORAGE
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    // Fullscreen photo enlargement dialog
    selectedPhotoForEnlarge?.let { photoUri ->
        Dialog(onDismissRequest = { selectedPhotoForEnlarge = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(Dimens.shapeDialog)
                    .background(Color.Black)
                    .border(Dimens.border1, VColor.Outline, Dimens.shapeDialog)
            ) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = "Intruder full photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                )

                IconButton(
                    onClick = { selectedPhotoForEnlarge = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(Dimens.space2)
                        .size(Dimens.Touch)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color.White
                    )
                }
            }
        }
    }

    if (showSecurityTimeline) {
        com.example.ui.screens.settings.SecurityTimelineSheet(
            events = securityAuditEvents,
            onClearTimeline = { viewModel.clearSecurityAuditTimeline() },
            onDismiss = { showSecurityTimeline = false }
        )
    }
}

@Composable
fun IntruderEventCard(
    event: IntruderEventEntity,
    dateFormat: SimpleDateFormat,
    onPhotoClick: (String) -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = Dimens.shapeCard,
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = androidx.compose.foundation.BorderStroke(Dimens.border1, VColor.Outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.cardPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (event.photoUri != null) {
                Box(
                    modifier = Modifier
                        .size(width = 60.dp, height = 76.dp)
                        .clip(Dimens.shapeThumbnail)
                        .background(VColor.Surface2)
                        .border(Dimens.border1, VColor.Outline, Dimens.shapeThumbnail)
                        .clickable { onPhotoClick(event.photoUri) }
                ) {
                    AsyncImage(
                        model = event.photoUri,
                        contentDescription = "Intruder photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(VColor.Danger.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = VColor.Danger,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(Dimens.space3))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Failed Attempt #${event.attemptNumber}",
                        color = VColor.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(Dimens.space2))
                    Box(
                        modifier = Modifier
                            .background(VColor.Surface2, Dimens.shapeChip)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = event.entryPoint,
                            color = VColor.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(Dimens.space1))
                Text(
                    text = dateFormat.format(Date(event.timestamp)),
                    color = VColor.TextSecondary,
                    fontSize = 12.sp
                )
                if (event.photoUri != null) {
                    Text(
                        text = "Front camera photo captured (Tap to enlarge)",
                        color = VColor.AccentSolid,
                        fontSize = 11.sp
                    )
                } else {
                    Text(
                        text = "No photo (Camera permission or threshold)",
                        color = VColor.TextTertiary,
                        fontSize = 11.sp
                    )
                }
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.size(Dimens.Touch)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete entry",
                    tint = VColor.TextTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
