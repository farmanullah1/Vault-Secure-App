# Private Vault — PART 3e — BASE MASTER SPECIFICATION v5, Appendix C–E

> **What is in this file:** Reference code skeletons for the riskiest parts (PIN hashing, auto-lock, .nomedia, thumbnails, journaled copy, loop controller, gestures, headphone/phone-lock guards, PiP, kids lock, playback service, intruder photo, biometric), strings, and old paste-ready prompts (the kickoff in E.0 is superseded by file 00).
>
> **Reference map (this file belongs to a set of numbered files):** "Part 1" / "Spec v6" / "v6 §N" → **01**. "Part 2" / "Code Pack" (sections A–F) → **02**; (sections G–K) → **03**. "Part 2B" / "X-n" / "2B.n" → **04**. "Part 02", "Part 03", "Part 04", "file 05", "file 06" → the files with those numbers (05 = app foundation code, 06 = screens code). "Part 3" / "v5 §N" / "v5 Appendix" → **07a** (§0–30), **07b** (§31–41), **07c** (§42–49), **07d** (§50–59, Appendix A–B), **07e** (Appendix C–E). "Part 4" / "up_in_till_now" → **08**. Anything that says "attach these files" or "give this entire file" is obsolete: follow **00_START_HERE.md**.
> **Precedence when two files disagree:** 01 > 04 > 05/06 > 02/03 > 07a–e > 08.

---

## Appendix C. Reference Code Skeletons for the Riskiest Parts
**How to use:** these are **reference skeletons**, written to show the correct approach and the tricky details. They were **not compiled here**. The builder adapts them to the pinned library versions (Section 50.1), fills in imports, and must not weaken their safety behavior. If an API in a skeleton does not exist in the pinned version, use the closest current API and say so in the report (`UNVERIFIED API`).

### C.1 PIN hashing (`PinHasher`)
```kotlin
class PinHasher(private val random: SecureRandom = SecureRandom()) {
    data class Record(val salt: ByteArray, val hash: ByteArray, val iterations: Int, val version: Int = 1)

    fun create(pin: CharArray, iterations: Int): Record {
        val salt = ByteArray(16).also(random::nextBytes)
        return Record(salt, derive(pin, salt, iterations), iterations)
    }

    fun verify(pin: CharArray, rec: Record): Boolean =
        MessageDigest.isEqual(derive(pin, rec.salt, rec.iterations), rec.hash)

    private fun derive(pin: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin, salt, iterations, 256)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally { spec.clearPassword(); pin.fill('\u0000') }   // caller passes a copy it no longer needs
    }
}
// Run on Dispatchers.Default/IO. Calibrate `iterations` once (>= 210_000, aim ~250 ms) and store it in the record.
```

### C.2 Screen privacy (`FLAG_SECURE` applied live)
```kotlin
// In MainActivity.onCreate before setContent:
lifecycleScope.launch {
    settings.flagSecure.collect { on ->
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}
// Cover and PIN screens force it on regardless of the setting.
// Also call window.setBackgroundDrawable(ColorDrawable(Color.BLACK)).
```

### C.3 Auto-lock, lock-on-close and lock-on-screen-off
```kotlin
sealed interface AuthState { data object Locked : AuthState; data class Unlocked(val since: Long) : AuthState }

class AuthSession(private val settings: SettingsRepository, private val clock: () -> Long = SystemClock::elapsedRealtime) {
    private val _state = MutableStateFlow<AuthState>(AuthState.Locked)
    val state = _state.asStateFlow()
    private var backgroundedAt: Long? = null

    fun unlock() { _state.value = AuthState.Unlocked(clock()); backgroundedAt = null }
    fun lock() { _state.value = AuthState.Locked }

    fun onAppBackgrounded() { backgroundedAt = clock() }                 // ProcessLifecycleOwner ON_STOP
    suspend fun onAppForegrounded() {                                    // ON_START
        val t = backgroundedAt ?: return
        backgroundedAt = null
        val limit = when (settings.autoLockMode.first()) {
            AutoLock.IMMEDIATE -> 0L
            AutoLock.M1 -> 60_000L; AutoLock.M2 -> 120_000L; AutoLock.M5 -> 300_000L; AutoLock.M30 -> 1_800_000L
            AutoLock.UNTIL_CLOSED -> Long.MAX_VALUE
        }
        if (clock() - t >= limit) lock()
    }
}
```
Rules:
- Register `ProcessLifecycleOwner.get().lifecycle` observers in `App` for `onStop`/`onStart`.
- **Playback exception:** while audio is playing via the session, "background" does not start the lock timer for `UNTIL_CLOSED` and for timed modes the timer starts when playback stops, so a long album is not interrupted; the **UI stays locked behind the cover** if the timer expires (the music may continue; opening the app asks for the PIN). Video never plays while locked (C.10).
- **Until the app is closed:** `MainActivity.onDestroy()` calls `authSession.lock()` when `!isChangingConfigurations`; `PlaybackService.onTaskRemoved()` calls `lock()` and stops playback if the user swiped the task away; on process start the state is always `Locked`.
- **Screen off:** register an `ACTION_SCREEN_OFF` receiver (dynamic, in `App`) and call `lock()` if `lockOnScreenOff` is on (this also applies to `IMMEDIATE`).
- **Lock side effects (one place):** `lock()` clears queue holder, search text, in-memory thumbnails, deletes `cacheDir/shared/`, cancels slideshows, leaves PiP/Kids Lock (calls `stopLockTask()` only if the app started it), and navigates to `cover`.

