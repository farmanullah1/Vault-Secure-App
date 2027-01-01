package com.example.ui.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.core.DiagLog
import com.example.data.model.MediaBookmarkEntity
import com.example.data.model.MediaClipUri
import com.example.data.model.VaultMediaItem
import com.example.security.VaultMediaDataSourceFactory
import com.example.ui.components.VideoTrimDialog
import com.example.ui.theme.VColor

@OptIn(UnstableApi::class)
fun buildVideoRenderersFactory(
    context: Context,
    mode: DecoderMode
): DefaultRenderersFactory {
    return DefaultRenderersFactory(context)
        .setEnableDecoderFallback(true)
        .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
        .setMediaCodecSelector(
            when (mode) {
                DecoderMode.AUTO -> MediaCodecSelector.DEFAULT
                DecoderMode.HW -> MediaCodecSelector { mime, sec, tun ->
                    MediaCodecSelector.DEFAULT.getDecoderInfos(mime, sec, tun).filter { it.hardwareAccelerated }
                }
                DecoderMode.SW -> MediaCodecSelector { mime, sec, tun ->
                    MediaCodecSelector.DEFAULT.getDecoderInfos(mime, sec, tun).sortedBy { it.hardwareAccelerated }
                }
            }
        )
}

fun buildVideoGestureCallbacks(
    isLocked: () -> Boolean,
    isControlsVisible: () -> Boolean,
    hideControls: () -> Unit,
    pokeControls: () -> Unit,
    getPlayer: () -> ExoPlayer?,
    showHud: (Hud) -> Unit,
    cycleAspectMode: () -> AspectMode,
    getPlaybackSpeed: () -> Float,
    saveSpeedBeforeLongPress: (Float) -> Unit,
    getSpeedBeforeLongPress: () -> Float,
    getWindowControls: () -> WindowControls?,
    isLoudnessBoosted: () -> Boolean,
    onSetVolumeBoost: (Boolean) -> Unit,
    onPinchZoomPan: (Float, Offset) -> Unit,
    onDismissDrag: (Float) -> Unit,
    onDismissEnd: () -> Unit
): GestureCallbacks = object : GestureCallbacks {
    override fun onTap() {
        if (isLocked()) showHud(Hud.Text("Locked · Long-press the lock to unlock"))
        else if (isControlsVisible()) hideControls()
        else pokeControls()
    }

    override fun onDoubleTap(zone: Int) {
        if (isLocked()) return
        pokeControls()
        val player = getPlayer() ?: return
        val skipSec = com.example.security.VaultCustomizationStore.current.extras.doubleTapSkipSec
        val skipMs = skipSec * 1000L
        when (zone) {
            0 -> {
                val target = (player.currentPosition - skipMs).coerceAtLeast(0L)
                player.seekTo(target)
                showHud(Hud.Text("−$skipSec s"))
            }
            2 -> {
                val target = (player.currentPosition + skipMs).coerceAtMost(player.duration.coerceAtLeast(0L))
                player.seekTo(target)
                showHud(Hud.Text("+$skipSec s"))
            }
            else -> {
                val nextAspect = cycleAspectMode()
                showHud(Hud.Text("Aspect: ${nextAspect.label}"))
            }
        }
    }

    override fun onLongPressStart() {
        if (isLocked()) return
        val player = getPlayer() ?: return
        saveSpeedBeforeLongPress(getPlaybackSpeed())
        player.setPlaybackSpeed(2.0f)
        showHud(Hud.Speed(2.0f))
    }

    override fun onLongPressEnd() {
        if (isLocked()) return
        val player = getPlayer() ?: return
        val prev = getSpeedBeforeLongPress()
        player.setPlaybackSpeed(prev)
        showHud(Hud.Speed(prev))
    }

    override fun onSeekDrag(dxPx: Float, widthPx: Float) {
        if (isLocked()) return
        val player = getPlayer() ?: return
        val dur = player.duration.coerceAtLeast(0L)
        if (dur <= 0) return
        val delta = ((dxPx / widthPx) * 90_000L).toLong()
        val target = (player.currentPosition + delta).coerceIn(0L, dur)
        player.seekTo(target)
        showHud(Hud.Seek(target, delta))
    }

    override fun onBrightnessDrag(dyPx: Float, heightPx: Float) {
        if (isLocked() || !com.example.security.VaultCustomizationStore.current.extras.swipeBrightnessVolumeEnabled) return
        val newB = getWindowControls()?.addBrightness(-dyPx / heightPx) ?: return
        showHud(Hud.Brightness(newB))
    }

    override fun onVolumeDrag(dyPx: Float, heightPx: Float) {
        if (isLocked() || !com.example.security.VaultCustomizationStore.current.extras.swipeBrightnessVolumeEnabled) return
        val win = getWindowControls() ?: return
        val currentVolFrac = win.volumeFraction()
        val boosted = isLoudnessBoosted()
        if (-dyPx > 0 && currentVolFrac >= 0.99f && !boosted) {
            onSetVolumeBoost(true)
        } else if (-dyPx < 0 && boosted) {
            onSetVolumeBoost(false)
        } else {
            val newV = win.addVolume(-dyPx / heightPx)
            showHud(Hud.Volume(newV, isBoosted = isLoudnessBoosted()))
        }
    }

    override fun onPinch(zoom: Float, pan: Offset) {
        if (isLocked()) return
        onPinchZoomPan(zoom, pan)
    }

    override fun onDismissDrag(totalDyPx: Float) = onDismissDrag(totalDyPx)
    override fun onDismissEnd() = onDismissEnd()
    override fun onGestureEnd() {}
}

