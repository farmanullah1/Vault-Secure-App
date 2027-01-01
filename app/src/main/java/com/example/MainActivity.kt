package com.example

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Rational
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.IntentCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.example.security.DisguiseShortcutSync
import com.example.security.EphemeralShareBridge
import com.example.security.PinSecurityManager
import com.example.integration.FarGalleryIntegrationContract
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    override fun attachBaseContext(newBase: android.content.Context) {
        val lang = PinSecurityManager(newBase).appLanguageCode
        super.attachBaseContext(com.example.core.LocaleHelper.wrapContext(newBase, lang))
    }

    private val viewModel: VaultViewModel by viewModels()
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var isInPip by mutableStateOf(false)
    private var isVideoPlaying by mutableStateOf(false)
    private var hasWindowFocus by mutableStateOf(true)
    private var isLifecyclePaused by mutableStateOf(false)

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
                    dispatchPanicGesture(com.example.security.VaultCustomizationStore.current.flipPanicAction)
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
                        dispatchPanicGesture(com.example.security.VaultCustomizationStore.current.shakePanicAction)
                    }
                }
            }
        }
        private fun dispatchPanicGesture(action: com.example.security.PanicAction) {
            val resolved = com.example.security.VaultCustomizationRules.resolvePanicAction(
                configured = action,
                hasDecoyPin = viewModel.securityManager.isDecoyPinSetup
            )
            when (resolved) {
                com.example.security.PanicAction.OPEN_DECOY -> viewModel.unlockVault(isDecoy = true)
                com.example.security.PanicAction.PAUSE_AND_LOCK -> {
                    viewModel.stopAudioPlayback()
                    viewModel.triggerPanicLock(this@MainActivity)
                }
                com.example.security.PanicAction.LOCK_COVER -> viewModel.triggerPanicLock(this@MainActivity)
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

        val parsedProtocol = FarGalleryIntegrationContract.parseIncomingIntent(launchIntent)
        if (parsedProtocol.isProtocolIntent) {
            viewModel.queueFarGalleryProtocolTransfer(parsedProtocol)
            launchIntent.action = null
            return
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

    /**
     * Builds a result Intent with per-item Far-Gallery transfer outcomes and returns it
     * to the calling app via setResult(), then finishes this activity.
     */
    private fun returnFarGalleryResults(outcome: com.example.viewmodel.FarGalleryTransferOutcome) {
        val resultIntent = Intent().apply {
            putExtra(FarGalleryIntegrationContract.RESULT_TRANSFER_ID, outcome.transferId)
            putExtra(FarGalleryIntegrationContract.RESULT_PROTOCOL_VERSION, outcome.protocolVersion)
            val itemBundles = ArrayList<Bundle>()
            outcome.results.forEach { r ->
                val b = Bundle().apply {
                    putString(FarGalleryIntegrationContract.RESULT_ITEM_ID, r.itemId)
                    putString(FarGalleryIntegrationContract.RESULT_ITEM_STATUS, r.status)
                    r.sha256?.let { putString(FarGalleryIntegrationContract.RESULT_ITEM_SHA256, it) }
                    putLong(FarGalleryIntegrationContract.RESULT_ITEM_SIZE_BYTES, r.sizeBytes)
                    r.errorCode?.let { putString(FarGalleryIntegrationContract.RESULT_ITEM_ERROR_CODE, it) }
                }
                itemBundles.add(b)
            }
            putParcelableArrayListExtra(FarGalleryIntegrationContract.RESULT_ITEM_RESULTS, itemBundles)
        }
        setResult(outcome.resultCode, resultIntent)
        finish()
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

        // Observe durable Far-Gallery protocol transfer outcomes and return them to the caller
        lifecycleScope.launch {
            viewModel.farGalleryTransferOutcome.collect { outcome ->
                if (outcome != null) {
                    viewModel.consumeFarGalleryTransferOutcome()
                    returnFarGalleryResults(outcome)
                }
            }
        }

        try {
            androidx.core.content.ContextCompat.registerReceiver(
                this,
                screenOffReceiver,
                android.content.IntentFilter(android.content.Intent.ACTION_SCREEN_OFF),
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
            )
        } catch (_: Exception) {}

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
            val reduceMotionEnabled by viewModel.reduceMotionEnabled.collectAsState()
            val reduceBlurEnabled by viewModel.reduceBlurEnabled.collectAsState()
            val appLanguage by viewModel.appLanguage.collectAsState()
            val localizedContext = androidx.compose.runtime.remember(appLanguage, this) {
                com.example.core.LocaleHelper.wrapContextForComposition(this, appLanguage)
            }
            val layoutDirection = if (com.example.core.LocaleHelper.isRtl(appLanguage)) {
                androidx.compose.ui.unit.LayoutDirection.Rtl
            } else {
                androidx.compose.ui.unit.LayoutDirection.Ltr
            }
            val effectiveReduceMotion = com.example.ui.util.rememberReduceMotion(reduceMotionEnabled)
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
                androidx.compose.ui.platform.LocalContext provides localizedContext,
                androidx.compose.ui.platform.LocalConfiguration provides localizedContext.resources.configuration,
                androidx.compose.ui.platform.LocalLayoutDirection provides layoutDirection,
                com.example.ui.theme.LocalVaultPalette provides activePalette,
                com.example.ui.theme.LocalThemeMode provides themeMode,
                com.example.ui.theme.LocalCoverThemePolicy provides effectiveCoverPolicy,
                com.example.ui.theme.LocalTypographyStyle provides typographyStyle,
                com.example.ui.theme.LocalDarkSurfaceStyle provides darkSurfaceStyle,
                com.example.ui.theme.LocalLightSurfaceStyle provides lightSurfaceStyle,
                com.example.ui.theme.LocalTextScalePreset provides textScalePreset,
                com.example.ui.theme.LocalAmbientTintEnabled provides ambientTintEnabled,
                com.example.ui.theme.LocalOledExtraDim provides oledExtraDimPercent,
                com.example.ui.theme.LocalReduceBlur provides reduceBlurEnabled,
                com.example.ui.util.LocalReduceMotion provides effectiveReduceMotion,
                com.example.ui.components.LocalTransientMessenger provides viewModel.messenger
            ) {
                val isDecoyActive by viewModel.isDecoyActive.collectAsState()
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
                    scheduleEndMinutes = scheduleEndMinutes,
                    isDecoySession = isDecoyActive
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = com.example.ui.theme.VColor.Bg,
                        contentColor = com.example.ui.theme.VColor.TextPrimary
                    ) {
                        val isUnlocked by viewModel.isUnlocked.collectAsState()
                        val privacyCurtainEnabled by viewModel.privacyCurtainEnabled.collectAsState()
                        val showPrivacyCurtain = privacyCurtainEnabled &&
                            isUnlocked &&
                            !isCoverScreen &&
                            !isInPip &&
                            (!hasWindowFocus || isLifecyclePaused)
                        androidx.compose.runtime.CompositionLocalProvider(
                            com.example.ui.components.LocalDecoySessionActive provides isDecoyActive
                        ) {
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
                                com.example.ui.components.PrivacyCurtainOverlay(
                                    visible = showPrivacyCurtain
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

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        hasWindowFocus = hasFocus
    }

    override fun onResume() {
        super.onResume()
        isLifecyclePaused = false
        applySecurityFlags()
        checkAutoLockTimeout()
        accelerometer?.let {
            sensorManager?.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        isLifecyclePaused = true
        sensorManager?.unregisterListener(sensorListener)
    }

    private fun applySecurityFlags() {
        val shouldApplySecureFlag = com.example.security.EmulatorSecurityPolicy.shouldApplyFlagSecure(
            userPreferenceEnabled = viewModel.securityManager.isFlagSecureEnabled,
            isDebugBuild = BuildConfig.DEBUG
        )
        if (shouldApplySecureFlag) {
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