### C.4 Hidden folder: scan and `.nomedia` creation with verification
```kotlin
fun childrenUri(tree: Uri, docId: String) = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId)

suspend fun scan(resolver: ContentResolver, tree: Uri, rootDocId: String, onItem: (Row) -> Unit) = withContext(Dispatchers.IO) {
    val projection = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME,
        Document.COLUMN_MIME_TYPE, Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED)
    val stack = ArrayDeque<String>().apply { add(rootDocId) }
    while (stack.isNotEmpty()) {
        ensureActive()
        val dir = stack.removeLast()
        resolver.query(childrenUri(tree, dir), projection, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0); val name = c.getString(1); val mime = c.getString(2)
                if (mime == Document.MIME_TYPE_DIR) { if (!name.startsWith(".pv_")) stack.add(id) }
                else onItem(Row(id, name, mime, c.getLong(3), c.getLong(4)))
            }
        }
    }
}

suspend fun ensureNoMedia(resolver: ContentResolver, tree: Uri, dirDocId: String): Boolean = withContext(Dispatchers.IO) {
    // 1) exists?
    if (findChildByName(resolver, tree, dirDocId, ".nomedia") != null) return@withContext true
    // 2) create with a MIME that providers do not extend
    val dirUri = DocumentsContract.buildDocumentUriUsingTree(tree, dirDocId)
    val created = runCatching {
        DocumentsContract.createDocument(resolver, dirUri, "application/octet-stream", ".nomedia")
    }.getOrNull() ?: return@withContext false
    // 3) verify the final display name; some providers append ".bin"
    val name = resolver.query(created, arrayOf(Document.COLUMN_DISPLAY_NAME), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null }
    if (name == ".nomedia") true else { runCatching { DocumentsContract.deleteDocument(resolver, created) }; false }
}
// Apply ensureNoMedia to the source root AND every subfolder created by the app (and re-check on each scan, since a folder pasted by the owner may lack it).
// If it fails, the Source health row shows "Not hidden" and the Gallery-leak checklist (ST-03) explains the risk.
```

### C.5 Thumbnails for files that MediaStore cannot see
```kotlin
class ThumbnailGenerator(private val context: Context) {
    suspend fun generate(item: MediaEntity, targetPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        val uri = Uri.parse(item.documentUri)
        when (item.type) {
            MediaType.PHOTO -> decodeSampled(uri, targetPx)               // BitmapFactory with inSampleSize, EXIF rotation
            MediaType.VIDEO -> videoFrame(uri, item.durationMs, targetPx)
            MediaType.AUDIO -> embeddedArt(uri, targetPx)                  // null => generic audio tile
        }
    }
    private fun videoFrame(uri: Uri, durationMs: Long?, px: Int): Bitmap? {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(context, uri)                                 // works for SAF/document URIs
            val t = ((durationMs ?: 0L) / 10).coerceAtLeast(0) * 1000     // 10 % in, microseconds; skip black first frames
            val frame = r.getScaledFrameAtTime(t, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, px, px)
                ?: r.getFrameAtTime(t, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            frame
        } catch (e: Exception) { null } finally { runCatching { r.release() } }
    }
    private fun embeddedArt(uri: Uri, px: Int): Bitmap? { /* MediaMetadataRetriever.embeddedPicture -> decode sampled */ return null }
}
```
Rules: generation runs in a bounded worker pool (2–3 concurrent), cached as WebP/JPEG in `cacheDir/thumbs` keyed by `fingerprint + size`, `thumbState` updated; **a failed video frame is retried once at 0 ms, then marked `FAILED` and shows a play-icon tile** (never a blank gray square); a visible-first priority queue (grid items on screen first); cache is cleared on `fingerprint` change; with `privacy.hideThumbnails` on, **no generation and no decode happens** for display (pre-generation may continue only if the user keeps it enabled, Section 43.6). A Coil `Fetcher` wraps this so grids use one image pipeline.

