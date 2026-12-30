package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.VaultScreenScaffold
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.viewmodel.VaultViewModel

@Composable
fun GalleryChecklistScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val hasNoMedia by viewModel.hasNoMedia.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()

    VaultScreenScaffold(
        title = stringResource(R.string.checklist_title),
        subtitle = stringResource(R.string.checklist_subtitle),
        onBack = onBack,
        errorBanner = errorBanner,
        onRetryError = viewModel::retryLastError,
        onDismissError = viewModel::dismissError
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Dimens.EdgeMargin,
                end = Dimens.EdgeMargin,
                top = 12.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Dimens.RadiusCard),
                    colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                    border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = VColor.AccentSolid,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.checklist_how_title),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = VColor.TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.checklist_how_body),
                                fontSize = 13.sp,
                                color = VColor.TextSecondary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }

            item {
                ChecklistCard(
                    stepNumber = "1",
                    title = stringResource(R.string.checklist_step1_title),
                    description = stringResource(if (hasNoMedia) R.string.checklist_step1_ok_desc else R.string.checklist_step1_warn_desc),
                    icon = if (hasNoMedia) Icons.Default.Check else Icons.Default.Warning,
                    statusText = stringResource(if (hasNoMedia) R.string.checklist_step1_ok_status else R.string.checklist_step1_warn_status),
                    isSuccess = hasNoMedia,
                    actionButton = if (!hasNoMedia) {
                        {
                            Button(
                                onClick = { viewModel.ensureNoMedia() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VColor.AccentSolid,
                                    contentColor = onAccentSolid()
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .padding(top = 10.dp)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(stringResource(R.string.checklist_step1_cta), fontWeight = FontWeight.Bold)
                            }
                        }
                    } else null
                )
            }

            item {
                ChecklistCard(
                    stepNumber = "2",
                    title = stringResource(R.string.checklist_step2_title),
                    description = stringResource(R.string.checklist_step2_desc),
                    icon = Icons.Default.RestartAlt,
                    statusText = stringResource(R.string.checklist_step2_status),
                    isSuccess = true
                )
            }

            item {
                ChecklistCard(
                    stepNumber = "3",
                    title = stringResource(R.string.checklist_step3_title),
                    description = stringResource(R.string.checklist_step3_desc),
                    icon = Icons.Default.Cached,
                    statusText = stringResource(R.string.checklist_step3_status),
                    isSuccess = true
                )
            }

            item {
                ChecklistCard(
                    stepNumber = "4",
                    title = stringResource(R.string.checklist_step4_title),
                    description = stringResource(R.string.checklist_step4_desc),
                    icon = Icons.Default.CloudDone,
                    statusText = stringResource(R.string.checklist_step4_status),
                    isSuccess = true
                )
            }

            item {
                ChecklistCard(
                    stepNumber = "5",
                    title = stringResource(R.string.checklist_step5_title),
                    description = stringResource(R.string.checklist_step5_desc),
                    icon = Icons.Default.FolderSpecial,
                    statusText = stringResource(R.string.checklist_step5_status),
                    isSuccess = true
                )
            }
        }
    }
}

@Composable
fun ChecklistCard(
    stepNumber: String,
    title: String,
    description: String,
    icon: ImageVector,
    statusText: String,
    isSuccess: Boolean,
    actionButton: (@Composable () -> Unit)? = null
) {
    val accent = if (isSuccess) VColor.AccentSolid else VColor.Danger
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stepNumber,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(VColor.Surface2)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = statusText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = accent
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = description,
                fontSize = 13.sp,
                color = VColor.TextSecondary,
                lineHeight = 18.sp
            )

            if (actionButton != null) {
                actionButton()
            }
        }
    }
}
