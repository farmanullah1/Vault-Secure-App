# Private Vault — PART 2 (G–K) — REFERENCE CODE: video player, audio player, photo viewer, thumbnails, tests

> **What is in this file:** Sections G–K of the Code Pack: complete video player (controller, gestures, HUD, seek bar, screen), audio player and service, photo viewer, thumbnails for hidden files, named tests, owner device script. Same rules as file 02.
>
> **Reference map (this file belongs to a set of numbered files):** "Part 1" / "Spec v6" / "v6 §N" → **01**. "Part 2" / "Code Pack" (sections A–F) → **02**; (sections G–K) → **03**. "Part 2B" / "X-n" / "2B.n" → **04**. "Part 02", "Part 03", "Part 04", "file 05", "file 06" → the files with those numbers (05 = app foundation code, 06 = screens code). "Part 3" / "v5 §N" / "v5 Appendix" → **07a** (§0–30), **07b** (§31–41), **07c** (§42–49), **07d** (§50–59, Appendix A–B), **07e** (Appendix C–E). "Part 4" / "up_in_till_now" → **08**. Anything that says "attach these files" or "give this entire file" is obsolete: follow **00_START_HERE.md**.
> **Precedence when two files disagree:** 01 > 04 > 05/06 > 02/03 > 07a–e > 08.

---

## G. Video player (complete reference)

### G1 `GestureConfig` and `SwipeClassifier` (thresholds from v5 §42.3)
```kotlin
data class GestureConfig(
    val edgeIgnoreDp: Float = 24f, val deadZoneDp: Float = 24f, val axisRatio: Float = 1.5f,
    val doubleTapSeekSec: Int = 10, val longPressSpeed: Float = 2f, val brightness: Boolean = true,
    val volume: Boolean = true, val seek: Boolean = true, val zoom: Boolean = true
)

sealed interface Swipe {
    data object None : Swipe
    data class Vertical(val leftHalf: Boolean) : Swipe
    data object Horizontal : Swipe
}

class SwipeClassifier(private val slopPx: Float, private val deadZonePx: Float, private val axisRatio: Float = 1.5f) {
    private var horizontal: Boolean? = null
    fun classify(totalDx: Float, totalDy: Float, startX: Float, widthPx: Float): Swipe {
        if (hypot(totalDx, totalDy) < max(slopPx, deadZonePx)) return Swipe.None
        if (horizontal == null) horizontal = when {
            abs(totalDx) > abs(totalDy) * axisRatio -> true
            abs(totalDy) > abs(totalDx) * axisRatio -> false
            else -> return Swipe.None
        }
        return if (horizontal == true) Swipe.Horizontal else Swipe.Vertical(startX < widthPx / 2f)
    }
}
```

