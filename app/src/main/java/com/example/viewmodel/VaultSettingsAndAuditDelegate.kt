package com.example.viewmodel

import android.app.PendingIntent
import android.content.Context
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.AuditCategory
import com.example.data.model.AuditSeverity
import com.example.data.model.MediaBookmarkEntity
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.ResumePolicy
import com.example.data.model.SecurityAuditEventEntity
import com.example.data.repository.VaultRepository
import com.example.security.DisguiseLauncherManager
import com.example.security.DisguiseMode
import com.example.security.PinSecurityManager
import com.example.security.SourceCleanupCandidate
import com.example.ui.components.TransientMessenger
import com.example.ui.theme.CoverThemePolicy
import com.example.ui.theme.DarkSurfaceStyle
import com.example.ui.theme.LightSurfaceStyle
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TypographyStyle
import com.example.ui.theme.VaultPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Modular ViewModel delegate managing:
 * - Theme, surface polarity, OLED dimming, disguise icon & coach tip preferences
 * - Offline Security Audit Timeline (strictly hidden & disabled during Decoy sessions)
 * - Verified Source Cleanup after internal AES-256-GCM encryption
 * - Media chapter bookmarks & per-item playback speed/position memory
 */
class VaultSettingsAndAuditDelegate(
    private val context: Context,
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val repository: VaultRepository,
    private val securityManager: PinSecurityManager,
    private val messenger: TransientMessenger,
    private val isDecoyActive: StateFlow<Boolean>,
    private val reportError: (title: String, message: String, category: ErrorCategory, retry: (() -> Unit)?) -> Unit
) {
    private val _activePalette = MutableStateFlow(VaultPalette.fromId(securityManager.activePaletteId))
    val activePalette: StateFlow<VaultPalette> = _activePalette.asStateFlow()

    fun selectPalette(palette: VaultPalette) {
        _activePalette.value = palette
        securityManager.activePaletteId = palette.id
    }

    private val _themeMode = MutableStateFlow(ThemeMode.fromId(securityManager.themeModeId))
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    fun selectThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        securityManager.themeModeId = mode.id
    }

    private val _coverThemePolicy = MutableStateFlow(CoverThemePolicy.fromId(securityManager.coverThemePolicyId))
    val coverThemePolicy: StateFlow<CoverThemePolicy> = _coverThemePolicy.asStateFlow()

    fun selectCoverThemePolicy(policy: CoverThemePolicy) {
        _coverThemePolicy.value = policy
        securityManager.coverThemePolicyId = policy.id
    }

    private val _typographyStyle = MutableStateFlow(TypographyStyle.fromId(securityManager.typographyStyleId))
    val typographyStyle: StateFlow<TypographyStyle> = _typographyStyle.asStateFlow()

    fun selectTypographyStyle(style: TypographyStyle) {
        _typographyStyle.value = style
        securityManager.typographyStyleId = style.id
    }

    private val _highContrastDaylight = MutableStateFlow(securityManager.isHighContrastDaylightEnabled)
    val highContrastDaylight: StateFlow<Boolean> = _highContrastDaylight.asStateFlow()

    fun setHighContrastDaylight(enabled: Boolean) {
        _highContrastDaylight.value = enabled
        securityManager.isHighContrastDaylightEnabled = enabled
    }

    private val _darkSurfaceStyle = MutableStateFlow(DarkSurfaceStyle.fromId(securityManager.darkSurfaceStyleId))
    val darkSurfaceStyle: StateFlow<DarkSurfaceStyle> = _darkSurfaceStyle.asStateFlow()

    fun selectDarkSurfaceStyle(style: DarkSurfaceStyle) {
        _darkSurfaceStyle.value = style
        securityManager.darkSurfaceStyleId = style.id
    }

    private val _lightSurfaceStyle = MutableStateFlow(LightSurfaceStyle.fromId(securityManager.lightSurfaceStyleId))
    val lightSurfaceStyle: StateFlow<LightSurfaceStyle> = _lightSurfaceStyle.asStateFlow()

    fun selectLightSurfaceStyle(style: LightSurfaceStyle) {
        _lightSurfaceStyle.value = style
        securityManager.lightSurfaceStyleId = style.id
    }

    private val _textScalePreset = MutableStateFlow(TextScalePreset.fromId(securityManager.textScalePresetId))
    val textScalePreset: StateFlow<TextScalePreset> = _textScalePreset.asStateFlow()

    fun selectTextScalePreset(preset: TextScalePreset) {
        _textScalePreset.value = preset
        securityManager.textScalePresetId = preset.id
    }

    private val _scheduleStartMinutes = MutableStateFlow(securityManager.scheduleStartMinutes)
    val scheduleStartMinutes: StateFlow<Int> = _scheduleStartMinutes.asStateFlow()

    private val _scheduleEndMinutes = MutableStateFlow(securityManager.scheduleEndMinutes)
    val scheduleEndMinutes: StateFlow<Int> = _scheduleEndMinutes.asStateFlow()

    fun setDarkScheduleWindow(startMinutes: Int, endMinutes: Int) {
        val normStart = ((startMinutes % 1440) + 1440) % 1440
        val normEnd = ((endMinutes % 1440) + 1440) % 1440
        _scheduleStartMinutes.value = normStart
        _scheduleEndMinutes.value = normEnd
        securityManager.scheduleStartMinutes = normStart
        securityManager.scheduleEndMinutes = normEnd
    }

    private val _ambientTintEnabled = MutableStateFlow(securityManager.isAmbientTintEnabled)
    val ambientTintEnabled: StateFlow<Boolean> = _ambientTintEnabled.asStateFlow()

    fun setAmbientTintEnabled(enabled: Boolean) {
        _ambientTintEnabled.value = enabled
        securityManager.isAmbientTintEnabled = enabled
    }

    private val _oledExtraDimPercent = MutableStateFlow(securityManager.oledExtraDimPercent)
    val oledExtraDimPercent: StateFlow<Float> = _oledExtraDimPercent.asStateFlow()

    fun setOledExtraDimPercent(percent: Float) {
        val clamped = percent.coerceIn(0f, 0.65f)
        _oledExtraDimPercent.value = clamped
        securityManager.oledExtraDimPercent = clamped
    }

    private val _reduceMotionEnabled = MutableStateFlow(securityManager.isReduceMotionEnabled)
    val reduceMotionEnabled: StateFlow<Boolean> = _reduceMotionEnabled.asStateFlow()

    fun setReduceMotionEnabled(enabled: Boolean) {
        _reduceMotionEnabled.value = enabled
        securityManager.isReduceMotionEnabled = enabled
    }

    private val _reduceBlurEnabled = MutableStateFlow(securityManager.isReduceBlurEnabled)
    val reduceBlurEnabled: StateFlow<Boolean> = _reduceBlurEnabled.asStateFlow()

    fun setReduceBlurEnabled(enabled: Boolean) {
        _reduceBlurEnabled.value = enabled
        securityManager.isReduceBlurEnabled = enabled
    }

    private val _appLanguage = MutableStateFlow(securityManager.appLanguageCode)
    val appLanguage: StateFlow<String> = _appLanguage.asStateFlow()

    fun setAppLanguage(languageCode: String) {
        val normalized = com.example.core.LocaleHelper.normalizeLanguageCode(languageCode)
        securityManager.appLanguageCode = normalized
        _appLanguage.value = normalized
        com.example.core.LocaleHelper.applyPlatformAppLocale(context, normalized)
    }

    private val _dashboardHiddenSections = MutableStateFlow(securityManager.dashboardHiddenSections)
    val dashboardHiddenSections: StateFlow<Set<String>> = _dashboardHiddenSections.asStateFlow()

    fun toggleDashboardSection(sectionKey: String) {
        val updated = _dashboardHiddenSections.value.toMutableSet()
        if (!updated.add(sectionKey)) updated.remove(sectionKey)
        securityManager.dashboardHiddenSections = updated
        _dashboardHiddenSections.value = updated
    }

    fun resetDashboardSections() {
        securityManager.dashboardHiddenSections = emptySet()
        _dashboardHiddenSections.value = emptySet()
    }

    private val _perCoverPolicies = MutableStateFlow(
        securityManager.getAllPerCoverThemePolicyIds()
            .mapValues { (_, id) -> CoverThemePolicy.fromId(id) }
    )
    val perCoverPolicies: StateFlow<Map<DisguiseMode, CoverThemePolicy>> = _perCoverPolicies.asStateFlow()

    fun setPerCoverPolicy(mode: DisguiseMode, policy: CoverThemePolicy?) {
        securityManager.setPerCoverThemePolicyId(mode, policy?.id)
        _perCoverPolicies.value = securityManager.getAllPerCoverThemePolicyIds()
            .mapValues { (_, id) -> CoverThemePolicy.fromId(id) }
    }

    private val _disguiseIconStyleId = MutableStateFlow(securityManager.disguiseIconStyleId)
    val disguiseIconStyleId: StateFlow<String> = _disguiseIconStyleId.asStateFlow()

    fun selectDisguiseIconStyle(mode: DisguiseMode?) {
        val styleId = mode?.name ?: ""
        securityManager.disguiseIconStyleId = styleId
        _disguiseIconStyleId.value = styleId
        val targetMode = mode ?: securityManager.disguiseMode
        DisguiseLauncherManager.applyDisguise(context, targetMode)
    }

    private val _dashboardGreeting = MutableStateFlow(securityManager.dashboardGreeting)
    val dashboardGreeting: StateFlow<String> = _dashboardGreeting.asStateFlow()

    fun setDashboardGreeting(greeting: String) {
        val clean = greeting.trim().ifBlank { "Private Safe" }.take(36)
        securityManager.dashboardGreeting = clean
        _dashboardGreeting.value = clean
    }

    private val _trashRetentionDays = MutableStateFlow(securityManager.trashRetentionDays)
    val trashRetentionDays: StateFlow<Int> = _trashRetentionDays.asStateFlow()

    fun setTrashRetentionDays(days: Int) {
        val safe = days.coerceIn(1, 90)
        securityManager.trashRetentionDays = safe
        _trashRetentionDays.value = safe
        scope.launch {
            runCatching { repository.purgeOldTrash(safe) }
        }
    }

    private val _dismissedCoachTips = MutableStateFlow(securityManager.dismissedCoachTips)
    val dismissedCoachTips: StateFlow<Set<String>> = _dismissedCoachTips.asStateFlow()

    fun dismissCoachTip(tipKey: String) {
        securityManager.dismissCoachTip(tipKey)
        _dismissedCoachTips.value = securityManager.dismissedCoachTips
    }

    fun resetCoachTips() {
        securityManager.resetCoachTips()
        _dismissedCoachTips.value = emptySet()
    }

    fun applyRestoredSettings(settings: Map<String, Any>) {
        (settings["activePalette"] as? String)?.let { selectPalette(VaultPalette.fromId(it)) }
        (settings["themeMode"] as? String)?.let { selectThemeMode(ThemeMode.fromId(it)) }
        (settings["coverThemePolicy"] as? String)?.let { selectCoverThemePolicy(CoverThemePolicy.fromId(it)) }
        (settings["typographyStyle"] as? String)?.let { selectTypographyStyle(TypographyStyle.fromId(it)) }
        (settings["highContrastDaylight"] as? Boolean)?.let { setHighContrastDaylight(it) }
        (settings["darkSurfaceStyle"] as? String)?.let { selectDarkSurfaceStyle(DarkSurfaceStyle.fromId(it)) }
        (settings["lightSurfaceStyle"] as? String)?.let { selectLightSurfaceStyle(LightSurfaceStyle.fromId(it)) }
        (settings["textScalePreset"] as? String)?.let { selectTextScalePreset(TextScalePreset.fromId(it)) }
        val sStart = (settings["scheduleStartMinutes"] as? Number)?.toInt()
        val sEnd = (settings["scheduleEndMinutes"] as? Number)?.toInt()
        if (sStart != null && sEnd != null) setDarkScheduleWindow(sStart, sEnd)
        (settings["ambientTintEnabled"] as? Boolean)?.let { setAmbientTintEnabled(it) }
        (settings["reduceMotionEnabled"] as? Boolean)?.let { setReduceMotionEnabled(it) }
        (settings["reduceBlurEnabled"] as? Boolean)?.let { setReduceBlurEnabled(it) }
        (settings["appLanguage"] as? String)?.let { setAppLanguage(it) }
        (settings["dashboardGreeting"] as? String)?.let { setDashboardGreeting(it) }
        (settings["trashRetentionDays"] as? Number)?.toInt()?.let { setTrashRetentionDays(it) }
    }

    fun currentSettingsSnapshot(): Map<String, Any> = mapOf(
        "autoLockSeconds" to securityManager.autoLockSeconds,
        "disguiseMode" to securityManager.disguiseMode.name,
        "activePalette" to activePalette.value.id,
        "themeMode" to themeMode.value.id,
        "coverThemePolicy" to coverThemePolicy.value.id,
        "typographyStyle" to typographyStyle.value.id,
        "highContrastDaylight" to highContrastDaylight.value,
        "darkSurfaceStyle" to darkSurfaceStyle.value.id,
        "lightSurfaceStyle" to lightSurfaceStyle.value.id,
        "textScalePreset" to textScalePreset.value.id,
        "scheduleStartMinutes" to scheduleStartMinutes.value,
        "scheduleEndMinutes" to scheduleEndMinutes.value,
        "ambientTintEnabled" to ambientTintEnabled.value,
        "reduceMotionEnabled" to reduceMotionEnabled.value,
        "reduceBlurEnabled" to reduceBlurEnabled.value,
        "appLanguage" to appLanguage.value,
        "dashboardGreeting" to dashboardGreeting.value,
        "trashRetentionDays" to trashRetentionDays.value,
        "isShakeToLock" to securityManager.isShakeToLockEnabled
    )

    private val auditHelper = VaultAuditAndCleanupHelper(
        context = context,
        scope = scope,
        database = database,
        messenger = messenger,
        isDecoyActive = isDecoyActive,
        reportError = reportError
    )

    val securityAuditEvents: StateFlow<List<SecurityAuditEventEntity>> get() = auditHelper.securityAuditEvents
    fun logAuditEvent(category: AuditCategory, severity: AuditSeverity = AuditSeverity.INFO, title: String, detail: String = "") =
        auditHelper.logAuditEvent(category, severity, title, detail)
    fun clearSecurityAuditTimeline() = auditHelper.clearSecurityAuditTimeline()

    val cleanableSources: StateFlow<List<SourceCleanupCandidate>> get() = auditHelper.cleanableSources
    val isScanningCleanable: StateFlow<Boolean> get() = auditHelper.isScanningCleanable
    val pendingMediaStoreDeleteRequest: StateFlow<Pair<PendingIntent, List<Long>>?> get() = auditHelper.pendingMediaStoreDeleteRequest

    fun scanCleanableOriginalSources(allMedia: List<com.example.data.model.VaultMediaItem>) =
        auditHelper.scanCleanableOriginalSources(allMedia)
    fun cleanVerifiedOriginalSources(candidates: List<SourceCleanupCandidate>) =
        auditHelper.cleanVerifiedOriginalSources(candidates)
    fun onMediaStoreDeleteConfirmed(confirmed: Boolean, affectedIds: List<Long>) =
        auditHelper.onMediaStoreDeleteConfirmed(confirmed, affectedIds)

    fun observeMediaBookmarks(mediaId: Long): Flow<List<MediaBookmarkEntity>> = auditHelper.observeMediaBookmarks(mediaId)
    fun addMediaBookmark(mediaId: Long, positionMs: Long, label: String) = auditHelper.addMediaBookmark(mediaId, positionMs, label)
    fun deleteMediaBookmark(bookmarkId: Long) = auditHelper.deleteMediaBookmark(bookmarkId)

    private val _privacyCurtainEnabled = MutableStateFlow(securityManager.isPrivacyCurtainEnabled)
    val privacyCurtainEnabled: StateFlow<Boolean> = _privacyCurtainEnabled.asStateFlow()

    fun setPrivacyCurtainEnabled(enabled: Boolean) {
        _privacyCurtainEnabled.value = enabled
        securityManager.isPrivacyCurtainEnabled = enabled
    }

    private val _backupReminderIntervalDays = MutableStateFlow(securityManager.backupReminderIntervalDays)
    val backupReminderIntervalDays: StateFlow<Int> = _backupReminderIntervalDays.asStateFlow()

    fun setBackupReminderIntervalDays(days: Int) {
        securityManager.backupReminderIntervalDays = days
        _backupReminderIntervalDays.value = securityManager.backupReminderIntervalDays
    }

    private val _lastBackupTimestampMs = MutableStateFlow(securityManager.lastBackupTimestampMs)
    val lastBackupTimestampMs: StateFlow<Long> = _lastBackupTimestampMs.asStateFlow()

    fun recordBackupExportedNow() {
        val now = System.currentTimeMillis()
        securityManager.lastBackupTimestampMs = now
        _lastBackupTimestampMs.value = now
    }

    private val _lastBackupVerifiedTimestampMs = MutableStateFlow(securityManager.lastBackupVerifiedTimestampMs)
    val lastBackupVerifiedTimestampMs: StateFlow<Long> = _lastBackupVerifiedTimestampMs.asStateFlow()

    private val _lastBackupVerifiedFormat = MutableStateFlow(securityManager.lastBackupVerifiedFormat)
    val lastBackupVerifiedFormat: StateFlow<String> = _lastBackupVerifiedFormat.asStateFlow()

    fun recordBackupVerifiedNow(formatLabel: String) {
        val now = System.currentTimeMillis()
        val cleanFormat = formatLabel.trim().take(24)
        securityManager.lastBackupVerifiedTimestampMs = now
        securityManager.lastBackupVerifiedFormat = cleanFormat
        _lastBackupVerifiedTimestampMs.value = now
        _lastBackupVerifiedFormat.value = cleanFormat
    }

    private val _backupReminderNotifications = MutableStateFlow(securityManager.isBackupReminderNotificationsEnabled)
    val backupReminderNotifications: StateFlow<Boolean> = _backupReminderNotifications.asStateFlow()

    fun setBackupReminderNotifications(enabled: Boolean) {
        securityManager.isBackupReminderNotificationsEnabled = enabled
        _backupReminderNotifications.value = enabled
    }

    fun savePlaybackState(
        mediaId: Long,
        positionMs: Long,
        durationMs: Long,
        speed: Float,
        loopMode: Int,
        isIncognito: Boolean
    ) {
        if (isIncognito) return
        scope.launch {
            runCatching {
                val existing = database.playbackMemoryDao().get(mediaId)
                val safeDuration = durationMs.coerceAtLeast(existing?.durationMs ?: 0L)
                val finished = if (safeDuration > 0L) ResumePolicy.shouldMarkFinished(positionMs, safeDuration) else false
                database.playbackMemoryDao().upsert(
                    PlaybackMemoryEntity(
                        mediaId = mediaId,
                        positionMs = if (finished) 0L else positionMs.coerceAtLeast(0L),
                        durationMs = safeDuration,
                        finished = finished,
                        speed = speed.coerceIn(0.25f, 3.0f),
                        aspectMode = existing?.aspectMode ?: 0,
                        audioTrackId = existing?.audioTrackId,
                        subtitleTrackId = existing?.subtitleTrackId,
                        subtitleOffsetMs = existing?.subtitleOffsetMs ?: 0L,
                        loopMode = loopMode,
                        lastPdfPage = existing?.lastPdfPage ?: 0,
                        pdfPageCount = existing?.pdfPageCount ?: 0,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun savePdfPageProgress(mediaId: Long, pageIndex: Int, pageCount: Int, isIncognito: Boolean) {
        if (isIncognito || mediaId <= 0L || pageCount <= 0) return
        scope.launch {
            runCatching {
                val clampedPage = pageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                val updatedRows = database.playbackMemoryDao().updatePdfPage(
                    id = mediaId,
                    page = clampedPage,
                    pageCount = pageCount,
                    updatedAt = System.currentTimeMillis()
                )
                if (updatedRows == 0) {
                    database.playbackMemoryDao().upsert(
                        PlaybackMemoryEntity(
                            mediaId = mediaId,
                            positionMs = 0L,
                            durationMs = 0L,
                            finished = clampedPage >= pageCount - 1,
                            lastPdfPage = clampedPage,
                            pdfPageCount = pageCount,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }
}