### C.6 Copy → verify → delete (journaled)
```kotlin
suspend fun moveAcrossVolumes(op: OperationItem) {
    journal.step(op, Step.PLANNED)
    val target = createTarget(op)                       // unique name, correct MIME, inside the destination tree
    copyStream(op.sourceUri, target, onProgress)        // 256 KiB buffer; check isActive; flush; no loading whole files into memory
    journal.step(op, Step.COPIED)
    val ok = verify(op.sourceUri, target, mode)         // size always; checksum when the setting says so
    if (!ok) { deleteQuietly(target); journal.fail(op, ErrorCategory.VERIFY_FAILED); return }  // source untouched
    journal.step(op, Step.VERIFIED)
    deleteSource(op.sourceUri)                          // only after VERIFIED
    journal.step(op, Step.SOURCE_DELETED); updateIndex(op); journal.step(op, Step.DONE)
}
// On app start / worker retry: scan the journal; resume from the recorded step; a target that exists with the wrong size is deleted and re-copied; NEEDS_REVIEW if both source and target exist and verification is impossible.
```

### C.7 Loop controller (counted loop = total plays including the first)
```kotlin
enum class LoopMode { OFF, ONE, ALL, AB, COUNTED }

class LoopController(private val player: Player) {
    var mode = LoopMode.OFF; var a = -1L; var b = -1L; var total = 3; private var playsDone = 1
    fun apply() {
        player.repeatMode = when (mode) { LoopMode.ONE -> Player.REPEAT_MODE_ONE; LoopMode.ALL -> Player.REPEAT_MODE_ALL; else -> Player.REPEAT_MODE_OFF }
    }
    /** call from Player.Listener.onPositionDiscontinuity / a 200 ms ticker while playing */
    fun onTick(pos: Long) { if (mode == LoopMode.AB && a >= 0 && b > a && pos >= b) player.seekTo(a) }
    /** call from onPlaybackStateChanged(STATE_ENDED) */
    fun onEnded(): Boolean = when (mode) {
        LoopMode.COUNTED -> if (playsDone < total) { playsDone++; player.seekTo(0); player.play(); true } else { playsDone = 1; false }
        else -> false     // OFF: show end card or go next; ONE/ALL handled by repeatMode
    }
    fun badge(): String? = if (mode == LoopMode.COUNTED) "Play $playsDone/$total" else null
}
```

### C.8 Gesture classification (thresholds from Section 42.3)
```kotlin
sealed interface Swipe { data object None : Swipe; data class Vertical(val leftHalf: Boolean, val dy: Float) : Swipe; data class Horizontal(val dx: Float) : Swipe }

class SwipeClassifier(private val slop: Float, private val deadZonePx: Float, private val axisRatio: Float = 1.5f) {
    private var locked: Boolean? = null    // true = horizontal, false = vertical
    fun reset() { locked = null }
    fun classify(totalDx: Float, totalDy: Float, startX: Float, width: Float): Swipe {
        if (hypot(totalDx, totalDy) < max(slop, deadZonePx)) return Swipe.None
        if (locked == null) {
            locked = when {
                abs(totalDx) > abs(totalDy) * axisRatio -> true
                abs(totalDy) > abs(totalDx) * axisRatio -> false
                else -> return Swipe.None          // ambiguous: wait for more movement
            }
        }
        return if (locked == true) Swipe.Horizontal(totalDx) else Swipe.Vertical(startX < width / 2f, totalDy)
    }
}
// Use pointerInput(detectTapGestures for tap/double-tap/long-press; awaitEachGesture for drags). Edges within 24 dp of the screen border are ignored (system back gesture zone).
// Double-tap windows: 300 ms; thirds: left = back, center = aspect toggle, right = forward. Long-press: 400 ms.
```
Once decided, the axis stays locked until the finger lifts.

