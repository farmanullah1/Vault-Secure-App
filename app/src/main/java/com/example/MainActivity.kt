package com.example

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Rational
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.IntentCompat
import androidx.fragment.app.FragmentActivity
import com.example.security.EphemeralShareBridge
import com.example.security.DisguiseShortcutSync
import com.example.security.PinSecurityManager
import com.example.ui.screens.AudioPlayerScreen
import com.example.ui.screens.GalleryChecklistScreen
import com.example.ui.screens.PhotoViewerScreen
import com.example.ui.screens.SimCoverScreen
import com.example.ui.screens.VaultMainScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.ui.screens.CalculatorCoverScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.DuplicatesScreen
import com.example.ui.screens.IntruderLogsScreen
import com.example.ui.screens.NoteViewerScreen
import com.example.ui.screens.NotesCoverScreen
import com.example.ui.screens.PdfViewerScreen
import com.example.ui.screens.PhotoMarkupScreen
import com.example.ui.screens.ClockCoverScreen
import com.example.ui.screens.PhotoSlideshowScreen
import com.example.ui.screens.WeatherCoverScreen

class MainActivity : FragmentActivity() {

    private val viewModel: VaultViewModel by viewModels()
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var isInPip by mutableStateOf(false)
    private var isVideoPlaying by mutableStateOf(false)

