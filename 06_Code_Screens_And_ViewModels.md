# Private Vault — PART 2C-2: SCREENS, VIEWMODELS AND COMPONENTS (reference code)

> **Reference map (this file belongs to a set of numbered files):** "Part 1" / "Spec v6" / "v6 §N" → **01**. "Part 2" / "Code Pack" (sections A–F) → **02**; (sections G–K) → **03**. "Part 2B" / "X-n" / "2B.n" → **04**. "Part 02", "Part 03", "Part 04", "file 05", "file 06" → the files with those numbers (05 = app foundation code, 06 = screens code). "Part 3" / "v5 §N" / "v5 Appendix" → **07a** (§0–30), **07b** (§31–41), **07c** (§42–49), **07d** (§50–59, Appendix A–B), **07e** (Appendix C–E). "Part 4" / "up_in_till_now" → **08**. Anything that says "attach these files" or "give this entire file" is obsolete: follow **00_START_HERE.md**.
> **Precedence when two files disagree:** 01 > 04 > 05/06 > 02/03 > 07a–e > 08.

> **Where this fits.** File 05 gives the foundation (DI, database, settings, security, navigation graph, cover, sources). This file gives **every screen the navigation graph names**, with ViewModels, sheets, dialogs and settings pages, so that nothing is left for the builder to invent. Used in phases **R2, R4, R5, R7, R9, R10, R11**.
> **Depends on:** 02 (design system, popups, scroll retention, video list), 03 (players), 04 (reliability and extras), 05 (foundation). **Rules:** tokens only (no hard-coded colors or dp), popups only through `TransientMessenger`, every icon has a content description, every list has stable keys, copy first and adapt names.
> **Add to `AppContainer` (file 05 §F3):** `val audioConnection by lazy { AudioConnection(app) }` (connect it after unlock, release it on lock) and `val sourcesRepo by lazy { SourcesRepository(app, db.sourceDao(), messenger) }`.

---

## S0. Screen map (what each route shows)

| Route | Screen | Written in |
|---|---|---|
| `home` | `HomeScreen` | S2 |
| `library` | `LibraryScreen` (Photos · Videos · Audio) | S3 |
| `files` / `folder/...` | `FilesScreen`, `FolderScreen` | S4 |
| `settings`, `settings/{group}` | `SettingsHome`, `SettingsGroupScreen` | S5 |
| `trash`, `missing`, `duplicates` | `TrashScreen`, `MissingFilesScreen`, `DuplicatesScreen` | S6 |
| `diagnostics` | `DiagnosticsScreen` | S7 |
| `sources` | `SourcesScreen` | S8 |
| `search` | `SearchScreen` | S9 |
| `audio`, `photo/{index}` | `AudioHost`, `PhotoHost` | S10 |
| shared | `TabScaffold`, sheets, dialogs, share | S1, S11 |

---

## S1. `TabScaffold` (bottom bar, mini player, scan progress, safe mode banner)

```kotlin
private val tabs = listOf(
    Tab(Route.HOME, "Home", Icons.Rounded.Home), Tab(Route.LIBRARY, "Library", Icons.Rounded.VideoLibrary),
    Tab(Route.FILES, "Files", Icons.Rounded.Folder), Tab(Route.SETTINGS, "Settings", Icons.Rounded.Settings)
)

@Composable
fun TabScaffold(current: String, nav: AppNavigator, c: AppContainer, content: @Composable () -> Unit) {
    val scan by c.scanCoordinator.state.collectAsStateWithLifecycle()
    val controller = c.audioConnection.controller
    var showSafe by remember { mutableStateOf(SafeMode.active) }
    val widthClass = rememberWindowClass()

    Box(Modifier.fillMaxSize().background(VColor.Bg)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
            if (showSafe) SafeModeBanner(onDiagnostics = { nav.go(Route.DIAG) }, onExit = { c.crashGuard.clear(); SafeMode.active = false; showSafe = false; c.scanCoordinator.scanAll(false) })
            AnimatedVisibility(scan is ScanState.Running) { ScanStrip(scan as? ScanState.Running, onCancel = { c.scanCoordinator.cancel() }) }
            Box(Modifier.weight(1f)) { content() }
        }
        Column(Modifier.align(Alignment.BottomCenter)) {
            if (controller != null && controller.currentMediaItem != null && controller.playbackState != Player.STATE_IDLE)
                MiniPlayer(controller, onExpand = { nav.audio() })
            GlassBottomBar(tabs, current, onSelect = { nav.tab(it) })
        }
    }
}

@Composable
fun ScanStrip(s: ScanState.Running?, onCancel: () -> Unit) {
    s ?: return
    Row(Modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        LinearProgressIndicator(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)), color = VColor.AccentB, trackColor = VColor.Surface3)
        Spacer(Modifier.width(12.dp))
        Text("${s.files} files · ${s.sourceLabel}", color = VColor.TextSecondary, style = MaterialTheme.typography.labelSmall)
        Text("Cancel", color = VColor.AccentB, style = MaterialTheme.typography.labelLarge, modifier = Modifier.pressable(onCancel).padding(12.dp))
    }
}
```
Content screens add `contentPadding = PaddingValues(bottom = 168.dp)` so the last row is never hidden by the bar plus mini player. In landscape or width ≥ 600 dp swap `GlassBottomBar` for a `NavigationRail` using the same `tabs`.

---

## S2. Home

