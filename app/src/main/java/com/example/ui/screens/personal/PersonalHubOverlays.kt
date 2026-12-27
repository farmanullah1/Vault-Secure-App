package com.example.ui.screens.personal

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordExpirySummary
import com.example.data.model.PersonalRecordType
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.viewmodel.CameraCaptureMode
import com.example.viewmodel.PersonalRecordsDelegate
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

@Composable
internal fun PersonalHubFilterStrip(
    selectedFilter: PersonalRecordType?,
    onSelectFilter: (PersonalRecordType?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedFilter == null,
            onClick = { onSelectFilter(null) },
            label = { Text(stringResource(R.string.personal_hub_filter_all)) },
            modifier = Modifier.testTag("personal_filter_all")
        )
        FilterChip(
            selected = selectedFilter == PersonalRecordType.JOURNAL,
            onClick = { onSelectFilter(PersonalRecordType.JOURNAL) },
            label = { Text(stringResource(R.string.personal_hub_filter_journal)) },
            modifier = Modifier.testTag("personal_filter_journal")
        )
        FilterChip(
            selected = selectedFilter == PersonalRecordType.ID_CARD,
            onClick = { onSelectFilter(PersonalRecordType.ID_CARD) },
            label = { Text(stringResource(R.string.personal_hub_filter_id_cards)) },
            modifier = Modifier.testTag("personal_filter_id_cards")
        )
        FilterChip(
            selected = selectedFilter == PersonalRecordType.CONTACT,
            onClick = { onSelectFilter(PersonalRecordType.CONTACT) },
            label = { Text(stringResource(R.string.personal_hub_filter_contacts)) },
            modifier = Modifier.testTag("personal_filter_contacts")
        )
    }
}

@Composable
internal fun PersonalHubExpiryBanner(expirySummary: PersonalRecordExpirySummary) {
    val accent = if (expirySummary.expiredCount > 0) VColor.Danger else VColor.Warning
    GlassPanel(
        radius = Dimens.RadiusChip,
        glowTint = accent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("personal_hub_expiry_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.WarningAmber,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(
                    R.string.personal_hub_expiry_banner_fmt,
                    expirySummary.expiredCount,
                    expirySummary.expiringSoonCount
                ),
                style = MaterialTheme.typography.labelMedium,
                color = VColor.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
internal fun PersonalHubDialogsHost(
    viewModel: VaultViewModel,
    delegate: PersonalRecordsDelegate,
    availableMedia: List<VaultMediaItem>,
    editorType: PersonalRecordType?,
    editingRecord: PersonalRecordEntity?,
    showReauthDialog: Boolean,
    pendingDelete: PersonalRecordEntity?,
    pendingDialPhone: String?,
    onDismissEditor: () -> Unit,
    onIdUnlocked: () -> Unit,
    onDismissReauth: () -> Unit,
    onDismissDelete: () -> Unit,
    onDismissDial: () -> Unit
) {
    val context = LocalContext.current

    editorType?.let { type ->
        PersonalRecordEditorDialog(
            editingType = type,
            existing = editingRecord,
            availableMedia = availableMedia,
            onCapturePhoto = {
                onDismissEditor()
                viewModel.navigateTo(Screen.PrivateCamera(CameraCaptureMode.PHOTO))
            },
            onScanPdf = {
                onDismissEditor()
                viewModel.navigateTo(Screen.PrivateCamera(CameraCaptureMode.SCAN_PDF))
            },
            onDismiss = onDismissEditor,
            onSave = { id, rType, title, subtitle, tagsCsv, expiryDay, linkedMediaId, pinned, payload ->
                delegate.saveRecord(
                    id = id,
                    recordType = rType,
                    title = title,
                    subtitleOrHint = subtitle,
                    tagsCsv = tagsCsv,
                    expiryEpochDay = expiryDay,
                    linkedMediaId = linkedMediaId,
                    isPinned = pinned,
                    payload = payload
                ) {
                    onDismissEditor()
                }
            }
        )
    }

    if (showReauthDialog) {
        SensitiveReauthDialog(
            activity = context.findPersonalFragmentActivity(),
            securityManager = viewModel.securityManager,
            onVerified = onIdUnlocked,
            onDismiss = onDismissReauth
        )
    }

    pendingDelete?.let { target ->
        PersonalHubDeleteDialog(
            onConfirm = {
                delegate.deleteRecord(target)
                onDismissDelete()
            },
            onDismiss = onDismissDelete
        )
    }

    pendingDialPhone?.let { phone ->
        PersonalHubDialDialog(
            onConfirm = {
                onDismissDial()
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                }
            },
            onDismiss = onDismissDial
        )
    }
}
