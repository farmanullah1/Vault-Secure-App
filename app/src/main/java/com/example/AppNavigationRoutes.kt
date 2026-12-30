package com.example

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.ui.screens.AudioPlayerScreen
import com.example.ui.screens.CalculatorCoverScreen
import com.example.ui.screens.ClockCoverScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.DuplicatesScreen
import com.example.ui.screens.FarGallerySettingsScreen
import com.example.ui.screens.FirstTimePermissionsScreen
import com.example.ui.screens.GalleryChecklistScreen
import com.example.ui.screens.IntruderLogsScreen
import com.example.ui.screens.NoteViewerScreen
import com.example.ui.screens.NotesCoverScreen
import com.example.ui.screens.PdfViewerScreen
import com.example.ui.screens.PhotoMarkupScreen
import com.example.ui.screens.PhotoSlideshowScreen
import com.example.ui.screens.PhotoViewerScreen
import com.example.ui.screens.PinEntryScreen
import com.example.ui.screens.PrivateBrowserScreen
import com.example.ui.screens.PrivateCameraScreen
import com.example.ui.screens.SecretWalletScreen
import com.example.ui.screens.SimCoverScreen
import com.example.ui.screens.VaultMainScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.WeatherCoverScreen
import com.example.ui.screens.errorlog.ErrorLogScreen
import com.example.ui.screens.filemanager.FileManagerScreen
import com.example.ui.screens.filemanager.StorageAnalyzerScreen
import com.example.ui.screens.filemanager.TextFileViewerScreen
import com.example.ui.screens.filemanager.ZipArchiveViewerScreen
import com.example.ui.screens.pdfstudio.PdfStudioScreen
import com.example.ui.screens.personal.PersonalHubScreen
import com.example.ui.theme.Motion
import com.example.ui.theme.VColor
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal fun Screen.isDisguiseCover(): Boolean = this is Screen.SimCover ||
    this is Screen.CalculatorCover ||
    this is Screen.NotesCover ||
    this is Screen.WeatherCover ||
    this is Screen.ClockCover

internal fun vaultRouteTransitionSpec(
    reduceMotion: Boolean
): AnimatedContentTransitionScope<Screen>.() -> ContentTransform = {
    // Immediate cut when returning/locking to any disguise cover so no vault frame lingers.
    if (reduceMotion || targetState.isDisguiseCover()) {
        EnterTransition.None togetherWith ExitTransition.None
    } else {
        (fadeIn(tween(Motion.STANDARD, easing = FastOutSlowInEasing)) +
            scaleIn(
                initialScale = 0.985f,
                animationSpec = tween(Motion.STANDARD, easing = FastOutSlowInEasing)
            ))
            .togetherWith(fadeOut(tween(160, easing = FastOutSlowInEasing)))
    }
}

