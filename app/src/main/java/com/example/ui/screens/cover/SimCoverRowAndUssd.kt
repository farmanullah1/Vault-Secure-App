package com.example.ui.screens.cover

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CoverChevron
import com.example.ui.theme.CoverRowPressed
import com.example.ui.theme.CoverTextPrimary
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.PostAuthSheetBackground
import com.example.ui.theme.PostAuthSheetSurface
import com.example.ui.theme.PostAuthTextMuted
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultViolet

@Composable
internal fun SimUssdCodesDialog(
    activeCarrierName: String,
    onSelectCode: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ussdCodes = remember(activeCarrierName) {
        if (activeCarrierName == "Zong") {
            listOf(
                "*222#" to "Check Remaining Balance",
                "*102#" to "Remaining Data / MBs",
                "*8#" to "Verify My SIM Number",
                "*6464#" to "Packages & Bundles Menu"
            )
        } else {
            listOf(
                "*111#" to "Check Remaining Balance",
                "*117*47*2#" to "Remaining Internet Data",
                "*99#" to "Verify My SIM Number",
                "*444#" to "Bundles & Self-Service"
            )
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PostAuthSheetBackground,
        title = {
            Text(
                text = "$activeCarrierName USSD Codes",
                color = CoverTextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ussdCodes.forEach { (code, desc) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PostAuthSheetSurface,
                        border = BorderStroke(1.dp, VColor.Outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectCode(code) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                desc,
                                color = CoverTextPrimary,
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                code,
                                color = VaultViolet,
                                fontFamily = LocalMonoFontFamily.current,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.close), color = PostAuthTextMuted)
            }
        }
    )
}

@Composable
internal fun SimCarrierRow(
    carrierName: String,
    simIconRes: Int,
    talkBackDescription: String,
    testTag: String,
    slotSubtitle: String = "",
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val isSlotOne = carrierName.contains("1")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isPressed) CoverRowPressed else PostAuthSheetSurface.copy(alpha = 0.38f))
            .border(
                width = 0.8.dp,
                color = VColor.OutlineStrong.copy(alpha = if (isPressed) 0.55f else 0.25f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag)
            .semantics {
                role = Role.Button
                contentDescription = talkBackDescription
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = simIconRes),
            contentDescription = null,
            tint = CoverTextPrimary,
            modifier = Modifier.size(width = 20.dp, height = 24.dp)
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = carrierName,
                color = CoverTextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium
            )
            if (slotSubtitle.isNotBlank()) {
                Text(
                    text = slotSubtitle,
                    color = PostAuthTextMuted,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(PostAuthSheetSurface)
                .border(0.6.dp, VColor.Outline.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            SimSignalBars(filledBars = if (isSlotOne) 4 else 3)
            Text(
                text = if (isSlotOne) "LTE" else "VoLTE",
                color = PostAuthTextMuted,
                fontFamily = LocalMonoFontFamily.current,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            painter = painterResource(id = R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = CoverChevron,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SimSignalBars(
    filledBars: Int,
    modifier: Modifier = Modifier
) {
    val activeColor = VColor.Success
    val inactiveColor = PostAuthTextMuted.copy(alpha = 0.28f)
    Canvas(modifier = modifier.size(width = 16.dp, height = 10.dp)) {
        val barCount = 4
        val gap = 2.dp.toPx()
        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(1.5f)
        for (i in 0 until barCount) {
            val fraction = (i + 1) / barCount.toFloat()
            val barH = size.height * (0.35f + 0.65f * fraction)
            val x = i * (barW + gap)
            drawRoundRect(
                color = if (i < filledBars) activeColor else inactiveColor,
                topLeft = Offset(x, size.height - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )
        }
    }
}
