package com.example.ui.screens

import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.DiagLog
import com.example.core.SafeMode
import com.example.ui.theme.DarkCarbon
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextDim
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultEmerald
import com.example.ui.util.formatFileSize
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Diagnostics & System Logs Screen conforming to Spec 04 §X-02, §X-06 and Spec 06 §S7.
 * - In-memory scrubbed log buffer (no names, URIs, or PINs)
 * - Hardware, OS, app version and storage metrics
 * - PRAGMA integrity_check runner
 * - Database backup inspection and restoration
 * - Log file exporter via SAF CreateDocument
 * - Safe mode controller
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allMedia by viewModel.allMedia.collectAsState()

    var integrityResult by remember { mutableStateOf<String?>(null) }
    var isCheckingIntegrity by remember { mutableStateOf(false) }
    var backupToRestore by remember { mutableStateOf<File?>(null) }
    var isExporting by remember { mutableStateOf(false) }

    val dbFile = remember { context.getDatabasePath("sim_vault_database.db") }
    val backups = remember { viewModel.dbGuard.backups() }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isExporting = true
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(DiagLog.text().toByteArray(Charsets.UTF_8))
                        }
                    }
                }
                isExporting = false
                if (result.isSuccess) {
                    viewModel.messenger.show("Diagnostic log exported")
                } else {
                    viewModel.messenger.show("Couldn't save the log")
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Diagnostics",
                            color = TextWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "System health, integrity & scrubbed logs",
                            color = TextDim,
                            fontSize = 12.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("diagnostics_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextWhite
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            exportLauncher.launch("vault-diagnostics-${System.currentTimeMillis()}.txt")
                        },
                        modifier = Modifier.testTag("export_log_top_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileDownload,
                            contentDescription = "Export Log",
                            tint = VaultEmerald
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkCarbon)
            )
        },
        containerColor = DarkCarbon
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Safe Mode Warning / Banner (if active)
            if (SafeMode.active) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = VColor.Warning.copy(alpha = 0.15f)),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = androidx.compose.ui.graphics.SolidColor(VColor.Warning)
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = VColor.Warning)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Safe Mode is Active",
                                    color = TextWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Background scanning, heavy thumbnail jobs, and player extras are temporarily paused to prevent crash loops.",
                                color = TextMuted,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.exitSafeMode() },
                                colors = ButtonDefaults.buttonColors(containerColor = VColor.Warning),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Exit Safe Mode", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // System & App Metrics
            item {
                Text(
                    text = "SYSTEM & VAULT STATUS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDim,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(SurfaceBorder)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        MetricRow("Application", "Private Vault 1.0 (${BuildConfig.VERSION_CODE})")
                        MetricRow("Android OS", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                        MetricRow("Device", "${Build.MANUFACTURER} ${Build.MODEL}")
                        MetricRow("Safe Mode", if (SafeMode.active) "Active (Restricted)" else "Normal")
                        MetricRow("Indexed Media", "${allMedia.size} items")
                        MetricRow("Database File", formatFileSize(if (dbFile.exists()) dbFile.length() else 0L))
                        MetricRow("Usable Storage", formatFileSize(context.filesDir.usableSpace))
                    }
                }
            }

            // Database Integrity & Maintenance
            item {
                Text(
                    text = "DATABASE INTEGRITY & REPAIR",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDim,
                    letterSpacing = 1.sp
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(SurfaceBorder)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SQLite Integrity Check",
                                    color = TextWhite,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Runs PRAGMA integrity_check to audit table coherence",
                                    color = TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        isCheckingIntegrity = true
                                        val ok = withContext(Dispatchers.IO) {
                                            viewModel.checkDbIntegrity()
                                        }
                                        isCheckingIntegrity = false
                                        integrityResult = if (ok) "Database is OK" else "Database needs repair"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SurfaceBorder),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("check_db_integrity_button")
                            ) {
                                if (isCheckingIntegrity) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = TextWhite,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Run Audit", color = TextWhite, fontSize = 12.sp)
                                }
                            }
                        }

                        integrityResult?.let { result ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val isOk = result.endsWith("OK")
                                Icon(
                                    imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (isOk) VaultEmerald else DangerRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = result,
                                    color = if (isOk) VaultEmerald else DangerRed,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Database Backups",
                            color = TextWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Rolling automated snapshots created prior to database schema migrations",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (backups.isEmpty()) {
                            Text(
                                text = "No local rolling backups available yet.",
                                color = TextDim,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            backups.forEach { file ->
                                val dateMillis = file.name.substringBefore('.').toLongOrNull() ?: file.lastModified()
                                val formattedDate = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date(dateMillis))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(formattedDate, color = TextWhite, fontSize = 13.sp)
                                        Text(formatFileSize(file.length()), color = TextDim, fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { backupToRestore = file },
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Restore", color = VaultEmerald, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // In-Memory Ring Buffer Log (Spec 04 §X-02, Spec 06 §S7)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DIAGNOSTIC LOG (SCRUBBED)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDim,
                        letterSpacing = 1.sp
                    )
                    TextButton(
                        onClick = {
                            exportLauncher.launch("vault-log.txt")
                        }
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, tint = VaultEmerald, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export Log", color = VaultEmerald, fontSize = 12.sp)
                    }
                }
            }

            item {
                val lines = remember { DiagLog.snapshot().takeLast(120).reversed() }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(SurfaceBorder)
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Ring buffer contains up to 500 recent events. All URIs, absolute paths, and secrets are stripped.",
                            color = TextDim,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        if (lines.isEmpty()) {
                            Text(
                                text = "Log buffer is currently empty.",
                                color = TextMuted,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            lines.forEach { line ->
                                Text(
                                    text = line,
                                    color = TextMuted,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 16.sp,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Restore Backup Confirmation Dialog
    backupToRestore?.let { file ->
        AlertDialog(
            onDismissRequest = { backupToRestore = null },
            title = {
                Text(
                    text = "Restore Database Backup?",
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Library data returns to the selected snapshot. Current library pointers and tags will be replaced. The app will restart immediately.",
                    color = TextMuted,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = file
                        backupToRestore = null
                        val success = viewModel.restoreDbBackup(target)
                        if (success) {
                            context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launchIntent ->
                                context.startActivity(Intent.makeRestartActivityTask(launchIntent.component))
                                Runtime.getRuntime().exit(0)
                            }
                        } else {
                            viewModel.messenger.show("Couldn't restore backup")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Restore & Restart", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { backupToRestore = null }) {
                    Text("Cancel", color = TextWhite)
                }
            },
            containerColor = SurfaceCard
        )
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextMuted, fontSize = 13.sp)
        Text(text = value, color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