```kotlin
class HomeViewModel(private val repo: LibraryRepository, private val dao: MediaDao, private val settings: SettingsRepository, private val sourceDao: SourceDao, private val storage: StorageInfoProvider) : ViewModel() {
    val counts = repo.typeCounts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val continueWatching = repo.continueWatching().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recent = repo.recentlyAdded().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val mosaicPhotos = repo.mosaic(MediaType.PHOTO).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val mosaicVideos = repo.mosaic(MediaType.VIDEO).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val mosaicAudio = repo.mosaic(MediaType.AUDIO).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val sources = sourceDao.all().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val storageUsage = MutableStateFlow<StorageUsage?>(null)
    init { viewModelScope.launch(Dispatchers.IO) { storageUsage.value = storage.sdCard() } }
}

data class StorageUsage(val usedBytes: Long, val totalBytes: Long) { val fraction get() = if (totalBytes > 0) usedBytes.toFloat() / totalBytes else 0f }

class StorageInfoProvider(private val context: Context) {
    /** Removable volume only. Uses StorageVolume.directory (API 30+); returns null when unknown, and the ring is then hidden (never faked). */
    fun sdCard(): StorageUsage? = runCatching {
        val sm = context.getSystemService(StorageManager::class.java)
        val vol = sm.storageVolumes.firstOrNull { it.isRemovable && it.state == Environment.MEDIA_MOUNTED } ?: return null
        val dir = if (Build.VERSION.SDK_INT >= 30) vol.directory else null
        dir?.let { val s = StatFs(it.path); StorageUsage(s.totalBytes - s.availableBytes, s.totalBytes) }
    }.getOrNull()
}

@Composable
fun HomeScreen(c: AppContainer, nav: AppNavigator) {
    val vm: HomeViewModel = viewModel(factory = viewModelFactory { initializer { HomeViewModel(c.library, c.mediaDao, c.settings, c.sourceDao, StorageInfoProvider(c.app)) } })
    val counts by vm.counts.collectAsStateWithLifecycle(); val cont by vm.continueWatching.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle(); val usage by vm.storageUsage.collectAsStateWithLifecycle()
    val sources by vm.sources.collectAsStateWithLifecycle()
    val photos = counts.firstOrNull { it.type == MediaType.PHOTO }?.n ?: 0
    val videos = counts.firstOrNull { it.type == MediaType.VIDEO }?.n ?: 0
    val audio = counts.firstOrNull { it.type == MediaType.AUDIO }?.n ?: 0
    val videoHours = (counts.firstOrNull { it.type == MediaType.VIDEO }?.totalDurationMs ?: 0L) / 3_600_000.0
    val state = rememberLazyListState()

    if (sources.isEmpty()) { EmptyState(Icons.Rounded.Folder, "Choose your folder", "Pick the folder on your SD card that holds your files.", "Choose folder", onAction = { nav.go(Route.SOURCES) }); return }

    LazyColumn(state = state, contentPadding = PaddingValues(bottom = 168.dp), modifier = Modifier.fillMaxSize()) {
        item(key = "top") {
            Row(Modifier.fillMaxWidth().padding(start = Dimens.EdgeMargin, end = 4.dp).height(Dimens.TopBar), verticalAlignment = Alignment.CenterVertically) {
                Text("Library", color = VColor.TextPrimary, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                IconAction(Icons.Rounded.Search, "Search", { nav.go(Route.SEARCH) })
                IconAction(Icons.Rounded.Lock, "Lock now", { c.auth.lock(LockReason.MANUAL) })            // panic-equivalent, always visible
            }
        }
        item(key = "hero") { HeroCard(usage, photos, videos, audio, videoHours, Modifier.padding(horizontal = Dimens.EdgeMargin)) }
        if (!c.settings.get(Prefs.firstRunDismissed)) item(key = "checklist") { FirstRunChecklist(c, nav) }
        if (cont.isNotEmpty()) {
            item(key = "contH") { SectionHeader("Continue watching") }
            item(key = "contRow") {
                LazyRow(contentPadding = PaddingValues(horizontal = Dimens.EdgeMargin), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(cont, key = { it.id }) { m -> ContinueCard(m, c) { openContinue(c, nav, cont, m) } }
                }
            }
        }
        item(key = "secH") { SectionHeader("Browse") }
        item(key = "sec") {
            Row(Modifier.padding(horizontal = Dimens.EdgeMargin), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionCard("Photos", photos, VColor.Photos, Icons.Rounded.PhotoLibrary, vm.mosaicPhotos.collectAsStateWithLifecycle().value, Modifier.weight(1f)) { nav.tab(Route.LIBRARY) }
                SectionCard("Videos", videos, VColor.Videos, Icons.Rounded.Movie, vm.mosaicVideos.collectAsStateWithLifecycle().value, Modifier.weight(1f)) { nav.tab(Route.LIBRARY) }
                SectionCard("Audio", audio, VColor.Audio, Icons.Rounded.LibraryMusic, vm.mosaicAudio.collectAsStateWithLifecycle().value, Modifier.weight(1f)) { nav.tab(Route.LIBRARY) }
            }
        }
        if (recent.isNotEmpty()) {
            item(key = "recH") { SectionHeader("Recently added") }
            item(key = "recRow") {
                LazyRow(contentPadding = PaddingValues(horizontal = Dimens.EdgeMargin), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recent, key = { it.id }) { m -> Box(Modifier.size(96.dp).clip(RoundedCornerShape(Dimens.RadiusThumb))) { ThumbnailImage(m.toRef(), Modifier.fillMaxSize()) } }
                }
            }
        }
    }
}

@Composable
fun HeroCard(usage: StorageUsage?, photos: Int, videos: Int, audio: Int, videoHours: Double, modifier: Modifier = Modifier) {
    val maxH = (LocalConfiguration.current.screenHeightDp * 0.28f).dp
    Box(modifier.fillMaxWidth().heightIn(min = 120.dp, max = maxH).clip(RoundedCornerShape(Dimens.RadiusCard)).background(VColor.Surface1)
        .border(1.dp, Brush.linearGradient(listOf(VColor.AccentA.copy(alpha = 0.6f), VColor.AccentB.copy(alpha = 0.6f))), RoundedCornerShape(Dimens.RadiusCard))) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            usage?.let { StorageRing(it.fraction, Modifier.size(88.dp)); Spacer(Modifier.width(16.dp)) }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("%,d photos".format(photos), color = VColor.TextPrimary, style = MaterialTheme.typography.titleMedium)
                Text("%,d videos · %.1f h".format(videos, videoHours), color = VColor.TextPrimary, style = MaterialTheme.typography.titleMedium)
                Text("%,d tracks".format(audio), color = VColor.TextPrimary, style = MaterialTheme.typography.titleMedium)
                usage?.let { Text("${formatSize(it.usedBytes)} of ${formatSize(it.totalBytes)} used", color = VColor.TextSecondary, style = MaterialTheme.typography.labelSmall) }
            }
        }
    }
}

@Composable
fun StorageRing(fraction: Float, modifier: Modifier = Modifier) {
    val anim by animateFloatAsState(fraction, tween(600), label = "ring")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx(); val inset = stroke / 2
            val s = Size(size.width - stroke, size.height - stroke)
            drawArc(VColor.Surface3, 0f, 360f, false, Offset(inset, inset), s, style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(brush = Brush.sweepGradient(listOf(VColor.AccentA, VColor.AccentB, VColor.AccentA)), startAngle = -90f, sweepAngle = 360f * anim, useCenter = false,
                topLeft = Offset(inset, inset), size = s, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Text("${(anim * 100).roundToInt()}%", color = VColor.TextPrimary, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SectionCard(title: String, count: Int, tint: Color, icon: ImageVector, mosaic: List<MediaEntity>, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(Dimens.RadiusCard)).background(VColor.Surface1).pressable(onClick).padding(8.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(Dimens.RadiusThumb)).background(VColor.Surface2)) {
            if (mosaic.size >= 4) Column { Row(Modifier.weight(1f)) { mosaic.take(2).forEach { ThumbnailImage(it.toRef(), Modifier.weight(1f).fillMaxHeight()) } }
                Row(Modifier.weight(1f)) { mosaic.drop(2).take(2).forEach { ThumbnailImage(it.toRef(), Modifier.weight(1f).fillMaxHeight()) } } }
            else Icon(icon, null, tint = tint, modifier = Modifier.align(Alignment.Center).size(32.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
            Text(title, color = VColor.TextPrimary, style = MaterialTheme.typography.labelLarge) }
        Text("%,d".format(count), color = VColor.TextSecondary, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun ContinueCard(m: MediaEntity, c: AppContainer, onClick: () -> Unit) {
    var pos by remember(m.id) { mutableStateOf<PlaybackMemoryEntity?>(null) }
    LaunchedEffect(m.id) { pos = c.playbackMemoryDao.get(m.id) }
    val frac = pos?.let { if (m.durationMs != null && m.durationMs > 0) it.positionMs.toFloat() / m.durationMs else 0f } ?: 0f
    Column(Modifier.width(200.dp).clip(RoundedCornerShape(Dimens.RadiusCard)).background(VColor.Surface1).pressable(onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            ThumbnailImage(m.toRef(), Modifier.fillMaxSize())
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(frac.coerceIn(0f, 1f)).height(3.dp).background(VColor.Accent))
        }
        Column(Modifier.padding(10.dp)) {
            Text(m.name.substringBeforeLast('.'), color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
            val left = (m.durationMs ?: 0L) - (pos?.positionMs ?: 0L)
            Text("${formatDuration(left)} left", color = VColor.TextSecondary, style = MaterialTheme.typography.labelSmall)
        }
    }
}
fun openContinue(c: AppContainer, nav: AppNavigator, list: List<MediaEntity>, m: MediaEntity) {
    c.playerQueue.set(list.map { it.toRef() }, list.indexOf(m), "continue"); nav.video()
}

data class ChecklistStep(val label: String, val done: Boolean, val go: () -> Unit)

@Composable
fun FirstRunChecklist(c: AppContainer, nav: AppNavigator) {
    val sources by c.sourceDao.all().collectAsStateWithLifecycle(emptyList())
    val steps = listOf(
        ChecklistStep("Set your PIN", c.securePrefs.hasPin()) { nav.toPin("settings") },
        ChecklistStep("Turn on fingerprint", c.settings.get(Prefs.biometric)) { nav.go("settings/security") },
        ChecklistStep("Choose your folder", sources.isNotEmpty()) { nav.go(Route.SOURCES) },
        ChecklistStep("Run the first scan", sources.any { it.lastScanAt > 0 }) { c.scanCoordinator.scanAll(true) },
        ChecklistStep("Choose resume behavior", c.settings.get(Prefs.resume) != ResumeMode.ASK) { nav.go("settings/player") }
    )
    if (steps.all { it.done }) { LaunchedEffect(Unit) { c.settings.set(Prefs.firstRunDismissed, true) }; return }
    GlassPanel(Modifier.fillMaxWidth().padding(Dimens.EdgeMargin)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Get started", color = VColor.TextPrimary, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("Dismiss", color = VColor.TextTertiary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.pressable({ c.settings.set(Prefs.firstRunDismissed, true) }).padding(8.dp))
            }
            steps.forEach { st ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).pressable(st.go), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (st.done) Icons.Rounded.Check else Icons.Rounded.ChevronRight, null, tint = if (st.done) VColor.Success else VColor.TextTertiary)
                    Spacer(Modifier.width(12.dp))
                    Text(st.label, color = if (st.done) VColor.TextTertiary else VColor.TextPrimary, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
```
Add `val firstRunDismissed = boolPref("internal.firstRunDismissed", false)` to `Prefs`. Every number on Home is a real query; if a count is zero the card shows "0", never a placeholder.

---

## S3. Library (Photos · Videos · Audio)

### S3.1 ViewModel (lives on the `library` back stack entry, so it survives the player)

```kotlin
enum class LibTab { PHOTOS, VIDEOS, AUDIO }

class LibraryViewModel(private val repo: LibraryRepository, private val dao: MediaDao, private val settings: SettingsRepository) : ViewModel() {
    val tab = MutableStateFlow(LibTab.VIDEOS)
    val source = MutableStateFlow(0L)                                     // 0 = all sources
    val onlyFav = MutableStateFlow(false)
    val onlyUnwatched = MutableStateFlow(false)
    val bucket = MutableStateFlow(runCatching { DurationBucket.valueOf(settings.get(Prefs.videoBucket)) }.getOrDefault(DurationBucket.ALL))
    val videoSort = MutableStateFlow(settings.get(Prefs.videoSort))
    val photoSort = MutableStateFlow(settings.get(Prefs.photoSort))
    val audioSort = MutableStateFlow(settings.get(Prefs.audioSort))
    val customMinMs = MutableStateFlow<Long?>(null); val customMaxMs = MutableStateFlow<Long?>(null)   // LV-03

    val photoPaging: Flow<PagingData<MediaEntity>> = combine(source, onlyFav, photoSort) { s, f, o -> Triple(s, f, o) }
        .flatMapLatest { (s, f, o) -> repo.photoPaging(s, f, o) }.cachedIn(viewModelScope)
    val audioPaging: Flow<PagingData<MediaEntity>> = combine(source, onlyFav, audioSort) { s, f, o -> Triple(s, f, o) }
        .flatMapLatest { (s, f, o) -> repo.audioPaging(s, f, o) }.cachedIn(viewModelScope)

    // videoPaging, counts, indexOfVideo: Part 02 §E3 (extend its combine with customMinMs / customMaxMs: when set, they replace bucket.minMs/maxMs)

    fun setBucket(b: DurationBucket, store: ScrollStore) { bucket.value = b; settings.set(Prefs.videoBucket, b.name); store.reset("videos") }
    fun setVideoSort(v: Int, store: ScrollStore) { videoSort.value = v; settings.set(Prefs.videoSort, v); store.reset("videos") }
    fun toggleFavorite(ids: List<Long>, fav: Boolean) = viewModelScope.launch { repo.setFavorite(ids, fav) }
}
```
Changing a filter or sort calls `store.reset(key)` so the list starts at the top **only then**; returning from a player never resets (Part 01 §6.4).