### C.9 Headphone guard (wired and Bluetooth disconnect)
```kotlin
class HeadphoneGuard(private val ctx: Context, private val player: Player, private val enabled: () -> Boolean) {
    private val am = ctx.getSystemService(AudioManager::class.java)
    private var hadExternal = hasExternalOutput()
    private val cb = object : AudioDeviceCallback() {
        override fun onAudioDevicesRemoved(removed: Array<AudioDeviceInfo>) {
            if (enabled() && removed.any(::isExternal) && !hasExternalOutput()) silence()
            hadExternal = hasExternalOutput()
        }
        override fun onAudioDevicesAdded(added: Array<AudioDeviceInfo>) { hadExternal = hasExternalOutput() }
    }
    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) { if (enabled() && i.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) silence() }
    }
    fun start() { am.registerAudioDeviceCallback(cb, Handler(Looper.getMainLooper()))
                  ctx.registerReceiver(noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)) }
    fun stop() { am.unregisterAudioDeviceCallback(cb); runCatching { ctx.unregisterReceiver(noisy) } }

    private fun silence() {
        player.pause()
        player.volume = 0f                                              // player volume
        am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)             // system media volume -> 0 (per your requirement)
        showSnackbarOrNotification("Headphones disconnected. Playback paused and volume set to 0.")
    }
    private fun isExternal(d: AudioDeviceInfo) = d.type in setOf(TYPE_WIRED_HEADPHONES, TYPE_WIRED_HEADSET, TYPE_USB_HEADSET,
        TYPE_BLUETOOTH_A2DP, TYPE_BLUETOOTH_SCO, TYPE_BLE_HEADSET, TYPE_BLE_SPEAKER)
    private fun hasExternalOutput() = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any(::isExternal)
}
// Restore rule: the next time the user presses Play, the player volume returns to 1.0 and the **system volume stays at 0** until the user raises it (show a hint "Volume is 0 after headphones were removed"). Android may not allow setStreamVolume in Do-Not-Disturb: catch SecurityException and fall back to player.volume = 0 plus the hint.
// Applies to video and audio players; the guard is created with the player and released with it. The setting `player.headphoneGuard` controls it.
```

### C.10 Phone-lock guard (pause everything except music)
```kotlin
class PhoneLockGuard(private val ctx: Context, private val controller: () -> PlaybackKind?, private val settings: Flow<Boolean>) {
    // kind = VIDEO or AUDIO (music)
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.action == Intent.ACTION_SCREEN_OFF) {
                val kvm = c.getSystemService(KeyguardManager::class.java)
                // Screen off normally produces a locked state; treat SCREEN_OFF as lock when a secure lock exists OR immediately (Section 33.4).
                when (controller()) {
                    PlaybackKind.VIDEO -> pauseVideo()                 // video always pauses (unless allowBackgroundAudioWhenLocked is ON, in which case switch to audio-only and keep it)
                    PlaybackKind.AUDIO -> { /* music keeps playing */ }
                    null -> {}
                }
            }
        }
    }
    fun start() = ctx.registerReceiver(receiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
    fun stop() = runCatching { ctx.unregisterReceiver(receiver) }
}
// Also pause video in ON_STOP when not in PiP and background video audio is off. Photos' slideshows stop. Voice-style "audio" files the user marks as non-music are an unsupported concept in this release: ALL audio-type files continue.
```

### C.11 `App` and `AppContainer` (manual DI)
```kotlin
class App : Application() {
    lateinit var container: AppContainer
    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifications.createChannels(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(container.lifecycleObserver)
        container.registerScreenOffReceiver()
    }
}
class AppContainer(val app: Application) {
    val db by lazy { Room.databaseBuilder(app, AppDatabase::class.java, "pv.db").addMigrations(*Migrations.ALL).build() }
    val settings by lazy { SettingsRepository(app.settingsDataStore) }
    val credentials by lazy { CredentialStore(app.securityDataStore, PinHasher()) }
    val auth by lazy { AuthSession(settings) }
    val queues by lazy { PlaybackQueueHolder() }
    // ...repositories from 53.3, each constructed once
}
val Context.container get() = (applicationContext as App).container
// ViewModelFactory: viewModel(factory = viewModelFactory { initializer { LibraryViewModel(container.media, container.settings, container.thumbs) } })
```

