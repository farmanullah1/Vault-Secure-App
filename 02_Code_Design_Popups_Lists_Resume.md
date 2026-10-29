# Private Vault — PART 2 (A–F) — REFERENCE CODE: design system, window/cutout, popups, scroll retention, videos by length, resume

> **What is in this file:** Sections A–F of the Code Pack. Rules: copy first, adapt names to the repo, write `UNVERIFIED API: <name>` when unsure, never claim a build passed. No network libraries.
>
> **Reference map (this file belongs to a set of numbered files):** "Part 1" / "Spec v6" / "v6 §N" → **01**. "Part 2" / "Code Pack" (sections A–F) → **02**; (sections G–K) → **03**. "Part 2B" / "X-n" / "2B.n" → **04**. "Part 02", "Part 03", "Part 04", "file 05", "file 06" → the files with those numbers (05 = app foundation code, 06 = screens code). "Part 3" / "v5 §N" / "v5 Appendix" → **07a** (§0–30), **07b** (§31–41), **07c** (§42–49), **07d** (§50–59, Appendix A–B), **07e** (Appendix C–E). "Part 4" / "up_in_till_now" → **08**. Anything that says "attach these files" or "give this entire file" is obsolete: follow **00_START_HERE.md**.
> **Precedence when two files disagree:** 01 > 04 > 05/06 > 02/03 > 07a–e > 08.

---

## A. Design system

### A1 `ui/theme/Color.kt`
```kotlin
package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object VColor {
    val Bg = Color(0xFF000000)
    val Surface1 = Color(0xFF0A0C12)
    val Surface2 = Color(0xFF11151E)
    val Surface3 = Color(0xFF1A2030)
    val Outline = Color(0xFF242C3D)
    val OutlineStrong = Color(0xFF3A4560)
    val TextPrimary = Color(0xFFF3F6FB)
    val TextSecondary = Color(0xFFA3AEC2)
    val TextTertiary = Color(0xFF6F7B91)
    val AccentA = Color(0xFF8B7BFF)
    val AccentB = Color(0xFF2DD4F0)
    val AccentSolid = Color(0xFF6E8BFF)
    val Success = Color(0xFF34D399)
    val Warning = Color(0xFFFBBF24)
    val Danger = Color(0xFFF87171)
    val Photos = Color(0xFFF59E0B)
    val Videos = Color(0xFF8B7BFF)
    val Audio = Color(0xFF2DD4F0)
    val Files = Color(0xFF34D399)
    val GlassFill = Color(0xC711151E)      // Surface2 at ~78 %
    val GlassBorder = Color(0x99242C3D)
    val Accent = Brush.linearGradient(listOf(AccentA, AccentB))
    val ScrimTop = Brush.verticalGradient(listOf(Color(0xA6000000), Color.Transparent))
    val ScrimBottom = Brush.verticalGradient(listOf(Color.Transparent, Color(0xBF000000)))
}
```

### A2 `ui/theme/Dimens.kt`
```kotlin
package com.example.ui.theme

import androidx.compose.ui.unit.dp

object Dimens {
    val s1 = 4.dp; val s2 = 8.dp; val s3 = 12.dp; val s4 = 16.dp; val s5 = 20.dp
    val s6 = 24.dp; val s7 = 32.dp; val s8 = 40.dp; val s9 = 48.dp; val s10 = 64.dp
    val EdgeMargin = 16.dp          // keeps content away from rounded display corners
    val Touch = 48.dp
    val RadiusChip = 12.dp; val RadiusButton = 16.dp; val RadiusCard = 20.dp
    val RadiusSheet = 28.dp; val RadiusThumb = 12.dp; val RadiusPill = 28.dp
    val Border = 1.dp; val BorderStrong = 2.dp
    val ButtonPrimary = 52.dp; val ButtonSecondary = 48.dp; val Field = 56.dp
    val TopBar = 56.dp; val BottomPill = 64.dp; val MiniPlayer = 64.dp
    val Keypad = 72.dp; val KeypadLarge = 80.dp
    val VideoThumbW = 112.dp; val VideoThumbH = 63.dp
}
```

