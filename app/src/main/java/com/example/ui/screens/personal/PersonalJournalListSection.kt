package com.example.ui.screens.personal

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.VColor
import kotlinx.coroutines.launch

@Composable
internal fun JournalMoodFilterRow(
    moods: List<String>,
    selectedMood: String?,
    onSelectMood: (String?) -> Unit
) {
    if (moods.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 2.dp)
            .testTag("personal_journal_mood_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedMood == null,
            onClick = { onSelectMood(null) },
            label = { Text(stringResource(R.string.personal_hub_mood_all)) },
            modifier = Modifier.testTag("personal_mood_all")
        )
        moods.forEach { mood ->
            FilterChip(
                selected = selectedMood.equals(mood, ignoreCase = true),
                onClick = {
                    onSelectMood(if (selectedMood.equals(mood, ignoreCase = true)) null else mood)
                },
                label = { Text(mood) },
                modifier = Modifier.testTag("personal_mood_${mood.lowercase().replace(' ', '_')}")
            )
        }
    }
}

@Composable
internal fun JournalMonthHeader(
    monthLabel: String,
    count: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp, start = 2.dp, end = 2.dp)
            .semantics { heading() },
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = monthLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = VColor.AccentSolid
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = VColor.TextTertiary
        )
    }
}

internal tailrec fun android.content.Context.findPersonalFragmentActivity(): androidx.fragment.app.FragmentActivity? =
    when (this) {
        is androidx.fragment.app.FragmentActivity -> this
        is android.content.ContextWrapper -> baseContext.findPersonalFragmentActivity()
        else -> null
    }

internal fun exportPersonalHubPdfToVault(
    context: android.content.Context,
    scope: kotlinx.coroutines.CoroutineScope,
    viewModel: com.example.viewmodel.VaultViewModel,
    allRecords: List<com.example.data.model.PersonalRecordEntity>,
    isJournal: Boolean
) {
    val targetType = if (isJournal) {
        com.example.data.model.PersonalRecordType.JOURNAL
    } else {
        com.example.data.model.PersonalRecordType.CONTACT
    }
    if (allRecords.none { it.recordType == targetType.id }) {
        viewModel.messenger.show(context.getString(R.string.personal_hub_pdf_empty))
        return
    }
    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.US).format(java.util.Date())
        val fileName = if (isJournal) "journal_export_$stamp.pdf" else "contacts_export_$stamp.pdf"
        val title = context.getString(
            if (isJournal) R.string.personal_hub_export_pdf_journal else R.string.personal_hub_export_pdf_contacts
        )
        val bytes = runCatching {
            if (isJournal) com.example.data.personal.PersonalHubPdfExporter.exportJournalPdf(allRecords, title)
            else com.example.data.personal.PersonalHubPdfExporter.exportContactsPdf(allRecords, title)
        }.getOrNull()
        val savedId = if (bytes != null && bytes.isNotEmpty()) {
            runCatching {
                viewModel.repository.saveInternalVaultBytes(
                    fileName = fileName,
                    mimeType = "application/pdf",
                    bytes = bytes,
                    folderName = "Docs",
                    originDir = "Personal Hub",
                    tagsCsv = "personal,export,pdf"
                )
            }.getOrNull()
        } else null
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
            val msg = if (savedId != null) {
                context.getString(R.string.personal_hub_pdf_exported_fmt, fileName)
            } else {
                context.getString(R.string.personal_hub_pdf_export_failed)
            }
            viewModel.messenger.show(msg, isError = savedId == null)
        }
    }
}