@Composable
fun VideoDismissPullPill(
    passedThreshold: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(top = 18.dp)
            .clip(CircleShape)
            .background(if (passedThreshold) VColor.AccentSolid.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.72f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = if (passedThreshold) "Release to close" else "Pull down to close",
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun VideoExternalSubtitleBanner(
    text: String,
    controlsVisible: Boolean,
    isLocked: Boolean,
    bottomClearance: Dp = 172.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.78f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 24.dp, end = 24.dp, bottom = if (controlsVisible && !isLocked) bottomClearance else 28.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun VideoPlayerModalsHost(
    currentItem: VaultMediaItem,
    currentPosition: Long,
    totalDuration: Long,
    showTrimDialog: Boolean,
    onDismissTrim: () -> Unit,
    onSaveClip: (Long, Long, String) -> Unit,
    showTrackSheet: Boolean,
    currentTracks: Tracks,
    hasExternalSubtitles: Boolean,
    externalSubLabel: String?,
    subOffsetMs: Long,
    onSelectAudioTrack: (TrackSelectionOverride, String) -> Unit,
    onDisableSubtitles: () -> Unit,
    onSelectSubtitleTrack: (TrackSelectionOverride, String) -> Unit,
    onLoadExternalSubtitle: () -> Unit,
    onAdjustSubOffset: (Long) -> Unit,
    onDismissTrackSheet: () -> Unit,
    showEqualizerSheet: Boolean,
    eqUiState: EqUiState,
    onSelectEqPreset: (EqPreset) -> Unit,
    onEqBandChange: (Int, Float) -> Unit,
    onToggleLoudnessBoost: (Boolean) -> Unit,
    onDismissEqualizerSheet: () -> Unit,
    showBookmarksSheet: Boolean,
    bookmarks: List<MediaBookmarkEntity>,
    onAddBookmark: (Long, String) -> Unit,
    onSeekToBookmark: (Long) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onDismissBookmarksSheet: () -> Unit
) {
    if (showTrimDialog) {
        VideoTrimDialog(
            item = currentItem,
            totalDurationMs = if (totalDuration > 0) totalDuration else currentItem.durationMs,
            onDismiss = onDismissTrim,
            onSaveClip = onSaveClip
        )
    }

    if (showTrackSheet) {
        VideoTrackSelectorSheet(
            currentTracks = currentTracks,
            hasExternalSubtitles = hasExternalSubtitles,
            externalSubLabel = externalSubLabel,
            subOffsetMs = subOffsetMs,
            onSelectAudioTrack = onSelectAudioTrack,
            onDisableSubtitles = onDisableSubtitles,
            onSelectSubtitleTrack = onSelectSubtitleTrack,
            onLoadExternalSubtitle = onLoadExternalSubtitle,
            onAdjustSubOffset = onAdjustSubOffset,
            onDismiss = onDismissTrackSheet
        )
    }

    if (showEqualizerSheet) {
        PlayerEqualizerSheet(
            state = eqUiState,
            onSelectPreset = onSelectEqPreset,
            onBandChange = onEqBandChange,
            onToggleLoudnessBoost = onToggleLoudnessBoost,
            onDismiss = onDismissEqualizerSheet
        )
    }

    if (showBookmarksSheet) {
        PlayerBookmarksSheet(
            currentPositionMs = currentPosition,
            bookmarks = bookmarks,
            onAddBookmark = onAddBookmark,
            onSeekTo = onSeekToBookmark,
            onDeleteBookmark = onDeleteBookmark,
            onDismiss = onDismissBookmarksSheet
        )
    }
}

@OptIn(UnstableApi::class)
fun createVaultVideoPlayer(
    context: Context,
    item: VaultMediaItem,
    decoderMode: DecoderMode,
    onLoopCreated: (LoopController) -> Unit,
    onReady: (ExoPlayer, Long) -> Unit,
    onEnded: (Long, Long) -> Unit,
    onIsPlayingChanged: (Boolean, Long, Long) -> Unit,
    onTracksChanged: (Tracks) -> Unit,
    onError: (String) -> Unit
): Pair<ExoPlayer, LoopController> {
    val player = ExoPlayer.Builder(context, buildVideoRenderersFactory(context, decoderMode))
        .setMediaSourceFactory(DefaultMediaSourceFactory(VaultMediaDataSourceFactory(context)))
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    val loop = LoopController(player)
    onLoopCreated(loop)

    val parsedClip = MediaClipUri.parse(item.uriString)
    val mediaUri = Uri.parse(parsedClip.baseUriString)
    val mediaItem = if (parsedClip.isClipped && parsedClip.clipStartMs != null) {
        val clipBuilder = MediaItem.ClippingConfiguration.Builder().setStartPositionMs(parsedClip.clipStartMs)
        if (parsedClip.clipEndMs != null) clipBuilder.setEndPositionMs(parsedClip.clipEndMs)
        MediaItem.Builder().setUri(mediaUri).setClippingConfiguration(clipBuilder.build()).build()
    } else {
        MediaItem.fromUri(mediaUri)
    }
    player.setMediaItem(mediaItem)
    player.prepare()

    player.addListener(object : Player.Listener {
        override fun onPlaybackStateChanged(state: Int) {
            if (state == Player.STATE_READY) {
                onReady(player, player.duration.coerceAtLeast(0L))
            } else if (state == Player.STATE_ENDED) {
                if (!loop.onEnded()) onEnded(player.currentPosition, player.duration)
            }
        }

        override fun onIsPlayingChanged(playing: Boolean) {
            onIsPlayingChanged(playing, player.currentPosition, player.duration)
        }

        override fun onTracksChanged(tracks: Tracks) = onTracksChanged(tracks)

        override fun onPlayerError(error: PlaybackException) {
            val isDecoder = error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED
            val tag = if (isDecoder) "VideoDecoder" else "VideoPlayer"
            val detail = if (isDecoder) {
                "Decoder failure (${error.errorCodeName}) id=${item.id} mode=${decoderMode.name}"
            } else {
                "Playback failed id=${item.id}"
            }
            DiagLog.e(tag, detail, error)
            onError("Playback error: ${error.localizedMessage ?: "Codec or source issue"}")
        }
    })
    return player to loop
}

@Composable
fun BoxScope.VideoPlayerStageOverlays(
    isInPip: Boolean,
    isLocked: Boolean,
    showEndCard: Boolean,
    hasNext: Boolean,
    errorMessage: String?,
    canTrySwDecoder: Boolean,
    controlsVisible: Boolean,
    currentPosition: Long,
    externalSubCues: List<Cue>,
    subOffsetMs: Long,
    hud: Hud?,
    subtitleBottomClearance: Dp = 172.dp,
    onTapWhileLocked: () -> Unit,
    onUnlock: () -> Unit,
    onReplay: () -> Unit,
    onNext: () -> Unit,
    onDone: () -> Unit,
    onRetryError: () -> Unit,
    onTrySwDecoder: () -> Unit,
    onErrorBack: () -> Unit,
    resumeChipContent: @Composable () -> Unit
) {
    if (!isInPip) {
        resumeChipContent()

        if (externalSubCues.isNotEmpty()) {
            val activeCue = androidx.compose.runtime.remember(externalSubCues, currentPosition, subOffsetMs) {
                SubtitleParser.activeCue(externalSubCues, currentPosition, subOffsetMs)
            }
            if (activeCue != null) {
                VideoExternalSubtitleBanner(
                    text = activeCue.text,
                    controlsVisible = controlsVisible,
                    isLocked = isLocked,
                    bottomClearance = subtitleBottomClearance,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        Box(
            Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = if (controlsVisible && !isLocked) 74.dp else 20.dp)
        ) {
            PlayerHudView(hud)
        }
    }

    if (isLocked && !isInPip) {
        VideoLockOverlay(
            onTapWhileLocked = onTapWhileLocked,
            onUnlock = onUnlock
        )
    }

    if (showEndCard) {
        VideoEndCardOverlay(
            hasNext = hasNext,
            onReplay = onReplay,
            onNext = onNext,
            onDone = onDone
        )
    }

    errorMessage?.let { currentError ->
        VideoErrorOverlay(
            errorMessage = currentError,
            canTrySwDecoder = canTrySwDecoder,
            onRetry = onRetryError,
            onTrySwDecoder = onTrySwDecoder,
            onBack = onErrorBack
        )
    }
}

