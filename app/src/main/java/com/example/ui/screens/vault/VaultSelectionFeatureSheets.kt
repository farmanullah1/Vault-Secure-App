package com.example.ui.screens.vault

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.data.model.VaultMediaItem
import com.example.ui.components.BatchStudioSheet
import com.example.ui.components.SelfDestructPickerSheet
import com.example.viewmodel.VaultViewModel

@Composable
internal fun VaultSelectionFeatureSheets(
    viewModel: VaultViewModel,
    selectedItems: List<VaultMediaItem>,
    selectedPhotos: List<VaultMediaItem>,
    showBatchStudio: Boolean,
    onDismissBatchStudio: () -> Unit,
    showExpiryPicker: Boolean,
    onDismissExpiryPicker: () -> Unit
) {
    if (showBatchStudio && selectedPhotos.isNotEmpty()) {
        BatchStudioSheet(
            selectedPhotos = selectedPhotos,
            delegate = viewModel.privacyAndStudio,
            onDismiss = onDismissBatchStudio
        )
    }

    if (showExpiryPicker && selectedItems.isNotEmpty()) {
        val expiryMap by viewModel.expirySchedules.collectAsState()
        val singleExpiry = if (selectedItems.size == 1) expiryMap[selectedItems.first().id] else null
        SelfDestructPickerSheet(
            itemCount = selectedItems.size,
            currentExpireAtMs = singleExpiry,
            onSelectPreset = { preset ->
                viewModel.setExpiryPreset(selectedItems.map { it.id }, preset)
            },
            onClearTimer = {
                viewModel.clearExpiry(selectedItems.map { it.id })
            },
            onDismiss = onDismissExpiryPicker
        )
    }
}