### S3.2 `LibraryScreen`

```kotlin
@Composable
fun LibraryScreen(c: AppContainer, nav: AppNavigator) {
    val vm: LibraryViewModel = viewModel(factory = viewModelFactory { initializer { LibraryViewModel(c.library, c.mediaDao, c.settings) } })   // owner = this NavBackStackEntry
    val tab by vm.tab.collectAsStateWithLifecycle(); val sources by c.sourceDao.all().collectAsStateWithLifecycle(emptyList())
    val source by vm.source.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf<LibSheet?>(null) }
    val selection = remember { SelectionState() }

    Column(Modifier.fillMaxSize()) {
        LibraryHeader(tab, onTab = { vm.tab.value = it; selection.clear() }, onSearch = { nav.go(Route.SEARCH) }, onSort = { sheet = LibSheet.Sort }, onFilter = { sheet = LibSheet.Filter })
        SourceChips(sources, source) { vm.source.value = it }
        Box(Modifier.weight(1f)) {
            AnimatedContent(tab, transitionSpec = { fadeIn(tween(210, 90)) togetherWith fadeOut(tween(90)) }, label = "libtab") { t ->
                when (t) {
                    LibTab.PHOTOS -> PhotosTab(vm, c, nav, selection)
                    LibTab.VIDEOS -> VideosTab(vm, c, nav, selection)
                    LibTab.AUDIO -> AudioTab(vm, c, nav, selection)
                }
            }
            SelectionActionBar(selection.count, onClose = { selection.clear() },
                onFavorite = { vm.toggleFavorite(selection.ids(), true); selection.clear(); c.messenger.show("Added to favorites") },
                onShare = { selection.shareTarget()?.let { sheet = LibSheet.Share(it) } },
                onTrash = { val ids = selection.ids(); selection.clear(); c.appScope.launch { c.trash.trash(ids) } },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))
        }
    }
    when (val s = sheet) {
        LibSheet.Sort -> SortSheet(tab, vm, c) { sheet = null }
        LibSheet.Filter -> FilterSheet(vm) { sheet = null }
        is LibSheet.Share -> ShareWarningDialog(onContinue = { shareMedia(c.app, s.item); sheet = null }, onCancel = { sheet = null })
        null -> {}
    }
}
sealed interface LibSheet { data object Sort : LibSheet; data object Filter : LibSheet; data class Share(val item: MediaEntity) : LibSheet }

class SelectionState {
    private val map = mutableStateMapOf<Long, MediaEntity>()
    val count get() = map.size
    val active get() = map.isNotEmpty()
    fun toggle(m: MediaEntity) { if (map.containsKey(m.id)) map.remove(m.id) else map[m.id] = m; Haptics.select() }
    fun has(id: Long) = map.containsKey(id)
    fun ids() = map.keys.toList()
    fun clear() = map.clear()
    fun shareTarget(): MediaEntity? = if (map.size == 1) map.values.first() else null      // one file at a time (simple and safe)
}

@Composable
fun LibraryHeader(tab: LibTab, onTab: (LibTab) -> Unit, onSearch: () -> Unit, onSort: () -> Unit, onFilter: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().height(Dimens.TopBar).padding(start = Dimens.EdgeMargin, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Library", color = VColor.TextPrimary, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            IconAction(Icons.Rounded.Search, "Search", onSearch); IconAction(Icons.Rounded.Sort, "Sort", onSort); IconAction(Icons.Rounded.FilterList, "Filter", onFilter)
        }
        Row(Modifier.padding(horizontal = Dimens.EdgeMargin).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(Dimens.RadiusButton)).background(VColor.Surface1).padding(4.dp)) {
            LibTab.values().forEach { t ->
                val sel = t == tab
                val bg by animateColorAsState(if (sel) VColor.Surface3 else Color.Transparent, tween(160), label = "seg")
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(bg).selectable(sel, role = Role.Tab, onClick = { Haptics.tick(); onTab(t) }), contentAlignment = Alignment.Center) {
                    Text(when (t) { LibTab.PHOTOS -> "Photos"; LibTab.VIDEOS -> "Videos"; LibTab.AUDIO -> "Audio" }, color = if (sel) VColor.TextPrimary else VColor.TextTertiary, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun SourceChips(sources: List<SourceEntity>, selected: Long, onSelect: (Long) -> Unit) {
    if (sources.size < 2) return
    LazyRow(Modifier.padding(top = 8.dp), contentPadding = PaddingValues(horizontal = Dimens.EdgeMargin), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Chip("All", selected == 0L) { onSelect(0) } }
        items(sources, key = { it.id }) { s -> Chip(s.label, selected == s.id) { onSelect(s.id) } }
    }
}
@Composable
fun Chip(label: String, selected: Boolean, count: Int? = null, onClick: () -> Unit) =
    Row(Modifier.height(36.dp).clip(RoundedCornerShape(Dimens.RadiusChip)).background(if (selected) VColor.Surface3 else Color.Transparent)
        .border(if (selected) Dimens.BorderStrong else Dimens.Border, if (selected) VColor.AccentSolid else VColor.Outline, RoundedCornerShape(Dimens.RadiusChip))
        .selectable(selected, role = Role.RadioButton, onClick = onClick).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = if (selected) VColor.TextPrimary else VColor.TextSecondary, style = MaterialTheme.typography.labelLarge)
        count?.let { Text("  $it", color = VColor.TextTertiary, style = MaterialTheme.typography.labelSmall) }
    }
```
(The earlier `LengthChips` in Part 02 §E4 can reuse `Chip`.)

### S3.3 Photos tab (paging grid, pinch to change columns, selection, scroll restore)

```kotlin
@Composable
fun PhotosTab(vm: LibraryViewModel, c: AppContainer, nav: AppNavigator, sel: SelectionState) {
    val items = vm.photoPaging.collectAsLazyPagingItems()
    val widthDp = LocalConfiguration.current.screenWidthDp
    var step by remember { mutableIntStateOf(c.settings.get(Prefs.photoColumnsStep)) }          // 0..3
    val columns = photoColumns(widthDp, step)                                                    // Part 02 §B2
    val grid = rememberStoredGridState("photos", c.scrollStore)
    val scope = rememberCoroutineScope()
    var pulse by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(items.loadState.refresh) {                                                    // returning from the viewer: pulse the opened tile
        val id = c.scrollStore.get("photos").lastOpenedId ?: return@LaunchedEffect
        if (items.loadState.refresh is LoadState.NotLoading) { pulse = id; delay(600); pulse = null }
    }
    if (items.loadState.refresh is LoadState.NotLoading && items.itemCount == 0)
        return EmptyState(Icons.Rounded.PhotoLibrary, "Nothing here yet", "Files from your chosen folders will appear here after a scan.", "Scan now") { c.scanCoordinator.scanAll(false) }

    PullToRefreshBox(isRefreshing = false, onRefresh = { c.scanCoordinator.scanAll(false) }) {
        LazyVerticalGrid(GridCells.Fixed(columns), state = grid, contentPadding = PaddingValues(start = 3.dp, end = 3.dp, bottom = 168.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp), verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.fillMaxSize().pinchColumns(onStep = { d -> step = (step + d).coerceIn(0, 3); c.settings.set(Prefs.photoColumnsStep, step) })) {
            items(items.itemCount, key = items.itemKey { it.id }, contentType = items.itemContentType { "photo" }) { i ->
                val m = items[i]
                if (m == null) Skeleton(Modifier.aspectRatio(1f)) else PhotoTile(m, selected = sel.has(m.id), anySelected = sel.active, pulse = pulse == m.id,
                    onClick = { if (sel.active) sel.toggle(m) else scope.launch { openPhotoFromGrid(c, nav, vm, m) } }, onLong = { sel.toggle(m) })
            }
        }
    }
    JumpToTop(grid)
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun PhotoTile(m: MediaEntity, selected: Boolean, anySelected: Boolean, pulse: Boolean, onClick: () -> Unit, onLong: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 0.92f else 1f, tween(160), label = "sel")
    Box(Modifier.aspectRatio(1f).scale(scale).clip(RoundedCornerShape(8.dp)).combinedClickable(onClick = onClick, onLongClick = onLong)
        .border(if (pulse) 2.dp else 0.dp, if (pulse) VColor.AccentB else Color.Transparent, RoundedCornerShape(8.dp))) {
        ThumbnailImage(m.toRef(), Modifier.fillMaxSize())
        if (m.isFavorite) Icon(Icons.Rounded.Favorite, "Favorite", tint = Color.White, modifier = Modifier.align(Alignment.BottomStart).padding(4.dp).size(14.dp))
        AnimatedVisibility(anySelected, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp), enter = scaleIn(tween(160)), exit = scaleOut(tween(100))) {
            Box(Modifier.size(22.dp).clip(CircleShape).background(if (selected) VColor.AccentSolid else Color(0x66000000)).border(1.5.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) {
                if (selected) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
        }
    }
}

/** Two-finger pinch changes the column step; single-finger scroll is never consumed. */
fun Modifier.pinchColumns(onStep: (Int) -> Unit) = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false); var acc = 1f
        do { val ev = awaitPointerEvent(PointerEventPass.Initial)
            if (ev.changes.count { it.pressed } >= 2) { acc *= ev.calculateZoom()
                if (acc > 1.35f) { onStep(-1); acc = 1f } else if (acc < 0.74f) { onStep(+1); acc = 1f } }
        } while (ev.changes.any { it.pressed })
    }
}

suspend fun openPhotoFromGrid(c: AppContainer, nav: AppNavigator, vm: LibraryViewModel, m: MediaEntity) {
    val refs = c.mediaDao.photoRefs(vm.source.value, if (vm.onlyFav.value) 1 else 0, vm.photoSort.value).map { it.toRef() }       // add DAO method below
    val idx = refs.indexOfFirst { it.id == m.id }.coerceAtLeast(0)
    c.scrollStore.markOpened("photos", m.id); c.playerQueue.set(refs, idx, "photos"); nav.photo(idx)
}
// MediaDao addition: same WHERE/ORDER as photos(...) but returns List<MediaEntity>
// @Query("<same as photos>") abstract suspend fun photoRefs(sourceId: Long, onlyFav: Int, sort: Int): List<MediaEntity>

@Composable
fun JumpToTop(state: LazyGridState) {
    val show by remember { derivedStateOf { state.firstVisibleItemIndex > 24 } }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize().padding(bottom = 96.dp, end = 16.dp), contentAlignment = Alignment.BottomEnd) {
        AnimatedVisibility(show, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
            GlassPanel(radius = 24.dp) { IconAction(Icons.Rounded.KeyboardArrowUp, "Back to top", { scope.launch { state.animateScrollToItem(0) } }) } }
    }
}
```
`PullToRefreshBox` (Material3 1.3+) is `UNVERIFIED API` in the pinned BOM; fallback: no pull gesture and a **Rescan** item in the ⋮ menu. The viewer reads the queue that was just set, so the pager indexes match the grid sort.

