package com.example.ui.screens.cover

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.PostAuthSheetBackground
import com.example.ui.theme.PostAuthSheetSurface
import com.example.ui.theme.PostAuthTextMuted
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAccentBrush
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultViolet
import com.example.ui.theme.contrastingOnColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SimPostAuthSheet(
    activeCarrierName: String,
    activeHelpline: String,
    onCallHelpline: () -> Unit,
    onShowUssd: () -> Unit,
    onOpenSimToolkit: () -> Unit,
    onOpenVault: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    VaultModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PostAuthSheetBackground
    ) {
        val onVaultAccent = contrastingOnColor(LocalVaultColors.current.accentA)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .testTag("post_auth_sheet"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = activeCarrierName,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = CoverTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = stringResource(R.string.identity_confirmed),
                fontSize = 13.sp,
                color = PostAuthTextMuted,
                modifier = Modifier.padding(top = 2.dp, bottom = 20.dp)
            )

            OutlinedButton(
                onClick = onCallHelpline,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VColor.OutlineStrong),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = PostAuthSheetSurface,
                    contentColor = CoverTextPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = null,
                    tint = VaultViolet,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (activeHelpline.isNotBlank()) stringResource(R.string.call_helpline_format, activeHelpline) else stringResource(R.string.call_helpline),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = CoverTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onShowUssd,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VColor.OutlineStrong),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = PostAuthSheetSurface,
                    contentColor = CoverTextPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Dialpad,
                    contentDescription = null,
                    tint = PostAuthTextMuted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "$activeCarrierName USSD Quick Codes",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = CoverTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onOpenSimToolkit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VColor.OutlineStrong),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = PostAuthSheetSurface,
                    contentColor = CoverTextPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PhoneAndroid,
                    contentDescription = null,
                    tint = PostAuthTextMuted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.open_sim_toolkit),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = CoverTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onOpenVault,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(VaultAccentBrush)
                    .testTag("open_vault_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                Icon(
                    imageVector = Icons.Default.LockOpen,
                    contentDescription = null,
                    tint = onVaultAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.open_vault),
                    color = onVaultAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = stringResource(R.string.close),
                    color = PostAuthTextMuted,
                    fontSize = 14.sp
                )
            }
        }
    }
}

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
internal fun SimStkUnavailableDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.stk_unavailable_title),
                color = CoverTextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = stringResource(R.string.stk_unavailable_desc),
                color = PostAuthTextMuted,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.ok), color = VaultViolet, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = PostAuthSheetBackground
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isPressed) CoverRowPressed else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 8.dp)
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

        Spacer(modifier = Modifier.width(16.dp))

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
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(VColor.Success)
            )
            Text(
                text = if (carrierName.contains("1")) "LTE" else "VoLTE",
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
