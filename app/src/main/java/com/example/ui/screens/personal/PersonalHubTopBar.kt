package com.example.ui.screens.personal

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics

@Composable
internal fun PersonalHubTopBar(
    showSearch: Boolean,
    onBack: () -> Unit,
    onToggleSearch: () -> Unit,
    onOpenSecurityAudit: () -> Unit,
    onImportVCard: () -> Unit,
    onExportVCard: () -> Unit,
    onExportJournalPdf: () -> Unit,
    onExportContactsPdf: () -> Unit
) {
    var showOverflow by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { Haptics.tick(); onBack() },
            modifier = Modifier.testTag("personal_hub_back")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.personal_hub_back),
                tint = VColor.TextPrimary
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.personal_hub_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = VColor.TextPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = stringResource(R.string.personal_hub_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = VColor.TextSecondary
            )
        }
        IconButton(
            onClick = { Haptics.tick(); onOpenSecurityAudit() },
            modifier = Modifier.testTag("personal_hub_security_audit_btn")
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = stringResource(R.string.security_audit_title),
                tint = VColor.AccentSolid
            )
        }
        IconButton(
            onClick = { Haptics.tick(); onToggleSearch() },
            modifier = Modifier.testTag("personal_hub_search_toggle")
        ) {
            Icon(
                imageVector = if (showSearch) Icons.Default.Close else Icons.Default.Search,
                contentDescription = stringResource(R.string.personal_hub_search_hint),
                tint = VColor.TextPrimary
            )
        }
        IconButton(
            onClick = { Haptics.tick(); showOverflow = true },
            modifier = Modifier.testTag("personal_hub_overflow_btn")
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.personal_hub_import_vcard),
                tint = VColor.TextPrimary
            )
        }
        DropdownMenu(
            expanded = showOverflow,
            onDismissRequest = { showOverflow = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.personal_hub_import_vcard)) },
                leadingIcon = { Icon(Icons.Default.Upload, contentDescription = null) },
                onClick = {
                    showOverflow = false
                    onImportVCard()
                },
                modifier = Modifier.testTag("personal_hub_import_vcard_item")
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.personal_hub_export_vcard)) },
                leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                onClick = {
                    showOverflow = false
                    onExportVCard()
                },
                modifier = Modifier.testTag("personal_hub_export_vcard_item")
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.personal_hub_export_pdf_journal)) },
                leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                onClick = {
                    showOverflow = false
                    onExportJournalPdf()
                },
                modifier = Modifier.testTag("personal_hub_export_journal_pdf_item")
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.personal_hub_export_pdf_contacts)) },
                leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                onClick = {
                    showOverflow = false
                    onExportContactsPdf()
                },
                modifier = Modifier.testTag("personal_hub_export_contacts_pdf_item")
            )
        }
    }
}
