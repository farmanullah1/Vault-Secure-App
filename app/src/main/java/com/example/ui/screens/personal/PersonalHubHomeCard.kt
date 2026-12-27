package com.example.ui.screens.personal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PersonalRecordExpirySummary
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics

@Composable
fun PersonalHubHomeCard(
    journalCount: Int,
    idCardCount: Int,
    contactCount: Int,
    expirySummary: PersonalRecordExpirySummary,
    onClick: () -> Unit,
    onQuickOpenSection: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val summaryText = stringResource(R.string.personal_hub_summary_counts_fmt, journalCount, idCardCount, contactCount)
    GlassPanel(
        radius = Dimens.RadiusCard,
        glowTint = if (expirySummary.attentionCount > 0) VColor.Warning else VColor.AccentA,
        modifier = modifier
            .fillMaxWidth()
            .clickable { Haptics.tick(); onClick() }
            .semantics { contentDescription = summaryText }
            .testTag("home_personal_hub_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(VColor.AccentA.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = VColor.AccentA, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.personal_hub_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary
                )
                Text(
                    text = if (journalCount + idCardCount + contactCount == 0) {
                        stringResource(R.string.personal_hub_home_desc)
                    } else {
                        summaryText
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val nextDays = expirySummary.nextExpiryDays
                if (expirySummary.attentionCount > 0) {
                    val pillColor = if (expirySummary.expiredCount > 0) VColor.Danger else VColor.Warning
                    val countdownSuffix = when {
                        nextDays == null -> ""
                        nextDays < 0L -> " • " + stringResource(R.string.personal_hub_next_expiry_expired_fmt, -nextDays)
                        nextDays == 0L -> " • " + stringResource(R.string.personal_hub_next_expiry_today)
                        else -> " • " + stringResource(R.string.personal_hub_next_expiry_days_fmt, nextDays)
                    }
                    Row(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(pillColor.copy(alpha = 0.15f))
                            .border(
                                width = 1.dp,
                                color = pillColor.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                            .testTag("home_personal_hub_expiry_pill"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = pillColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.personal_hub_expiry_banner_fmt,
                                expirySummary.expiredCount,
                                expirySummary.expiringSoonCount
                            ) + countdownSuffix,
                            style = MaterialTheme.typography.labelSmall,
                            color = pillColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (nextDays != null && idCardCount > 0) {
                    Text(
                        text = stringResource(R.string.personal_hub_next_expiry_days_fmt, nextDays),
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.Success,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_personal_hub_next_expiry_valid")
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = VColor.TextTertiary
            )
        }
        if (onQuickOpenSection != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickSectionPill(
                    label = stringResource(R.string.personal_hub_filter_journal),
                    count = journalCount,
                    onClick = { onQuickOpenSection("JOURNAL") },
                    modifier = Modifier.weight(1f).testTag("home_personal_quick_journal")
                )
                QuickSectionPill(
                    label = stringResource(R.string.personal_hub_filter_id_cards),
                    count = idCardCount,
                    onClick = { onQuickOpenSection("ID_CARD") },
                    modifier = Modifier.weight(1f).testTag("home_personal_quick_ids")
                )
                QuickSectionPill(
                    label = stringResource(R.string.personal_hub_filter_contacts),
                    count = contactCount,
                    onClick = { onQuickOpenSection("CONTACT") },
                    modifier = Modifier.weight(1f).testTag("home_personal_quick_contacts")
                )
            }
        }
    }
}

@Composable
private fun QuickSectionPill(
    label: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = Dimens.Touch)
            .clip(RoundedCornerShape(10.dp))
            .background(VColor.Surface2)
            .border(Dimens.Border, VColor.Outline, RoundedCornerShape(10.dp))
            .clickable { Haptics.tick(); onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label ($count)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = VColor.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