### A3 `ui/theme/Motion.kt`
```kotlin
package com.example.ui.theme

import androidx.compose.animation.core.*

object Motion {
    const val MICRO = 120; const val STANDARD = 240; const val EMPHASIZED = 360; const val SCREEN = 300
    const val POPUP_MS = 3500L           // transient popup duration (Spec v6 §6.3)
    const val POPUP_ACTION_MS = 4000L    // popups with an action
    const val HUD_FADE_MS = 600
    const val CONTROLS_HIDE_MS = 3000L
    fun <T> spring() = spring<T>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
    fun <T> standard(reduce: Boolean) = if (reduce) tween<T>(80) else tween(STANDARD, easing = FastOutSlowInEasing)
}
```

### A4 `ui/theme/Theme.kt` and base components
```kotlin
package com.example.ui.theme

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Scheme = darkColorScheme(
    background = VColor.Bg, surface = VColor.Surface1, surfaceVariant = VColor.Surface2,
    primary = VColor.AccentSolid, onPrimary = Color.White,
    onBackground = VColor.TextPrimary, onSurface = VColor.TextPrimary,
    outline = VColor.Outline, error = VColor.Danger
)

@Composable
fun VaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = VaultType, content = content)
}

val VaultType = Typography(
    headlineLarge = androidx.compose.ui.text.TextStyle(fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold),
    headlineMedium = androidx.compose.ui.text.TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = androidx.compose.ui.text.TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium),
    bodyLarge = androidx.compose.ui.text.TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    labelLarge = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelSmall = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
)

/** Press-scale modifier used by every tappable surface (90 ms feel). */
@Composable
fun Modifier.pressable(onClick: () -> Unit, enabled: Boolean = true, role: Role = Role.Button): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.97f else 1f, label = "press")
    return this.scale(s).clickable(interactionSource = src, indication = LocalIndication.current,
        enabled = enabled, role = role, onClick = onClick)
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(modifier.heightIn(min = Dimens.ButtonPrimary).clip(RoundedCornerShape(Dimens.RadiusButton))
        .background(if (enabled) VColor.Accent else androidx.compose.ui.graphics.SolidColor(VColor.Surface3))
        .pressable(onClick, enabled).padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
        Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp))
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.heightIn(min = Dimens.ButtonSecondary).clip(RoundedCornerShape(Dimens.RadiusButton))
        .border(Dimens.Border, VColor.OutlineStrong, RoundedCornerShape(Dimens.RadiusButton))
        .pressable(onClick).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
        Text(text, color = VColor.TextPrimary, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun GlassPanel(modifier: Modifier = Modifier, radius: androidx.compose.ui.unit.Dp = Dimens.RadiusCard, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.clip(RoundedCornerShape(radius)).background(VColor.GlassFill)
        .border(Dimens.Border, VColor.GlassBorder, RoundedCornerShape(radius)), content = content)
}

@Composable
fun IconAction(icon: ImageVector, desc: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = VColor.TextPrimary) {
    Box(modifier.size(Dimens.Touch).pressable(onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(24.dp))
    }
}
```

---

## B. Window, cutout, responsive

### B1 `MainActivity` window setup (extends `FragmentActivity`)
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen()
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
    )
    window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.BLACK))
    if (Build.VERSION.SDK_INT >= 28) {
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }
    if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)   // Spec R-22
    setContent { VaultTheme { AppRoot() } }
}
```

### B2 Safe-area helper and window class
```kotlin
@Composable
fun Modifier.screenSafe(): Modifier = this.windowInsetsPadding(WindowInsets.safeDrawing)
    .padding(horizontal = Dimens.EdgeMargin)   // 16 dp from rounded corners

@Composable
fun rememberWindowClass(): WindowWidthSizeClass {
    val w = LocalConfiguration.current.screenWidthDp
    return when { w < 600 -> WindowWidthSizeClass.Compact; w < 840 -> WindowWidthSizeClass.Medium; else -> WindowWidthSizeClass.Expanded }
}