### G2 `VideoPlayerController` (owns ExoPlayer, resume, loop, guards)
```kotlin
class VideoPlayerController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val memory: PlaybackMemoryDao,
    private val settings: PlayerSettings,           // exposes resumeMode, decoder, defaults
    private val messenger: TransientMessenger
) {
    val player: ExoPlayer = ExoPlayer.Builder(context, renderersFactory(settings.decoder))
        .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
        .setHandleAudioBecomingNoisy(true).build()

    var state by mutableStateOf(VideoUiState()); private set
    private var mediaId = 0L
    private var saveJob: Job? = null
    private val loop = LoopController(player)         // v5 Appendix C.7 (counted loop = total plays incl. first)
    private var enhancer: LoudnessEnhancer? = null

    private fun renderersFactory(mode: DecoderMode) = DefaultRenderersFactory(context)
        .setEnableDecoderFallback(true)
        .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
        .setMediaCodecSelector(when (mode) {
            DecoderMode.AUTO -> MediaCodecSelector.DEFAULT
            DecoderMode.HW -> MediaCodecSelector { mime, sec, tun -> MediaCodecSelector.DEFAULT.getDecoderInfos(mime, sec, tun).filter { it.hardwareAccelerated } }
            DecoderMode.SW -> MediaCodecSelector { mime, sec, tun -> MediaCodecSelector.DEFAULT.getDecoderInfos(mime, sec, tun).sortedBy { it.hardwareAccelerated } }
        })

    fun load(item: MediaItemRef, queue: List<MediaItemRef>, startIndex: Int) {
        mediaId = item.id
        player.setMediaItems(queue.map { MediaItem.fromUri(it.documentUri) }, startIndex, C.TIME_UNSET)
        player.prepare()
        scope.launch {
            val saved = memory.get(item.id)
            val resumeAt = ResumePolicy.resumePosition(saved, item.durationMs)
            when {
                resumeAt != null && settings.resumeMode != ResumeMode.NEVER -> {
                    player.seekTo(resumeAt)
                    state = state.copy(resumeChip = ResumeChipState(resumeAt, settings.resumeMode))
                }
            }
            saved?.let { player.setPlaybackSpeed(it.speed) }
            player.playWhenReady = true
        }
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(s: Int) {
                state = state.copy(isBuffering = s == Player.STATE_BUFFERING, ended = s == Player.STATE_ENDED)
                if (s == Player.STATE_ENDED && !loop.onEnded()) {
                    persistNow(); state = state.copy(showEndCard = true)
                }
            }
            override fun onIsPlayingChanged(p: Boolean) {
                state = state.copy(isPlaying = p)
                if (p) startSaving() else { saveJob?.cancel(); persistNow() }
            }
            override fun onPlayerError(e: PlaybackException) {
                state = state.copy(error = mapError(e))          // real reason + Retry + Open with…
            }
            override fun onVideoSizeChanged(v: VideoSize) { state = state.copy(videoWidth = v.width, videoHeight = v.height) }
        })
    }

    private fun startSaving() {
        saveJob?.cancel()
        saveJob = scope.launch {
            while (isActive) { delay(ResumePolicy.SAVE_EVERY_MS); persistNow() }
        }
    }
    fun persistNow() {
        val pos = player.currentPosition; val dur = player.duration.takeIf { it > 0 } ?: return
        val id = mediaId
        scope.launch { persistResume(id, pos, dur) }               // F3
    }
    fun startOver() { player.seekTo(0); state = state.copy(resumeChip = null) }
    fun dismissResumeChip() { state = state.copy(resumeChip = null) }

    fun togglePlay() { if (player.isPlaying) player.pause() else player.play() }
    fun seekBy(ms: Long) { player.seekTo((player.currentPosition + ms).coerceIn(0, player.duration.coerceAtLeast(0))) }
    fun setSpeed(s: Float) { player.setPlaybackSpeed(s); state = state.copy(speed = s) }
    fun setLoop(mode: LoopMode) { loop.mode = mode; loop.apply(); state = state.copy(loop = mode) }

    /** Volume 0..1 uses the stream; >1 uses LoudnessEnhancer up to +6 dB steps (labelled "Boost"). */
    fun setBoost(enabled: Boolean, gainMb: Int = 600) {
        runCatching {
            if (enhancer == null) enhancer = LoudnessEnhancer(player.audioSessionId)
            enhancer?.setTargetGain(if (enabled) gainMb else 0); enhancer?.enabled = enabled
        }.onFailure { messenger.show("Volume boost is not available on this device", isError = true) }
    }
    fun resetBoostOnDisconnect() { setBoost(false) }

    fun release() {
        persistNow(); saveJob?.cancel(); runCatching { enhancer?.release() }; player.release()
    }
}

data class ResumeChipState(val positionMs: Long, val mode: ResumeMode)
data class VideoUiState(
    val isPlaying: Boolean = false, val isBuffering: Boolean = false, val ended: Boolean = false,
    val showEndCard: Boolean = false, val speed: Float = 1f, val loop: LoopMode = LoopMode.OFF,
    val aspect: AspectMode = AspectMode.FIT, val videoWidth: Int = 0, val videoHeight: Int = 0,
    val resumeChip: ResumeChipState? = null, val error: PlayerError? = null,
    val locked: Boolean = false, val controlsVisible: Boolean = true
)
enum class AspectMode { FIT, FILL, STRETCH, ORIGINAL }   // FIT=letterbox, FILL=crop(ZOOM), STRETCH=FILL, ORIGINAL=100 %
enum class DecoderMode { AUTO, HW, SW }
```
Notes: `MediaCodecSelector` lambda and `hardwareAccelerated` field names are `UNVERIFIED API` for the pinned Media3 — if they differ, use `MediaCodecUtil.getDecoderInfos` and the `MediaCodecInfo.hardwareAccelerated` property; the fallback is to keep only `AUTO` and hide the chip (never a dead chip). `persistResume` = F3 function. `mapError` returns `PlayerError(category, messageKey, canOpenExternally = true)` (v5 §38).

### G3 Guards (headphone, phone lock) — use v5 Appendix C.9 and C.10 verbatim
Create both with the controller; call `controller.resetBoostOnDisconnect()` and `controller.persistNow()` from the headphone `silence()`, and `controller.persistNow()` + `pause()` from the phone-lock receiver. Each shows a transient popup through `TransientMessenger` (3.5 s) with the strings of v5 Appendix D.