### S3.4 Videos tab

```kotlin
@Composable
fun VideosTab(vm: LibraryViewModel, c: AppContainer, nav: AppNavigator, sel: SelectionState) {
    val bucket by vm.bucket.collectAsStateWithLifecycle(); val counts by vm.counts.collectAsStateWithLifecycle()
    Column {
        LengthChips(bucket, counts) { vm.setBucket(it, c.scrollStore) }                                        // Part 02 §E4
        Box(Modifier.weight(1f)) {
            VideoListContent(vm, c.scrollStore, onOpen = { row, index ->                                      // Part 02 §D3 (restore + pulse)
                if (sel.active) return@VideoListContent
                val snapshot = vm.currentVideoSnapshot()                                                       // itemSnapshotList of the paging items
                c.playerQueue.set(snapshot.map { it.toRef() }, index, "videos"); nav.video()
            })
            if (counts[bucket] == 0 && bucket != DurationBucket.ALL)
                EmptyState(Icons.Rounded.Schedule, "No videos in this range", "Try another length.", "Show all") { vm.setBucket(DurationBucket.ALL, c.scrollStore) }
        }
    }
}
```
Group-by-length headers (`library.video.groupByLength`): insert `stickyHeader { SectionHeader("Short · under 5 min") }` when the bucket of the next item differs from the previous one; only enabled while the sort is "Duration". `vm.currentVideoSnapshot()` returns `items.itemSnapshotList.items` captured from the `LazyPagingItems` held by the list (pass the paging items up via a `remember` holder). Swipe actions (`ui.swipeActions` on): `SwipeToDismissBox` — end-to-start = Favorite toggle, start-to-end = Trash with Undo popup 4 s.

### S3.5 Audio tab

```kotlin
@Composable
fun AudioTab(vm: LibraryViewModel, c: AppContainer, nav: AppNavigator, sel: SelectionState) {
    val items = vm.audioPaging.collectAsLazyPagingItems()
    val list = rememberStoredLazyListState("audio", c.scrollStore)
    if (items.loadState.refresh is LoadState.NotLoading && items.itemCount == 0)
        return EmptyState(Icons.Rounded.LibraryMusic, "Nothing here yet", "Files from your chosen folders will appear here after a scan.", "Scan now") { c.scanCoordinator.scanAll(false) }
    LazyColumn(state = list, contentPadding = PaddingValues(bottom = 168.dp)) {
        items(items.itemCount, key = items.itemKey { it.id }, contentType = items.itemContentType { "audio" }) { i ->
            val m = items[i] ?: return@items Skeleton(Modifier.fillMaxWidth().padding(16.dp).height(48.dp))
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).combinedClickable(onClick = {
                    if (sel.active) sel.toggle(m) else { c.scrollStore.markOpened("audio", m.id)
                        openAudio(c, nav, items.itemSnapshotList.items, i, c.audioConnection) } }, onLongClick = { sel.toggle(m) })
                .background(if (sel.has(m.id)) VColor.Surface3 else Color.Transparent).padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(VColor.Surface2), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.LibraryMusic, null, tint = VColor.Audio) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(m.name.substringBeforeLast('.'), color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
                    Text("${formatDuration(m.durationMs)} · ${formatSize(m.sizeBytes)}", color = VColor.TextSecondary, style = MaterialTheme.typography.labelSmall)
                }
                if (m.isFavorite) Icon(Icons.Rounded.Favorite, "Favorite", tint = VColor.Danger, modifier = Modifier.size(18.dp))
            }
        }
    }
}
```
Tap plays the whole filtered list from that track (the queue is the list), long-press selects, the mini player appears in the scaffold.

### S3.6 Sort and Filter sheets (LV-03 duration range)

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortSheet(tab: LibTab, vm: LibraryViewModel, c: AppContainer, onDismiss: () -> Unit) {
    val options = when (tab) {
        LibTab.VIDEOS -> listOf(0 to "Newest first", 1 to "Oldest first", 2 to "Name", 3 to "Longest first", 4 to "Shortest first", 5 to "Largest first")
        LibTab.PHOTOS -> listOf(0 to "Newest first", 1 to "Oldest first", 2 to "Name", 5 to "Largest first")
        LibTab.AUDIO -> listOf(2 to "Name", 0 to "Newest first", 3 to "Longest first")
    }
    val current by (when (tab) { LibTab.VIDEOS -> vm.videoSort; LibTab.PHOTOS -> vm.photoSort; LibTab.AUDIO -> vm.audioSort }).collectAsStateWithLifecycle()
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = VColor.Surface2, shape = RoundedCornerShape(topStart = Dimens.RadiusSheet, topEnd = Dimens.RadiusSheet)) {
        Column(Modifier.padding(bottom = 24.dp).navigationBarsPadding()) {
            Text("Sort by", color = VColor.TextPrimary, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
            options.forEach { (value, label) ->
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).selectable(current == value, role = Role.RadioButton) {
                    when (tab) { LibTab.VIDEOS -> vm.setVideoSort(value, c.scrollStore); LibTab.PHOTOS -> { vm.photoSort.value = value; c.settings.set(Prefs.photoSort, value); c.scrollStore.reset("photos") }
                        LibTab.AUDIO -> { vm.audioSort.value = value; c.settings.set(Prefs.audioSort, value); c.scrollStore.reset("audio") } }
                    onDismiss() }.padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, color = VColor.TextPrimary, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    if (current == value) Icon(Icons.Rounded.Check, "Selected", tint = VColor.AccentB)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(vm: LibraryViewModel, onDismiss: () -> Unit) {
    val fav by vm.onlyFav.collectAsStateWithLifecycle(); val unwatched by vm.onlyUnwatched.collectAsStateWithLifecycle()
    var range by remember { mutableStateOf(((vm.customMinMs.value ?: 0L) / 60_000f)..((vm.customMaxMs.value ?: 180 * 60_000L) / 60_000f)) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = VColor.Surface2, shape = RoundedCornerShape(topStart = Dimens.RadiusSheet, topEnd = Dimens.RadiusSheet)) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Filter", color = VColor.TextPrimary, style = MaterialTheme.typography.titleLarge)
            SwitchRow("Favorites only", null, fav) { vm.onlyFav.value = it }
            SwitchRow("Unwatched only", "Videos", unwatched) { vm.onlyUnwatched.value = it }
            Text("Length: ${range.start.roundToInt()}–${range.endInclusive.roundToInt()}${if (range.endInclusive >= 180f) "+" else ""} min", color = VColor.TextSecondary, style = MaterialTheme.typography.labelLarge)
            RangeSlider(value = range, onValueChange = { range = it }, valueRange = 0f..180f, steps = 35,
                onValueChangeFinished = { vm.customMinMs.value = if (range.start > 0f) (range.start * 60_000).toLong() else null
                    vm.customMaxMs.value = if (range.endInclusive < 180f) (range.endInclusive * 60_000).toLong() else null })
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("Clear", { vm.onlyFav.value = false; vm.onlyUnwatched.value = false; vm.customMinMs.value = null; vm.customMaxMs.value = null; onDismiss() }, Modifier.weight(1f))
                PrimaryButton("Done", onDismiss, Modifier.weight(1f))
            }
        }
    }
}
```
An invalid range cannot be produced (the slider enforces start ≤ end). When a custom range is set, the length chips show "Custom" as selected.

---

## S4. Files and Folder screens

```kotlin
fun folderLabel(parentDocumentId: String): String = parentDocumentId.substringAfterLast('/').substringAfterLast(':').ifBlank { "Root" }
fun folderPath(parentDocumentId: String): String = parentDocumentId.substringAfter(':', parentDocumentId)