/** Adaptive grid columns for the tall phone: ~98 dp cells in portrait. */
fun photoColumns(widthDp: Int, zoomStep: Int): Int =
    (widthDp / (80 + zoomStep * 18)).coerceIn(3, 8)   // zoomStep 0..3 via pinch
```
Use `GridCells.Fixed(photoColumns(...))` for photos, `GridCells.Adaptive(160.dp)` for video grid cards, list rows for the default video view.

### B3 Landscape cutout padding for player controls
```kotlin
@Composable
fun Modifier.playerSafe(useCutoutForControls: Boolean = false): Modifier {
    val insets = if (useCutoutForControls) WindowInsets.systemBars
                 else WindowInsets.systemBars.union(WindowInsets.displayCutout)
    return this.windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Vertical))
        .padding(horizontal = 24.dp)
}
```
The video surface ignores this (fills the screen); only controls use it.

---

## C. Transient popups (3.5 s)

### C1 `ui/components/TransientMessenger.kt`
```kotlin
package com.example.ui.components

data class Popup(val text: String, val actionLabel: String? = null, val onAction: (() -> Unit)? = null, val isError: Boolean = false)

class TransientMessenger {
    private val _events = MutableSharedFlow<Popup>(replay = 0, extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val events = _events.asSharedFlow()
    fun show(text: String, isError: Boolean = false) { _events.tryEmit(Popup(text, isError = isError)) }
    fun show(text: String, actionLabel: String, onAction: () -> Unit) { _events.tryEmit(Popup(text, actionLabel, onAction)) }
}
// In AppContainer: val messenger = TransientMessenger()
// FORBIDDEN anywhere else: Toast.makeText, SnackbarDuration.Indefinite, SnackbarHostState.showSnackbar with custom timers.
```

### C2 `TransientHost` (place once near the root, above the bottom bar)
```kotlin
@Composable
fun TransientHost(messenger: TransientMessenger, modifier: Modifier = Modifier, bottomPadding: Dp = 96.dp) {
    var current by remember { mutableStateOf<Popup?>(null) }
    LaunchedEffect(messenger) {
        messenger.events.collectLatest { p ->
            current = p
            delay(if (p.actionLabel != null) Motion.POPUP_ACTION_MS else Motion.POPUP_MS)
            current = null
        }
    }
    Box(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = current != null,
            enter = fadeIn(tween(Motion.MICRO)) + slideInVertically(Motion.spring()) { it / 2 },
            exit = fadeOut(tween(Motion.MICRO)) + slideOutVertically { it / 2 },
            modifier = Modifier.padding(bottom = bottomPadding, start = Dimens.EdgeMargin, end = Dimens.EdgeMargin)
        ) {
            val p = current ?: return@AnimatedVisibility
            val dismissState = rememberSwipeToDismissBoxState(confirmValueChange = { if (it != SwipeToDismissBoxValue.Settled) { current = null; true } else false })
            SwipeToDismissBox(state = dismissState, backgroundContent = {}) {
                GlassPanel(Modifier.fillMaxWidth().heightIn(min = 48.dp), radius = 16.dp) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(p.text, Modifier.weight(1f), color = if (p.isError) VColor.Danger else VColor.TextPrimary,
                            style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                        if (p.actionLabel != null) {
                            Text(p.actionLabel, color = VColor.AccentB, style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.pressable({ p.onAction?.invoke(); current = null }).padding(start = 16.dp, top = 8.dp, bottom = 8.dp))
                        }
                    }
                }
            }
        }
    }
}
```
If `SwipeToDismissBox` is not available in the pinned Material3 version, remove the swipe wrapper and keep the 3.5 s timer (`UNVERIFIED API: SwipeToDismissBox`). **Inside the video player, use `PlayerPopup` (G6), which uses the same timings.**

---

## D. Scroll retention (list returns to the same place)

### D1 `ScrollStore` (in `AppContainer`, in memory, cleared on lock)
```kotlin
data class ScrollMemo(val index: Int = 0, val offset: Int = 0, val lastOpenedId: Long? = null)