### G4 `GestureLayer`
```kotlin
interface GestureCallbacks {
    fun onTap(); fun onDoubleTap(zone: Int)                    // zone 0 left, 1 center, 2 right
    fun onLongPressStart(); fun onLongPressEnd()
    fun onSeekDrag(dxPx: Float, widthPx: Float)                // horizontal scrub
    fun onBrightnessDrag(dyPx: Float, heightPx: Float)         // left half vertical
    fun onVolumeDrag(dyPx: Float, heightPx: Float)             // right half vertical
    fun onPinch(zoom: Float, pan: Offset)
    fun onGestureEnd()
}

@Composable
fun GestureLayer(cfg: GestureConfig, enabled: Boolean, cb: GestureCallbacks, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    var longPressing by remember { mutableStateOf(false) }
    Box(modifier
        .pointerInput(enabled, cfg) {
            if (!enabled) return@pointerInput
            detectTapGestures(
                onTap = { cb.onTap() },
                onDoubleTap = { o -> cb.onDoubleTap(when { o.x < size.width / 3f -> 0; o.x > size.width * 2f / 3f -> 2; else -> 1 }) },
                onLongPress = { longPressing = true; cb.onLongPressStart() },
                onPress = { tryAwaitRelease(); if (longPressing) { longPressing = false; cb.onLongPressEnd() } }
            )
        }
        .pointerInput(enabled, cfg) {
            if (!enabled) return@pointerInput
            val edge = cfg.edgeIgnoreDp.dp.toPx()
            val dead = cfg.deadZoneDp.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (down.position.x < edge || down.position.x > size.width - edge) return@awaitEachGesture   // system back-gesture zone
                val cls = SwipeClassifier(viewConfiguration.touchSlop, dead, cfg.axisRatio)
                var total = Offset.Zero
                while (true) {
                    val ev = awaitPointerEvent()
                    val pressed = ev.changes.count { it.pressed }
                    if (pressed == 0) break
                    if (pressed >= 2 && cfg.zoom) {
                        cb.onPinch(ev.calculateZoom(), ev.calculatePan()); ev.changes.forEach { it.consume() }; continue
                    }
                    val c = ev.changes.first()
                    val d = c.positionChange(); total += d
                    when (val s = cls.classify(total.x, total.y, down.position.x, size.width.toFloat())) {
                        Swipe.None -> {}
                        Swipe.Horizontal -> { if (cfg.seek) { cb.onSeekDrag(d.x, size.width.toFloat()); c.consume() } }
                        is Swipe.Vertical -> {
                            if (s.leftHalf && cfg.brightness) { cb.onBrightnessDrag(d.y, size.height.toFloat()); c.consume() }
                            else if (!s.leftHalf && cfg.volume) { cb.onVolumeDrag(d.y, size.height.toFloat()); c.consume() }
                        }
                    }
                }
                cb.onGestureEnd()
            }
        }, content = content)
}
```

### G5 Brightness, volume, HUD helpers
```kotlin
class WindowControls(private val activity: Activity) {
    private val am = activity.getSystemService(AudioManager::class.java)
    private val original = activity.window.attributes.screenBrightness
    var brightness = (if (original >= 0) original else 0.5f)
    fun addBrightness(delta: Float): Float {
        brightness = (brightness + delta).coerceIn(0.02f, 1f)
        activity.window.attributes = activity.window.attributes.apply { screenBrightness = brightness }
        return brightness
    }
    fun restore() { activity.window.attributes = activity.window.attributes.apply { screenBrightness = original } }
    fun volumeFraction(): Float = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    fun addVolume(delta: Float): Float {
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val f = (volumeFraction() + delta).coerceIn(0f, 1f)
        runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, (f * max).roundToInt(), 0) }   // SecurityException in DND: ignore
        return f
    }
}
sealed interface Hud { data class Brightness(val f: Float) : Hud; data class Volume(val f: Float) : Hud
    data class Seek(val targetMs: Long, val deltaMs: Long) : Hud; data class Speed(val s: Float) : Hud; data class Zoom(val z: Float) : Hud; data class Text(val t: String) : Hud }

@Composable
fun PlayerHudView(hud: Hud?) {          // hud is cleared 600 ms after the gesture ends (state holder does the delay)
    AnimatedVisibility(hud != null, enter = fadeIn(tween(100)), exit = fadeOut(tween(Motion.HUD_FADE_MS))) {
        val h = hud ?: return@AnimatedVisibility
        GlassPanel(radius = 16.dp) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                when (h) {
                    is Hud.Brightness -> { Icon(Icons.Rounded.BrightnessMedium, null, tint = Color.White); Text("  ${(h.f * 100).roundToInt()} %", color = Color.White) }
                    is Hud.Volume -> { Icon(Icons.Rounded.VolumeUp, null, tint = Color.White); Text("  ${(h.f * 100).roundToInt()} %", color = Color.White) }
                    is Hud.Seek -> Text("${formatDuration(h.targetMs)}  (${if (h.deltaMs >= 0) "+" else "−"}${formatDuration(abs(h.deltaMs))})", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    is Hud.Speed -> Text("${h.s}×", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    is Hud.Zoom -> Text("Zoom ${(h.z * 100).roundToInt()} %", color = Color.White)
                    is Hud.Text -> Text(h.t, color = Color.White)
                }
            }
        }
    }
}
```
HUD is a transient popup: it fades **600 ms after the gesture**, which is within the "popups ≤ 3.5 s" rule; message-type popups (headphone stop, locked, errors) go through `TransientMessenger` or `PlayerPopup` (G6).

### G6 `PlayerPopup` (in-player messages, same 3.5 s rule)
```kotlin
@Composable
fun PlayerPopupHost(messenger: TransientMessenger, modifier: Modifier = Modifier) =
    TransientHost(messenger, modifier, bottomPadding = 140.dp)     // above the player bottom bar
```