@Composable
fun FilesScreen(c: AppContainer, nav: AppNavigator) {
    val sources by c.sourceDao.all().collectAsStateWithLifecycle(emptyList())
    LazyColumn(contentPadding = PaddingValues(bottom = 168.dp)) {
        item { Text("Files", color = VColor.TextPrimary, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(Dimens.EdgeMargin)) }
        if (sources.isEmpty()) item { EmptyState(Icons.Rounded.Folder, "Choose your folder", "Pick the folder on your SD card that holds your files.", "Choose folder") { nav.go(Route.SOURCES) } }
        sources.forEach { s ->
            item(key = "s${s.id}") { SectionHeader(s.label) }
            item(key = "f${s.id}") {
                val folders by c.mediaDao.folderCounts(s.id).collectAsStateWithLifecycle(emptyList())
                Column { folders.sortedBy { it.folderId }.forEach { f ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).pressable({ nav.go("folder/${s.id}/${Uri.encode(f.folderId)}") }).padding(horizontal = Dimens.EdgeMargin), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Folder, null, tint = VColor.Files); Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) { Text(folderLabel(f.folderId), color = VColor.TextPrimary, style = MaterialTheme.typography.bodyLarge)
                            Text(folderPath(f.folderId), color = VColor.TextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall) }
                        Text("${f.n}", color = VColor.TextSecondary, style = MaterialTheme.typography.labelLarge); Icon(Icons.Rounded.ChevronRight, null, tint = VColor.TextTertiary) } } }
            }
        }
        item(key = "tools") {
            SectionHeader("Tools")
            ToolRow(Icons.Rounded.Delete, "Trash") { nav.go(Route.TRASH) }
            ToolRow(Icons.Rounded.ErrorOutline, "Missing files") { nav.go(Route.MISSING) }
            ToolRow(Icons.Rounded.ContentCopy, "Find duplicates") { nav.go(Route.DUPLICATES) }
        }
    }
}
@Composable fun ToolRow(icon: ImageVector, label: String, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).pressable(onClick).padding(horizontal = Dimens.EdgeMargin), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = VColor.TextSecondary); Spacer(Modifier.width(16.dp)); Text(label, color = VColor.TextPrimary, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f)); Icon(Icons.Rounded.ChevronRight, null, tint = VColor.TextTertiary) }

@Composable
fun FolderScreen(c: AppContainer, nav: AppNavigator, sourceId: Long, folderId: String) {
    val items by c.mediaDao.inFolder(sourceId, folderId).collectAsStateWithLifecycle(emptyList())
    val state = rememberStoredLazyListState("folder:$sourceId:$folderId", c.scrollStore)
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.height(Dimens.TopBar), verticalAlignment = Alignment.CenterVertically) { IconAction(Icons.Rounded.ArrowBack, "Back", { nav.back() })
            Text(folderLabel(folderId), color = VColor.TextPrimary, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        LazyColumn(state = state) {
            itemsIndexed(items, key = { _, m -> m.id }) { i, m ->
                MediaRow(m) {
                    c.scrollStore.markOpened("folder:$sourceId:$folderId", m.id)
                    when (m.type) {
                        MediaType.VIDEO -> { val vids = items.filter { it.type == MediaType.VIDEO }; c.playerQueue.set(vids.map { it.toRef() }, vids.indexOf(m), "folder"); nav.video() }
                        MediaType.AUDIO -> { val a = items.filter { it.type == MediaType.AUDIO }; openAudio(c, nav, a, a.indexOf(m), c.audioConnection) }
                        MediaType.PHOTO -> { val p = items.filter { it.type == MediaType.PHOTO }; c.playerQueue.set(p.map { it.toRef() }, p.indexOf(m), "folder"); nav.photo(p.indexOf(m)) }
                        MediaType.DOC -> c.messenger.show("This file type can't be opened here")
                    }
                }
            }
        }
    }
}
@Composable fun MediaRow(m: MediaEntity, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).pressable(onClick).padding(horizontal = Dimens.EdgeMargin, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(Dimens.RadiusThumb))) { ThumbnailImage(m.toRef(), Modifier.fillMaxSize()) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(m.name, color = VColor.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
            Text("${formatSize(m.sizeBytes)}${m.durationMs?.let { " · " + formatDuration(it) } ?: ""}", color = VColor.TextSecondary, style = MaterialTheme.typography.labelSmall) } }
```
Folder hierarchy note: the index stores each file's parent folder, so the Files tab shows **folders that contain media** with their path and count; it does not pretend to be a full file manager (honest scope).

---

## S5. Settings

### S5.1 Reusable rows

```kotlin
@Composable
fun SwitchRow(title: String, desc: String?, checked: Boolean, onChange: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).toggleable(checked, role = Role.Switch, onValueChange = { Haptics.tick(); onChange(it) }).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, color = VColor.TextPrimary, style = MaterialTheme.typography.bodyLarge)
            desc?.let { Text(it, color = VColor.TextSecondary, fontSize = 13.sp, lineHeight = 18.sp) } }
        Spacer(Modifier.width(16.dp))
        Switch(checked, null, colors = SwitchDefaults.colors(checkedTrackColor = VColor.AccentSolid, checkedThumbColor = Color.White, uncheckedTrackColor = VColor.Surface3, uncheckedThumbColor = VColor.TextTertiary, uncheckedBorderColor = VColor.OutlineStrong))
    }

@Composable
fun <T> ChoiceRow(title: String, desc: String?, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).pressable({ open = true }).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, color = VColor.TextPrimary, style = MaterialTheme.typography.bodyLarge)
            desc?.let { Text(it, color = VColor.TextSecondary, fontSize = 13.sp, lineHeight = 18.sp) } }
        Text(options.firstOrNull { it.first == selected }?.second.orEmpty(), color = VColor.AccentB, style = MaterialTheme.typography.labelLarge); Icon(Icons.Rounded.ChevronRight, null, tint = VColor.TextTertiary)
    }
    if (open) ConfirmChoiceDialog(title, options, selected, { onSelect(it); open = false }, { open = false })
}

@Composable
fun <T> ConfirmChoiceDialog(title: String, options: List<Pair<T, String>>, selected: T, onPick: (T) -> Unit, onDismiss: () -> Unit) =
    AlertDialog(onDismissRequest = onDismiss, containerColor = VColor.Surface2, shape = RoundedCornerShape(Dimens.RadiusSheet), title = { Text(title, color = VColor.TextPrimary) },
        text = { Column { options.forEach { (v, label) -> Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(v == selected, role = Role.RadioButton) { onPick(v) }, verticalAlignment = Alignment.CenterVertically) {
            RadioButton(v == selected, null, colors = RadioButtonDefaults.colors(selectedColor = VColor.AccentSolid)); Spacer(Modifier.width(12.dp)); Text(label, color = VColor.TextPrimary) } } } },
        confirmButton = {}, dismissButton = { TextButton(onDismiss) { Text("Cancel", color = VColor.AccentB) } })

@Composable
fun ActionRow(title: String, desc: String?, danger: Boolean = false, onClick: () -> Unit) =
    Column(Modifier.fillMaxWidth().heightIn(min = 64.dp).pressable(onClick).padding(vertical = 12.dp)) {
        Text(title, color = if (danger) VColor.Danger else VColor.TextPrimary, style = MaterialTheme.typography.bodyLarge)
        desc?.let { Text(it, color = VColor.TextSecondary, fontSize = 13.sp, lineHeight = 18.sp) } }

@Composable
fun ConfirmDialog(title: String, text: String, confirmLabel: String, danger: Boolean = false, onConfirm: () -> Unit, onDismiss: () -> Unit) =
    AlertDialog(onDismissRequest = onDismiss, containerColor = VColor.Surface2, shape = RoundedCornerShape(Dimens.RadiusSheet),
        title = { Text(title, color = VColor.TextPrimary) }, text = { Text(text, color = VColor.TextSecondary) },
        confirmButton = { TextButton(onClick = { Haptics.confirmStrong(); onConfirm() }) { Text(confirmLabel, color = if (danger) VColor.Danger else VColor.AccentB) } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = VColor.TextSecondary) } })
```
Confirmation dialogs are **not** transient (Part 01 §6.3).

### S5.2 Settings home and group pages

```kotlin
data class SettingsGroup(val id: String, val title: String, val subtitle: String, val icon: ImageVector)
val settingsGroups = listOf(
    SettingsGroup("security", "Security", "PIN, fingerprint, auto-lock", Icons.Rounded.Lock),
    SettingsGroup("privacy", "Privacy", "Panic, incognito, history", Icons.Rounded.Visibility),
    SettingsGroup("library", "Library", "Thumbnails, sorting, trash", Icons.Rounded.VideoLibrary),
    SettingsGroup("player", "Player", "Resume, gestures, subtitles", Icons.Rounded.PlayArrow),
    SettingsGroup("appearance", "Appearance", "Motion, haptics, battery saver", Icons.Rounded.Palette),
    SettingsGroup("storage", "Storage & sources", "Folders, scan, backup", Icons.Rounded.Folder),
    SettingsGroup("advanced", "Advanced", "Diagnostics, safe mode", Icons.Rounded.Build),
    SettingsGroup("about", "About", "Version and honesty notes", Icons.Rounded.Info)
)

@Composable
fun SettingsHome(c: AppContainer, nav: AppNavigator) {
    LazyColumn(contentPadding = PaddingValues(bottom = 168.dp)) {
        item { Text("Settings", color = VColor.TextPrimary, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(Dimens.EdgeMargin)) }
        items(settingsGroups, key = { it.id }) { g ->
            Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).pressable({ nav.go("settings/${g.id}") }).padding(horizontal = Dimens.EdgeMargin), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(VColor.Surface2), contentAlignment = Alignment.Center) { Icon(g.icon, null, tint = VColor.AccentB) }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) { Text(g.title, color = VColor.TextPrimary, style = MaterialTheme.typography.bodyLarge); Text(g.subtitle, color = VColor.TextSecondary, fontSize = 13.sp) }
                Icon(Icons.Rounded.ChevronRight, null, tint = VColor.TextTertiary)
            }
        }
    }
}