class ScrollStore {
    private val map = HashMap<String, ScrollMemo>()
    fun get(key: String): ScrollMemo = map[key] ?: ScrollMemo()
    fun save(key: String, index: Int, offset: Int) { map[key] = (map[key] ?: ScrollMemo()).copy(index = index, offset = offset) }
    fun markOpened(key: String, mediaId: Long) { map[key] = (map[key] ?: ScrollMemo()).copy(lastOpenedId = mediaId) }
    fun reset(key: String) { map.remove(key) }
    fun clearAll() = map.clear()      // call from AuthSession.lock() side effects
}
```

### D2 Restored grid/list state
```kotlin
@Composable
fun rememberStoredLazyListState(key: String, store: ScrollStore): LazyListState {
    val memo = remember(key) { store.get(key) }
    val state = rememberLazyListState(memo.index, memo.offset)
    // Save on every change (cheap) and when leaving composition
    LaunchedEffect(state) {
        snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
            .collect { (i, o) -> store.save(key, i, o) }
    }
    return state
}
@Composable
fun rememberStoredGridState(key: String, store: ScrollStore): LazyGridState {
    val memo = remember(key) { store.get(key) }
    val state = rememberLazyGridState(memo.index, memo.offset)
    LaunchedEffect(state) {
        snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
            .collect { (i, o) -> store.save(key, i, o) }
    }
    return state
}
```

### D3 Video list usage (with Paging, highlight and ensure-visible)
```kotlin
@Composable
fun VideoListContent(vm: LibraryViewModel, store: ScrollStore, onOpen: (VideoRow, Int) -> Unit) {
    val key = "videos"
    val items = vm.videoPaging.collectAsLazyPagingItems()      // vm uses .cachedIn(viewModelScope), scoped to the library route
    val listState = rememberStoredListState(key, store)
    var pulseId by remember { mutableStateOf<Long?>(null) }

    // After returning from the player: make sure the opened item is visible, then pulse it.
    LaunchedEffect(items.loadState.refresh, Unit) {
        val id = store.get(key).lastOpenedId ?: return@LaunchedEffect
        if (items.loadState.refresh is LoadState.NotLoading) {
            val idx = vm.indexOfVideo(id)                         // Room query: COUNT of rows sorted before this one in the current sort/filter
            val visible = listState.layoutInfo.visibleItemsInfo
            if (idx != null && visible.none { it.index == idx }) listState.scrollToItem(idx.coerceAtLeast(0), -200)
            pulseId = id; delay(600); pulseId = null
        }
    }
    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 120.dp), modifier = Modifier.fillMaxSize()) {
        items(count = items.itemCount, key = items.itemKey { it.id }, contentType = items.itemContentType { "video" }) { i ->
            val row = items[i] ?: return@items VideoRowSkeleton()
            VideoListRow(row, highlighted = pulseId == row.id) { store.markOpened(key, row.id); onOpen(row, i) }
        }
    }
}
```
`rememberStoredListState` = D2 `rememberStoredLazyListState`. Requirements: `LibraryViewModel` owned by the **library nav route** (`navController.getBackStackEntry("library")`) so `cachedIn` survives. The key list never shrinks the pager (no `invalidate()` on return). Call `store.reset(key)` when sort/filter changes or after Rescan. `Pager(PagingConfig(pageSize = 60, enablePlaceholders = true, jumpThreshold = 200))` so `scrollToItem` works across unloaded pages.

### D4 Jump-to-top button
```kotlin
val showTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 12 } }
AnimatedVisibility(showTop, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
    IconAction(Icons.Rounded.KeyboardArrowUp, "Back to top", { scope.launch { listState.animateScrollToItem(0) } })
}
```

---

## E. Videos by length

### E1 `DurationBucket`
```kotlin
enum class DurationBucket(val label: String, val minMs: Long, val maxMs: Long) {
    ALL("All", 0, Long.MAX_VALUE),
    UNDER_1M("< 1 min", 0, 60_000),
    M1_5("1–5 min", 60_000, 300_000),
    M5_20("5–20 min", 300_000, 1_200_000),
    M20_60("20–60 min", 1_200_000, 3_600_000),
    OVER_60("> 60 min", 3_600_000, Long.MAX_VALUE),
    UNKNOWN("Unknown", -1, -1);
    companion object {
        fun of(durationMs: Long?): DurationBucket = when {
            durationMs == null || durationMs <= 0 -> UNKNOWN
            durationMs < 60_000 -> UNDER_1M; durationMs < 300_000 -> M1_5
            durationMs < 1_200_000 -> M5_20; durationMs < 3_600_000 -> M20_60
            else -> OVER_60
        }
    }
}
```

### E2 Room queries (`MediaDao`)
```kotlin
data class BucketCount(val bucket: Int, val n: Int)