### G7 Seek bar with buffered bar, A-B markers and preview time
```kotlin
@Composable
fun PlayerSeekBar(positionMs: Long, durationMs: Long, bufferedMs: Long, a: Long, b: Long,
                  onSeekStart: () -> Unit, onSeek: (Long) -> Unit, onSeekEnd: (Long) -> Unit, modifier: Modifier = Modifier) {
    var dragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableFloatStateOf(0f) }
    val frac = if (durationMs > 0) positionMs.toFloat() / durationMs else 0f
    val shown = if (dragging) dragFrac else frac
    val thick by animateDpAsState(if (dragging) 12.dp else 6.dp, label = "thick")
    BoxWithConstraints(modifier.fillMaxWidth().height(48.dp)           // 48 dp touch height
        .pointerInput(durationMs) {
            detectTapGestures { o -> val f = (o.x / size.width).coerceIn(0f, 1f); onSeekEnd((f * durationMs).toLong()) }
        }
        .pointerInput(durationMs) {
            detectHorizontalDragGestures(
                onDragStart = { o -> dragging = true; dragFrac = (o.x / size.width).coerceIn(0f, 1f); onSeekStart() },
                onHorizontalDrag = { c, _ -> dragFrac = (c.position.x / size.width).coerceIn(0f, 1f); onSeek((dragFrac * durationMs).toLong()) },
                onDragEnd = { dragging = false; onSeekEnd((dragFrac * durationMs).toLong()) },
                onDragCancel = { dragging = false })
        }, contentAlignment = Alignment.CenterStart) {
        Box(Modifier.fillMaxWidth().height(thick).clip(RoundedCornerShape(50)).background(Color(0x33FFFFFF)))
        if (durationMs > 0) Box(Modifier.fillMaxWidth((bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f)).height(thick).clip(RoundedCornerShape(50)).background(Color(0x55FFFFFF)))
        if (a >= 0 && b > a && durationMs > 0) Box(Modifier.offset(x = maxWidth * (a.toFloat() / durationMs)).width(maxWidth * ((b - a).toFloat() / durationMs)).height(thick).background(VColor.AccentB.copy(alpha = 0.5f)))
        Box(Modifier.fillMaxWidth(shown).height(thick).clip(RoundedCornerShape(50)).background(Color.White))
        Box(Modifier.offset(x = maxWidth * shown - 8.dp).size(if (dragging) 24.dp else 16.dp).clip(CircleShape).background(Color.White))
    }
}
```
The `detectTapGestures` + `detectHorizontalDragGestures` pair is fine on one node. The bar declares a system-gesture exclusion: `.systemGestureExclusion()` from `androidx.compose.foundation`.

