package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.net.Uri
import com.example.core.DiagLog
import com.example.core.ErrorBreadcrumbTracker
import com.example.core.PanicController
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.health.VaultBannerError
import com.example.data.model.AuditCategory
import com.example.data.model.AuditSeverity
import com.example.data.model.IntruderEventEntity
import com.example.data.prefs.MiniAppStateStore
import com.example.core.PreUnlockCrashSpool
import com.example.security.AutoWipePolicy
import com.example.security.DisguiseMode
import com.example.security.EphemeralShareBridge
import com.example.security.MasterVaultCipher
import com.example.security.PinSecurityManager
import com.example.security.SecretWalletCrypto
import com.example.security.SensitiveClipboardManager
import com.example.security.VaultCryptoException
import com.example.ui.components.ScrollStore
import com.example.ui.components.TransientMessenger
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URLEncoder

/**
 * ViewModel delegate managing authentication/session lifecycle, navigation backstack,
 * panic lock, intruder security alerts, sensitive clipboard, browser handoff, and error banners.
 */
class VaultSessionDelegate(
    private val application: Application,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val securityManager: PinSecurityManager,
    private val messenger: TransientMessenger,
    private val scrollStore: ScrollStore,
    private val thumbnailGenerator: ThumbnailGenerator,
    private val miniAppStateStore: MiniAppStateStore,
    private val onUnlockedRefresh: (isDecoy: Boolean) -> Unit,
    private val onLogAuditEvent: (category: AuditCategory, severity: AuditSeverity, title: String, detail: String) -> Unit,
    private val onLockCleanup: () -> Unit,
    private val onAutoWipeReset: () -> Unit,
    private val onRecordErrorLog: ((title: String, message: String, category: ErrorCategory, throwable: Throwable?) -> Unit)? = null
) {
    private val _errorBanner = MutableStateFlow<VaultBannerError?>(null)
    val errorBanner: StateFlow<VaultBannerError?> = _errorBanner.asStateFlow()
    private var pendingRetryAction: (() -> Unit)? = null

    private val _autoLockSecondsFlow = MutableStateFlow(securityManager.autoLockSeconds)
    val autoLockSecondsFlow: StateFlow<Int> = _autoLockSecondsFlow.asStateFlow()

    private val _isDecoyActive = MutableStateFlow(securityManager.isDecoySessionActive)
    val isDecoyActive: StateFlow<Boolean> = _isDecoyActive.asStateFlow()

    val unseenIntruderCount: StateFlow<Int> = combine(database.intruderEventDao().getUnseenCount(), _isDecoyActive) { count, isDecoy ->
        if (isDecoy) 0 else count
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), 0)

    val allIntruderEvents: StateFlow<List<IntruderEventEntity>> = combine(database.intruderEventDao().getAllEvents(), _isDecoyActive) { events, isDecoy ->
        if (isDecoy) emptyList() else events
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _showSecurityAlertSheet = MutableStateFlow(false)
    val showSecurityAlertSheet: StateFlow<Boolean> = _showSecurityAlertSheet.asStateFlow()

    private val _unseenEventsForAlert = MutableStateFlow<List<IntruderEventEntity>>(emptyList())
    val unseenEventsForAlert: StateFlow<List<IntruderEventEntity>> = _unseenEventsForAlert.asStateFlow()

    private val _currentScreen = MutableStateFlow(defaultCoverScreen())
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _showGlobalSearch = MutableStateFlow(false)
    val showGlobalSearch: StateFlow<Boolean> = _showGlobalSearch.asStateFlow()

    private val _globalSearchQuery = MutableStateFlow("")
    val globalSearchQuery: StateFlow<String> = _globalSearchQuery.asStateFlow()

    private val _browserSessionEpoch = MutableStateFlow(0L)
    val browserSessionEpoch: StateFlow<Long> = _browserSessionEpoch.asStateFlow()

    private val _pendingBrowserUrl = MutableStateFlow<String?>(null)
    val pendingBrowserUrl: StateFlow<String?> = _pendingBrowserUrl.asStateFlow()

    private val _pendingBrowserCredential = MutableStateFlow<VaultViewModel.BrowserCredentialFill?>(null)
    val pendingBrowserCredential: StateFlow<VaultViewModel.BrowserCredentialFill?> = _pendingBrowserCredential.asStateFlow()

    private val _pendingCoverAction = MutableStateFlow<String?>(null)
    val pendingCoverAction: StateFlow<String?> = _pendingCoverAction.asStateFlow()

    private val screenBackStack = mutableListOf<Screen>()

    private fun defaultCoverScreen(): Screen {
        return if (securityManager.isDirectPinLaunchEnabled) {
            Screen.PinEntry
        } else {
            when (securityManager.disguiseMode) {
                DisguiseMode.CALCULATOR -> Screen.CalculatorCover
                DisguiseMode.NOTES -> Screen.NotesCover
                DisguiseMode.WEATHER -> Screen.WeatherCover
                DisguiseMode.CLOCK -> Screen.ClockCover
                else -> Screen.SimCover
            }
        }
    }

    fun reportError(
        title: String,
        message: String,
        category: ErrorCategory = ErrorCategory.GENERAL,
        showHealthShortcut: Boolean = false,
        throwable: Throwable? = null,
        retryAction: (() -> Unit)? = null
    ) {
        DiagLog.e("error", "$title: $message", t = throwable, notifyPersistentHook = false)
        if (!_isDecoyActive.value) {
            onRecordErrorLog?.invoke(title, message, category, throwable)
        }
        pendingRetryAction = retryAction
        _errorBanner.value = VaultBannerError(
            id = System.currentTimeMillis(),
            title = title,
            message = message,
            category = category,
            canRetry = retryAction != null,
            showHealthShortcut = showHealthShortcut
        )
    }

    fun retryLastError() {
        val action = pendingRetryAction
        pendingRetryAction = null
        _errorBanner.value = null
        action?.invoke()
    }

    fun dismissError() {
        pendingRetryAction = null
        _errorBanner.value = null
    }

    fun setQuickAutoLockSeconds(seconds: Int) {
        securityManager.autoLockSeconds = seconds
        _autoLockSecondsFlow.value = seconds
        val label = when (seconds) {
            PinSecurityManager.AUTO_LOCK_IMMEDIATE -> "Immediate on exit"
            PinSecurityManager.AUTO_LOCK_ON_APP_CLOSE -> "When app closes"
            in 1..59 -> "${seconds}s timer"
            else -> "${seconds / 60}m timer"
        }
        messenger.show("Privacy lock set: $label")
    }

    fun setShowGlobalSearch(show: Boolean) {
        _showGlobalSearch.value = show
        if (!show) _globalSearchQuery.value = ""
    }

    fun setGlobalSearchQuery(q: String) {
        _globalSearchQuery.value = q
    }

    fun openUrlInPrivateBrowser(url: String, credential: VaultViewModel.BrowserCredentialFill? = null) {
        if (_isDecoyActive.value) return
        val normalized = when {
            url.startsWith("http://", true) || url.startsWith("https://", true) -> url
            url.contains(".") -> "https://$url"
            else -> "https://duckduckgo.com/?q=${URLEncoder.encode(url, "UTF-8")}"
        }
        _pendingBrowserUrl.value = normalized
        _pendingBrowserCredential.value = credential
        navigateTo(Screen.PrivateBrowser)
    }

    fun consumePendingBrowserUrl(): String? = _pendingBrowserUrl.value.also { _pendingBrowserUrl.value = null }

    fun consumePendingBrowserCredential(): VaultViewModel.BrowserCredentialFill? =
        _pendingBrowserCredential.value.also { _pendingBrowserCredential.value = null }

    fun setPendingCoverAction(action: String?) {
        _pendingCoverAction.value = action
    }

    fun consumePendingCoverAction(): String? = _pendingCoverAction.value.also { _pendingCoverAction.value = null }

    fun copySensitive(label: String, secret: String) {
        val timeout = securityManager.clipboardClearSeconds
        SensitiveClipboardManager.copySensitive(
            context = application,
            label = label,
            secret = secret,
            timeoutSeconds = timeout
        )
        val suffix = if (timeout > 0) " (auto-clears in ${timeout}s)" else ""
        messenger.show("Copied $label$suffix")
    }

    fun navigateTo(screen: Screen, addToBackStack: Boolean = true) {
        if (_isDecoyActive.value && screen == Screen.ErrorLog) return
        if (addToBackStack && _currentScreen.value != screen) {
            if (screenBackStack.lastOrNull() != _currentScreen.value) {
                screenBackStack.add(_currentScreen.value)
            }
        }
        if (!_isDecoyActive.value) {
            ErrorBreadcrumbTracker.recordScreen(screen.safeBreadcrumbLabel())
        }
        _currentScreen.value = screen
    }

    fun popBackStack(): Boolean {
        while (screenBackStack.isNotEmpty()) {
            val prev = screenBackStack.removeAt(screenBackStack.size - 1)
            if (prev != _currentScreen.value) {
                if (!_isDecoyActive.value) {
                    ErrorBreadcrumbTracker.recordScreen(prev.safeBreadcrumbLabel())
                }
                _currentScreen.value = prev
                return true
            }
        }
        return false
    }

    fun navigateBackOrDefault(fallback: Screen = Screen.VaultMain) {
        if (!popBackStack()) {
            if (!_isDecoyActive.value) {
                ErrorBreadcrumbTracker.recordScreen(fallback.safeBreadcrumbLabel())
            }
            _currentScreen.value = fallback
        }
    }

    fun unlockVault(isDecoy: Boolean = false) {
        try {
            MasterVaultCipher.ensureKeyAvailable()
            SecretWalletCrypto.ensureKeyAvailable()
        } catch (e: VaultCryptoException) {
            _isDecoyActive.value = false
            securityManager.isDecoySessionActive = false
            _isUnlocked.value = false
            PreUnlockCrashSpool(application).writeSpoolRecord(
                threadName = Thread.currentThread().name,
                throwable = e,
                isFatal = false
            )
            DiagLog.e("security", "Keystore unlock block: ${e.message}", t = e, notifyPersistentHook = false)
            pendingRetryAction = { unlockVault(isDecoy) }
            _errorBanner.value = VaultBannerError(
                id = System.currentTimeMillis(),
                title = "Keystore Unavailable",
                message = e.message ?: VaultCryptoException.DEFAULT_MESSAGE,
                category = ErrorCategory.SECURITY,
                canRetry = true,
                showHealthShortcut = false
            )
            return
        }

        _errorBanner.value = null
        pendingRetryAction = null
        _isDecoyActive.value = isDecoy
        securityManager.isDecoySessionActive = isDecoy
        _isUnlocked.value = true
        screenBackStack.clear()

        if (!isDecoy) {
            onLogAuditEvent(
                AuditCategory.UNLOCK,
                AuditSeverity.INFO,
                "Vault unlocked",
                "Cover mode: ${securityManager.disguiseMode.name}"
            )
            scope.launch {
                try {
                    val unseen = withContext(Dispatchers.IO) {
                        database.intruderEventDao().getUnseenEventsSync()
                    }
                    if (unseen.isNotEmpty()) {
                        _unseenEventsForAlert.value = unseen
                        _showSecurityAlertSheet.value = true
                        onLogAuditEvent(
                            AuditCategory.FAILURE,
                            AuditSeverity.WARNING,
                            "${unseen.size} failed unlock attempt(s) detected",
                            "Review captured attempts in Intruder Logs"
                        )
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    DiagLog.w("intruder", "Failed checking unseen intruder logs: ${e.javaClass.simpleName}")
                }
            }
        }

        securityManager.lastUnlockTimestamp = System.currentTimeMillis()
        val dest = if (!securityManager.isFirstTimeSetupDone) Screen.FirstTimePermissions else Screen.VaultMain
        if (!isDecoy) {
            ErrorBreadcrumbTracker.recordAction("Unlocked vault session")
            ErrorBreadcrumbTracker.recordScreen(dest.safeBreadcrumbLabel())
        }
        _currentScreen.value = dest
        onUnlockedRefresh(isDecoy)
    }

    fun completeFirstTimeOnboarding() {
        securityManager.isFirstTimeSetupDone = true
        screenBackStack.clear()
        if (!_isUnlocked.value) {
            unlockVault(isDecoy = _isDecoyActive.value)
            return
        }
        val decoy = _isDecoyActive.value
        if (!decoy) {
            ErrorBreadcrumbTracker.recordAction("Completed first-time onboarding")
            ErrorBreadcrumbTracker.recordScreen(Screen.VaultMain.safeBreadcrumbLabel())
        }
        _currentScreen.value = Screen.VaultMain
        onUnlockedRefresh(decoy)
    }

    fun checkAutoWipe() {
        val days = securityManager.autoWipeDays
        val lastUnlock = securityManager.lastUnlockTimestamp
        if (AutoWipePolicy.shouldAutoWipe(lastUnlock, days)) {
            onAutoWipeReset()
            DiagLog.w("security", "Vault auto-wiped due to $days days of inactivity")
        }
    }

    fun dismissSecurityAlert() {
        _showSecurityAlertSheet.value = false
        scope.launch(Dispatchers.IO) {
            try {
                database.intruderEventDao().markAllAsSeen()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                DiagLog.w("intruder", "Could not mark intruder events seen: ${e.javaClass.simpleName}")
            }
        }
    }

    fun deleteIntruderPhotos() {
        _showSecurityAlertSheet.value = false
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val events = database.intruderEventDao().getUnseenEventsSync()
                    events.forEach { event ->
                        event.photoUri?.let { uriStr ->
                            runCatching {
                                val file = File(Uri.parse(uriStr).path ?: "")
                                if (file.exists()) file.delete()
                            }
                        }
                    }
                    database.intruderEventDao().clearAll()
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Clear intruder logs failed",
                    e.message ?: "Could not delete intruder log records.",
                    ErrorCategory.STORAGE,
                    false
                ) { deleteIntruderPhotos() }
            }
        }
    }

    fun lockVault() {
        val wasUnlocked = _isUnlocked.value && !_isDecoyActive.value
        screenBackStack.clear()
        scrollStore.clearAll()
        pendingRetryAction = null
        _errorBanner.value = null
        _isUnlocked.value = false
        _showGlobalSearch.value = false
        _globalSearchQuery.value = ""
        onLockCleanup()
        thumbnailGenerator.clearMemoryCache()
        EphemeralShareBridge.purgeAll(application)
        _isDecoyActive.value = false
        _pendingBrowserUrl.value = null
        _pendingBrowserCredential.value = null
        _browserSessionEpoch.value = _browserSessionEpoch.value + 1L
        SensitiveClipboardManager.clearNow(application)
        securityManager.isDecoySessionActive = false
        if (wasUnlocked) {
            onLogAuditEvent(AuditCategory.LOCK, AuditSeverity.INFO, "Vault locked", "Session & memory indexes cleared")
        }
        _currentScreen.value = defaultCoverScreen()
    }

    fun triggerPanicLock(activity: Activity? = null) {
        if (_isUnlocked.value && !_isDecoyActive.value) {
            onLogAuditEvent(AuditCategory.LOCK, AuditSeverity.WARNING, "Panic lock triggered", "Clipboard & browser session wiped")
        }
        val controller = PanicController(
            onStopPlayback = { onLockCleanup() },
            onLockVault = {
                SensitiveClipboardManager.clearNow(application)
                EphemeralShareBridge.purgeAll(application)
                thumbnailGenerator.clearMemoryCache()
                miniAppStateStore.clearSavedBrowserTabs()
            },
            onResetToCover = { lockVault() },
            activityProvider = { activity }
        )
        controller.panic()
    }
}