@Composable
internal fun AppNavigationRouteContent(
    screen: Screen,
    viewModel: VaultViewModel,
    allMedia: List<VaultMediaItem>,
    allFolders: List<String>,
    mediaAlbumRefs: List<VaultMediaAlbumCrossRef>,
    isInPip: Boolean,
    onVideoPlayingChanged: ((Boolean) -> Unit)?,
    onRequestPip: (() -> Unit)?
) {
    when (screen) {
        is Screen.PinEntry -> {
            PinEntryScreen(
                viewModel = viewModel,
                onBackToCover = { viewModel.lockVault() }
            )
        }

        is Screen.FirstTimePermissions -> {
            FirstTimePermissionsScreen(viewModel = viewModel)
        }

        is Screen.SimCover -> {
            SimCoverScreen(viewModel = viewModel)
        }

        is Screen.CalculatorCover -> {
            CalculatorCoverScreen(viewModel = viewModel)
        }

        is Screen.NotesCover -> {
            NotesCoverScreen(viewModel = viewModel)
        }

        is Screen.WeatherCover -> {
            WeatherCoverScreen(viewModel = viewModel)
        }

        is Screen.ClockCover -> {
            ClockCoverScreen(
                viewModel = viewModel,
                onNavigateToPin = { viewModel.navigateTo(Screen.PinEntry) }
            )
        }

        is Screen.PhotoSlideshow -> {
            PhotoSlideshowScreen(
                initialMediaId = screen.mediaId,
                viewModel = viewModel,
                onClose = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.VaultMain -> {
            VaultMainScreen(viewModel = viewModel)
        }

        is Screen.PhotoViewer -> {
            val photos = allMedia.filter { it.mediaType == MediaType.PHOTO.name }
            val listToUse = if (photos.any { it.id == screen.mediaId }) photos else allMedia
            PhotoViewerScreen(
                mediaList = listToUse,
                initialMediaId = screen.mediaId,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) },
                onDelete = { viewModel.deleteItem(it) },
                onToggleFavorite = { viewModel.toggleFavorite(it) },
                onRestore = { mediaItem, treeUri ->
                    viewModel.restoreMedia(mediaItem, treeUri, deleteFromVault = false)
                },
                onMarkupPhoto = { item ->
                    viewModel.navigateTo(Screen.PhotoMarkup(item.id))
                },
                onSanitizeExif = { item ->
                    viewModel.sanitizePhoto(item) {}
                },
                onStartSlideshow = { mediaId ->
                    viewModel.navigateTo(Screen.PhotoSlideshow(mediaId))
                },
                availableFolders = allFolders,
                mediaAlbumRefs = mediaAlbumRefs,
                onViewedItem = { viewModel.markMediaViewed(it.id) },
                onMoveToAlbum = { itm, folder -> viewModel.moveItemToAlbum(itm.id, folder) },
                onLinkToAlbum = { itm, folder -> viewModel.linkItemToAlbum(itm.id, folder) },
                onRestoreFromTrash = { viewModel.restoreItemFromTrash(it) },
                isWatermarkEnabled = viewModel.securityManager.isWatermarkEnabled
            )
        }

        is Screen.VideoPlayer -> {
            val resolvedItem by produceState<VaultMediaItem?>(
                initialValue = allMedia.find { it.id == screen.mediaId },
                screen.mediaId,
                allMedia
            ) {
                value = allMedia.find { it.id == screen.mediaId }
                    ?: withContext(Dispatchers.IO) { viewModel.repository.getMediaById(screen.mediaId) }
            }
            val videos = allMedia.filter { it.mediaType == MediaType.VIDEO.name }
            val listToUse = when {
                videos.any { it.id == screen.mediaId } -> videos
                allMedia.any { it.id == screen.mediaId } -> allMedia
                resolvedItem != null -> listOfNotNull(resolvedItem)
                else -> videos
            }
            val item = resolvedItem
            if (item != null) {
                LaunchedEffect(item.id) { viewModel.markMediaPlayed(item.id) }
                VideoPlayerScreen(
                    item = item,
                    mediaList = listToUse,
                    onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) },
                    onSavePlaybackPosition = { id, pos ->
                        viewModel.updatePlaybackPosition(id, pos)
                    },
                    onSaveFullPlaybackPosition = { id, pos, dur ->
                        viewModel.savePlaybackPosition(id, pos, dur)
                    },
                    onSavePlaybackState = { id, pos, dur, speed, loopMode ->
                        viewModel.savePlaybackState(id, pos, dur, speed, loopMode)
                    },
                    observeBookmarks = { id -> viewModel.observeMediaBookmarks(id) },
                    onAddBookmark = { id, pos, label -> viewModel.addMediaBookmark(id, pos, label) },
                    onDeleteBookmark = { bmId -> viewModel.deleteMediaBookmark(bmId) },
                    isWatermarkEnabled = viewModel.securityManager.isWatermarkEnabled,
                    onSaveTrimmedClip = { clipItem, startMs, endMs, clipName ->
                        viewModel.saveTrimmedVideoClip(clipItem, startMs, endMs, clipName)
                    },
                    isInPip = isInPip,
                    onPlayingChanged = onVideoPlayingChanged,
                    onRequestPip = onRequestPip,
                    onRenameItem = { target, name -> viewModel.fileManager.renameFile(target, name) },
                    onUpdateTags = viewModel::updateItemTags
                )
            } else {
                var emptyTimedOut by remember(screen.mediaId) { mutableStateOf(false) }
                LaunchedEffect(screen.mediaId) {
                    delay(250L)
                    emptyTimedOut = true
                    viewModel.navigateBackOrDefault(Screen.VaultMain)
                }
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (!emptyTimedOut) CircularProgressIndicator(color = VColor.AccentSolid)
                }
            }
        }

        is Screen.AudioPlayer -> {
            val audios = allMedia.filter { it.mediaType == MediaType.AUDIO.name }
            val listToUse = if (audios.any { it.id == screen.mediaId }) audios else allMedia
            LaunchedEffect(screen.mediaId) { viewModel.markMediaPlayed(screen.mediaId) }
            AudioPlayerScreen(
                controller = viewModel.audioController,
                mediaList = listToUse,
                initialMediaId = screen.mediaId,
                observeBookmarks = { id -> viewModel.observeMediaBookmarks(id) },
                onAddBookmark = { id, pos, label -> viewModel.addMediaBookmark(id, pos, label) },
                onDeleteBookmark = { bmId -> viewModel.deleteMediaBookmark(bmId) },
                onRenameItem = { target, name -> viewModel.fileManager.renameFile(target, name) },
                onUpdateTags = viewModel::updateItemTags,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.NoteViewer -> {
            val resolvedItem by produceState<VaultMediaItem?>(
                initialValue = allMedia.find { it.id == screen.mediaId },
                screen.mediaId,
                allMedia
            ) {
                value = allMedia.find { it.id == screen.mediaId }
                    ?: withContext(Dispatchers.IO) { viewModel.repository.getMediaById(screen.mediaId) }
            }
            val item = resolvedItem
            if (item != null) {
                LaunchedEffect(item.id) { viewModel.markMediaViewed(item.id) }
                NoteViewerScreen(
                    item = item,
                    viewModel = viewModel,
                    onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
                )
            } else {
                var emptyTimedOut by remember(screen.mediaId) { mutableStateOf(false) }
                LaunchedEffect(screen.mediaId) {
                    delay(250L)
                    emptyTimedOut = true
                    viewModel.navigateBackOrDefault(Screen.VaultMain)
                }
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (!emptyTimedOut) CircularProgressIndicator(color = VColor.AccentSolid)
                }
            }
        }

        is Screen.PdfViewer -> {
            val resolvedItem by produceState<VaultMediaItem?>(
                initialValue = allMedia.find { it.id == screen.mediaId },
                screen.mediaId,
                allMedia
            ) {
                value = allMedia.find { it.id == screen.mediaId }
                    ?: withContext(Dispatchers.IO) { viewModel.repository.getMediaById(screen.mediaId) }
            }
            val item = resolvedItem
            val playbackMemory by viewModel.playbackMemory.collectAsState()
            val savedPage = playbackMemory[screen.mediaId]?.lastPdfPage ?: 0
            LaunchedEffect(screen.mediaId) { viewModel.markMediaViewed(screen.mediaId) }
            PdfViewerScreen(
                item = item,
                initialPageIndex = savedPage,
                onSavePageProgress = { pageIdx, total ->
                    viewModel.savePdfPageProgress(screen.mediaId, pageIdx, total)
                },
                onSaveRedactedPdf = { orig, bytes, replaceOrig, onFailed, onSaved ->
                    viewModel.saveRedactedPdf(orig, bytes, replaceOrig, onFailed, onSaved)
                },
                onSavedRedactedCopy = { savedId ->
                    if (savedId != screen.mediaId) {
                        viewModel.navigateTo(Screen.PdfViewer(savedId), addToBackStack = false)
                    }
                },
                onOpenPdfStudio = { mediaId ->
                    viewModel.navigateTo(
                        Screen.PdfStudio(initialMode = "ORGANIZE", preselectedIds = listOf(mediaId))
                    )
                },
                onRenameItem = { target, name -> viewModel.fileManager.renameFile(target, name) },
                onUpdateTags = viewModel::updateItemTags,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.PhotoMarkup -> {
            val resolvedItem by produceState<VaultMediaItem?>(
                initialValue = allMedia.find { it.id == screen.mediaId },
                screen.mediaId,
                allMedia
            ) {
                value = allMedia.find { it.id == screen.mediaId }
                    ?: withContext(Dispatchers.IO) { viewModel.repository.getMediaById(screen.mediaId) }
            }
            PhotoMarkupScreen(
                item = resolvedItem,
                onBack = { viewModel.navigateBackOrDefault(Screen.PhotoViewer(screen.mediaId)) },
                onSaveEdited = { original, bitmap, replaceOriginal ->
                    viewModel.saveEditedPhoto(original, bitmap, replaceOriginal) { savedId ->
                        viewModel.navigateTo(Screen.PhotoViewer(savedId), addToBackStack = false)
                    }
                }
            )
        }

        is Screen.GalleryChecklist -> {
            GalleryChecklistScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.IntruderLogs -> {
            IntruderLogsScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.Duplicates -> {
            DuplicatesScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.Diagnostics -> {
            DiagnosticsScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.ErrorLog -> {
            ErrorLogScreen(
                viewModel = viewModel,
                onOpenDiagnostics = { viewModel.navigateTo(Screen.Diagnostics) },
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.SecretWallet -> {
            SecretWalletScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.PrivateCamera -> {
            PrivateCameraScreen(
                viewModel = viewModel,
                initialMode = screen.initialMode,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.PrivateBrowser -> {
            PrivateBrowserScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.FileManager -> {
            FileManagerScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.TextFileEditor -> {
            val resolvedItem by produceState<VaultMediaItem?>(
                initialValue = allMedia.find { it.id == screen.mediaId },
                screen.mediaId,
                allMedia
            ) {
                value = allMedia.find { it.id == screen.mediaId }
                    ?: withContext(Dispatchers.IO) { viewModel.repository.getMediaById(screen.mediaId) }
            }
            val item = resolvedItem
            if (item != null) {
                LaunchedEffect(item.id) { viewModel.markMediaViewed(item.id) }
            }
            TextFileViewerScreen(
                item = item,
                viewModel = viewModel,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.ZipArchiveViewer -> {
            val resolvedItem by produceState<VaultMediaItem?>(
                initialValue = allMedia.find { it.id == screen.mediaId },
                screen.mediaId,
                allMedia
            ) {
                value = allMedia.find { it.id == screen.mediaId }
                    ?: withContext(Dispatchers.IO) { viewModel.repository.getMediaById(screen.mediaId) }
            }
            val item = resolvedItem
            if (item != null) {
                LaunchedEffect(item.id) { viewModel.markMediaViewed(item.id) }
            }
            ZipArchiveViewerScreen(
                item = item,
                viewModel = viewModel,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.StorageAnalyzer -> {
            StorageAnalyzerScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.FarGallery -> {
            FarGallerySettingsScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.PdfStudio -> {
            PdfStudioScreen(
                viewModel = viewModel,
                initialModeKey = screen.initialMode,
                preselectedIds = screen.preselectedIds,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.PersonalHub -> {
            PersonalHubScreen(
                viewModel = viewModel,
                initialSection = screen.initialSection,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }

        is Screen.SecurityAudit -> {
            com.example.ui.screens.security.SecurityAuditScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateBackOrDefault(Screen.VaultMain) }
            )
        }
    }
}