### G8 `VideoPlayerScreen` (assembly)
```kotlin
@Composable
fun VideoPlayerScreen(args: VideoArgs, container: AppContainer, onClose: () -> Unit) {
    val ctx = LocalContext.current; val activity = ctx as Activity
    val scope = rememberCoroutineScope()
    val controller = remember { VideoPlayerController(ctx, scope, container.db.playbackMemoryDao(), container.playerSettings, container.messenger) }
    val win = remember { WindowControls(activity) }
    val s = controller.state
    var hud by remember { mutableStateOf<Hud?>(null) }
    var pos by remember { mutableLongStateOf(0L) }; var dur by remember { mutableLongStateOf(0L) }; var buf by remember { mutableLongStateOf(0L) }
    var zoom by remember { mutableFloatStateOf(1f) }; var pan by remember { mutableStateOf(Offset.Zero) }
    var hudJob by remember { mutableStateOf<Job?>(null) }
    var hideJob by remember { mutableStateOf<Job?>(null) }
    var speedBefore by remember { mutableFloatStateOf(1f) }

    fun showHud(h: Hud) { hud = h; hudJob?.cancel(); hudJob = scope.launch { delay(600); hud = null } }
    fun poke() {                                          // show controls and restart the 3 s hide timer
        controller.state = controller.state.copy(controlsVisible = true)
        hideJob?.cancel()
        hideJob = scope.launch { delay(Motion.CONTROLS_HIDE_MS); if (controller.player.isPlaying) controller.state = controller.state.copy(controlsVisible = false) }
    }

    DisposableEffect(Unit) {
        controller.load(args.item, args.queue, args.startIndex)
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val hp = HeadphoneGuard(ctx, controller.player, { container.playerSettings.headphoneGuard }).also { it.start() }
        val pl = PhoneLockGuard(ctx, { PlaybackKind.VIDEO }, container.playerSettings.pauseOnPhoneLock).also { it.start() }
        onDispose {
            hp.stop(); pl.stop(); win.restore()
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller.release()
        }
    }
    // position ticker: 4 Hz while visible, never when hidden
    LaunchedEffect(s.controlsVisible, s.isPlaying) {
        while (isActive) {
            pos = controller.player.currentPosition; dur = controller.player.duration.coerceAtLeast(0); buf = controller.player.bufferedPosition
            delay(if (s.controlsVisible) 250 else 1000)
        }
    }
    BackHandler { if (s.locked) { /* ignored */ } else onClose() }

    val cb = remember {
        object : GestureCallbacks {
            override fun onTap() { if (controller.state.locked) { showHud(Hud.Text("Locked · long-press the lock to unlock")) } else { if (controller.state.controlsVisible) controller.state = controller.state.copy(controlsVisible = false) else poke() } }
            override fun onDoubleTap(zone: Int) {
                val step = container.playerSettings.doubleTapSeekSec * 1000L
                when (zone) { 0 -> { controller.seekBy(-step); showHud(Hud.Text("−${step / 1000} s")) }
                    2 -> { controller.seekBy(step); showHud(Hud.Text("+${step / 1000} s")) }
                    else -> { controller.state = controller.state.copy(aspect = if (controller.state.aspect == AspectMode.FIT) AspectMode.FILL else AspectMode.FIT)
                        showHud(Hud.Text(controller.state.aspect.name.lowercase().replaceFirstChar { it.uppercase() })) } }
            }
            override fun onLongPressStart() { speedBefore = controller.state.speed; controller.player.setPlaybackSpeed(container.playerSettings.longPressSpeed); showHud(Hud.Speed(container.playerSettings.longPressSpeed)) }
            override fun onLongPressEnd() { controller.player.setPlaybackSpeed(speedBefore); hud = null }
            override fun onSeekDrag(dxPx: Float, widthPx: Float) {
                val d = ((dxPx / widthPx) * 90_000L).toLong()            // full width = 90 s
                val target = (controller.player.currentPosition + d).coerceIn(0, dur)
                controller.player.seekTo(target); showHud(Hud.Seek(target, d))
            }
            override fun onBrightnessDrag(dyPx: Float, heightPx: Float) = showHud(Hud.Brightness(win.addBrightness(-dyPx / heightPx)))
            override fun onVolumeDrag(dyPx: Float, heightPx: Float) = showHud(Hud.Volume(win.addVolume(-dyPx / heightPx)))
            override fun onPinch(z: Float, p: Offset) { zoom = (zoom * z).coerceIn(1f, 4f); pan += p; showHud(Hud.Zoom(zoom)) }
            override fun onGestureEnd() {}
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        GestureLayer(GestureConfig(doubleTapSeekSec = container.playerSettings.doubleTapSeekSec), enabled = !s.locked || true, cb = cb, modifier = Modifier.fillMaxSize()) {
            AndroidView(factory = { c -> PlayerView(c).apply { useController = false; player = controller.player; setKeepContentOnPlayerReset(true) } },
                update = { v -> v.resizeMode = when (s.aspect) { AspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT; AspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL; AspectMode.ORIGINAL -> AspectRatioFrameLayout.RESIZE_MODE_FIT } },
                modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = pan.x; translationY = pan.y })
        }
        // Controls (hidden by default during playback, fade 180 ms)
        AnimatedVisibility(s.controlsVisible && !s.locked, enter = fadeIn(tween(180)), exit = fadeOut(tween(180))) {
            PlayerControls(s, pos, dur, buf, controller, container, onClose, onPoke = ::poke)
        }
        // Resume chip (bottom, above controls)
        s.resumeChip?.let { chip ->
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 150.dp)) {
                ResumeChip(chip.positionMs, chip.mode, onResume = {}, onStartOver = { controller.startOver() }, onDone = { controller.dismissResumeChip() })
            }
        }
        Box(Modifier.align(Alignment.Center)) { PlayerHudView(hud) }
        if (s.locked) LockOverlay { controller.state = controller.state.copy(locked = false) }
        if (s.showEndCard) EndCard(onReplay = { controller.startOver(); controller.player.play(); controller.state = controller.state.copy(showEndCard = false) }, onClose = onClose)
        s.error?.let { ErrorCard(it, onRetry = { controller.player.prepare() }, onExternal = { openWithExternal(ctx, args.item) }, onClose = onClose) }
        PlayerPopupHost(container.messenger)
    }
}
```
`PlayerControls`, `LockOverlay` (long-press 1 s on the lock icon unlocks), `EndCard`, `ErrorCard` are plain composables following v5 §42.1 (top bar: Back, title marquee, decoder chip, subtitles, ⋮; progress row; primary controls Previous · −10 · Play/Pause 72 dp · +10 · Next; quick speed chips 0.5/1/1.25/1.5/2; loop, aspect, rotation, lock rail). Use `playerSafe()` (B3) so nothing sits under the punch-hole or corners. Every control calls `onPoke()` to restart the hide timer. The ⋮ menu contains **Resume behavior (Ask / Always / Never)** that writes `player.video.resume` (RS-03).

### G9 `LoopController` — see v5 Appendix C.7 (counted loop = total plays including the first). Wire `loop.onTick(pos)` in the position ticker when mode is A-B.

### G10 Orientation and PiP
```kotlin
fun Activity.setPlayerOrientation(mode: Orientation) {
    requestedOrientation = when (mode) {
        Orientation.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        Orientation.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        Orientation.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        Orientation.SENSOR -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
    }
}
// Smart default: if videoWidth > videoHeight and setting "Auto-landscape" is on, request SENSOR_LANDSCAPE; restore UNSPECIFIED on exit.
// PiP: v5 Appendix C.12 (off by default; closes and pauses on phone lock).
```

---

## H. Audio player and service

