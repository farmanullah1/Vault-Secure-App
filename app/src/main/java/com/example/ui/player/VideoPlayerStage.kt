package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.dao.PlaybackMemoryDao
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.ResumePolicy
import com.example.ui.components.TransientMessenger
import com.example.ui.components.WatermarkOverlay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun rememberSubtitleFileLauncher(
    context: Context,
    scope: CoroutineScope,
    messenger: TransientMessenger,
    onLoaded: (List<Cue>, String) -> Unit
): ManagedActivityResultLauncher<Array<String>, Uri?> {
    return rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }
                        .getOrNull()?.let { SubtitleParser.parse(it) }.orEmpty()
                }
                if (parsed.isNotEmpty()) {
                    val label = uri.lastPathSegment?.substringAfterLast('/') ?: "External Subtitle"
                    onLoaded(parsed, label)
                    messenger.show("Loaded ${parsed.size} subtitle cue(s)")
                } else {
                    messenger.show("No valid SRT/VTT cues found in file", isError = true)
                }
            }
        }
    }
}

suspend fun saveVideoPlaybackMemory(
    memoryDao: PlaybackMemoryDao,
    mediaId: Long,
    pos: Long,
    dur: Long,
    playbackSpeed: Float,
    aspectMode: AspectMode,
    loopMode: LoopMode,
    onSavePlaybackPosition: ((Long, Long) -> Unit)?,
    onSaveFullPlaybackPosition: ((Long, Long, Long) -> Unit)?,
    onSavePlaybackState: ((Long, Long, Long, Float, Int) -> Unit)?
) {
    val existing = memoryDao.get(mediaId)
    val finished = ResumePolicy.shouldMarkFinished(pos, dur)
    val savedPos = if (finished) 0L else pos
    memoryDao.upsert(
        PlaybackMemoryEntity(
            mediaId = mediaId,
            positionMs = savedPos,
            durationMs = dur,
            finished = finished,
            speed = playbackSpeed,
            aspectMode = aspectMode.ordinal,
            audioTrackId = existing?.audioTrackId,
            subtitleTrackId = existing?.subtitleTrackId,
            subtitleOffsetMs = existing?.subtitleOffsetMs ?: 0L,
            loopMode = loopMode.ordinal,
            updatedAt = System.currentTimeMillis()
        )
    )
    onSavePlaybackPosition?.invoke(mediaId, savedPos)
    onSaveFullPlaybackPosition?.invoke(mediaId, savedPos, dur)
    onSavePlaybackState?.invoke(mediaId, savedPos, dur, playbackSpeed, loopMode.ordinal)
}

@Composable
fun VideoPlayerLifecycleEffects(
    context: Context,
    activity: Activity?,
    messenger: TransientMessenger,
    windowControls: WindowControls?,
    controlsVisible: Boolean,
    isPlaying: Boolean,
    getPlayer: () -> ExoPlayer?,
    getLoopController: () -> LoopController?,
    eqManager: PlayerEqualizerManager,
    onEqStateChanged: (EqUiState) -> Unit,
    onPositionTick: (Long, Long, Long) -> Unit,
    onPersistPosition: (Long, Long) -> Unit
) {
    DisposableEffect(Unit) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val headphoneGuard = HeadphoneGuard(
            ctx = context,
            playerProvider = getPlayer,
            messenger = messenger,
            enabled = { true },
            onResetBoost = { onEqStateChanged(eqManager.disableBoostOnDisconnect()) }
        ).also { it.start() }
        val lockGuard = PhoneLockGuard(context) {
            getPlayer()?.pause()
            getPlayer()?.let { onPersistPosition(it.currentPosition, it.duration) }
        }.also { it.start() }

        onDispose {
            headphoneGuard.stop()
            lockGuard.stop()
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            windowControls?.restore()
            getPlayer()?.let { onPersistPosition(it.currentPosition, it.duration) }
            eqManager.release()
            getPlayer()?.release()
        }
    }

    LaunchedEffect(controlsVisible, isPlaying) {
        while (isActive) {
            getPlayer()?.let { player ->
                val pos = player.currentPosition
                val dur = player.duration.coerceAtLeast(0L)
                onPositionTick(pos, dur, player.bufferedPosition)
                getLoopController()?.onTick(pos)
            }
            val isAbLoop = getLoopController()?.mode == LoopMode.AB
            delay(if (controlsVisible || isAbLoop) 200L else 1000L)
        }
    }

    LaunchedEffect(isPlaying) {
        while (isActive && isPlaying) {
            delay(ResumePolicy.SAVE_EVERY_MS)
            getPlayer()?.let { p -> if (p.duration > 0) onPersistPosition(p.currentPosition, p.duration) }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun BoxScope.VideoPlayerStageSurface(
    exoPlayer: ExoPlayer?,
    aspectMode: AspectMode,
    isLocked: Boolean,
    zoomScale: Float,
    panOffset: Offset,
    effectiveDismissY: Float,
    dismissProgress: Float,
    isDraggingDismiss: Boolean,
    dismissDragY: Float,
    passedDismissThreshold: Boolean,
    isWatermarkEnabled: Boolean,
    gestureCallbacks: GestureCallbacks
) {
    val skipSec = com.example.security.LocalVaultCustomization.current.extras.doubleTapSkipSec
    GestureLayer(
        cfg = GestureConfig(doubleTapSeekSec = skipSec, longPressSpeed = 2f, swipeDownDismiss = !isLocked && zoomScale <= 1.05f),
        enabled = !isLocked,
        cb = gestureCallbacks,
        modifier = Modifier.fillMaxSize().graphicsLayer {
            translationY = effectiveDismissY
            val dismissScale = 1f - (dismissProgress * 0.14f)
            scaleX = dismissScale; scaleY = dismissScale
        }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply { useController = false; this.player = exoPlayer; setKeepContentOnPlayerReset(true) }
            },
            update = { view ->
                view.player = exoPlayer
                view.resizeMode = when (aspectMode) {
                    AspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                }
            },
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = zoomScale; scaleY = zoomScale; translationX = panOffset.x; translationY = panOffset.y
            }
        )
        if (isWatermarkEnabled) WatermarkOverlay()
    }

    if (isDraggingDismiss && dismissDragY > 18f) {
        VideoDismissPullPill(
            passedThreshold = passedDismissThreshold,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}