@Composable
fun SettingsGroupScreen(c: AppContainer, nav: AppNavigator, group: String) {
    val s = c.settings; var dialog by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val title = settingsGroups.firstOrNull { it.id == group }?.title ?: "Settings"
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.height(Dimens.TopBar), verticalAlignment = Alignment.CenterVertically) { IconAction(Icons.Rounded.ArrowBack, "Back", { nav.back() }); Text(title, color = VColor.TextPrimary, style = MaterialTheme.typography.titleLarge) }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Dimens.EdgeMargin).padding(bottom = 48.dp)) {
            when (group) {
                "security" -> {
                    val bio by s.collect(Prefs.biometric); val secure by s.collect(Prefs.secureWindow); val screenOff by s.collect(Prefs.lockOnScreenOff); val lim by s.collect(Prefs.autoLockMs); val intr by s.collect(Prefs.intruderThreshold)
                    SwitchRow("Fingerprint unlock", "Uses the phone's fingerprint. The PIN always works.", bio) { s.set(Prefs.biometric, it) }
                    ChoiceRow("Auto-lock", "When you leave the app", listOf(0L to "Immediately", 30_000L to "30 seconds", 60_000L to "1 minute", 300_000L to "5 minutes", -1L to "Never"), lim) { s.set(Prefs.autoLockMs, it) }
                    SwitchRow("Lock when screen turns off", "Music keeps playing; the screen stays locked.", screenOff) { s.set(Prefs.lockOnScreenOff, it) }
                    SwitchRow("Hide previews and block screenshots", "Recents shows a black card.", secure) { s.set(Prefs.secureWindow, it) }
                    ActionRow("Change PIN", null) { nav.toPin("settings") }
                    ChoiceRow("Intruder photo after", "Front camera photo after wrong PINs", listOf(1 to "1 wrong PIN", 3 to "3 wrong PINs", 5 to "5 wrong PINs"), intr) { s.set(Prefs.intruderThreshold, it) }
                }
                "privacy" -> {
                    val two by s.collect(Prefs.panicTwoFinger); val inc by s.collect(Prefs.incognitoDefault); val rec by s.collect(Prefs.searchSaveRecent); val neutral by s.collect(Prefs.neutralNotifications)
                    SwitchRow("Two-finger tap to hide", "Instantly returns to the cover.", two) { s.set(Prefs.panicTwoFinger, it) }
                    SwitchRow("Start in Incognito", "No resume points, no history.", inc) { s.set(Prefs.incognitoDefault, it) }
                    SwitchRow("Remember recent searches", null, rec) { s.set(Prefs.searchSaveRecent, it) }
                    SwitchRow("Neutral playback notification", "Hides the file name on the lock screen.", neutral) { s.set(Prefs.neutralNotifications, it) }
                    ActionRow("Clear all resume points", "Videos start from the beginning.", danger = true) { dialog = "clearResume" }
                    ActionRow("Clear recent searches", null) { scope.launch { c.db.searchDao().clear() }; c.messenger.show("Search history cleared") }
                    Text("Decoy PIN opens an empty library. It helps in casual situations but does not protect your files.", color = VColor.TextTertiary, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
                }
                "library" -> {
                    val tm by s.collect(Prefs.thumbMode); val days by s.collect(Prefs.trashAutoPurgeDays)
                    ChoiceRow("Thumbnails", "Show, blur or hide previews", listOf(ThumbMode.SHOW to "Show", ThumbMode.BLUR to "Blur", ThumbMode.HIDE to "Hide"), tm) { s.set(Prefs.thumbMode, it) }
                    ChoiceRow("Empty Trash after", "Index entries only; your files stay untouched", listOf(7 to "7 days", 30 to "30 days", 90 to "90 days", 0 to "Never"), days) { s.set(Prefs.trashAutoPurgeDays, it) }
                    ActionRow("Rescan folders", "Looks only for new and changed files") { c.scanCoordinator.scanAll(false); nav.tab(Route.LIBRARY) }
                    ActionRow("Full rescan", "Reads everything again") { c.scanCoordinator.scanAll(true); nav.tab(Route.LIBRARY) }
                    ActionRow("Clear thumbnail cache", null) { c.imageLoader.memoryCache?.clear(); c.messenger.show("Thumbnail cache cleared") }
                }
                "player" -> {
                    val rm by s.collect(Prefs.resume); val dec by s.collect(Prefs.decoder); val dt by s.collect(Prefs.doubleTapSeekSec); val lp by s.collect(Prefs.longPressSpeed)
                    val hp by s.collect(Prefs.headphoneGuard); val pl by s.collect(Prefs.pauseOnPhoneLock); val cut by s.collect(Prefs.useCutoutArea); val next by s.collect(Prefs.autoPlayNext)
                    ChoiceRow("Resume playback", "Where a video starts when you open it again", listOf(ResumeMode.ASK to "Ask", ResumeMode.ALWAYS to "Always", ResumeMode.NEVER to "Never"), rm) { s.set(Prefs.resume, it) }   // RS-02
                    ChoiceRow("Decoder", "Automatic is best for most files", listOf(DecoderMode.AUTO to "Automatic", DecoderMode.HW to "Hardware", DecoderMode.SW to "Software"), dec) { s.set(Prefs.decoder, it) }
                    ChoiceRow("Double-tap seek", null, listOf(5 to "5 s", 10 to "10 s", 15 to "15 s", 30 to "30 s"), dt) { s.set(Prefs.doubleTapSeekSec, it) }
                    ChoiceRow("Hold for speed", null, listOf(1.5f to "1.5×", 2f to "2×", 3f to "3×"), lp) { s.set(Prefs.longPressSpeed, it) }
                    SwitchRow("Pause when headphones disconnect", null, hp) { s.set(Prefs.headphoneGuard, it) }
                    SwitchRow("Pause video when the phone locks", "Music keeps playing.", pl) { s.set(Prefs.pauseOnPhoneLock, it) }
                    SwitchRow("Draw video behind the camera cutout", "Controls always stay clear of it.", cut) { s.set(Prefs.useCutoutArea, it) }
                    SwitchRow("Play next video automatically", null, next) { s.set(Prefs.autoPlayNext, it) }
                }
                "appearance" -> {
                    val h by s.collect(Prefs.haptics); val bs by s.collect(Prefs.batterySaver); val rm by s.collect(Prefs.reduceMotion); val sw by s.collect(Prefs.swipeActions); val bt by s.collect(Prefs.backTwiceToLock)
                    ChoiceRow("Haptic feedback", null, listOf(HapticLevel.OFF to "Off", HapticLevel.LIGHT to "Light", HapticLevel.STRONG to "Strong"), h) { s.set(Prefs.haptics, it) }
                    SwitchRow("Battery saver", "Less blur and animation, fewer thumbnail jobs.", bs) { s.set(Prefs.batterySaver, it) }
                    SwitchRow("Reduce motion", "Replaces animations with quick fades.", rm) { s.set(Prefs.reduceMotion, it) }
                    SwitchRow("Swipe actions on rows", "Favorite and Trash. Off to avoid accidents.", sw) { s.set(Prefs.swipeActions, it) }
                    SwitchRow("Press back twice to lock", null, bt) { s.set(Prefs.backTwiceToLock, it) }
                }
                "storage" -> {
                    ActionRow("Folders", "Add or remove the folders that are read") { nav.go(Route.SOURCES) }
                    ActionRow("Export library data", "Favorites, playlists, bookmarks, resume points. No media, no PIN.") { dialog = "export" }
                    ActionRow("Import library data", null) { dialog = "import" }
                }
                "advanced" -> {
                    ActionRow("Diagnostics", "Log, database check, backups") { nav.go(Route.DIAG) }
                    if (SafeMode.active) ActionRow("Exit safe mode", null) { c.crashGuard.clear(); SafeMode.active = false; c.messenger.show("Safe mode is off") }
                }
                "about" -> {
                    Text("Private Vault 1.0", color = VColor.TextPrimary, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp))
                    Text("Everything stays on this phone. The app has no internet permission. Your PIN is stored as a slow hash. Files are not encrypted; they are hidden from the gallery and protected by the lock.", color = VColor.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                }
            }
            SecondaryButton("Reset this section", { dialog = "reset" }, Modifier.padding(top = 24.dp).fillMaxWidth())
        }
    }
    when (dialog) {
        "clearResume" -> ConfirmDialog("Clear all resume points?", "Videos will start from the beginning.", "Clear", true, { scope.launch { c.playbackMemoryDao.clearAll() }; dialog = null; c.messenger.show("Resume points cleared") }, { dialog = null })   // RS-05
        "reset" -> ConfirmDialog("Reset this section?", "Settings on this page return to their defaults.", "Reset", true, { s.reset(*groupPrefs(group).toTypedArray()); dialog = null; c.messenger.show("Settings reset") }, { dialog = null })
        "export" -> BackupExportLauncher(c) { dialog = null }
        "import" -> BackupImportLauncher(c) { dialog = null }
    }
}
fun groupPrefs(group: String): List<Pref<*>> = Prefs.all.filter { it.name.startsWith(when (group) { "security" -> "security."; "privacy" -> "privacy."; "library" -> "library."; "player" -> "player."; "appearance" -> "appearance."; else -> "~none~" }) }
```
Every switch writes the real `Prefs` key, and each `Prefs` key lists its consumer in file 05 §F5 (zero dead switches). `SearchDao.clear()` is the small DAO for `search_recent`. `BackupExportLauncher` / `BackupImportLauncher` wrap `CreateDocument("application/octet-stream")` and `OpenDocument` and call `c.backup.export/import`, then show the counts in a popup.

---

## S6. Trash, Missing files, Duplicates

```kotlin
@Composable
fun TrashScreen(c: AppContainer, nav: AppNavigator) {
    val items by c.mediaDao.trashed().collectAsStateWithLifecycle(emptyList()); var confirm by remember { mutableStateOf<List<Long>?>(null) }
    val scope = rememberCoroutineScope()
    SubScreen("Trash", nav, actions = { if (items.isNotEmpty()) Text("Empty", color = VColor.Danger, modifier = Modifier.pressable({ confirm = items.map { it.id } }).padding(16.dp)) }) {
        if (items.isEmpty()) EmptyState(Icons.Rounded.Delete, "Trash is empty", "Deleted items stay here for ${c.settings.get(Prefs.trashAutoPurgeDays)} days.", null)
        else LazyColumn { items(items, key = { it.id }) { m ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f)) { MediaRow(m) {} }
                Text("Restore", color = VColor.AccentB, modifier = Modifier.pressable({ scope.launch { c.mediaDao.restore(listOf(m.id)) }; c.messenger.show("Restored") }).padding(16.dp)) } } }
    }
    confirm?.let { ids -> ConfirmDialog("Remove from library?", "These ${ids.size} items leave the library. Your files on the SD card are not deleted.", "Remove", true,
        { scope.launch { c.mediaDao.deleteRows(ids) }; confirm = null }, { confirm = null }) }
}

