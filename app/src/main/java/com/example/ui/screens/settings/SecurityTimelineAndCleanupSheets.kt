package com.example.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AuditCategory
import com.example.data.model.AuditSeverity
import com.example.data.model.SecurityAuditEventEntity
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityTimelineSheet(
    events: List<SecurityAuditEventEntity>,
    onClearTimeline: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()) }
    val context = LocalContext.current
    val messenger = LocalTransientMessenger.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    val filtered = remember(events, selectedCategory) {
        if (selectedCategory == null) events else events.filter { it.category == selectedCategory }
    }

    val exportTimelineLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val content = buildString {
                            appendLine("SimVault Offline Security Audit Timeline")
                            appendLine("Exported: ${dateFormat.format(Date())}")
                            appendLine("Total events: ${filtered.size}")
                            appendLine("----------------------------------------")
                            filtered.forEach { ev ->
                                appendLine("[${dateFormat.format(Date(ev.timestamp))}] [${ev.severity}] [${ev.category}] ${ev.title}")
                                if (ev.detail.isNotBlank()) appendLine("  Detail: ${ev.detail}")
                            }
                        }
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        } ?: error("Output stream unavailable")
                    }.isSuccess
                }
                if (ok) messenger.show("Exported ${filtered.size} audit event(s)")
                else messenger.show("Failed exporting security timeline", isError = true)
            }
        }
    }

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp, max = 640.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("security_timeline_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Offline Security Timeline",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = "Unlocks, failed PINs, backups, EXIF scrubs & panic locks",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
                if (filtered.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            Haptics.tap()
                            exportTimelineLauncher.launch("vault-security-timeline-${System.currentTimeMillis()}.txt")
                        },
                        modifier = Modifier
                            .size(Dimens.Touch)
                            .testTag("export_security_timeline_button")
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = "Export Timeline", tint = VColor.AccentSolid)
                    }
                }
                if (events.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier
                            .size(Dimens.Touch)
                            .testTag("clear_security_timeline_button")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Timeline", tint = VColor.Danger)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(Dimens.Touch)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = VColor.TextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = {
                        Haptics.tick()
                        selectedCategory = null
                    },
                    label = { Text("All (${events.size})", fontSize = 12.sp) },
                    colors = VaultThemeDefaults.filterChipColors(
                        containerColor = VColor.Surface2,
                        selectedContainerColor = VColor.AccentSolid,
                        labelColor = VColor.TextSecondary,
                        selectedLabelColor = Color.White
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedCategory == null,
                        borderColor = VColor.Outline,
                        selectedBorderColor = VColor.AccentSolid
                    )
                )
                AuditCategory.entries.forEach { cat ->
                    val selected = selectedCategory == cat.id
                    FilterChip(
                        selected = selected,
                        onClick = {
                            Haptics.tick()
                            selectedCategory = cat.id
                        },
                        label = { Text(cat.label, fontSize = 12.sp) },
                        colors = VaultThemeDefaults.filterChipColors(
                            containerColor = VColor.Surface2,
                            selectedContainerColor = VColor.AccentSolid,
                            labelColor = VColor.TextSecondary,
                            selectedLabelColor = Color.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = VColor.Outline,
                            selectedBorderColor = VColor.AccentSolid
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No security audit events recorded yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VColor.TextSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filtered, key = { it.id }) { ev ->
                        val (badgeColor, badgeIcon) = when (ev.severity) {
                            AuditSeverity.CRITICAL.id -> VColor.Danger to Icons.Default.Warning
                            AuditSeverity.WARNING.id -> VColor.Warning to Icons.Default.Lock
                            else -> VColor.AccentSolid to Icons.Default.Info
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
                            border = BorderStroke(1.dp, VColor.Outline.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = badgeColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(badgeIcon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ev.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = VColor.TextPrimary
                                    )
                                    if (ev.detail.isNotBlank()) {
                                        Text(
                                            text = ev.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = VColor.TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${ev.category} • ${dateFormat.format(Date(ev.timestamp))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = LocalMonoFontFamily.current,
                                        color = VColor.TextTertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = VColor.Surface1,
            title = { Text("Clear Security Timeline?", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("This deletes the offline event audit trail on this device.", color = VColor.TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearTimeline()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("Clear", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                    Text("Cancel", color = VColor.TextSecondary)
                }
            }
        )
    }
}