### H1 `PlaybackService` (neutral notification) — v5 Appendix C.14 plus:
```kotlin
// MediaSession callback: restore resume position for long audio (> 20 min) and save every 5 s using F3 (mediaId carried in MediaItem.mediaId).
// Custom commands: loop cycle (Off/One/All) via session.setCustomLayout(...) so lock-screen/Bluetooth controls work.
// The notification title is neutral when privacy.neutralNotifications is on; the in-app UI still shows real names.
```

### H2 Connecting the UI (`MediaController`)
```kotlin
class AudioConnection(private val context: Context) {
    private var future: ListenableFuture<MediaController>? = null
    var controller by mutableStateOf<MediaController?>(null); private set
    fun connect() {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        future = MediaController.Builder(context, token).buildAsync().also { f ->
            f.addListener({ controller = runCatching { f.get() }.getOrNull() }, ContextCompat.getMainExecutor(context))
        }
    }
    fun release() { future?.let { MediaController.releaseFuture(it) }; controller = null }
}
```

### H3 `AudioPlayerScreen` (full player)
```kotlin
@Composable
fun AudioPlayerScreen(conn: AudioConnection, container: AppContainer, onClose: () -> Unit) {
    val c = conn.controller ?: return AudioLoading()
    var pos by remember { mutableLongStateOf(0L) }; var dur by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(c.isPlaying) }; var repeat by remember { mutableIntStateOf(c.repeatMode) }
    var shuffle by remember { mutableStateOf(c.shuffleModeEnabled) }; var meta by remember { mutableStateOf(c.mediaMetadata) }
    DisposableEffect(c) {
        val l = object : Player.Listener {
            override fun onIsPlayingChanged(p: Boolean) { playing = p }
            override fun onRepeatModeChanged(m: Int) { repeat = m }
            override fun onShuffleModeEnabledChanged(s: Boolean) { shuffle = s }
            override fun onMediaMetadataChanged(m: MediaMetadata) { meta = m }
        }
        c.addListener(l); onDispose { c.removeListener(l) }
    }
    LaunchedEffect(c, playing) { while (isActive) { pos = c.currentPosition; dur = c.duration.coerceAtLeast(0); delay(500) } }

    Column(Modifier.fillMaxSize().background(VColor.Bg).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconAction(Icons.Rounded.ArrowBack, "Back", onClose); Spacer(Modifier.weight(1f))
            IconAction(Icons.Rounded.Bedtime, "Sleep timer", { /* open SleepTimerSheet */ })
            IconAction(Icons.Rounded.MoreVert, "More", { /* menu */ })
        }
        Spacer(Modifier.weight(0.4f))
        VinylArt(playing, container.thumbs, meta, Modifier.align(Alignment.CenterHorizontally).fillMaxWidth(0.8f).aspectRatio(1f))   // rotates only while playing and reduce-motion off
        Spacer(Modifier.height(24.dp))
        Text(meta.title?.toString() ?: "Unknown", color = VColor.TextPrimary, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(meta.artist?.toString() ?: "", color = VColor.TextSecondary, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(16.dp))
        PlayerSeekBar(pos, dur, c.bufferedPosition, -1, -1, {}, { c.seekTo(it) }, { c.seekTo(it) })
        Row(Modifier.fillMaxWidth()) { Text(formatDuration(pos), color = VColor.TextSecondary); Spacer(Modifier.weight(1f)); Text(formatDuration(dur), color = VColor.TextSecondary) }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconAction(Icons.Rounded.Shuffle, "Shuffle", { c.shuffleModeEnabled = !shuffle }, tint = if (shuffle) VColor.AccentB else VColor.TextSecondary)
            IconAction(Icons.Rounded.SkipPrevious, "Previous", { c.seekToPreviousMediaItem() })
            Box(Modifier.size(72.dp).clip(CircleShape).background(VColor.Accent).pressable({ if (playing) c.pause() else c.play() }), contentAlignment = Alignment.Center) {
                Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "Pause" else "Play", tint = Color.White, modifier = Modifier.size(36.dp))
            }
            IconAction(Icons.Rounded.SkipNext, "Next", { c.seekToNextMediaItem() })
            IconAction(if (repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, "Repeat",
                { c.repeatMode = when (repeat) { Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE; Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL; else -> Player.REPEAT_MODE_OFF } },
                tint = if (repeat != Player.REPEAT_MODE_OFF) VColor.AccentB else VColor.TextSecondary)
        }
        Spacer(Modifier.height(24.dp))
    }
}
```

### H4 `MiniPlayer` (docked above the bottom bar, hidden when locked)
```kotlin
@Composable
fun MiniPlayer(c: MediaController, onExpand: () -> Unit, modifier: Modifier = Modifier) {
    var playing by remember { mutableStateOf(c.isPlaying) }
    DisposableEffect(c) { val l = object : Player.Listener { override fun onIsPlayingChanged(p: Boolean) { playing = p } }; c.addListener(l); onDispose { c.removeListener(l) } }
    GlassPanel(modifier.fillMaxWidth().height(Dimens.MiniPlayer).padding(horizontal = Dimens.EdgeMargin).pressable(onExpand), radius = 20.dp) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(VColor.Surface3), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.LibraryMusic, null, tint = VColor.Audio) }
            Spacer(Modifier.width(12.dp))
            Text(c.mediaMetadata.title?.toString() ?: "Playing", Modifier.weight(1f), color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconAction(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "Pause" else "Play", { if (playing) c.pause() else c.play() })
            IconAction(Icons.Rounded.Close, "Stop", { c.stop() })
        }
    }
}
```