@Dao interface MediaDao {
    // sort: 0 = date desc, 1 = date asc, 2 = name, 3 = duration desc, 4 = duration asc, 5 = size desc
    @Query("""
      SELECT m.*, p.positionMs AS resumePos, p.finished AS finished FROM media m
      LEFT JOIN playback_memory p ON p.mediaId = m.id
      WHERE m.type = 'VIDEO' AND m.inTrash = 0 AND m.missing = 0
        AND (:sourceId = 0 OR m.sourceId = :sourceId)
        AND ( (:minMs < 0 AND (m.durationMs IS NULL OR m.durationMs <= 0))
           OR (:minMs >= 0 AND m.durationMs >= :minMs AND m.durationMs < :maxMs) )
        AND (:onlyUnwatched = 0 OR p.finished IS NULL OR p.finished = 0)
      ORDER BY
        CASE :sort WHEN 0 THEN m.modifiedAt END DESC,
        CASE :sort WHEN 1 THEN m.modifiedAt END ASC,
        CASE :sort WHEN 2 THEN m.name END COLLATE NOCASE ASC,
        CASE :sort WHEN 3 THEN m.durationMs END DESC,
        CASE :sort WHEN 4 THEN m.durationMs END ASC,
        CASE :sort WHEN 5 THEN m.sizeBytes END DESC,
        m.id ASC
    """)
    fun videos(sourceId: Long, minMs: Long, maxMs: Long, onlyUnwatched: Int, sort: Int): PagingSource<Int, VideoRow>

    @Query("""
      SELECT CASE
        WHEN durationMs IS NULL OR durationMs <= 0 THEN 6
        WHEN durationMs < 60000 THEN 1 WHEN durationMs < 300000 THEN 2
        WHEN durationMs < 1200000 THEN 3 WHEN durationMs < 3600000 THEN 4 ELSE 5 END AS bucket,
        COUNT(*) AS n
      FROM media WHERE type='VIDEO' AND inTrash=0 AND missing=0 AND (:sourceId = 0 OR sourceId = :sourceId)
      GROUP BY bucket
    """)
    fun bucketCounts(sourceId: Long): Flow<List<BucketCount>>

    @Query("SELECT durationMs FROM media WHERE id = :id") suspend fun durationOf(id: Long): Long?
}
// Required index: @Entity(indices = [Index("type","durationMs"), Index("type","modifiedAt")]) ; bump DB version with an explicit Migration.
```
Counts map: bucket 1 → UNDER_1M … 5 → OVER_60, 6 → UNKNOWN; ALL = sum. `VideoRow` is a `@Embedded media` + `resumePos` + `finished` POJO.

### E3 ViewModel state
```kotlin
class LibraryViewModel(private val dao: MediaDao, private val settings: SettingsRepository) : ViewModel() {
    val bucket = MutableStateFlow(DurationBucket.ALL)
    val sort = MutableStateFlow(0)
    val source = MutableStateFlow(0L)
    val onlyUnwatched = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val videoPaging: Flow<PagingData<VideoRow>> =
        combine(bucket, sort, source, onlyUnwatched) { b, s, src, u -> arrayOf(b, s, src, u) }
            .flatMapLatest { a ->
                val b = a[0] as DurationBucket
                Pager(PagingConfig(pageSize = 60, enablePlaceholders = true, jumpThreshold = 200)) {
                    dao.videos(a[2] as Long, b.minMs, b.maxMs, if (a[3] as Boolean) 1 else 0, a[1] as Int)
                }.flow
            }.cachedIn(viewModelScope)