@Composable
fun MissingFilesScreen(c: AppContainer, nav: AppNavigator) {
    val items by c.mediaDao.missing().collectAsStateWithLifecycle(emptyList()); val scope = rememberCoroutineScope()
    var relinkId by remember { mutableStateOf<Long?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { u -> relinkId?.let { id -> scope.launch {
        c.app.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION); c.mediaDao.relink(id, u.toString(), DocumentsContract.getDocumentId(u)); c.messenger.show("File linked") } } } }
    SubScreen("Missing files", nav) {
        if (items.isEmpty()) EmptyState(Icons.Rounded.Check, "Nothing is missing", "All indexed files were found.", null)
        else LazyColumn { items(items, key = { it.id }) { m -> Column(Modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp)) {
            Text(m.name, color = VColor.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("File not found. It may have been moved or deleted.", color = VColor.TextSecondary, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Locate", color = VColor.AccentB, modifier = Modifier.pressable({ relinkId = m.id; picker.launch(arrayOf("*/*")) }).padding(vertical = 12.dp))
                Text("Remove from library", color = VColor.Danger, modifier = Modifier.pressable({ scope.launch { c.mediaDao.deleteRows(listOf(m.id)) } }).padding(vertical = 12.dp)) } } } }
    }
}

@Composable
fun DuplicatesScreen(c: AppContainer, nav: AppNavigator) {
    val finder = remember { DuplicateFinder(c.app.contentResolver, c.mediaDao) }; val scope = rememberCoroutineScope()
    var groups by remember { mutableStateOf<List<DuplicateFinder.Group>?>(null) }; var progress by remember { mutableStateOf(0 to 0) }; var job by remember { mutableStateOf<Job?>(null) }
    var pending by remember { mutableStateOf<List<Long>?>(null) }
    SubScreen("Duplicates", nav) {
        when {
            job?.isActive == true -> Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                LinearProgressIndicator(progress = { if (progress.second > 0) progress.first.toFloat() / progress.second else 0f }, color = VColor.AccentB, trackColor = VColor.Surface3)
                Text("Checking ${progress.first} of ${progress.second}", color = VColor.TextSecondary, modifier = Modifier.padding(top = 12.dp))
                SecondaryButton("Cancel", { job?.cancel() }, Modifier.padding(top = 16.dp)) }
            groups == null -> EmptyState(Icons.Rounded.ContentCopy, "Find duplicates", "Looks for files that are probably identical. Nothing is deleted without your confirmation.", "Start") {
                job = scope.launch { groups = finder.find { d, t -> progress = d to t } } }
            groups!!.isEmpty() -> EmptyState(Icons.Rounded.Check, "No duplicates found", "Every file looks unique.", null)
            else -> LazyColumn { items(groups!!, key = { it.ids.first() }) { g ->
                val rows by produceState<List<MediaEntity>>(emptyList(), g) { value = c.mediaDao.byIds(g.ids) }
                Column(Modifier.fillMaxWidth().padding(Dimens.EdgeMargin)) {
                    Text("Probably identical · ${formatSize(g.sizeBytes)} each", color = VColor.TextSecondary, style = MaterialTheme.typography.labelLarge)
                    rows.forEach { MediaRow(it) {} }
                    PrimaryButton("Keep the oldest, move the rest to Trash", { pending = rows.sortedBy { it.modifiedAt }.drop(1).map { it.id } }, Modifier.fillMaxWidth().padding(top = 8.dp)) } } }
        }
    }
    pending?.let { ids -> ConfirmDialog("Move ${ids.size} to Trash?", "You can restore them from Trash.", "Move", true, { scope.launch { c.trash.trash(ids) }; pending = null }, { pending = null }) }
}

@Composable
fun SubScreen(title: String, nav: AppNavigator, actions: @Composable RowScope.() -> Unit = {}, content: @Composable () -> Unit) =
    Column(Modifier.fillMaxSize().background(VColor.Bg).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.height(Dimens.TopBar), verticalAlignment = Alignment.CenterVertically) { IconAction(Icons.Rounded.ArrowBack, "Back", { nav.back() })
            Text(title, color = VColor.TextPrimary, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f)); actions() }
        Box(Modifier.weight(1f)) { content() } }
```
"Remove from library" and "Empty" delete **index rows only**. The separate red "Also delete the file from the SD card" action (Part 04 §X-G) is shown on the item's details sheet, asks twice, and writes a journal entry first.

---

## S7. Diagnostics

```kotlin
@Composable
fun DiagnosticsScreen(c: AppContainer, nav: AppNavigator) {
    val scope = rememberCoroutineScope(); var integrity by remember { mutableStateOf<String?>(null) }; var restore by remember { mutableStateOf<File?>(null) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri -> uri?.let { u ->
        runCatching { c.app.contentResolver.openOutputStream(u)!!.use { it.write(DiagLog.text().toByteArray()) } }
            .onSuccess { c.messenger.show("Log saved") }.onFailure { c.messenger.show("Couldn't save the log", isError = true) } } }
    val counts by c.mediaDao.typeCounts().collectAsStateWithLifecycle(emptyList())
    SubScreen("Diagnostics", nav) {
        LazyColumn(contentPadding = PaddingValues(Dimens.EdgeMargin)) {
            item { InfoLine("App", "1.0 (${BuildConfig.VERSION_CODE})"); InfoLine("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                InfoLine("Safe mode", if (SafeMode.active) "On" else "Off"); InfoLine("Items", counts.sumOf { it.n }.toString())
                InfoLine("Database", formatSize(c.app.getDatabasePath("vault.db").length())); InfoLine("Free space", formatSize(c.app.filesDir.usableSpace)) }
            item { Spacer(Modifier.height(16.dp))
                SecondaryButton("Check database", { scope.launch(Dispatchers.IO) { integrity = if (c.dbGuard.integrityOk(c.db.openHelper.readableDatabase)) "Database is OK" else "Database needs repair" } }, Modifier.fillMaxWidth())
                integrity?.let { Text(it, color = if (it.endsWith("OK")) VColor.Success else VColor.Warning, modifier = Modifier.padding(8.dp)) }
                Spacer(Modifier.height(8.dp))
                SecondaryButton("Export log", { export.launch("vault-log.txt") }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text("Database backups", color = VColor.TextSecondary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(vertical = 8.dp))
                c.dbGuard.backups().forEach { f -> ActionRow(SimpleDateFormat("d MMM yyyy HH:mm", Locale.getDefault()).format(Date(f.name.substringBefore('.').toLongOrNull() ?: 0L)), formatSize(f.length())) { restore = f } }
                Text("Log", color = VColor.TextSecondary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(vertical = 8.dp)) }
            items(DiagLog.snapshot().takeLast(120).reversed()) { Text(it, color = VColor.TextTertiary, fontSize = 11.sp, fontFamily = FontFamily.Monospace) }
        }
    }
    restore?.let { f -> ConfirmDialog("Restore this backup?", "Library data returns to that moment. The app restarts.", "Restore", true,
        { val ok = c.dbGuard.restore(f); restore = null; if (ok) c.app.packageManager.getLaunchIntentForPackage(c.app.packageName)?.let { i -> c.app.startActivity(Intent.makeRestartActivityTask(i.component)); Runtime.getRuntime().exit(0) } else c.messenger.show("Couldn't restore", isError = true) },
        { restore = null }) }
}
@Composable fun InfoLine(k: String, v: String) = Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) { Text(k, color = VColor.TextSecondary, modifier = Modifier.weight(1f)); Text(v, color = VColor.TextPrimary) }
```
The log shows only ids and counts (Part 04 §X-A). Close the database (`c.db.close()`) before `restore()` in production code.

---

## S8. Sources screen (`new`, `new2`)

```kotlin
@Composable
fun SourcesScreen(c: AppContainer, nav: AppNavigator) {
    val sources by c.sourceDao.all().collectAsStateWithLifecycle(emptyList()); val scope = rememberCoroutineScope()
    var pendingLabel by remember { mutableStateOf("new") }
    val pick = rememberFolderPicker { uri -> scope.launch {
        when (val r = c.sourcesRepo.add(uri, pendingLabel)) {
            is Outcome.Ok -> { c.messenger.show("Folder added"); c.scanCoordinator.scanAll(true) }
            is Outcome.Fail -> c.messenger.show(r.error.userMessage, isError = true) } } }
    val lost = remember(sources) { c.sourcesRepo.lostPermissions(sources).map { it.id }.toSet() }
    SubScreen("Folders", nav) {
        LazyColumn(contentPadding = PaddingValues(Dimens.EdgeMargin)) {
            item { Text("The app reads these folders in place. It does not move or delete your files.", color = VColor.TextSecondary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 16.dp)) }
            items(sources, key = { it.id }) { s ->
                Row(Modifier.fillMaxWidth().heightIn(min = 72.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Folder, null, tint = VColor.Files); Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) { Text(s.label, color = VColor.TextPrimary, style = MaterialTheme.typography.bodyLarge)
                        Text(if (s.id in lost) "Access lost. Choose it again." else if (s.lastScanAt == 0L) "Not scanned yet" else "Scanned ${DateUtils.getRelativeTimeSpanString(s.lastScanAt)}", color = if (s.id in lost) VColor.Warning else VColor.TextSecondary, fontSize = 13.sp) }
                    Switch(s.enabled, { scope.launch { c.sourceDao.setEnabled(s.id, it) } }, colors = SwitchDefaults.colors(checkedTrackColor = VColor.AccentSolid))
                } }
            item { Spacer(Modifier.height(16.dp))
                PrimaryButton("Add folder “new”", { pendingLabel = "new"; pick() }, Modifier.fillMaxWidth()); Spacer(Modifier.height(8.dp))
                SecondaryButton("Add folder “new2”", { pendingLabel = "new2"; pick() }, Modifier.fillMaxWidth()); Spacer(Modifier.height(8.dp))
                SecondaryButton("Add another folder", { pendingLabel = ""; pick() }, Modifier.fillMaxWidth()) }
        }
    }
}
```
Before the system picker opens, a dialog (not transient) shows: "Choose the folder “new” on your SD card. If you see only the card's top level, open the card first, then choose the folder inside it." A removed source asks for confirmation and removes **index rows only**.

---

## S9. Search

```kotlin
class SearchViewModel(private val dao: MediaDao, private val recents: SearchDao, private val settings: SettingsRepository, private val incognito: () -> Boolean) : ViewModel() {
    val query = MutableStateFlow("")
    val results: StateFlow<List<MediaEntity>> = query.debounce(250).distinctUntilChanged().mapLatest { raw ->
        if (raw.isBlank()) emptyList() else {
            val q = SearchParser.parse(raw)                                                                // Part 04 §X-P
            val esc = q.text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
            dao.search(esc, q.type, q.minMs, q.maxMs, if (q.onlyFav) 1 else 0)
        } }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recent = recents.latest(8).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun commit() { val q = query.value.trim(); if (q.isNotEmpty() && settings.get(Prefs.searchSaveRecent) && !incognito()) viewModelScope.launch { recents.upsert(SearchRecentEntity(q, System.currentTimeMillis())) } }
}

@Composable
fun SearchScreen(c: AppContainer, nav: AppNavigator) {
    val vm: SearchViewModel = viewModel(factory = viewModelFactory { initializer { SearchViewModel(c.mediaDao, c.db.searchDao(), c.settings) { (c.auth.state.value as? AuthState.Unlocked)?.incognito == true } } })
    val q by vm.query.collectAsStateWithLifecycle(); val res by vm.results.collectAsStateWithLifecycle(); val rec by vm.recent.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }; LaunchedEffect(Unit) { focus.requestFocus() }
    Column(Modifier.fillMaxSize().background(VColor.Bg).windowInsetsPadding(WindowInsets.safeDrawing).imePadding()) {
        Row(Modifier.height(Dimens.TopBar), verticalAlignment = Alignment.CenterVertically) {
            IconAction(Icons.Rounded.ArrowBack, "Back", { nav.back() })
            BasicTextField(q, { vm.query.value = it }, Modifier.weight(1f).focusRequester(focus), singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(color = VColor.TextPrimary),
                cursorBrush = SolidColor(VColor.AccentB), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { vm.commit() }),
                decorationBox = { inner -> if (q.isEmpty()) Text("Search name, >10m, fav, video", color = VColor.TextTertiary); inner() })
            if (q.isNotEmpty()) IconAction(Icons.Rounded.Close, "Clear", { vm.query.value = "" })
        }
        when {
            q.isBlank() -> LazyColumn { items(rec, key = { it.query }) { r -> Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).pressable({ vm.query.value = r.query }).padding(horizontal = Dimens.EdgeMargin), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.History, null, tint = VColor.TextTertiary); Spacer(Modifier.width(12.dp)); Text(r.query, color = VColor.TextPrimary) } } }
            res.isEmpty() -> EmptyState(Icons.Rounded.Search, "No results", "Check the spelling or remove a filter.", "Clear search") { vm.query.value = "" }
            else -> LazyColumn { items(res, key = { it.id }) { m -> MediaRow(m) { vm.commit(); openFromSearch(c, nav, res, m) } } }
        }
    }
}
fun openFromSearch(c: AppContainer, nav: AppNavigator, list: List<MediaEntity>, m: MediaEntity) {
    val same = list.filter { it.type == m.type }
    when (m.type) {
        MediaType.VIDEO -> { c.playerQueue.set(same.map { it.toRef() }, same.indexOf(m), "search"); nav.video() }
        MediaType.AUDIO -> openAudio(c, nav, same, same.indexOf(m), c.audioConnection)
        MediaType.PHOTO -> { c.playerQueue.set(same.map { it.toRef() }, same.indexOf(m), "search"); nav.photo(same.indexOf(m)) }
        MediaType.DOC -> c.messenger.show("This file type can't be opened here")
    }
}
```
`SearchDao`: `@Query("SELECT * FROM search_recent ORDER BY usedAt DESC LIMIT :n") fun latest(n: Int): Flow<List<SearchRecentEntity>>`, `@Upsert suspend fun upsert(e: SearchRecentEntity)`, `@Query("DELETE FROM search_recent") suspend fun clear()`. Add `abstract fun searchDao(): SearchDao` to `VaultDatabase`.

---

## S10. Audio and Photo hosts

```kotlin
@Composable
fun AudioHost(c: AppContainer, nav: AppNavigator) {
    LaunchedEffect(Unit) { if (c.audioConnection.controller == null) c.audioConnection.connect() }
    AudioPlayerScreen(c.audioConnection, c, onClose = { nav.back() })                  // Part 03 §H3
    PlayerPopupHost(c.messenger)
}

@Composable
fun PhotoHost(c: AppContainer, nav: AppNavigator, index: Int) {
    val q = remember { c.playerQueue.get() }
    if (q == null || q.items.isEmpty()) { LaunchedEffect(Unit) { nav.back() }; return }
    DisposableEffect(Unit) { onDispose { /* the viewer never changes brightness; slideshow stops with the composition */ } }
    PhotoViewerScreen(q.items, index.coerceIn(0, q.items.lastIndex), c, onClose = { nav.back() })    // Part 03 §I2
}
```
`SleepTimerSheet` (opened from the audio player's moon icon):
```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(onPick: (Int?) -> Unit, onDismiss: () -> Unit) =
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = VColor.Surface2, shape = RoundedCornerShape(topStart = Dimens.RadiusSheet, topEnd = Dimens.RadiusSheet)) {
        Column(Modifier.padding(bottom = 24.dp).navigationBarsPadding()) {
            Text("Sleep timer", color = VColor.TextPrimary, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(24.dp, 8.dp))
            listOf(10, 15, 30, 60).forEach { m -> ActionRowPad("$m minutes") { onPick(m); onDismiss() } }
            ActionRowPad("Turn off") { onPick(null); onDismiss() }
        } }
@Composable private fun ActionRowPad(t: String, onClick: () -> Unit) = Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).pressable(onClick).padding(horizontal = 24.dp), contentAlignment = Alignment.CenterStart) { Text(t, color = VColor.TextPrimary, style = MaterialTheme.typography.bodyLarge) }
```
The timer uses `SleepTimer` (Part 03 §H5, 10 s volume fade) and shows "Sleep timer set for N minutes" as a 3.5 s popup.

---

## S11. Sharing out (SH-01) and scan/import sheets

```kotlin
@Composable
fun ShareWarningDialog(onContinue: () -> Unit, onCancel: () -> Unit) =
    ConfirmDialog("This leaves the vault", "Others will see the file name and content. Continue?", "Continue", false, onContinue, onCancel)