### C.12 Picture-in-Picture
```kotlin
fun MainActivity.enterVideoPip(aspect: Rational, playing: Boolean) {
    if (!settings.pipEnabled || !packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
    val params = PictureInPictureParams.Builder()
        .setAspectRatio(aspect.coerceTo(Rational(239, 100), Rational(100, 239)))   // system limits
        .setActions(listOf(playPauseAction(playing), seekBackAction(), seekForwardAction()))   // RemoteAction w/ PendingIntent.FLAG_IMMUTABLE
        .build()
    enterPictureInPictureMode(params)
}
// onUserLeaveHint: enter PiP only if video is playing and the setting is on. onPictureInPictureModeChanged(isIn): hide controls, show video only; on close (ON_STOP while still in PiP mode) pause.
// FLAG_SECURE hides PiP content on some devices; that is acceptable and is documented.
```

### C.13 Kids Lock
```kotlin
// Enter: confirm dialog explaining limits -> activity.startLockTask() -> player controls replaced by a lock overlay that ignores all taps/volume/back (BackHandler(true) {} and onKeyDown volume keys consumed).
// Exit: user performs the unlock gesture shown on screen (touch-and-hold 2 s on the corner icon, then tap the three highlighted dots in order); -> stopLockTask(), remove overlay.
// If startLockTask throws or the user declines pinning: show the in-app overlay only and state "Home and Recents are still available on this phone".
// The lock is released automatically when playback ends only if the user set "Unlock when video ends" (default off).
```

### C.14 `PlaybackService` and neutral notifications
```kotlin
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            .setHandleAudioBecomingNoisy(true).build()
        session = MediaSession.Builder(this, player).build()
        setMediaNotificationProvider(NeutralNotificationProvider(this))    // title "SIM Service", text "Playing"; never file names; VISIBILITY_PRIVATE
    }
    override fun onGetSession(info: MediaSession.ControllerInfo) = session
    override fun onTaskRemoved(rootIntent: Intent?) { container.auth.lock(); session?.player?.pause(); stopSelf() }
    override fun onDestroy() { session?.run { player.release(); release() }; session = null; super.onDestroy() }
}
// Media metadata given to the session carries a neutral title when privacy.neutralNotifications is on (the in-app UI still shows real names).
```

### C.15 Intruder photo (headless CameraX capture)
```kotlin
suspend fun captureIntruder(ctx: Context, owner: LifecycleOwner): File? = withContext(Dispatchers.Main) {
    if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) != PERMISSION_GRANTED) return@withContext null
    val provider = ProcessCameraProvider.getInstance(ctx).await()
    val capture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
    val out = File(ctx.filesDir, "intruders/${System.currentTimeMillis()}.jpg").apply { parentFile?.mkdirs() }
    try {
        provider.unbindAll()
        provider.bindToLifecycle(owner, CameraSelector.DEFAULT_FRONT_CAMERA, capture)   // no preview surface needed
        suspendCancellableCoroutine<Boolean> { cont ->
            capture.takePicture(ImageCapture.OutputFileOptions.Builder(out).build(), ContextCompat.getMainExecutor(ctx),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(r: ImageCapture.OutputFileResults) = cont.resume(true)
                    override fun onError(e: ImageCaptureException) = cont.resume(false) })
        }.let { if (it) out else null }
    } finally { provider.unbindAll() }
}
// Rules: only the front camera; no sound or preview; strip location EXIF; store in filesDir (not MediaStore, not shared storage); times out after 3 s; failure never blocks or delays the PIN error UI; never captures when the camera permission is missing; the feature is off until the user has read the consent text (Appendix D D.8). A front camera may be unavailable: skip silently and log an error category only.
```

### C.16 Biometric gate
```kotlin
fun FragmentActivity.showBiometric(onSuccess: () -> Unit, onFallback: (String) -> Unit) {
    val can = BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
    if (can != BiometricManager.BIOMETRIC_SUCCESS) { onFallback("unavailable"); return }
    val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(r: BiometricPrompt.AuthenticationResult) = onSuccess()
        override fun onAuthenticationError(code: Int, msg: CharSequence) = onFallback(msg.toString())
    })
    val info = BiometricPrompt.PromptInfo.Builder().setTitle(getString(R.string.biometric_title))
        .setNegativeButtonText(getString(R.string.use_pin)).setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG).build()
    prompt.authenticate(info)
}
// Biometric success only unlocks the session; it never replaces the stored PIN and is never required to change settings (those need the PIN).
// A failed fingerprint does NOT count as a wrong PIN attempt and does not trigger the intruder camera unless the setting `intruder.onBiometricFail` (default off) is added.
```

