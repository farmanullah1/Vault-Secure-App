package com.example.ui.screens.vault

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.data.files.FileFormatHelper
import com.example.data.files.FileKind
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.VColor
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

internal class VaultMainModalState(
    val showToolsDrawer: Boolean,
    val onDismissToolsDrawer: () -> Unit,
    val showUnifiedFilterSheet: Boolean,
    val onDismissUnifiedFilterSheet: () -> Unit,
    val showQuickThemeSheet: Boolean,
    val onDismissQuickThemeSheet: () -> Unit,
    val showImportChoiceDialog: Boolean,
    val onSelectImportMode: (Boolean) -> Unit,
    val onDismissImportChoice: () -> Unit,
    val showBatchDeleteConfirm: Boolean,
    val onDismissBatchDelete: () -> Unit,
    val showEmptyTrashConfirm: Boolean,
    val onDismissEmptyTrash: () -> Unit,
    val showPurgeConfirm: Boolean,
    val itemToPurge: VaultMediaItem?,
    val onClearPurgeItem: () -> Unit,
    val showPurgeBatchConfirm: Boolean,
    val onDismissPurgeBatch: () -> Unit,
    val showSecureShredOption: Boolean,
    val onSecureShredChange: (Boolean) -> Unit,
    val showFirstTimeSetup: Boolean,
    val onCompleteFirstTimeSetup: () -> Unit,
    val showFabActionMenu: Boolean,
    val onDismissFabActionMenu: () -> Unit,
    val onOpenDocsPicker: () -> Unit,
    val onOpenImportChoice: () -> Unit,
    val showCreateNoteDialog: Boolean,
    val onOpenCreateNote: () -> Unit,
    val onDismissCreateNote: () -> Unit,
    val showCreateFolderDialog: Boolean,
    val onOpenCreateFolder: () -> Unit,
    val onDismissCreateFolder: () -> Unit,
    val showMoveToFolderDialog: Boolean,
    val onDismissMoveToFolder: () -> Unit,
    val showLinkToFolderDialog: Boolean,
    val onDismissLinkToFolder: () -> Unit,
    val showBatchRenameDialog: Boolean,
    val onDismissBatchRename: () -> Unit,
    val showVoiceRecorderDialog: Boolean,
    val onOpenVoiceRecorder: () -> Unit,
    val onDismissVoiceRecorder: () -> Unit,
    val showBatchTagsDialog: Boolean,
    val onDismissBatchTags: () -> Unit,
    val albumToCustomize: String?,
    val onDismissAlbumCustomize: () -> Unit,
    val onManageAlbumPin: (String) -> Unit,
    val albumToPinConfig: String?,
    val onDismissAlbumPinConfig: () -> Unit,
    val pendingUnlockRequest: Pair<VaultAlbumEntity, () -> Unit>?,
    val onSetPendingUnlock: (Pair<VaultAlbumEntity, () -> Unit>?) -> Unit,
    val exifScrubTargets: List<VaultMediaItem>?,
    val onDismissExifScrub: () -> Unit,
    val isTimelineView: Boolean,
    val onToggleTimelineView: () -> Unit,
    val currentAlbumPath: String?
)

internal fun openVaultMediaItem(viewModel: VaultViewModel, item: VaultMediaItem) {
    when (FileFormatHelper.classify(item)) {
        FileKind.IMAGE -> viewModel.navigateTo(Screen.PhotoViewer(item.id))
        FileKind.VIDEO -> viewModel.navigateTo(Screen.VideoPlayer(item.id))
        FileKind.AUDIO -> {
            viewModel.setActiveAudio(item)
            viewModel.navigateTo(Screen.AudioPlayer(item.id))
        }
        FileKind.NOTE -> viewModel.navigateTo(Screen.NoteViewer(item.id))
        FileKind.PDF -> viewModel.navigateTo(Screen.PdfViewer(item.id))
        FileKind.ZIP -> viewModel.navigateTo(Screen.ZipArchiveViewer(item.id))
        FileKind.TEXT,
        FileKind.MARKDOWN,
        FileKind.JSON,
        FileKind.CSV,
        FileKind.XML -> viewModel.navigateTo(Screen.TextFileEditor(item.id))
        else -> viewModel.navigateTo(Screen.FileManager)
    }
}

@Composable
internal fun vaultTabAmbientTint(selectedTab: VaultTab): Color = when (selectedTab) {
    VaultTab.PHOTOS -> VColor.Photos
    VaultTab.VIDEOS -> VColor.Videos
    VaultTab.FILES -> VColor.Files
    VaultTab.AUDIO -> VColor.Audio
    VaultTab.DOCS_NOTES -> VColor.Files
    VaultTab.TRASH -> VColor.Danger
    else -> VColor.AccentSolid
}