fun shareMedia(context: Context, m: MediaEntity) {
    // Copy to the app cache and share through a FileProvider URI (never a public path; the cache is cleared on lock).
    val dir = File(context.cacheDir, "share").apply { mkdirs() }
    val out = File(dir, m.name)
    context.contentResolver.openInputStream(Uri.parse(m.documentUri))?.use { i -> out.outputStream().use { o -> i.copyTo(o) } } ?: return
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", out)
    val send = Intent(Intent.ACTION_SEND).apply { type = m.mime; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
```
Manifest addition: `<provider android:name="androidx.core.content.FileProvider" android:authorities="${applicationId}.share" android:exported="false" android:grantUriPermissions="true"><meta-data android:name="android.support.FILE_PROVIDER_PATHS" android:resource="@xml/share_paths" /></provider>` and `res/xml/share_paths.xml`: `<paths><cache-path name="share" path="share/" /></paths>`. `AuthSession.onLocked` deletes `cacheDir/share` and `captures` temp files. Large files (> 200 MB) show the "Preparing…" progress sheet (a determinate bar with Cancel) instead of freezing.

---

## S12. Screen checklist (builder must tick before R7 ends)

| # | Check | Evidence |
|---|---|---|
| 1 | Every route in S0 opens and has an empty, loading and error state | device + UI tests |
| 2 | Home numbers equal real database counts | `HomeViewModelTest` with fake DAO |
| 3 | Library keeps position and pulses the opened item (photos, videos, audio, folders) | Part 03 §K tests |
| 4 | Length chips counts equal query results; custom range works | `LengthFilterDaoTest` |
| 5 | Selection mode: select, favorite, trash with Undo (4 s), share warning | UI test |
| 6 | Settings: every switch changes behavior; Reset section works; Resume (Ask/Always/Never) matches the player menu | `SettingsAuditTest` + device |
| 7 | Trash, Missing, Duplicates never delete user files | `TrashManagerTest`, manual |
| 8 | Diagnostics log shows no names or URIs | `DiagLogScrubTest` |
| 9 | Sources: `new` and `new2` added, scanned, disabled, removed (index only) | device |
| 10 | Landscape and tablet: rail instead of bottom bar; nothing under the camera cutout | device (Part 01 §3) |