    val counts: StateFlow<Map<DurationBucket, Int>> = source.flatMapLatest { dao.bucketCounts(it) }
        .map { list ->
            val m = list.associate { DurationBucket.values()[it.bucket] to it.n }
            m + (DurationBucket.ALL to m.values.sum())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    suspend fun indexOfVideo(id: Long): Int? = /* COUNT(*) of rows ranked before id with the same filters/sort */ null
}
```
For `indexOfVideo`, run a second query that counts rows before the target for the current sort (or, simply, walk `LazyPagingItems.peek(i)` until the id matches within already-loaded items; if not loaded, skip restore because the saved `index` already puts the user in the right place).

### E4 Length chips row
```kotlin
@Composable
fun LengthChips(selected: DurationBucket, counts: Map<DurationBucket, Int>, onSelect: (DurationBucket) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = Dimens.EdgeMargin), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(DurationBucket.values().filter { it != DurationBucket.UNKNOWN || (counts[it] ?: 0) > 0 }) { b ->
            val sel = b == selected
            Row(Modifier.height(36.dp).clip(RoundedCornerShape(Dimens.RadiusChip))
                .background(if (sel) VColor.Surface3 else Color.Transparent)
                .border(if (sel) Dimens.BorderStrong else Dimens.Border, if (sel) VColor.AccentSolid else VColor.Outline, RoundedCornerShape(Dimens.RadiusChip))
                .pressable({ onSelect(b) }).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(b.label, color = if (sel) VColor.TextPrimary else VColor.TextSecondary, style = MaterialTheme.typography.labelLarge)
                Text("  ${counts[b] ?: 0}", color = VColor.TextTertiary, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
```

### E5 Video row (thumbnail, duration pill, resume bar, resume chip)
```kotlin
@Composable
fun VideoListRow(row: VideoRow, highlighted: Boolean, onClick: () -> Unit) {
    val frac = if (row.durationMs != null && row.durationMs > 0) (row.resumePos ?: 0L).toFloat() / row.durationMs else 0f
    Row(Modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin, vertical = 6.dp)
        .clip(RoundedCornerShape(Dimens.RadiusCard))
        .border(if (highlighted) Dimens.BorderStrong else 0.dp, if (highlighted) VColor.AccentB else Color.Transparent, RoundedCornerShape(Dimens.RadiusCard))
        .background(VColor.Surface1).pressable(onClick).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(Dimens.VideoThumbW, Dimens.VideoThumbH).clip(RoundedCornerShape(Dimens.RadiusThumb))) {
            ThumbnailImage(row, Modifier.fillMaxSize())                                  // Section J
            Text(formatDuration(row.durationMs), Modifier.align(Alignment.BottomEnd).padding(4.dp)
                .background(Color(0xB3000000), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                color = Color.White, style = MaterialTheme.typography.labelSmall)
            if (frac in 0.02f..0.95f) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(frac).height(3.dp).background(VColor.Accent))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(row.name, color = VColor.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
            Text("${row.resolutionLabel()} · ${formatSize(row.sizeBytes)}", color = VColor.TextSecondary, style = MaterialTheme.typography.labelSmall)
            if (row.finished == true) Text("✓ Watched", color = VColor.Success, style = MaterialTheme.typography.labelSmall)
            else if (frac in 0.02f..0.95f) Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.History, null, tint = VColor.AccentB, modifier = Modifier.size(14.dp))
                Text(" Resume ${formatDuration(row.resumePos)}", color = VColor.AccentB, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
```
Thumbnail hiding (v5 §43.6) is respected inside `ThumbnailImage`.

---

## F. Resume

### F1 Entity, DAO, policy
```kotlin
@Entity(tableName = "playback_memory") data class PlaybackMemoryEntity(
    @PrimaryKey val mediaId: Long, val positionMs: Long, val durationMs: Long, val finished: Boolean,
    val speed: Float = 1f, val aspectMode: Int = 0, val audioTrackId: String? = null,
    val subtitleTrackId: String? = null, val subtitleOffsetMs: Long = 0, val loopMode: Int = 0, val updatedAt: Long)

@Dao interface PlaybackMemoryDao {
    @Query("SELECT * FROM playback_memory WHERE mediaId = :id") suspend fun get(id: Long): PlaybackMemoryEntity?
    @Upsert suspend fun upsert(e: PlaybackMemoryEntity)
    @Query("UPDATE playback_memory SET finished = :f, positionMs = CASE WHEN :f = 0 THEN 0 ELSE positionMs END WHERE mediaId = :id") suspend fun setFinished(id: Long, f: Boolean)
    @Query("DELETE FROM playback_memory") suspend fun clearAll()
}

enum class ResumeMode { ASK, ALWAYS, NEVER }

object ResumePolicy {
    const val MIN_MS = 10_000L
    const val FINISHED_FRACTION = 0.95
    const val SAVE_EVERY_MS = 5_000L
    /** Returns the resume position, or null when the video must start at 0. */
    fun resumePosition(m: PlaybackMemoryEntity?, durationMs: Long): Long? {
        if (m == null || m.finished || durationMs <= 0) return null
        if (m.positionMs < MIN_MS) return null
        if (m.positionMs >= durationMs * FINISHED_FRACTION) return null
        return m.positionMs
    }
    fun shouldMarkFinished(pos: Long, dur: Long) = dur > 0 && pos >= dur * FINISHED_FRACTION
}
```

### F2 Resume chip (4 s, default action = Resume)
```kotlin
@Composable
fun ResumeChip(positionMs: Long, mode: ResumeMode, onResume: () -> Unit, onStartOver: () -> Unit, onDone: () -> Unit) {
    // ALWAYS: chip is informational ("Resumed at …"), 3.5 s. ASK: choice, 4 s then Resume.
    LaunchedEffect(Unit) {
        delay(if (mode == ResumeMode.ASK) Motion.POPUP_ACTION_MS else Motion.POPUP_MS)
        if (mode == ResumeMode.ASK) onResume()
        onDone()
    }
    GlassPanel(Modifier.padding(horizontal = Dimens.EdgeMargin), radius = 20.dp) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.History, null, tint = VColor.AccentB, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (mode == ResumeMode.ASK) "Resume from ${formatDuration(positionMs)}?" else "Resumed at ${formatDuration(positionMs)}",
                color = VColor.TextPrimary, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.width(12.dp))
            Text("Start over", color = VColor.AccentB, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.pressable({ onStartOver(); onDone() }).padding(8.dp))
        }
    }
}
```
In `ASK` mode the player already **plays from the saved position** so there is no dead wait; "Start over" seeks to 0. `onResume` is therefore a no-op that only closes the chip (kept for clarity).

### F3 Saving
```kotlin
// In VideoPlayerController (G2): every 5 s while playing, and on pause/stop/lock/headphone-stop/onCleared:
suspend fun persist(mediaId: Long, pos: Long, dur: Long) {
    if (dur <= 0 || pos < ResumePolicy.MIN_MS && !ResumePolicy.shouldMarkFinished(pos, dur)) return
    val fin = ResumePolicy.shouldMarkFinished(pos, dur)
    dao.upsert(PlaybackMemoryEntity(mediaId, if (fin) 0 else pos, dur, fin, updatedAt = System.currentTimeMillis()))
}
```
`updatedAt` uses wall-clock time (it orders the "Continue watching" row); `elapsedRealtime` is only for lock timers.

---