### C.17 Flavor-safe permission check (optional unit test)
A JVM test that parses the merged `privacyRelease` manifest and asserts the permission set equals the list in 51.1 (no `INTERNET`).

---

## Appendix D. Strings, Microcopy and Honesty Statements
All user-visible text lives in `res/values/strings.xml`. Keys are `snake_case`. English is complete in this release; Urdu (`values-ur`) is provided **only if every key is translated** (otherwise the language option is hidden). The wording of the honesty statements below is fixed.

| Key | Text |
|---|---|
| `app_name` | SIM Service |
| `cover_title` | SIM Service |
| `carrier_jazz` / `carrier_zong` | Jazz / Zong |
| `pin_enter` | Enter PIN |
| `pin_create` | Create a PIN |
| `pin_confirm` | Confirm your PIN |
| `pin_wrong` | Incorrect PIN |
| `pin_mismatch` | PINs do not match |
| `pin_weak` | Choose a PIN that is harder to guess |
| `pin_locked_out` | Too many attempts. Try again in %1$s |
| `forgot_pin` | Forgot PIN? |
| `reset_warning` | Resetting removes this app's settings, index and intruder photos. Your media files are not deleted. |
| `use_pin` | Use PIN |
| `biometric_title` | Unlock |
| `hidden_not_encrypted` | **Hidden is not encrypted.** Files are kept out of Gallery apps, but anyone who opens the folder in a file manager can see them. |
| `privacy_statement` | This app works offline. It has no accounts, no ads and no analytics. It does not send your files anywhere. |
| `what_app_does_not_do` | It does not encrypt your files, it cannot stop someone who knows your PIN, and it cannot guarantee that every app will ignore the hidden folder. Check the list in Storage → Gallery check. |
| `nomedia_failed` | Could not hide this folder from Gallery apps. Your media may appear in Gallery. Tap Fix to try again. |
| `source_permission_lost` | Access to this folder was lost. Choose it again to continue. |
| `scan_running` | Scanning… |
| `scan_done` | %1$d items found |
| `empty_library` | Nothing here yet. Choose a folder or copy files into it, then rescan. |
| `empty_filter` | No items match these filters |
| `moved_to_trash` | Moved to trash |
| `undo` | Undo |
| `skipped_unavailable` | Skipped unavailable file |
| `file_missing` | This file is no longer available |
| `error_generic` | Something went wrong. Try again. |
| `error_storage_full` | Not enough space on the destination |
| `error_verify_failed` | Copy could not be verified. The original was kept. |
| `error_read_denied` | Cannot read this file |
| `error_unsupported` | This format is not supported by the built-in player. Try Open with… |
| `headphones_disconnected` | Headphones disconnected. Playback paused and volume set to 0. |
| `volume_zero_hint` | Volume is 0 after headphones were removed |
| `phone_locked_paused` | Video paused because the phone was locked |
| `decoder_fallback` | Switched decoder to keep playing |
| `kids_lock_title` | Kids Lock |
| `kids_lock_limits` | Screen pinning blocks most exits, but the power button and some system gestures still work on this phone. |
| `intruder_title` | Security alert |
| `intruder_body` | %1$d failed sign-in attempt(s) while you were away. |
| `intruder_consent` | When enabled, this app takes a photo with the front camera after wrong PIN attempts and saves it only inside this app. Use it only on your own device. |
| `notif_playing` | Playing |
| `notif_channel_playback` | Playback |
| `notif_channel_transfer` | File activity |
| `notif_channel_alerts` | Security alerts |
| `no_dialer` | No dialer available |
| `permission_denied_feature_off` | Permission denied. This feature stays off. |
| `open_settings` | Open settings |
| `thumb_hidden_label` | Thumbnails hidden |
| `confirm_delete_forever` | Delete forever? This cannot be undone. |
| `reset_type_confirm` | Type RESET to confirm |