    private val screenOffReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
            if (intent?.action == android.content.Intent.ACTION_SCREEN_OFF) {
                if (viewModel.isUnlocked.value &&
                    viewModel.securityManager.isLockOnScreenOffEnabled &&
                    viewModel.securityManager.autoLockSeconds != PinSecurityManager.AUTO_LOCK_ON_APP_CLOSE
                ) {
                    viewModel.lockVault()
                }
            }
        }
    }

    private val sensorListener = object : SensorEventListener {
        private var lastShakeTime = 0L
        private var lastFlipTime = 0L
        override fun onSensorChanged(event: SensorEvent?) {
            if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val now = SystemClock.elapsedRealtime()
                if (z < -7.0f && viewModel.isUnlocked.value && viewModel.securityManager.isFlipToLockEnabled && now - lastFlipTime > 1200L) {
                    lastFlipTime = now
                    viewModel.triggerPanicLock(this@MainActivity)
                    return
                }
                if (viewModel.isUnlocked.value && viewModel.securityManager.isShakeToLockEnabled) {
                    val acceleration = Math.sqrt((x * x + y * y + z * z).toDouble()) - SensorManager.GRAVITY_EARTH
                    val threshold = when (viewModel.securityManager.shakeSensitivityLevel) {
                        0 -> 9.5
                        2 -> 16.0
                        else -> 12.0
                    }
                    if (acceleration > threshold && now - lastShakeTime > 1000L) {
                        lastShakeTime = now
                        viewModel.triggerPanicLock(this@MainActivity)
                    }
                }
            }
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    private fun processLaunchIntent(launchIntent: Intent?) {
        if (launchIntent == null) return
        if (launchIntent.action == com.example.security.VaultLockTileService.ACTION_PANIC_LOCK) {
            com.example.security.SensitiveClipboardManager.clearNow(this)
            viewModel.triggerPanicLock(this)
            launchIntent.action = null
            return
        }
        val coverAction = launchIntent.getStringExtra(DisguiseShortcutSync.EXTRA_COVER_ACTION)
        if (!coverAction.isNullOrBlank()) {
            viewModel.setPendingCoverAction(coverAction)
            launchIntent.removeExtra(DisguiseShortcutSync.EXTRA_COVER_ACTION)
        }

        val action = launchIntent.action
        if (action == Intent.ACTION_SEND) {
            val streamUri = IntentCompat.getParcelableExtra(launchIntent, Intent.EXTRA_STREAM, Uri::class.java)
            val sharedText = launchIntent.getStringExtra(Intent.EXTRA_TEXT)
            val sharedSubject = launchIntent.getStringExtra(Intent.EXTRA_SUBJECT)
            val uris = listOfNotNull(streamUri)
            if (uris.isNotEmpty() || !sharedText.isNullOrBlank()) {
                viewModel.queueIncomingShare(
                    uris = uris,
                    sharedText = sharedText,
                    sharedSubject = sharedSubject,
                    mimeType = launchIntent.type ?: "*/*"
                )
                launchIntent.action = null
            }
        } else if (action == Intent.ACTION_SEND_MULTIPLE) {
            val streamUris = IntentCompat.getParcelableArrayListExtra(launchIntent, Intent.EXTRA_STREAM, Uri::class.java)
                .orEmpty()
            val sharedText = launchIntent.getStringExtra(Intent.EXTRA_TEXT)
            val sharedSubject = launchIntent.getStringExtra(Intent.EXTRA_SUBJECT)
            if (streamUris.isNotEmpty() || !sharedText.isNullOrBlank()) {
                viewModel.queueIncomingShare(
                    uris = streamUris,
                    sharedText = sharedText,
                    sharedSubject = sharedSubject,
                    mimeType = launchIntent.type ?: "*/*"
                )
                launchIntent.action = null
            }
        }
    }

    private fun tryEnterPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !isInPictureInPictureMode) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        EphemeralShareBridge.purgeAll(this)
        viewModel.crashGuard.install()
        com.example.core.SafeMode.active = viewModel.crashGuard.shouldEnterSafeMode()
        com.example.ui.util.Haptics.view = java.lang.ref.WeakReference(window.decorView)
        enableEdgeToEdge()
        processLaunchIntent(intent)
        DisguiseShortcutSync.sync(this)
        com.example.widget.DisguiseGlanceWidgetProvider.updateAll(this)

        try {
            registerReceiver(screenOffReceiver, android.content.IntentFilter(android.content.Intent.ACTION_SCREEN_OFF))
        } catch (e: Exception) {}

        sensorManager = getSystemService(SENSOR_SERVICE) as? SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (android.os.Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        // Apply FLAG_SECURE if enabled (Spec 9.5: prevents screenshots & recents leaks)
        applySecurityFlags()

        // Disable Recents Screenshot on API 33+ (Code Pack B1 & Spec R-22)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            setRecentsScreenshotEnabled(false)
        }

        setContent {
            val activePalette by viewModel.activePalette.collectAsState()
            val themeMode by viewModel.themeMode.collectAsState()
            val coverThemePolicy by viewModel.coverThemePolicy.collectAsState()
            val typographyStyle by viewModel.typographyStyle.collectAsState()
            val highContrastDaylight by viewModel.highContrastDaylight.collectAsState()
            val darkSurfaceStyle by viewModel.darkSurfaceStyle.collectAsState()
            val lightSurfaceStyle by viewModel.lightSurfaceStyle.collectAsState()
            val textScalePreset by viewModel.textScalePreset.collectAsState()
            val scheduleStartMinutes by viewModel.scheduleStartMinutes.collectAsState()
            val scheduleEndMinutes by viewModel.scheduleEndMinutes.collectAsState()
            val ambientTintEnabled by viewModel.ambientTintEnabled.collectAsState()
            val oledExtraDimPercent by viewModel.oledExtraDimPercent.collectAsState()
            val perCoverPolicies by viewModel.perCoverPolicies.collectAsState()
            val currentScreen by viewModel.currentScreen.collectAsState()
            val isCoverScreen = currentScreen is Screen.SimCover ||
                currentScreen is Screen.CalculatorCover ||
                currentScreen is Screen.NotesCover ||
                currentScreen is Screen.WeatherCover ||
                currentScreen is Screen.ClockCover ||
                currentScreen is Screen.PinEntry

            val effectiveCoverPolicy = when (currentScreen) {
                is Screen.SimCover -> perCoverPolicies[com.example.security.DisguiseMode.SIM_SERVICE] ?: coverThemePolicy
                is Screen.CalculatorCover -> perCoverPolicies[com.example.security.DisguiseMode.CALCULATOR] ?: coverThemePolicy
                is Screen.NotesCover -> perCoverPolicies[com.example.security.DisguiseMode.NOTES] ?: coverThemePolicy
                is Screen.WeatherCover -> perCoverPolicies[com.example.security.DisguiseMode.WEATHER] ?: coverThemePolicy
                is Screen.ClockCover -> perCoverPolicies[com.example.security.DisguiseMode.CLOCK] ?: coverThemePolicy
                else -> coverThemePolicy
            }

            androidx.compose.runtime.CompositionLocalProvider(
                com.example.ui.theme.LocalVaultPalette provides activePalette,
                com.example.ui.theme.LocalThemeMode provides themeMode,
                com.example.ui.theme.LocalCoverThemePolicy provides effectiveCoverPolicy,
                com.example.ui.theme.LocalTypographyStyle provides typographyStyle,
                com.example.ui.theme.LocalDarkSurfaceStyle provides darkSurfaceStyle,
                com.example.ui.theme.LocalLightSurfaceStyle provides lightSurfaceStyle,
                com.example.ui.theme.LocalTextScalePreset provides textScalePreset,
                com.example.ui.theme.LocalAmbientTintEnabled provides ambientTintEnabled,
                com.example.ui.theme.LocalOledExtraDim provides oledExtraDimPercent,
                com.example.ui.components.LocalTransientMessenger provides viewModel.messenger
            ) {
                com.example.ui.theme.VaultTheme(
                    themeMode = themeMode,
                    coverThemePolicy = effectiveCoverPolicy,
                    isCoverScreen = isCoverScreen,
                    highContrastDaylight = highContrastDaylight,
                    typographyStyle = typographyStyle,
                    darkSurfaceStyle = darkSurfaceStyle,
                    lightSurfaceStyle = lightSurfaceStyle,
                    textScalePreset = textScalePreset,
                    scheduleStartMinutes = scheduleStartMinutes,
                    scheduleEndMinutes = scheduleEndMinutes
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = com.example.ui.theme.VColor.Bg,
                        contentColor = com.example.ui.theme.VColor.TextPrimary
                    ) {
                        val isUnlocked by viewModel.isUnlocked.collectAsState()
                        val isDecoyActive by viewModel.isDecoyActive.collectAsState()
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            AppNavigation(
                                viewModel = viewModel,
                                isInPip = isInPip,
                                onVideoPlayingChanged = { isVideoPlaying = it },
                                onRequestPip = { tryEnterPipMode() }
                            )
                            com.example.ui.components.ClipboardGuardPill(
                                visible = isUnlocked && !isDecoyActive
                            )
                            com.example.ui.components.TransientHost(messenger = viewModel.messenger)
                            if (oledExtraDimPercent > 0.01f) {
                                androidx.compose.foundation.layout.Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = oledExtraDimPercent.coerceIn(0f, 0.65f)))
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        checkAutoLockTimeout()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        processLaunchIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (viewModel.isUnlocked.value && viewModel.currentScreen.value is Screen.VideoPlayer && isVideoPlaying) {
            tryEnterPipMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPip = isInPictureInPictureMode
    }

    override fun onResume() {
        super.onResume()
        applySecurityFlags()
        checkAutoLockTimeout()
        accelerometer?.let {
            sensorManager?.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(sensorListener)
    }

    private fun applySecurityFlags() {
        if (viewModel.securityManager.isFlagSecureEnabled) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun checkAutoLockTimeout() {
        if (viewModel.isUnlocked.value) {
            val autoLockSetting = viewModel.securityManager.autoLockSeconds
            when {
                autoLockSetting == PinSecurityManager.AUTO_LOCK_ON_APP_CLOSE -> {
                    // Stays unlocked while app remains running in memory;
                    // re-requires authentication whenever app is closed and reopened.
                }
                autoLockSetting > 0 -> {
                    val lastBg = viewModel.securityManager.lastBackgroundElapsedRealtime
                    if (lastBg > 0L) {
                        val elapsed = SystemClock.elapsedRealtime() - lastBg
                        if (elapsed >= autoLockSetting * 1000L) {
                            viewModel.lockVault()
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (viewModel.isUnlocked.value) {
            val autoLockSetting = viewModel.securityManager.autoLockSeconds
            if (autoLockSetting == PinSecurityManager.AUTO_LOCK_IMMEDIATE) {
                viewModel.lockVault()
            } else if (autoLockSetting > 0) {
                viewModel.securityManager.lastBackgroundElapsedRealtime = SystemClock.elapsedRealtime()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(screenOffReceiver)
        } catch (e: Exception) {}
    }
}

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
    val showSecurityAlertSheet by viewModel.showSecurityAlertSheet.collectAsState()
    val unseenEventsForAlert by viewModel.unseenEventsForAlert.collectAsState()

    LaunchedEffect(isUnlocked, isDecoyActive, pendingShareImport) {
        if (isUnlocked && isDecoyActive && pendingShareImport != null) {
            viewModel.dismissPendingShare()
        }
    }

    if (showSecurityAlertSheet && unseenEventsForAlert.isNotEmpty()) {
        com.example.ui.components.SecurityAlertSheet(
            unseenEvents = unseenEventsForAlert,
            onDismiss = { viewModel.dismissSecurityAlert() },
            onViewLog = { viewModel.navigateTo(Screen.IntruderLogs) },
            onDeletePhotos = { viewModel.deleteIntruderPhotos() }
        )
    }

    if (isUnlocked && !isDecoyActive) {
        pendingShareImport?.let { pending ->
            com.example.ui.components.VaultShareImportSheet(
                pending = pending,
                availableFolders = allFolders,
                onConfirm = { folderName, stripExifPhotos ->
                    viewModel.commitPendingShare(folderName, stripExifPhotos)
                },
                onDismiss = { viewModel.dismissPendingShare() }
            )
        }
    }

    when (val screen = currentScreen) {
        is Screen.PinEntry -> {
            com.example.ui.screens.PinEntryScreen(
                viewModel = viewModel,
                onBackToCover = { viewModel.lockVault() }
            )
        }

        is Screen.FirstTimePermissions -> {
            com.example.ui.screens.FirstTimePermissionsScreen(viewModel = viewModel)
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
                onClose = { viewModel.navigateTo(Screen.VaultMain) }
            )
        }

        is Screen.VaultMain -> {
            VaultMainScreen(viewModel = viewModel)
        }

        is Screen.PhotoViewer -> {
            val photos = allMedia.filter { it.mediaType == com.example.data.model.MediaType.PHOTO.name }
            val listToUse = if (photos.any { it.id == screen.mediaId }) photos else allMedia
            PhotoViewerScreen(
                mediaList = listToUse,
                initialMediaId = screen.mediaId,
                onBack = { viewModel.navigateTo(Screen.VaultMain) },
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
                isWatermarkEnabled = viewModel.securityManager.isWatermarkEnabled
            )
        }

        is Screen.VideoPlayer -> {
            val videos = allMedia.filter { it.mediaType == com.example.data.model.MediaType.VIDEO.name }
            val listToUse = if (videos.any { it.id == screen.mediaId }) videos else allMedia
            val item = allMedia.find { it.id == screen.mediaId }
            if (item != null) {
                VideoPlayerScreen(
                    item = item,
                    mediaList = listToUse,
                    onBack = { viewModel.navigateTo(Screen.VaultMain) },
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
                    onRequestPip = onRequestPip
                )
            } else {
                viewModel.navigateTo(Screen.VaultMain)
            }
        }

        is Screen.AudioPlayer -> {
            val audios = allMedia.filter { it.mediaType == com.example.data.model.MediaType.AUDIO.name }
            val listToUse = if (audios.any { it.id == screen.mediaId }) audios else allMedia
            AudioPlayerScreen(
                mediaList = listToUse,
                initialMediaId = screen.mediaId,
                observeBookmarks = { id -> viewModel.observeMediaBookmarks(id) },
                onAddBookmark = { id, pos, label -> viewModel.addMediaBookmark(id, pos, label) },
                onDeleteBookmark = { bmId -> viewModel.deleteMediaBookmark(bmId) },
                onSavePlaybackState = { id, pos, dur, speed, loopMode ->
                    viewModel.savePlaybackState(id, pos, dur, speed, loopMode)
                },
                onBack = { viewModel.navigateTo(Screen.VaultMain) }
            )
        }

        is Screen.NoteViewer -> {
            val item = allMedia.find { it.id == screen.mediaId }
            if (item != null) {
                NoteViewerScreen(
                    item = item,
                    viewModel = viewModel,
                    onBack = { viewModel.navigateTo(Screen.VaultMain) }
                )
            } else {
                viewModel.navigateTo(Screen.VaultMain)
            }
        }

        is Screen.PdfViewer -> {
            val item = allMedia.find { it.id == screen.mediaId }
            PdfViewerScreen(
                item = item,
                onBack = { viewModel.navigateTo(Screen.VaultMain) }
            )
        }

        is Screen.PhotoMarkup -> {
            val item = allMedia.find { it.id == screen.mediaId }
            PhotoMarkupScreen(
                item = item,
                onBack = { viewModel.navigateTo(Screen.PhotoViewer(screen.mediaId)) },
                onSaveRedacted = { original, bitmap ->
                    viewModel.saveRedactedPhoto(original, bitmap) { newId ->
                        viewModel.navigateTo(Screen.PhotoViewer(newId))
                    }
                }
            )
        }

        is Screen.GalleryChecklist -> {
            GalleryChecklistScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateTo(Screen.VaultMain) }
            )
        }

        is Screen.IntruderLogs -> {
            IntruderLogsScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateTo(Screen.VaultMain) }
            )
        }

        is Screen.Duplicates -> {
            DuplicatesScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateTo(Screen.VaultMain) }
            )
        }

        is Screen.Diagnostics -> {
            DiagnosticsScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateTo(Screen.VaultMain) }
            )
        }

        is Screen.SecretWallet -> {
            com.example.ui.screens.SecretWalletScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateTo(Screen.VaultMain) }
            )
        }

        is Screen.PrivateCamera -> {
            com.example.ui.screens.PrivateCameraScreen(
                viewModel = viewModel,
                initialMode = screen.initialMode,
                onBack = {
                    if (!viewModel.popBackStack()) {
                        viewModel.navigateTo(Screen.VaultMain, addToBackStack = false)
                    }
                }
            )
        }

        is Screen.PrivateBrowser -> {
            com.example.ui.screens.PrivateBrowserScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateTo(Screen.VaultMain) }
            )
        }
    }
}