### H5 Sleep timer with a 10 s fade
```kotlin
class SleepTimer(private val scope: CoroutineScope, private val c: MediaController) {
    private var job: Job? = null
    fun start(minutes: Int) { job?.cancel(); job = scope.launch {
        delay(minutes * 60_000L - 10_000L)
        val v0 = c.volume; repeat(10) { i -> c.volume = v0 * (1f - (i + 1) / 10f); delay(1000) }
        c.pause(); c.volume = v0 } }
    fun cancel() { job?.cancel() }
}
```

---

## I. Photo viewer

### I1 `ZoomableImage`
```kotlin
@Composable
fun ZoomableImage(model: Any?, onZoomChange: (Boolean) -> Unit, onTap: () -> Unit, modifier: Modifier = Modifier) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val animScale by animateFloatAsState(scale, Motion.spring(), label = "zoom")
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()
        .pointerInput(Unit) {
            detectTapGestures(
                onTap = { onTap() },
                onDoubleTap = { tap ->
                    if (scale > 1.05f) { scale = 1f; offset = Offset.Zero } else { scale = 2.8f; offset = (Offset(size.width / 2f, size.height / 2f) - tap) * 1.8f }
                    onZoomChange(scale > 1.05f)
                })
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                do {
                    val ev = awaitPointerEvent()
                    val zoom = ev.calculateZoom(); val pan = ev.calculatePan()
                    val newScale = (scale * zoom).coerceIn(1f, 8f)
                    if (newScale > 1f || scale > 1f) {
                        scale = newScale
                        val maxX = (size.width * (scale - 1f)) / 2f; val maxY = (size.height * (scale - 1f)) / 2f
                        offset = Offset((offset.x + pan.x * scale).coerceIn(-maxX, maxX), (offset.y + pan.y * scale).coerceIn(-maxY, maxY))
                        ev.changes.forEach { it.consume() }          // consume only while zoomed so the pager can still swipe at 1×
                        onZoomChange(scale > 1.05f)
                    }
                } while (ev.changes.any { it.pressed })
                if (scale <= 1.02f) { scale = 1f; offset = Offset.Zero; onZoomChange(false) }
            }
        }) {
        AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = animScale; scaleY = animScale; translationX = offset.x; translationY = offset.y })
    }
}
```
`model` is a Coil `ImageRequest` for the document URI with `size(Size.ORIGINAL)` only when zoom > 1, else screen-sized (never decode full resolution for fit view of huge images; use Coil's default sizing, which is bounded by the container). `AsyncImage` is Coil 3 (`coil3.compose.AsyncImage`) or Coil 2 (`coil.compose.AsyncImage`) — use the one already in the repo.

### I2 `PhotoViewerScreen` with pager, chrome toggle, rotate, slideshow, info
```kotlin
@Composable
fun PhotoViewerScreen(items: List<MediaRef>, start: Int, container: AppContainer, onClose: () -> Unit) {
    val pager = rememberPagerState(start) { items.size }
    var zoomed by remember { mutableStateOf(false) }
    var chrome by remember { mutableStateOf(true) }
    var rotation by remember { mutableIntStateOf(0) }
    var slideshow by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(slideshow, pager.currentPage) {
        if (slideshow) { delay(container.photoSettings.slideshowMs); if (pager.currentPage < items.lastIndex) pager.animateScrollToPage(pager.currentPage + 1) else slideshow = false }
    }
    // Slideshow stops when the phone locks (Spec v5 §33.3): the PhoneLockGuard sets slideshow=false via container.events.

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(pager, userScrollEnabled = !zoomed, beyondViewportPageCount = 1, key = { items[it].id }) { page ->
            ZoomableImage(model = items[page].documentUri, onZoomChange = { zoomed = it }, onTap = { chrome = !chrome },
                modifier = Modifier.graphicsLayer { rotationZ = if (page == pager.currentPage) rotation.toFloat() else 0f })
        }
        AnimatedVisibility(chrome, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopCenter)) {
            Box(Modifier.fillMaxWidth().background(VColor.ScrimTop).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconAction(Icons.Rounded.ArrowBack, "Back", onClose)
                    Text("${pager.currentPage + 1} / ${items.size}", color = Color.White, modifier = Modifier.weight(1f))
                    IconAction(Icons.Rounded.Info, "Info", { showInfo = true })
                }
            }
        }
        AnimatedVisibility(chrome, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter)) {
            Row(Modifier.fillMaxWidth().background(VColor.ScrimBottom).windowInsetsPadding(WindowInsets.safeDrawing).padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                IconAction(Icons.Rounded.RotateRight, "Rotate", { rotation = (rotation + 90) % 360 })
                IconAction(Icons.Rounded.Slideshow, "Slideshow", { slideshow = !slideshow }, tint = if (slideshow) VColor.AccentB else Color.White)
                IconAction(Icons.Rounded.FavoriteBorder, "Favorite", { container.media.toggleFavorite(items[pager.currentPage].id) })
                IconAction(Icons.Rounded.Share, "Share", { container.exportShare.sharePhoto(items[pager.currentPage]) })      // shows the "leaves the vault" prompt
                IconAction(Icons.Rounded.Delete, "Delete", { container.media.moveToTrash(items[pager.currentPage].id); container.messenger.show("Moved to trash", "Undo") { container.media.restore(items[pager.currentPage].id) } })
            }
        }
        if (showInfo) PhotoInfoSheet(items[pager.currentPage], onDismiss = { showInfo = false })   // EXIF; GPS hidden until "Show location"
        PlayerPopupHost(container.messenger)
    }
}
```
Icon names `RotateRight`, `Slideshow` are `UNVERIFIED API` (substitute `Rotate90DegreesCw` or `Refresh`, and `PlayCircle`). When a photo is deleted the pager removes the item and moves to the next.

---

## J. Thumbnails for hidden (`.nomedia`) files — v5 Appendix C.5 plus the Coil fetcher
```kotlin
// Coil 3 skeleton (adapt to Coil 2 `Fetcher.Factory<MediaRef>` if the repo uses Coil 2)
class MediaThumbKeyer : Keyer<MediaRef> {
    override fun key(data: MediaRef, options: Options) = "${data.sourceId}:${data.documentId}:${data.sizeBytes}:${data.modifiedAt}:${options.size}"
}
class MediaThumbFetcher(private val data: MediaRef, private val gen: ThumbnailGenerator, private val px: Int) : Fetcher {
    override suspend fun fetch(): FetchResult? {
        val bmp = gen.generate(data.toEntity(), px) ?: return null
        return ImageFetchResult(bmp.asImage(), isSampled = true, dataSource = DataSource.DISK)
    }
}
@Composable
fun ThumbnailImage(ref: MediaRef, modifier: Modifier = Modifier) {
    val mode = LocalThumbPolicy.current.modeFor(ref.type)           // SHOW / BLUR / HIDE (v5 §43.6)
    if (mode == ThumbMode.HIDE) { TypeIconTile(ref.type, ref.extension(), modifier); return }
    // Always load with a request whose size equals the cell (never full size); show the skeleton shimmer until ready;
    // on failure show TypeIconTile with a Retry (v5 §43.5). BLUR mode applies Modifier.blur(24.dp) (API 31+) or a pre-blurred small bitmap.
    SubcomposeAsyncImage(model = ref, contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop,
        loading = { Skeleton() }, error = { TypeIconTile(ref.type, ref.extension(), Modifier.fillMaxSize()) })
}
```
Root-cause checklist (v5 §43.2) must be applied: document URI (not tree URI), persisted permission, background dispatcher, stable key, black-frame skip, bounded concurrency. Write the cause found into `TECHNICAL_DECISIONS.md`.

---

## K. Tests (named; each must assert behavior, not existence)

| Test | Proves |
|---|---|
| `DurationBucketTest` | boundaries: 59 999 → UNDER_1M, 60 000 → M1_5, 299 999 → M1_5, 3 600 000 → OVER_60, null/0 → UNKNOWN |
| `ResumePolicyTest` | <10 s → null; ≥95 % → null; finished → null; 12 min of 40 → 12 min; clear on "unwatched" |
| `TransientMessengerTest` (coroutines-test, virtual time) | message visible at 3 499 ms, gone at 3 500 ms; action message gone at 4 000 ms; a new message replaces the old one |
| `ScrollStoreTest` | save/get per key, `reset`, `clearAll` on lock, lastOpenedId kept |
| `VideoListScrollRestoreTest` (Compose UI test, 300 fake rows via Pager test data) | scroll to row 150, open, back → `firstVisibleItemIndex` unchanged and row 150 visible; after rotation still true |
| `SwipeClassifierTest` | dead zone 24 dp, axis lock 1.5, left/right half mapping |
| `LoopControllerTest` | counted N = total plays; A-B wraps; OFF ends |
| `LengthFilterDaoTest` (Room in-memory) | each bucket query returns exactly the rows in range; counts match; unknown bucket |
| `PopupGrepTest` / lint rule | build fails if `SnackbarDuration.Indefinite` or `Toast.makeText` appears outside `TransientMessenger` |
| `PbkdfMigrationTest` | old SHA-256 record verifies once, is rewritten as PBKDF2, old record is deleted |
| `ManifestPermissionTest` | `privacy` merged manifest has no INTERNET |

Manual device script additions (owner, on the 20:9 phone): (1) open a video from item 120 of the list, watch 20 s, press Back → same position and item highlighted; (2) Resume Ask/Always/Never in Settings and in the player menu; (3) each length chip shows the right videos; (4) every popup disappears in about 3.5 s; (5) landscape: no control under the camera; (6) gesture navigation and 3-button navigation both work; (7) headphone unplug and phone lock rules.