Rules: no string may say "secure", "encrypted", "unhackable" or "100 %" about the hidden folder; any numeric claim (speed, scan time) is phrased as a measured result, not a promise.

---

## Appendix E. Paste-Ready Prompts for AI Studio (Gemini 3.8 Flash)
Attach this whole file once, then send the prompts in order. Replace `<brain.md>` with the latest block the previous response printed. After every response: open the files in Android Studio, build, and paste any error back using the Section 48.5 format.

### E.0 Kickoff (first message)
```
You are building the native Android app in the attached specification (Kotlin, Jetpack Compose, Media3, Room). Follow Section 48 exactly: one phase per response, complete files with their paths, no placeholders, a report at the end, and the updated brain.md. First, resolve the versions marked RESOLVE in Section 50.2 and print the Version resolution table. Then build PHASE 1 only. Do not claim anything compiled or ran. If you are unsure whether an API exists, say UNVERIFIED API instead of guessing.
```

### E.1 Phase prompts (send one at a time)
```
PHASE 1 (audit & foundation): Sections 0,2,4-7,34,45,48-51,56,58; Appendix C.11, D. Create the Gradle files, version catalog, manifest, resources, theme/tokens, shared components, navigation shell and AppContainer. All routes exist with placeholder-free minimal screens only if their phase is later (show "Not available yet" with no dead controls).
PHASE 2 (authentication): Sections 9,36,52-55 (A-, O-, ST-1x), Appendix C.1-C.3,C.16. Cover-independent PIN create/enter/lockout, biometric, auto-lock (all six modes, default 1 minute), FLAG_SECURE, settings repository with every key in 53.4, reset flow.
PHASE 3 (cover & carrier flow): Sections 8.1,8.2,10, controls C-01..C-03, P-01..P-03, the icon and splash.
PHASE 4 (storage & sources): Sections 11,14,15,17,44, Appendix C.4, C.6. Folder picker for new and new2, persisted permission, .nomedia with verification, read-only scan, source health, operation journal. No deletes yet.
PHASE 5 (library & thumbnails): Sections 8.4,13,43,44,45, Appendix C.5. Room index, paging, grids/lists for photos/videos/audio, thumbnails for every section, Hide/Blur thumbnails, search, filters, selection bar (actions that need Phase 7 are hidden).
PHASE 6 (viewers & players): Sections 12,33,42, Appendix C.7-C.14. Photo viewer, video player (all V- controls), audio player and service, loop modes, headphone guard, phone-lock guard, PiP, Kids Lock, subtitles, audio tracks.
PHASE 7 (file management): Sections 14,37,38,55.6. Move/copy/delete/restore/rename/export, trash, activity center, storage dashboard.
PHASE 8 (optional privacy): Section 32 + Appendix C.15 intruder photo and alerts; remaining P2 items from Section 42.
PHASE 9 (responsive & polish): Sections 34,45,46,20: window size classes, rail/bottom bar, font scale 200 %, reduce motion, empty/error states everywhere.
PHASE 10 (advanced): Sections 31 and 47 items the owner approves.
PHASE 11 (release verification): Sections 39,40,57,58,59: tests, traceability, TEST_PLAN, README, CI file, final Zero-Dead-Control report.
```
Each prompt is preceded by: `Context: <brain.md>. Apply Section 59 at the end. Print complete files only.`

### E.2 Continue / fix / audit prompts
- Continue after a cut-off: `continue — print only the remaining files listed in CONTINUE, in full.`
- Fix a build error: `Build error: <paste>. Follow Section 48.5.`
- Audit (use high thinking): `Audit the whole project against Sections 55, 53.4 and 52.1. For every row, give file:function or MISSING. Fix only the MISSING ones, in full files.`
- Device bug: `Bug on device <model/Android version>: <what happened>. Find the root cause using Section 56, show the minimal fix, and add a test if possible.`

### E.3 Owner questions that should be answered before Phase 1
1. Is the optional `connected` flavor wanted? (Default: no.)
2. Are the folder names exactly `new` and `new2`, and are they in the same parent folder on the SD card?
3. Should Urdu be included in this release? (Default: English only.)
4. Jazz and Zong helper numbers for the call action, or leave blank (Section 10).
5. Package name (default `com.example.simservice`) and whether release signing is needed now.
If unanswered, the builder uses the defaults and records them in `TECHNICAL_DECISIONS.md`.
