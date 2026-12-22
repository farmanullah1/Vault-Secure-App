package com.example

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ui.components.AudioMiniPlayerBar
import com.example.ui.components.FarGalleryTransferSheet
import com.example.ui.components.SecurityAlertSheet
import com.example.ui.components.VaultErrorBanner
import com.example.ui.components.VaultShareImportSheet
import com.example.ui.util.LocalReduceMotion
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(
    viewModel: VaultViewModel,
    isInPip: Boolean = false,
    onVideoPlayingChanged: ((Boolean) -> Unit)? = null,
    onRequestPip: (() -> Unit)? = null
) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val allMedia by viewModel.allMedia.collectAsState()
    val allFolders by viewModel.allFolders.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    val isDecoyActive by viewModel.isDecoyActive.collectAsState()
    val pendingShareImport by viewModel.pendingShareImport.collectAsState()
    val farGalleryTransferUiState by viewModel.farGalleryTransferUiState.collectAsState()
    val mediaAlbumRefs by viewModel.mediaAlbumRefs.collectAsState()
    val showSecurityAlertSheet by viewModel.showSecurityAlertSheet.collectAsState()
    val unseenEventsForAlert by viewModel.unseenEventsForAlert.collectAsState()
    val audioMiniState by viewModel.audioMiniState.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()
    val reduceMotion = LocalReduceMotion.current

    LaunchedEffect(isUnlocked, isDecoyActive, pendingShareImport, farGalleryTransferUiState) {
        if (isUnlocked && isDecoyActive && (pendingShareImport != null || farGalleryTransferUiState != null)) {
            if (pendingShareImport?.isFarGalleryTransfer == true || farGalleryTransferUiState != null) {
                viewModel.rejectFarGalleryTransfer(isDecoy = true)
            } else {
                viewModel.dismissPendingShare()
            }
        }
    }

    if (showSecurityAlertSheet && unseenEventsForAlert.isNotEmpty()) {
        SecurityAlertSheet(
            unseenEvents = unseenEventsForAlert,
            onDismiss = { viewModel.dismissSecurityAlert() },
            onViewLog = { viewModel.navigateTo(Screen.IntruderLogs) },
            onDeletePhotos = { viewModel.deleteIntruderPhotos() }
        )
    }

    if (isUnlocked && !isDecoyActive) {
        farGalleryTransferUiState?.let { fgState ->
            FarGalleryTransferSheet(
                state = fgState,
                defaultStripExif = true,
                onConfirm = { stripExif ->
                    viewModel.commitFarGalleryTransfer(stripExifPhotos = stripExif)
                },
                onCancel = {
                    viewModel.rejectFarGalleryTransfer(isDecoy = false)
                }
            )
        }
        pendingShareImport?.let { pending ->
            if (!pending.isFarGalleryTransfer) {
                VaultShareImportSheet(
                    pending = pending,
                    availableFolders = allFolders,
                    onConfirm = { folderName, stripExifPhotos ->
                        viewModel.commitPendingShare(folderName, stripExifPhotos)
                    },
                    onDismiss = { viewModel.dismissPendingShare() }
                )
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = vaultRouteTransitionSpec(reduceMotion),
                contentKey = { it },
                label = "app_navigation_route"
            ) { screen ->
                AppNavigationRouteContent(
                    screen = screen,
                    viewModel = viewModel,
                    allMedia = allMedia,
                    allFolders = allFolders,
                    mediaAlbumRefs = mediaAlbumRefs,
                    isInPip = isInPip,
                    onVideoPlayingChanged = onVideoPlayingChanged,
                    onRequestPip = onRequestPip
                )
            }

            if (!isUnlocked) {
                VaultErrorBanner(
                    error = errorBanner,
                    onRetry = { viewModel.retryLastError() },
                    onDismiss = { viewModel.dismissError() },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                )
            }
        }

        val hideOverlayMiniBar = currentScreen is Screen.VaultMain ||
            currentScreen is Screen.AudioPlayer ||
            currentScreen is Screen.VideoPlayer ||
            currentScreen is Screen.PrivateCamera ||
            currentScreen is Screen.PhotoSlideshow ||
            currentScreen is Screen.PhotoMarkup ||
            currentScreen is Screen.PinEntry ||
            currentScreen is Screen.FirstTimePermissions ||
            currentScreen.isDisguiseCover()
        val showFloatingMiniBar = isUnlocked && audioMiniState.activeItem != null && !hideOverlayMiniBar
        AnimatedVisibility(
            visible = showFloatingMiniBar,
            enter = if (reduceMotion) EnterTransition.None else fadeIn() + expandVertically(),
            exit = if (reduceMotion) ExitTransition.None else fadeOut() + shrinkVertically()
        ) {
            AudioMiniPlayerBar(
                state = audioMiniState,
                onOpenFullPlayer = {
                    audioMiniState.activeItem?.let { viewModel.navigateTo(Screen.AudioPlayer(it.id)) }
                },
                onTogglePlayPause = { viewModel.toggleAudioPlayback() },
                onNext = { viewModel.audioController.playNext() },
                onClose = { viewModel.stopAudioPlayback() },
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            )
        }
    }
}
