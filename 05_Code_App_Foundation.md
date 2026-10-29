# Private Vault — PART 2C-1: APP FOUNDATION CODE (Gradle, manifest, DI, database, settings, security, navigation, cover, sources, scanning)

> **Reference map (this file belongs to a set of numbered files):** "Part 1" / "Spec v6" / "v6 §N" → **01**. "Part 2" / "Code Pack" (sections A–F) → **02**; (sections G–K) → **03**. "Part 2B" / "X-n" / "2B.n" → **04**. "Part 02", "Part 03", "Part 04", "file 05", "file 06" → the files with those numbers (05 = app foundation code, 06 = screens code). "Part 3" / "v5 §N" / "v5 Appendix" → **07a** (§0–30), **07b** (§31–41), **07c** (§42–49), **07d** (§50–59, Appendix A–B), **07e** (Appendix C–E). "Part 4" / "up_in_till_now" → **08**. Anything that says "attach these files" or "give this entire file" is obsolete: follow **00_START_HERE.md**.
> **Precedence when two files disagree:** 01 > 04 > 05/06 > 02/03 > 07a–e > 08.

> **Where this fits.** Parts 02/03 (players, lists, design system) and 04 (reliability, extras) assume that a working **foundation** exists. This file gives that foundation as complete reference code so the builder never has to invent it. It is used in phases **R1–R4** (clean-up, design system, security, sources and library) and R9 (reliability).
> **Rules (same as every part):** keep the existing `applicationId` `com.aistudio.simvault.pzxyvw` and namespace `com.example`; no INTERNET permission; no new network library; copy this code first, then adapt names to the repo; write `UNVERIFIED API: <name>` when unsure; never claim a build passed.
> **Naming:** code uses the design tokens (`VColor`, `Dimens`, `Motion`), `TransientMessenger`, `ScrollStore`, `DiagLog`, `CrashGuard`, `SafeMode` from parts 02 and 04.

---

## F0. Reconciliations (read first — these remove conflicts between the parts)

| Topic | Decision (wins over any other mention) |
|---|---|
| Media row flags | `inTrashAt: Long?` (null = not in Trash) and `missingSince: Long?` (null = present). **Replace** `m.inTrash = 0 AND m.missing = 0` in Part 02 §E2 with `m.inTrashAt IS NULL AND m.missingSince IS NULL`. |
| `MediaDao` | An **abstract class** (not an interface) so chunked helper methods can live in it. All `@Query` declarations in Part 02 §E2 and Part 04 §X-G are members of it. |
| `type` column | Stored as the **enum name** string via a TypeConverter (`'VIDEO'`, `'PHOTO'`, `'AUDIO'`, `'DOC'`) so the raw SQL in Part 02 works. |
| `VideoRow` | A flat Room result class (below, §F4) with `resumePos` and `finished` from the join. |
| Old data | The old table from the first build (`VaultMediaItem`) is **kept untouched** in migration 2→3 and converted once by `LegacyMigrator` (§F4.5) so nothing the owner already imported disappears. |
| Dependencies that Parts 02/04 need and the old build lacks | `androidx.paging` (runtime + compose), `androidx.room:room-paging`, `androidx.compose.material:material-icons-extended`, `androidx.core:core-splashscreen`, `androidx.fragment:fragment-ktx` (BiometricPrompt needs `FragmentActivity`). Add **one at a time**; the version is the newest that is compatible with the existing Compose BOM and Kotlin (`UNVERIFIED version`: check in Android Studio). |
| `kotlinx.serialization` in Part 04 §X-F | Do **not** add it. Use `org.json` (built into Android) for the backup file. |

---

## F1. Gradle (`app/build.gradle.kts`, only what changes)

```kotlin
android {
    namespace = "com.example"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.aistudio.simvault.pzxyvw"      // NEVER change
        minSdk = 26                                          // was 24 (R-10)
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug { isMinifyEnabled = false }
    }
    buildFeatures { compose = true; buildConfig = true }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

dependencies {
    // KEEP: compose bom + material3, navigation-compose, media3 (exoplayer, ui, session), coil-compose,
    //       room (runtime, ktx, ksp compiler), biometric, camera (camera2, lifecycle, view, core),
    //       documentfile, coroutines, lifecycle-runtime-compose, security-crypto (if present)
    // REMOVE: retrofit, moshi (and every import of them)      -> R-01
    // ADD (one at a time, build after each):
    implementation("androidx.paging:paging-runtime-ktx:<latest-compatible>")
    implementation("androidx.paging:paging-compose:<latest-compatible>")
    implementation("androidx.room:room-paging:<same-as-room>")
    implementation("androidx.compose.material:material-icons-extended")        // version from the Compose BOM
    implementation("androidx.core:core-splashscreen:<latest-compatible>")
    implementation("androidx.fragment:fragment-ktx:<latest-compatible>")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:<same-as-coroutines>")
    androidTestImplementation(platform("androidx.compose:compose-bom:<same-as-app>"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
```
`proguard-rules.pro` (minimal; Room and Media3 ship consumer rules):
```
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
-keepclassmembers class * extends androidx.room.RoomDatabase { *; }
```
R8 check: build `assembleRelease` once in R1 and play a video, scan a folder and unlock; a crash only in release means a missing keep rule (paste the stack trace to the builder).

---

## F2. `AndroidManifest.xml` (privacy build)

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android" xmlns:tools="http://schemas.android.com/tools">

    <!-- NO INTERNET. NO READ_MEDIA_*. NO MANAGE_EXTERNAL_STORAGE. -->
    <uses-permission android:name="android.permission.USE_BIOMETRIC" />
    <uses-permission android:name="android.permission.CAMERA" />                       <!-- optional, only for the intruder photo -->
    <uses-permission android:name="android.permission.WAKE_LOCK" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />           <!-- playback notification (API 33+) -->
    <uses-feature android:name="android.hardware.camera" android:required="false" />
    <uses-feature android:name="android.hardware.camera.front" android:required="false" />
    <uses-feature android:name="android.hardware.fingerprint" android:required="false" />

    <queries>
        <package android:name="com.android.stk" />                                      <!-- SIM Toolkit, shown only if present -->
        <intent><action android:name="android.intent.action.DIAL" /></intent>
        <intent><action android:name="android.intent.action.VIEW" /><data android:mimeType="video/*" /></intent>
        <intent><action android:name="android.intent.action.VIEW" /><data android:mimeType="audio/*" /></intent>
        <intent><action android:name="android.intent.action.VIEW" /><data android:mimeType="image/*" /></intent>
    </queries>

    <application
        android:name=".VaultApp"
        android:allowBackup="false"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:fullBackupContent="false"
        android:icon="@mipmap/ic_launcher"
        android:label="SIM Service"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.Vault.Starting"
        tools:targetApi="36">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:launchMode="singleTask"
            android:excludeFromRecents="false"
            android:supportsPictureInPicture="true"
            android:resizeableActivity="true"
            android:windowSoftInputMode="adjustResize"
            android:configChanges="orientation|screenSize|smallestScreenSize|screenLayout|keyboardHidden|uiMode|density">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <service
            android:name=".playback.PlaybackService"
            android:exported="true"
            android:foregroundServiceType="mediaPlayback">
            <intent-filter><action android:name="androidx.media3.session.MediaSessionService" /></intent-filter>
        </service>
    </application>
</manifest>
```
`res/xml/data_extraction_rules.xml`:
```xml
<data-extraction-rules>
    <cloud-backup><exclude domain="root" /><exclude domain="file" /><exclude domain="database" /><exclude domain="sharedpref" /></cloud-backup>
    <device-transfer><exclude domain="root" /><exclude domain="file" /><exclude domain="database" /><exclude domain="sharedpref" /></device-transfer>
</data-extraction-rules>
```
`res/values/themes.xml` (no white flash on any device, notch-safe starting window):
```xml
<style name="Theme.Vault.Starting" parent="Theme.SplashScreen">
    <item name="windowSplashScreenBackground">#000000</item>
    <item name="windowSplashScreenAnimatedIcon">@drawable/ic_splash_blank</item>
    <item name="postSplashScreenTheme">@style/Theme.Vault</item>
</style>
<style name="Theme.Vault" parent="android:Theme.Material.NoActionBar">
    <item name="android:windowBackground">@android:color/black</item>
    <item name="android:statusBarColor">@android:color/transparent</item>
    <item name="android:navigationBarColor">@android:color/transparent</item>
    <item name="android:windowLayoutInDisplayCutoutMode">shortEdges</item>
    <item name="android:enforceNavigationBarContrast">false</item>
</style>
```
The launcher label stays **SIM Service**. The playback notification uses neutral text (v5 Appendix C.14).

---

## F3. Application and manual DI (`VaultApp`, `AppContainer`)

```kotlin
package com.example

class VaultApp : Application() {
    lateinit var container: AppContainer; private set

    override fun onCreate() {
        super.onCreate()
        val guard = CrashGuard(this).also { it.install() }
        SafeMode.active = guard.shouldEnterSafeMode()
        container = AppContainer(this, guard)
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.Builder().detectDiskReads().detectDiskWrites().detectNetwork().penaltyLog().build())
        }
        registerComponentCallbacks(MemoryGuard(container.imageLoader))
        DiagLog.i("app", "start safeMode=${SafeMode.active} sdk=${Build.VERSION.SDK_INT}")
    }
}

val LocalContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer not provided") }

class AppContainer(val app: Application, val crashGuard: CrashGuard) {
    // 1. Cheap objects: created immediately (needed to draw the cover in one frame)
    val messenger = TransientMessenger()
    val scrollStore = ScrollStore()
    val settings = SettingsRepository(app)
    val playerSettings = PlayerSettings(settings)
    val securePrefs by lazy { SecurePrefs(app) }
    val pinHasher = PinHasher()
    val playerQueue = PlayerQueueHolder()
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // 2. Heavy objects: lazy, never touched before the first frame is drawn
    val dbGuard by lazy { DbGuard(app) }
    val db: VaultDatabase by lazy { VaultDatabase.build(app, dbGuard) }
    val mediaDao get() = db.mediaDao()
    val sourceDao get() = db.sourceDao()
    val playbackMemoryDao get() = db.playbackMemoryDao()
    val bookmarkDao get() = db.bookmarkDao()

    val scanner by lazy { SafScanner(app.contentResolver) }
    val probe by lazy { MediaProbe(app, db.mediaDao()) }
    val indexer by lazy { LibraryIndexer(scanner, db.mediaDao(), probe) }
    val storageWatcher by lazy { StorageWatcher(app, appScope) { sourceDao.treeUrisBlocking().map { Uri.parse(it) } } }
    val scanCoordinator by lazy { ScanCoordinator(appScope, sourceDao, indexer, storageWatcher, messenger) }
    val trash by lazy { TrashManager(db.mediaDao(), settings, messenger) }
    val library by lazy { LibraryRepository(db, settings) }
    val backup by lazy { BackupManager(app.contentResolver, library, settings) }
    val thumbs by lazy { ThumbnailGenerator(app, ThumbLimiter(if (settings.get(Prefs.batterySaver)) 2 else 3)) }

    val imageLoader: coil.ImageLoader by lazy {
        coil.ImageLoader.Builder(app)
            .memoryCache { coil.memory.MemoryCache.Builder(app).maxSizePercent(if (settings.get(Prefs.batterySaver)) 0.10 else 0.15).build() }
            .diskCache(null).crossfade(120).allowHardware(true).build()
    }

    // 3. Session and security
    val auth = AuthSession(settings, securePrefs, pinHasher, messenger).also { session ->
        session.onLocked += {
            scrollStore.clearAll()
            playerQueue.clear()
            // playback is stopped by PanicController/AppRoot observers (Part 04 §X-K)
        }
    }
}

/** A queue cannot travel inside navigation arguments, so the list screen puts it here before navigating. */
class PlayerQueueHolder {
    data class Queue(val items: List<MediaRef>, val startIndex: Int, val sourceKey: String)
    @Volatile private var q: Queue? = null
    fun set(items: List<MediaRef>, start: Int, key: String) { q = Queue(items, start, key) }
    fun get(): Queue? = q
    fun clear() { q = null }
}
```
`MediaRef` is the light item used by players: `data class MediaRef(val id: Long, val sourceId: Long, val documentId: String, val documentUri: String, val name: String, val type: MediaType, val sizeBytes: Long, val modifiedAt: Long, val durationMs: Long?, val width: Int?, val height: Int?)`.

---

## F4. Room database

### F4.1 Entities

```kotlin
package com.example.data

enum class MediaType { PHOTO, VIDEO, AUDIO, DOC }
enum class SourceMode { INDEX_IN_PLACE, COPIED }          // v5 default is INDEX_IN_PLACE; COPIED is for the legacy vault files

@Entity(tableName = "source")
data class SourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,                    // "new", "new2" or the folder name
    val treeUri: String,                  // persisted SAF tree URI
    val mode: SourceMode = SourceMode.INDEX_IN_PLACE,
    val enabled: Boolean = true,
    val lastScanAt: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "media",
    indices = [
        Index(value = ["sourceId", "documentId"], unique = true),
        Index("type", "durationMs"), Index("type", "modifiedAt"), Index("type", "name"),
        Index("partialHash"), Index("isFavorite"), Index("inTrashAt"), Index("missingSince")
    ]
)
data class MediaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceId: Long,
    val documentId: String,               // stable key inside the tree
    val documentUri: String,
    val parentDocumentId: String,
    val name: String,
    val type: MediaType,
    val mime: String,
    val sizeBytes: Long,
    val modifiedAt: Long,
    val durationMs: Long? = null,
    val width: Int? = null,
    val height: Int? = null,
    val isFavorite: Boolean = false,
    val lastSeenScan: Long = 0,
    val missingSince: Long? = null,
    val inTrashAt: Long? = null,
    val partialHash: String? = null,
    val addedAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long? = null
)

class Converters {
    @TypeConverter fun fromType(t: MediaType): String = t.name
    @TypeConverter fun toType(s: String): MediaType = runCatching { MediaType.valueOf(s) }.getOrDefault(MediaType.DOC)
    @TypeConverter fun fromMode(m: SourceMode): String = m.name
    @TypeConverter fun toMode(s: String): SourceMode = runCatching { SourceMode.valueOf(s) }.getOrDefault(SourceMode.INDEX_IN_PLACE)
}

/** Room result: media columns + join with playback_memory. Extra/missing columns only warn. */
@SuppressWarnings(RoomWarnings.CURSOR_MISMATCH)
data class VideoRow(
    val id: Long, val sourceId: Long, val documentId: String, val documentUri: String, val name: String,
    val sizeBytes: Long, val modifiedAt: Long, val durationMs: Long?, val width: Int?, val height: Int?,
    val isFavorite: Boolean, val resumePos: Long?, val finished: Boolean?
) {
    fun resolutionLabel(): String = when {
        height == null || height == 0 -> "—"
        height >= 2160 -> "4K"; height >= 1440 -> "1440p"; height >= 1080 -> "1080p"; height >= 720 -> "720p"
        else -> "${height}p"
    }
    fun toRef() = MediaRef(id, sourceId, documentId, documentUri, name, MediaType.VIDEO, sizeBytes, modifiedAt, durationMs, width, height)
}

data class Signature(val documentId: String, val sizeBytes: Long, val modifiedAt: Long)
data class TypeCount(val type: MediaType, val n: Int, val totalDurationMs: Long?)
```
`PlaybackMemoryEntity` is in Part 02 §F1; `BookmarkEntity`, `PlaylistEntity`, `PlaylistItemEntity`, `SearchRecentEntity` are in Part 04 §2B.4.

### F4.2 DAOs

```kotlin
@Dao abstract class MediaDao {
    // ---- scanning (Part 04 §X-D) ----
    @Query("SELECT documentId, sizeBytes, modifiedAt FROM media WHERE sourceId = :sourceId")
    abstract suspend fun signaturesFor(sourceId: Long): List<Signature>

    @Upsert abstract suspend fun upsertAll(items: List<MediaEntity>)

    @Query("UPDATE media SET lastSeenScan = :scan, missingSince = NULL WHERE sourceId = :sourceId AND documentId IN (:ids)")
    protected abstract suspend fun touchChunk(sourceId: Long, ids: List<String>, scan: Long)

    @Transaction open suspend fun touchSeen(sourceId: Long, ids: List<String>, scan: Long) {
        ids.chunked(900).forEach { touchChunk(sourceId, it, scan) }                    // SQLite variable limit
    }

    @Query("UPDATE media SET missingSince = :now WHERE sourceId = :sourceId AND lastSeenScan < :scanStart AND missingSince IS NULL")
    abstract suspend fun markMissingNotSeenSince(sourceId: Long, scanStart: Long, now: Long)

    @Query("SELECT * FROM media WHERE sourceId = :sourceId AND type IN ('VIDEO','AUDIO') AND (durationMs IS NULL OR durationMs <= 0) AND missingSince IS NULL LIMIT :limit")
    abstract suspend fun unknownDurations(sourceId: Long, limit: Int): List<MediaEntity>

    @Query("UPDATE media SET durationMs = :d, width = :w, height = :h WHERE id = :id")
    abstract suspend fun setProbe(id: Long, d: Long?, w: Int?, h: Int?)

    // ---- lists ----
    @Query("""SELECT * FROM media WHERE type = 'PHOTO' AND inTrashAt IS NULL AND missingSince IS NULL
              AND (:sourceId = 0 OR sourceId = :sourceId) AND (:onlyFav = 0 OR isFavorite = 1)
              ORDER BY CASE :sort WHEN 0 THEN modifiedAt END DESC, CASE :sort WHEN 1 THEN modifiedAt END ASC,
                       CASE :sort WHEN 2 THEN name END COLLATE NOCASE ASC, CASE :sort WHEN 5 THEN sizeBytes END DESC, id ASC""")
    abstract fun photos(sourceId: Long, onlyFav: Int, sort: Int): PagingSource<Int, MediaEntity>

    @Query("""SELECT * FROM media WHERE type = 'AUDIO' AND inTrashAt IS NULL AND missingSince IS NULL
              AND (:sourceId = 0 OR sourceId = :sourceId) AND (:onlyFav = 0 OR isFavorite = 1)
              ORDER BY CASE :sort WHEN 2 THEN name END COLLATE NOCASE ASC, CASE :sort WHEN 0 THEN modifiedAt END DESC,
                       CASE :sort WHEN 3 THEN durationMs END DESC, id ASC""")
    abstract fun audio(sourceId: Long, onlyFav: Int, sort: Int): PagingSource<Int, MediaEntity>

    // videos(...) and bucketCounts(...) : Part 02 §E2 (use the reconciled flags from F0)

    @Query("SELECT type, COUNT(*) AS n, SUM(durationMs) AS totalDurationMs FROM media WHERE inTrashAt IS NULL AND missingSince IS NULL GROUP BY type")
    abstract fun typeCounts(): Flow<List<TypeCount>>

    @Query("SELECT * FROM media WHERE id = :id") abstract suspend fun byId(id: Long): MediaEntity?
    @Query("SELECT * FROM media WHERE id IN (:ids)") abstract suspend fun byIds(ids: List<Long>): List<MediaEntity>

    // photos only, for the viewer pager (same filter/sort as the grid): ids in order, loaded lazily by the viewer
    @Query("""SELECT id FROM media WHERE type = 'PHOTO' AND inTrashAt IS NULL AND missingSince IS NULL
              AND (:sourceId = 0 OR sourceId = :sourceId) ORDER BY modifiedAt DESC, id ASC""")
    abstract suspend fun photoIds(sourceId: Long): List<Long>

    @Query("""SELECT m.* FROM media m LEFT JOIN playback_memory p ON p.mediaId = m.id
              WHERE m.type = 'VIDEO' AND m.inTrashAt IS NULL AND m.missingSince IS NULL AND p.finished = 0 AND p.positionMs > 10000
              ORDER BY p.updatedAt DESC LIMIT :limit""")
    abstract fun continueWatching(limit: Int): Flow<List<MediaEntity>>

    @Query("SELECT * FROM media WHERE inTrashAt IS NULL AND missingSince IS NULL ORDER BY addedAt DESC LIMIT :limit")
    abstract fun recentlyAdded(limit: Int): Flow<List<MediaEntity>>

    @Query("SELECT * FROM media WHERE type = :type AND inTrashAt IS NULL AND missingSince IS NULL ORDER BY addedAt DESC LIMIT 4")
    abstract fun mosaic(type: MediaType): Flow<List<MediaEntity>>

    // ---- trash, missing, favorites (Part 04) ----
    @Query("SELECT * FROM media WHERE inTrashAt IS NOT NULL ORDER BY inTrashAt DESC") abstract fun trashed(): Flow<List<MediaEntity>>
    @Query("SELECT * FROM media WHERE missingSince IS NOT NULL AND inTrashAt IS NULL ORDER BY missingSince DESC") abstract fun missing(): Flow<List<MediaEntity>>
    @Query("UPDATE media SET isFavorite = :fav WHERE id IN (:ids)") abstract suspend fun setFavorite(ids: List<Long>, fav: Boolean)
    @Query("UPDATE media SET lastOpenedAt = :now WHERE id = :id") abstract suspend fun touchOpened(id: Long, now: Long)
    @Query("UPDATE media SET inTrashAt = :now WHERE id IN (:ids)") abstract suspend fun moveToTrash(ids: List<Long>, now: Long)
    @Query("UPDATE media SET inTrashAt = NULL WHERE id IN (:ids)") abstract suspend fun restore(ids: List<Long>)
    @Query("SELECT id FROM media WHERE inTrashAt IS NOT NULL AND inTrashAt < :before") abstract suspend fun expiredTrash(before: Long): List<Long>
    @Query("DELETE FROM media WHERE id IN (:ids)") abstract suspend fun deleteRows(ids: List<Long>)
    @Query("UPDATE media SET documentUri = :uri, documentId = :docId, missingSince = NULL WHERE id = :id")
    abstract suspend fun relink(id: Long, uri: String, docId: String)

    // ---- duplicates (Part 04 §X-E) ----
    @Query("SELECT sizeBytes FROM media WHERE sizeBytes > 0 AND inTrashAt IS NULL GROUP BY sizeBytes HAVING COUNT(*) > 1") abstract suspend fun sizeCollisions(): List<Long>
    @Query("SELECT * FROM media WHERE sizeBytes = :size AND inTrashAt IS NULL") abstract suspend fun bySize(size: Long): List<MediaEntity>
    @Query("UPDATE media SET partialHash = :h WHERE id = :id") abstract suspend fun setPartialHash(id: Long, h: String)

    // ---- folders ----
    @Query("""SELECT * FROM media WHERE sourceId = :sourceId AND parentDocumentId = :parent AND inTrashAt IS NULL AND missingSince IS NULL
              ORDER BY name COLLATE NOCASE ASC""")
    abstract fun inFolder(sourceId: Long, parent: String): Flow<List<MediaEntity>>
    @Query("""SELECT parentDocumentId AS folderId, COUNT(*) AS n FROM media WHERE sourceId = :sourceId AND inTrashAt IS NULL AND missingSince IS NULL
              GROUP BY parentDocumentId""")
    abstract fun folderCounts(sourceId: Long): Flow<List<FolderCount>>

    // ---- search (Part 04 §X-P) ----
    @Query("""SELECT * FROM media WHERE inTrashAt IS NULL AND missingSince IS NULL
              AND (:text = '' OR name LIKE '%' || :text || '%' ESCAPE '\')
              AND (:type IS NULL OR type = :type)
              AND (:minMs IS NULL OR durationMs > :minMs) AND (:maxMs IS NULL OR durationMs < :maxMs)
              AND (:fav = 0 OR isFavorite = 1)
              ORDER BY modifiedAt DESC LIMIT 300""")
    abstract suspend fun search(text: String, type: MediaType?, minMs: Long?, maxMs: Long?, fav: Int): List<MediaEntity>
}
data class FolderCount(val folderId: String, val n: Int)

@Dao interface SourceDao {
    @Query("SELECT * FROM source ORDER BY id") fun all(): Flow<List<SourceEntity>>
    @Query("SELECT * FROM source WHERE enabled = 1 ORDER BY id") suspend fun enabled(): List<SourceEntity>
    @Query("SELECT treeUri FROM source WHERE enabled = 1") fun treeUrisBlocking(): List<String>
    @Insert suspend fun insert(s: SourceEntity): Long
    @Query("UPDATE source SET lastScanAt = :t WHERE id = :id") suspend fun setScanned(id: Long, t: Long)
    @Query("UPDATE source SET enabled = :e WHERE id = :id") suspend fun setEnabled(id: Long, e: Boolean)
    @Query("DELETE FROM source WHERE id = :id") suspend fun delete(id: Long)
}
```
`treeUrisBlocking()` is called from a background thread by `StorageWatcher.refresh()` (`Dispatchers.IO`), never from the main thread.

### F4.3 Database and migrations

```kotlin
@Database(
    entities = [SourceEntity::class, MediaEntity::class, PlaybackMemoryEntity::class, BookmarkEntity::class,
                PlaylistEntity::class, PlaylistItemEntity::class, SearchRecentEntity::class,
                IntruderEventEntity::class, OperationJournalEntity::class,
                VaultMediaItem::class /* legacy table kept until LegacyMigrator finishes */],
    version = 3, exportSchema = true
)
@TypeConverters(Converters::class)
abstract class VaultDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun sourceDao(): SourceDao
    abstract fun playbackMemoryDao(): PlaybackMemoryDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun intruderDao(): IntruderEventDao
    abstract fun journalDao(): OperationJournalDao

    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS source (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, label TEXT NOT NULL, treeUri TEXT NOT NULL,
                    mode TEXT NOT NULL, enabled INTEGER NOT NULL, lastScanAt INTEGER NOT NULL, createdAt INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS media (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, sourceId INTEGER NOT NULL, documentId TEXT NOT NULL,
                    documentUri TEXT NOT NULL, parentDocumentId TEXT NOT NULL, name TEXT NOT NULL, type TEXT NOT NULL, mime TEXT NOT NULL,
                    sizeBytes INTEGER NOT NULL, modifiedAt INTEGER NOT NULL, durationMs INTEGER, width INTEGER, height INTEGER,
                    isFavorite INTEGER NOT NULL, lastSeenScan INTEGER NOT NULL, missingSince INTEGER, inTrashAt INTEGER, partialHash TEXT,
                    addedAt INTEGER NOT NULL, lastOpenedAt INTEGER)""")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_media_sourceId_documentId ON media (sourceId, documentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_type_durationMs ON media (type, durationMs)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_type_modifiedAt ON media (type, modifiedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_type_name ON media (type, name)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_partialHash ON media (partialHash)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_isFavorite ON media (isFavorite)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_inTrashAt ON media (inTrashAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_missingSince ON media (missingSince)")
                // playback_memory, bookmark, playlist, playlist_item, search_recent: CREATE TABLE statements are
                // copied EXACTLY from app/schemas/<version>.json that Room generates (exportSchema = true).
                // The legacy table vault_media_items (name per VaultMediaItem.kt) is NOT touched.
            }
        }

        fun build(context: Context, guard: DbGuard): VaultDatabase =
            Room.databaseBuilder(context, VaultDatabase::class.java, "vault.db")
                .addMigrations(MIGRATION_2_3)
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        db.execSQL("PRAGMA foreign_keys=ON")
                        DiagLog.i("db", "open v${db.version}")
                    }
                })
                .build()             // NEVER fallbackToDestructiveMigration()
    }
}
```
**Rule for the builder:** before generating the `CREATE TABLE` statements, **read the real class fields** and build the project once so `app/schemas/com.example.data.VaultDatabase/3.json` exists, then copy the generated SQL into the migration. A hand-typed schema that differs by one column crashes at startup (`Migration didn't properly handle`). Call `guard.backupBeforeMigration()` from `build()` when the stored `PRAGMA user_version` is lower than 3 (Part 04 §X-G).

### F4.4 `LibraryRepository` (thin facade used by ViewModels)

```kotlin
class LibraryRepository(private val db: VaultDatabase, private val settings: SettingsRepository) {
    private val dao get() = db.mediaDao()
    fun photoPaging(sourceId: Long, onlyFav: Boolean, sort: Int) =
        Pager(PagingConfig(pageSize = 120, enablePlaceholders = true, jumpThreshold = 400)) { dao.photos(sourceId, if (onlyFav) 1 else 0, sort) }.flow
    fun audioPaging(sourceId: Long, onlyFav: Boolean, sort: Int) =
        Pager(PagingConfig(pageSize = 80, enablePlaceholders = true, jumpThreshold = 300)) { dao.audio(sourceId, if (onlyFav) 1 else 0, sort) }.flow
    fun typeCounts() = dao.typeCounts()
    fun continueWatching() = dao.continueWatching(10)
    fun recentlyAdded() = dao.recentlyAdded(12)
    fun mosaic(t: MediaType) = dao.mosaic(t)
    suspend fun setFavorite(ids: List<Long>, fav: Boolean) = dao.setFavorite(ids, fav)
    suspend fun favoriteKeys(): List<String> = dao.allFavorites().map { "${it.sourceId}:${it.documentId}" }
    // playlistsForBackup(), bookmarksForBackup(), resumeForBackup(), mergeBackup(): Part 04 §X-F
}
```

### F4.5 One-time conversion of the old vault files (`LegacyMigrator`)

The first build imported files **into** `.vault_photos`, `.vault_videos`, `.vault_audio`, `.vault_notes` and stored them in `VaultMediaItem`. Those rows must not be lost.
```kotlin
class LegacyMigrator(private val context: Context, private val db: VaultDatabase, private val settings: SettingsRepository) {
    /** Reads the legacy rows (field names from the real VaultMediaItem.kt: fileName, vaultPath, size, durationMs, dateAdded, type). */
    suspend fun migrateOnce() = withContext(Dispatchers.IO) {
        if (settings.get(Prefs.legacyMigrated)) return@withContext
        val legacy = db.legacyDao().all()                                   // UNVERIFIED: write this DAO from the real entity
        if (legacy.isNotEmpty()) {
            val sourceId = db.sourceDao().insert(SourceEntity(label = "Imported (legacy)", treeUri = "file://" + context.filesDir.path, mode = SourceMode.COPIED))
            val rows = legacy.mapNotNull { m ->
                val f = File(m.vaultPath); if (!f.exists()) return@mapNotNull null
                MediaEntity(sourceId = sourceId, documentId = f.name, documentUri = Uri.fromFile(f).toString(), parentDocumentId = f.parent ?: "",
                    name = m.fileName, type = m.type.toNewType(), mime = guessMime(m.fileName), sizeBytes = f.length(), modifiedAt = f.lastModified(),
                    durationMs = m.durationMs, lastSeenScan = Long.MAX_VALUE / 2)         // never marked missing by SAF scans
            }
            db.mediaDao().upsertAll(rows)
            DiagLog.i("legacy", "converted ${rows.size} of ${legacy.size}")
        }
        settings.set(Prefs.legacyMigrated, true)                                // legacy table is kept (never dropped automatically)
    }
}
```
The `COPIED` source is excluded from SAF scans (`ScanCoordinator` skips `mode == COPIED`). Players open `file://` URIs of the app's own files with `FileProvider`-free `Uri.fromFile` because they are inside the app's private storage; if the old files were in **external** `.vault_*` folders, use their `DocumentFile` URIs instead.

---

## F5. Settings repository (typed, observable, no dead keys)

```kotlin
package com.example.settings

class Pref<T>(val name: String, val default: T,
              internal val read: (SharedPreferences, String, T) -> T,
              internal val write: (SharedPreferences.Editor, String, T) -> Unit)

fun boolPref(name: String, d: Boolean) = Pref(name, d, { sp, k, x -> sp.getBoolean(k, x) }, { e, k, v -> e.putBoolean(k, v) })
fun intPref(name: String, d: Int) = Pref(name, d, { sp, k, x -> sp.getInt(k, x) }, { e, k, v -> e.putInt(k, v) })
fun longPref(name: String, d: Long) = Pref(name, d, { sp, k, x -> sp.getLong(k, x) }, { e, k, v -> e.putLong(k, v) })
fun floatPref(name: String, d: Float) = Pref(name, d, { sp, k, x -> sp.getFloat(k, x) }, { e, k, v -> e.putFloat(k, v) })
fun stringPref(name: String, d: String) = Pref(name, d, { sp, k, x -> sp.getString(k, x) ?: x }, { e, k, v -> e.putString(k, v) })
inline fun <reified E : Enum<E>> enumPref(name: String, d: E) = Pref(name, d,
    { sp, k, x -> runCatching { enumValueOf<E>(sp.getString(k, x.name) ?: x.name) }.getOrDefault(x) }, { e, k, v -> e.putString(k, v.name) })

class SettingsRepository(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    fun <T> get(p: Pref<T>): T = p.read(sp, p.name, p.default)
    fun <T> set(p: Pref<T>, v: T) { sp.edit().also { p.write(it, p.name, v) }.apply() }
    fun reset(vararg ps: Pref<*>) { sp.edit().also { e -> ps.forEach { e.remove(it.name) } }.apply() }
    fun <T> flow(p: Pref<T>): Flow<T> = callbackFlow {
        val l = SharedPreferences.OnSharedPreferenceChangeListener { _, k -> if (k == p.name) trySend(get(p)) }
        sp.registerOnSharedPreferenceChangeListener(l); trySend(get(p))
        awaitClose { sp.unregisterOnSharedPreferenceChangeListener(l) }
    }.distinctUntilChanged()
    fun exportNonSensitive(): Map<String, String> = sp.all.filterKeys { !it.startsWith("security.") }.mapValues { it.value.toString() }
    fun importNonSensitive(m: Map<String, String>) { /* only keys that exist in Prefs.all and not security.*; parse by the pref's type */ }
    fun trashAutoPurgeDays() = get(Prefs.trashAutoPurgeDays)
}

enum class ResumeMode { ASK, ALWAYS, NEVER }            // also used by Part 02 §F
enum class DecoderMode { AUTO, HW, SW }
enum class HapticLevel { OFF, LIGHT, STRONG }
enum class ThumbMode { SHOW, BLUR, HIDE }

/** One place for every key. Each key lists its consumer; a key without a consumer is deleted (Settings audit, Part 01 §9). */
object Prefs {
    // security.*  (never exported)
    val autoLockMs = longPref("security.autoLockMs", 60_000)                         // consumer: AutoLockController
    val lockOnScreenOff = boolPref("security.lockOnScreenOff", true)                  // consumer: AutoLockController
    val secureWindow = boolPref("security.secureWindow", true)                        // consumer: MainActivity.applySecureFlag
    val biometric = boolPref("security.biometric", true)                              // consumer: PinScreenHost
    val intruderThreshold = intPref("security.intruderThreshold", 3)                  // consumer: AuthSession.onWrongPin
    val backTwiceToLock = boolPref("ui.backTwiceToLock", true)                        // consumer: AppRoot BackHandler
    val goStraightToVault = boolPref("cover.goStraightToVault", false)                // consumer: PostAuthPanel
    val coverTitleLongPress = boolPref("cover.titleLongPress", true)                  // consumer: SimCoverScreen
    // library
    val thumbMode = enumPref("library.thumbMode", ThumbMode.SHOW)                     // consumer: ThumbnailImage
    val videoBucket = stringPref("library.video.lengthBucket", "ALL")                 // consumer: LibraryViewModel
    val videoGroupByLength = boolPref("library.video.groupByLength", false)           // consumer: VideoListContent
    val videoSort = intPref("library.video.sort", 0)                                  // consumer: LibraryViewModel
    val photoSort = intPref("library.photo.sort", 0)
    val audioSort = intPref("library.audio.sort", 2)
    val photoColumnsStep = intPref("library.photo.columnsStep", 1)                    // consumer: PhotoGrid
    val trashAutoPurgeDays = intPref("trash.autoPurgeDays", 30)                       // consumer: TrashManager.purgeExpired
    val legacyMigrated = boolPref("internal.legacyMigrated", false)                   // consumer: LegacyMigrator
    // player
    val resume = enumPref("player.video.resume", ResumeMode.ASK)                      // consumer: VideoPlayerController.load
    val decoder = enumPref("player.video.decoder", DecoderMode.AUTO)                  // consumer: VideoPlayerController.renderersFactory
    val doubleTapSeekSec = intPref("player.video.doubleTapSeekSec", 10)               // consumer: VideoPlayerScreen.onDoubleTap
    val longPressSpeed = floatPref("player.video.longPressSpeed", 2f)                 // consumer: VideoPlayerScreen.onLongPressStart
    val headphoneGuard = boolPref("player.headphoneGuard", true)                      // consumer: HeadphoneGuard
    val pauseOnPhoneLock = boolPref("player.pauseOnPhoneLock", true)                  // consumer: PhoneLockGuard
    val useCutoutArea = boolPref("player.video.useCutoutArea", true)                  // consumer: playerSafe
    val autoPlayNext = boolPref("player.video.autoPlayNext", false)                   // consumer: VideoPlayerController
    val skipIntroSec = intPref("player.video.skipIntroSec", 0)                        // consumer: PlayerControls
    val subtitleSizeSp = intPref("player.subtitle.sizeSp", 18)                        // consumer: SubtitleOverlay
    val slideshowMs = longPref("photo.slideshowMs", 4000)                             // consumer: PhotoViewerScreen
    // appearance / privacy / perf
    val haptics = enumPref("appearance.haptics", HapticLevel.LIGHT)                   // consumer: Haptics.level
    val batterySaver = boolPref("appearance.batterySaver", false)                     // consumer: LocalBatterySaver, ThumbLimiter
    val reduceMotion = boolPref("ui.reduceMotion", false)                             // consumer: rememberReduceMotion
    val swipeActions = boolPref("ui.swipeActions", false)                             // consumer: VideoListRow
    val incognitoDefault = boolPref("privacy.incognito.default", false)               // consumer: AuthSession.unlock
    val panicTwoFinger = boolPref("privacy.panic.twoFingerTap", false)                // consumer: AppRoot
    val searchSaveRecent = boolPref("privacy.search.saveRecent", true)                // consumer: SearchViewModel
    val neutralNotifications = boolPref("privacy.neutralNotifications", true)         // consumer: PlaybackService
    val all: List<Pref<*>> get() = listOf(autoLockMs, lockOnScreenOff, secureWindow, biometric, intruderThreshold, backTwiceToLock, goStraightToVault,
        coverTitleLongPress, thumbMode, videoBucket, videoGroupByLength, videoSort, photoSort, audioSort, photoColumnsStep, trashAutoPurgeDays,
        resume, decoder, doubleTapSeekSec, longPressSpeed, headphoneGuard, pauseOnPhoneLock, useCutoutArea, autoPlayNext, skipIntroSec,
        subtitleSizeSp, slideshowMs, haptics, batterySaver, reduceMotion, swipeActions, incognitoDefault, panicTwoFinger, searchSaveRecent, neutralNotifications)
}

/** Synchronous view used by the player (read on the main thread; SharedPreferences is memory-cached). */
class PlayerSettings(private val s: SettingsRepository) {
    val resumeMode get() = s.get(Prefs.resume)
    val decoder get() = s.get(Prefs.decoder)
    val doubleTapSeekSec get() = s.get(Prefs.doubleTapSeekSec)
    val longPressSpeed get() = s.get(Prefs.longPressSpeed)
    val headphoneGuard get() = s.get(Prefs.headphoneGuard)
    val pauseOnPhoneLock get() = s.get(Prefs.pauseOnPhoneLock)
    val useCutoutArea get() = s.get(Prefs.useCutoutArea)
}
@Composable fun <T> SettingsRepository.collect(p: Pref<T>): State<T> = remember(p) { flow(p) }.collectAsStateWithLifecycle(initialValue = get(p))
```
A unit test `SettingsAuditTest` asserts that every pref in `Prefs.all` has a unique name and that no name starts with `security.` in `exportNonSensitive()`.

---

## F6. Security: PIN hashing, lockout, auth session, auto-lock, biometric

### F6.1 `PinHasher` (PBKDF2, with migration from the old SHA-256 record)

```kotlin
class PinHasher {
    private val rnd = SecureRandom()
    companion object { const val ITER = 210_000; const val LEN = 256 }

    /** Record format: v2$<iterations>$<saltBase64>$<hashBase64> */
    fun create(pin: CharArray): String {
        val salt = ByteArray(16).also { rnd.nextBytes(it) }
        return "v2$$ITER$${b64(salt)}$${b64(derive(pin, salt, ITER))}"
    }
    fun verify(pin: CharArray, record: String?): Boolean {
        if (record == null) return false
        val p = record.split("$")
        if (p.size != 4 || p[0] != "v2") return false
        val expected = Base64.decode(p[3], Base64.NO_WRAP)
        val actual = derive(pin, Base64.decode(p[2], Base64.NO_WRAP), p[1].toInt())
        return MessageDigest.isEqual(expected, actual)                    // constant time
    }
    /** Legacy record from the first build: SHA-256(salt + pin). Verified once, then replaced by create(). */
    fun verifyLegacy(pin: CharArray, saltB64: String, hashB64: String): Boolean {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(Base64.decode(saltB64, Base64.NO_WRAP)); md.update(String(pin).toByteArray(Charsets.UTF_8))
        return MessageDigest.isEqual(md.digest(), Base64.decode(hashB64, Base64.NO_WRAP))
    }
    private fun derive(pin: CharArray, salt: ByteArray, iter: Int): ByteArray {
        val spec = PBEKeySpec(pin, salt, iter, LEN)
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded } finally { spec.clearPassword() }
    }
    private fun b64(b: ByteArray) = Base64.encodeToString(b, Base64.NO_WRAP)
}
```
Run `verify` on `Dispatchers.Default` (it takes about 100–250 ms on purpose). Wipe the `CharArray` (`pin.fill('0')`) after use. Match the real legacy record layout from `PinSecurityManager.kt` before using `verifyLegacy` (`UNVERIFIED`).

### F6.2 `SecurePrefs` (stores only the hash record and counters)

```kotlin
class SecurePrefs(context: Context) {
    private val sp: SharedPreferences = run {
        val key = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        EncryptedSharedPreferences.create(context, "vault_secure", key,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV, EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
    }
    fun pinRecord(): String? = sp.getString("pin", null)
    fun setPinRecord(r: String) = sp.edit().putString("pin", r).apply()
    fun decoyRecord(): String? = sp.getString("decoy", null)
    fun setDecoyRecord(r: String?) = sp.edit().apply { if (r == null) remove("decoy") else putString("decoy", r) }.apply()
    fun pinLength(): Int = sp.getInt("pinLen", 4)
    fun setPinLength(n: Int) = sp.edit().putInt("pinLen", n).apply()
    fun failedAttempts(): Int = sp.getInt("fails", 0)
    fun setFailedAttempts(n: Int) = sp.edit().putInt("fails", n).apply()
    fun lockoutUntilElapsed(): Long = sp.getLong("lockUntil", 0)
    fun setLockoutUntilElapsed(t: Long) = sp.edit().putLong("lockUntil", t).apply()
    fun legacy(): Pair<String, String>? = sp.getString("legacySalt", null)?.let { s -> sp.getString("legacyHash", null)?.let { h -> s to h } }
    fun clearLegacy() = sp.edit().remove("legacySalt").remove("legacyHash").apply()
    fun hasPin() = pinRecord() != null || legacy() != null
}
```
`EncryptedSharedPreferences` is honest about what it is: **storage** protection for the hash, not encryption of media. If `EncryptedSharedPreferences` is deprecated in the pinned `security-crypto` version, keep it (do not swap libraries); a Keystore failure is caught and shown as "Couldn't open secure storage" (Part 04 error model), never a crash.

### F6.3 `LockoutPolicy`

```kotlin
object LockoutPolicy {
    /** Delay after N consecutive wrong PINs (ms). 1-4: none; 5: 30 s; 6: 1 min; 7: 5 min; 8: 15 min; 9+: 30 min. */
    fun delayAfter(fails: Int): Long = when {
        fails < 5 -> 0; fails == 5 -> 30_000; fails == 6 -> 60_000; fails == 7 -> 300_000; fails == 8 -> 900_000; else -> 1_800_000
    }
}
```
Lockout uses `SystemClock.elapsedRealtime()` (not wall clock), so changing the phone's clock does not bypass it. After a **reboot** `elapsedRealtime` resets: on start, if `lockoutUntilElapsed > elapsedRealtime + 1_800_000` treat the stored value as stale and apply the base 30 s delay once.

### F6.4 `AuthSession`

```kotlin
sealed interface AuthState { data object Locked : AuthState; data class Unlocked(val decoy: Boolean = false, val incognito: Boolean = false) : AuthState }
enum class LockReason { MANUAL, TIMEOUT, SCREEN_OFF, PANIC, FLIP, SHAKE, BACK_TWICE }

class AuthSession(private val settings: SettingsRepository, private val secure: SecurePrefs, private val hasher: PinHasher, private val messenger: TransientMessenger) {
    private val _state = MutableStateFlow<AuthState>(AuthState.Locked)
    val state = _state.asStateFlow()
    val onLocked = mutableListOf<(LockReason) -> Unit>()
    val isUnlocked get() = _state.value is AuthState.Unlocked
    var onIntruder: ((attempts: Int) -> Unit)? = null

    sealed interface PinResult { data object Ok : PinResult; data object Decoy : PinResult
        data class Wrong(val remainingBeforeLock: Int) : PinResult; data class Locked(val seconds: Int) : PinResult }

    suspend fun submitPin(pin: CharArray): PinResult = withContext(Dispatchers.Default) {
        val now = SystemClock.elapsedRealtime()
        val until = secure.lockoutUntilElapsed()
        if (until > now) return@withContext PinResult.Locked(((until - now) / 1000).toInt() + 1)

        // Always compute both checks to keep timing similar (Part 04 §X-K).
        val main = verifyMainOrLegacy(pin)
        val decoy = secure.decoyRecord()?.let { hasher.verify(pin, it) } ?: false
        pin.fill('0')
        when {
            main -> { secure.setFailedAttempts(0); secure.setLockoutUntilElapsed(0); unlock(decoy = false); PinResult.Ok }
            decoy -> { unlock(decoy = true); PinResult.Decoy }
            else -> {
                val fails = secure.failedAttempts() + 1; secure.setFailedAttempts(fails)
                val delay = LockoutPolicy.delayAfter(fails)
                if (delay > 0) secure.setLockoutUntilElapsed(SystemClock.elapsedRealtime() + delay)
                if (fails >= settings.get(Prefs.intruderThreshold)) onIntruder?.invoke(fails)
                if (delay > 0) PinResult.Locked((delay / 1000).toInt()) else PinResult.Wrong(5 - fails)
            }
        }
    }
    private fun verifyMainOrLegacy(pin: CharArray): Boolean {
        secure.pinRecord()?.let { return hasher.verify(pin, it) }
        val legacy = secure.legacy() ?: return false
        val ok = hasher.verifyLegacy(pin, legacy.first, legacy.second)
        if (ok) { secure.setPinRecord(hasher.create(pin)); secure.clearLegacy() }       // migrate on first success (R-03)
        return ok
    }
    fun unlockWithBiometric() { secure.setFailedAttempts(0); unlock(decoy = false) }
    private fun unlock(decoy: Boolean) { _state.value = AuthState.Unlocked(decoy = decoy, incognito = settings.get(Prefs.incognitoDefault)) }
    fun setIncognito(on: Boolean) { (_state.value as? AuthState.Unlocked)?.let { _state.value = it.copy(incognito = on) } }
    fun lock(reason: LockReason = LockReason.MANUAL) {
        if (_state.value is AuthState.Locked) return
        _state.value = AuthState.Locked
        onLocked.forEach { runCatching { it(reason) } }
        DiagLog.i("auth", "locked $reason")
    }
    suspend fun setPin(pin: CharArray) = withContext(Dispatchers.Default) { secure.setPinRecord(hasher.create(pin)); secure.setPinLength(pin.size); pin.fill('0') }
}
```
Boolean flags read by the rest of the app: `auth.state` → `Unlocked.decoy` (empty library, no import/export/settings), `Unlocked.incognito` (no resume points, no recents, no last-opened, Part 04 §2B.2 X-19).

### F6.5 `AutoLockController` (timeout, screen off, flip and shake — the last two off by default)

```kotlin
class AutoLockController(private val app: Application, private val auth: AuthSession, private val settings: SettingsRepository, private val isPlayingVideo: () -> Boolean) : DefaultLifecycleObserver {
    private var stoppedAt = 0L
    private val screenOff = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) {
        if (settings.get(Prefs.lockOnScreenOff)) auth.lock(LockReason.SCREEN_OFF) } }

    fun start() {
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        ContextCompat.registerReceiver(app, screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_EXPORTED)
    }
    override fun onStop(owner: LifecycleOwner) { stoppedAt = SystemClock.elapsedRealtime() }            // app left the foreground
    override fun onStart(owner: LifecycleOwner) {
        if (!auth.isUnlocked || stoppedAt == 0L) return
        val away = SystemClock.elapsedRealtime() - stoppedAt
        val limit = settings.get(Prefs.autoLockMs)                        // 0 = immediately, -1 = never
        if (limit >= 0 && away >= limit) auth.lock(LockReason.TIMEOUT)
        stoppedAt = 0L
    }
}
```
Rules: a video playing in **PiP** or audio playing in the background does not count as "away" for the timeout, but **screen off always locks** (v5 §33.3: music keeps playing, the UI is locked). Flip/shake locks live in `SensorLockController` (v5 §9.8) and are off by default; they must be unregistered in `onStop` to save battery.

### F6.6 `BiometricGate`

```kotlin
class BiometricGate(private val activity: FragmentActivity) {
    fun available(): Boolean = BiometricManager.from(activity).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    fun prompt(title: String = "Unlock", onSuccess: () -> Unit, onFail: (String) -> Unit) {
        val exec = ContextCompat.getMainExecutor(activity)
        val p = BiometricPrompt(activity, exec, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(r: BiometricPrompt.AuthenticationResult) = onSuccess()
            override fun onAuthenticationError(code: Int, msg: CharSequence) { if (code != BiometricPrompt.ERROR_USER_CANCELED && code != BiometricPrompt.ERROR_NEGATIVE_BUTTON) onFail(msg.toString()) }
        })
        p.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle(title).setNegativeButtonText("Use PIN")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG).build())
    }
}
```
The fingerprint opens the **same** `AuthSession.unlockWithBiometric()` and is available only when the setting is on **and** a PIN exists. The first unlock after install or reboot always requires the PIN (setting `security.biometricNeedsPinAfterBoot`, default on): check `SystemClock.elapsedRealtime() < 5 min` is not enough, so store a "pinVerifiedSinceBoot" boolean in memory (it resets when the process dies after reboot).

---

## F7. `MainActivity` and `AppRoot`

```kotlin
class MainActivity : FragmentActivity() {
    private lateinit var container: AppContainer
    private lateinit var autoLock: AutoLockController

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        container = (application as VaultApp).container
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        window.setBackgroundDrawable(ColorDrawable(Color.BLACK))
        if (Build.VERSION.SDK_INT >= 28) window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES }
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)
        Haptics.view = WeakReference(window.decorView)
        autoLock = AutoLockController(application, container.auth, container.settings) { false }.also { it.start() }

        lifecycleScope.launch {                                                  // FLAG_SECURE follows the setting live
            container.settings.flow(Prefs.secureWindow).collect { on ->
                if (on) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
        }
        lifecycleScope.launch { container.settings.flow(Prefs.haptics).collect { Haptics.level = it.toLevel() } }

        setContent {
            CompositionLocalProvider(LocalContainer provides container) {
                VaultTheme { AppRoot(activity = this@MainActivity) }
            }
        }
    }
    override fun onResume() { super.onResume(); if (SafeMode.active.not()) container.storageWatcher.refresh() }
    override fun onUserLeaveHint() { /* PiP entry is decided by the video screen (Part 03 §G10) */ }
}
```

```kotlin
@Composable
fun AppRoot(activity: MainActivity) {
    val c = LocalContainer.current
    val nav = rememberNavController()
    val auth by c.auth.state.collectAsStateWithLifecycle()
    val batterySaver by c.settings.collect(Prefs.batterySaver)
    val reduce = rememberReduceMotion(c.settings.collect(Prefs.reduceMotion).value)
    val storage by c.storageWatcher.state.collectAsStateWithLifecycle()
    val navigator = remember(nav) { AppNavigator(nav) }
    val backTwice by c.settings.collect(Prefs.backTwiceToLock)
    var lastBack by remember { mutableLongStateOf(0L) }

    // 1. Lock => black cover, empty back stack, no content in Recents.
    LaunchedEffect(auth) { if (auth is AuthState.Locked) navigator.resetToCover() }
    // 2. Background work only after the first frame and only when allowed.
    LaunchedEffect(Unit) {
        if (!SafeMode.active) { c.trash.purgeExpired(); LegacyMigrator(c.app, c.db, c.settings).migrateOnce() }
        c.storageWatcher.start()
    }
    // 3. Storage came back: one incremental scan.
    LaunchedEffect(storage) { if (storage == StorageState.OK && c.auth.isUnlocked && !SafeMode.active) c.scanCoordinator.scanAll(full = false) }

    CompositionLocalProvider(LocalBatterySaver provides batterySaver, LocalReduceMotion provides reduce) {
        Box(Modifier.fillMaxSize().background(VColor.Bg).twoFingerTapPanic(c.settings.get(Prefs.panicTwoFinger)) { PanicController.run(c, navigator) }) {
            VaultNavHost(nav, reduce) { appGraph(c, navigator, activity) }
            TransientHost(c.messenger)
            if (storage == StorageState.OFFLINE && auth is AuthState.Unlocked) StorageBanner(onRetry = { c.storageWatcher.refresh() })
        }
    }
    BackHandler(enabled = auth is AuthState.Unlocked && backTwice && navigator.isOnTab()) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastBack < 3500) c.auth.lock(LockReason.BACK_TWICE) else { lastBack = now; c.messenger.show("Press back again to lock") }
    }
}
```
`StorageBanner` is a `GlassPanel` row pinned under the status bar with the text "SD card not available" and a **Retry** text button (Part 04 §2B.3.5). `PanicController.run(c, navigator)` builds the controller from Part 04 §X-K.

---

## F8. Navigation: routes, navigator, graph

```kotlin
object Route {
    const val COVER = "cover"
    const val PIN = "pin/{then}"                      // then = vault | settings
    const val HOME = "home"; const val LIBRARY = "library"; const val FILES = "files"; const val SETTINGS = "settings"
    const val SETTINGS_GROUP = "settings/{group}"
    const val VIDEO = "video"; const val AUDIO = "audio"; const val PHOTO = "photo/{index}"
    const val TRASH = "trash"; const val MISSING = "missing"; const val DIAG = "diagnostics"; const val SOURCES = "sources"; const val SEARCH = "search"
    const val FOLDER = "folder/{sourceId}/{folderId}"; const val DUPLICATES = "duplicates"
    val TABS = setOf(HOME, LIBRARY, FILES, SETTINGS)
}

class AppNavigator(private val nav: NavHostController) {
    fun resetToCover() { nav.navigate(Route.COVER) { popUpTo(0) { inclusive = true }; launchSingleTop = true } }
    fun toPin(then: String = "vault") = nav.navigate("pin/$then")
    fun toHome() { nav.navigate(Route.HOME) { popUpTo(Route.COVER) { inclusive = true }; launchSingleTop = true } }
    fun tab(route: String) = nav.navigate(route) { popUpTo(Route.HOME) { saveState = true }; launchSingleTop = true; restoreState = true }
    fun video() = nav.navigate(Route.VIDEO)
    fun audio() = nav.navigate(Route.AUDIO)
    fun photo(index: Int) = nav.navigate("photo/$index")
    fun back() = nav.popBackStack()
    fun go(route: String) = nav.navigate(route)
    fun isOnTab(): Boolean = nav.currentBackStackEntry?.destination?.route in Route.TABS
    val current: String? get() = nav.currentBackStackEntry?.destination?.route
}
```
`saveState = true` / `restoreState = true` keeps each tab's own scroll and filters; `ScrollStore` keeps list positions across the player (Part 02 §D).

```kotlin
fun NavGraphBuilder.appGraph(c: AppContainer, nav: AppNavigator, activity: MainActivity) {
    composable(Route.COVER) { SimCoverScreen(onSimTapped = { nav.toPin("vault") }, onSecret = { nav.toPin("vault") }) }
    composable(Route.PIN, arguments = listOf(navArgument("then") { type = NavType.StringType }),
        enterTransition = { fadeIn(tween(300)) + slideInVertically(tween(300)) { 24 } }, exitTransition = { fadeOut(tween(300)) }) { PinScreenHost(c, activity, onUnlocked = { nav.toHome() }, onBack = { nav.resetToCover() }) }

    composable(Route.HOME) { TabScaffold(Route.HOME, nav, c) { HomeScreen(c, nav) } }
    composable(Route.LIBRARY) { TabScaffold(Route.LIBRARY, nav, c) { LibraryScreen(c, nav) } }       // LibraryViewModel lives on THIS entry (stays while the player is on top)
    composable(Route.FILES) { TabScaffold(Route.FILES, nav, c) { FilesScreen(c, nav) } }
    composable(Route.SETTINGS) { TabScaffold(Route.SETTINGS, nav, c) { SettingsHome(c, nav) } }
    composable(Route.SETTINGS_GROUP, arguments = listOf(navArgument("group") { type = NavType.StringType })) { SettingsGroupScreen(c, nav, it.arguments?.getString("group").orEmpty()) }

    composable(Route.VIDEO, enterTransition = { fadeIn(tween(240)) }, exitTransition = { fadeOut(tween(160)) }, popEnterTransition = { fadeIn(tween(160)) }) {
        val q = remember { c.playerQueue.get() }
        if (q == null) LaunchedEffect(Unit) { nav.back() } else VideoPlayerScreen(VideoArgs(q.items[q.startIndex], q.items, q.startIndex), c, onClose = { nav.back() })
    }
    composable(Route.AUDIO) { AudioHost(c, nav) }
    composable(Route.PHOTO, arguments = listOf(navArgument("index") { type = NavType.IntType })) { PhotoHost(c, nav, it.arguments?.getInt("index") ?: 0) }
    composable(Route.TRASH) { TrashScreen(c, nav) }
    composable(Route.MISSING) { MissingFilesScreen(c, nav) }
    composable(Route.DIAG) { DiagnosticsScreen(c, nav) }
    composable(Route.SOURCES) { SourcesScreen(c, nav) }
    composable(Route.SEARCH) { SearchScreen(c, nav) }
    composable(Route.DUPLICATES) { DuplicatesScreen(c, nav) }
    composable(Route.FOLDER, arguments = listOf(navArgument("sourceId") { type = NavType.LongType }, navArgument("folderId") { type = NavType.StringType })) {
        FolderScreen(c, nav, it.arguments!!.getLong("sourceId"), Uri.decode(it.arguments!!.getString("folderId").orEmpty())) }
}
```
`TabScaffold`, `HomeScreen`, `LibraryScreen`, `FilesScreen`, `SettingsHome`, `SettingsGroupScreen`, `TrashScreen`, `MissingFilesScreen`, `DiagnosticsScreen`, `SourcesScreen`, `SearchScreen`, `DuplicatesScreen`, `FolderScreen`, `AudioHost`, `PhotoHost` are written in **file 06 (screens)**. Folder ids contain `/` and `:` so they are `Uri.encode`d before navigating.

**The player is never the `startDestination`.** Opening a video does `container.playerQueue.set(list, index, key); scrollStore.markOpened(key, id); nav.video()`.

---

## F9. SIM Service cover, SIM glyph and post-auth panel

```kotlin
@Composable
fun SimGlyph(slot: Int, modifier: Modifier = Modifier.size(32.dp, 40.dp), tint: Color = Color.White) {
    // Own-drawn SIM card outline with a cut corner and a chip; not a copy of any operator or system icon.
    Canvas(modifier) {
        val w = size.width; val h = size.height; val cut = w * 0.32f; val stroke = Stroke(width = w * 0.075f, join = StrokeJoin.Round)
        val body = Path().apply { moveTo(w * 0.08f, h * 0.04f); lineTo(w * 0.92f - cut, h * 0.04f); lineTo(w * 0.92f, h * 0.04f + cut); lineTo(w * 0.92f, h * 0.96f); lineTo(w * 0.08f, h * 0.96f); close() }
        drawPath(body, tint, style = stroke)
        drawRoundRect(tint, topLeft = Offset(w * 0.28f, h * 0.40f), size = Size(w * 0.44f, h * 0.34f), cornerRadius = CornerRadius(w * 0.06f), style = Stroke(width = w * 0.06f))
        drawLine(tint, Offset(w * 0.28f, h * 0.57f), Offset(w * 0.72f, h * 0.57f), strokeWidth = w * 0.05f)
        drawLine(tint, Offset(w * 0.50f, h * 0.40f), Offset(w * 0.50f, h * 0.74f), strokeWidth = w * 0.05f)
    }
    // The slot number is drawn by the caller as a Text overlay (1 or 2) so it follows font scale.
}

@Composable
fun SimCoverScreen(onSimTapped: (slot: Int) -> Unit, onSecret: () -> Unit) {
    val c = LocalContainer.current
    val secretEnabled by c.settings.collect(Prefs.coverTitleLongPress)
    Column(Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing)) {     // pure black, no accent (v5 §8.1)
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(Icons.Rounded.ArrowBack, "Back", onClick = { /* back on the cover closes the app */ (LocalContext.current as? Activity)?.finish() }, tint = Color.White)
            Text("SIM Service", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp)
                .pointerInput(secretEnabled) { if (secretEnabled) detectTapGestures(onLongPress = { onSecret() }) })       // 2 s: set longPressTimeout via ViewConfiguration if needed
        }
        Spacer(Modifier.height(8.dp))
        SimRow(slot = 1, name = "Jazz", testTag = "sim_row_jazz") { onSimTapped(1) }
        SimRow(slot = 2, name = "Zong", testTag = "sim_row_zong") { onSimTapped(2) }
    }
}

@Composable
private fun SimRow(slot: Int, name: String, testTag: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).testTag(testTag).pressable(onClick).padding(horizontal = Dimens.EdgeMargin), verticalAlignment = Alignment.CenterVertically) {
        Box(contentAlignment = Alignment.Center) { SimGlyph(slot); Text("$slot", color = Color.White, fontSize = 11.sp, modifier = Modifier.offset(y = 3.dp)) }
        Spacer(Modifier.width(16.dp))
        Text(name, color = Color.White, fontSize = 18.sp, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFF8A8A8A))
    }
}
```
The row only starts authentication (PIN or fingerprint); it never shows a fake balance or fake menus.

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostAuthPanel(carrier: String, onOpenVault: () -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current; val c = LocalContainer.current
    val helpline = if (carrier == "Jazz") "111" else "310"
    val stk = remember { ctx.packageManager.getLaunchIntentForPackage("com.android.stk") }      // row appears only when the toolkit exists
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = VColor.Surface2, shape = RoundedCornerShape(topStart = Dimens.RadiusSheet, topEnd = Dimens.RadiusSheet)) {
        Column(Modifier.padding(horizontal = Dimens.EdgeMargin).padding(bottom = 24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PanelRow(Icons.Rounded.Call, "Call $carrier helpline") { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$helpline"))); onDismiss() }
            if (stk != null) PanelRow(Icons.Rounded.SimCard, "Open SIM Toolkit") { ctx.startActivity(stk); onDismiss() }
            Box(Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(Dimens.RadiusButton)).background(VColor.Accent).pressable(onOpenVault), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.LockOpen, null, tint = Color.White); Spacer(Modifier.width(8.dp)); Text("Open Vault", color = Color.White, style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}
@Composable private fun PanelRow(icon: ImageVector, label: String, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(Dimens.RadiusButton)).background(VColor.Surface3).pressable(onClick).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = VColor.TextPrimary); Spacer(Modifier.width(16.dp)); Text(label, color = VColor.TextPrimary, style = MaterialTheme.typography.bodyLarge) }
```
`Icons.Rounded.SimCard` may not exist in the pinned icon set (`UNVERIFIED API`): use `SimGlyph` instead. If **Go straight to Vault** is on, the sheet is skipped and `onOpenVault()` runs right after auth. Auth for the cover rows is the same `PinScreenHost` (PIN keypad from Part 04 §X-M plus the fingerprint key).

### F9.1 `PinScreenHost` (glue: keypad state + `AuthSession` + biometric)

```kotlin
@Composable
fun PinScreenHost(c: AppContainer, activity: FragmentActivity, onUnlocked: () -> Unit, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val length = remember { c.securePrefs.pinLength() }
    var entered by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var lockedFor by remember { mutableStateOf<Int?>(null) }
    val bio = remember { BiometricGate(activity) }
    val useBio = remember { c.settings.get(Prefs.biometric) && bio.available() && c.securePrefs.hasPin() }

    LaunchedEffect(lockedFor) { var s = lockedFor ?: return@LaunchedEffect; while (s > 0) { delay(1000); s--; lockedFor = if (s > 0) s else null } }
    LaunchedEffect(Unit) { if (useBio) bio.prompt(onSuccess = { c.auth.unlockWithBiometric(); onUnlocked() }, onFail = { c.messenger.show(it, isError = true) }) }
    BackHandler { onBack() }

    PinScreen(length = length, entered = entered.length, error = error, lockedSeconds = lockedFor, showFingerprint = useBio,
        onDigit = { d ->
            if (entered.length < length) {
                entered += d
                if (entered.length == length) {
                    val attempt = entered.toCharArray(); entered = ""
                    scope.launch {
                        when (val r = c.auth.submitPin(attempt)) {
                            AuthSession.PinResult.Ok, AuthSession.PinResult.Decoy -> onUnlocked()
                            is AuthSession.PinResult.Wrong -> { error = true; delay(400); error = false }
                            is AuthSession.PinResult.Locked -> { error = true; lockedFor = r.seconds; delay(400); error = false }
                        }
                    }
                }
            }
        },
        onBackspace = { entered = entered.dropLast(1) },
        onFingerprint = { bio.prompt(onSuccess = { c.auth.unlockWithBiometric(); onUnlocked() }, onFail = { c.messenger.show(it, isError = true) }) },
        onForgot = { c.messenger.show("PIN can't be recovered. Reinstall clears the vault index, not your files.") })
}
```
First launch (no PIN yet): `PinScreenHost` is replaced by the **PIN setup** flow (enter, confirm, optional fingerprint, then the first-run checklist). A PIN shorter than 4 or a PIN of one repeated digit or `1234` is rejected with an inline message.

---

## F10. Sources (`new`, `new2`), SAF permission, scan coordinator

```kotlin
class SourcesRepository(private val app: Application, private val dao: SourceDao, private val messenger: TransientMessenger) {
    /** Called with the tree Uri returned by ActivityResultContracts.OpenDocumentTree. */
    suspend fun add(tree: Uri, label: String): Outcome<Long> = withContext(Dispatchers.IO) {
        runOutcome({ AppError.Permission("Couldn't keep access to this folder. Choose it again.") }) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION        // write only if the user enables .nomedia or moves files
            app.contentResolver.takePersistableUriPermission(tree, flags)
            val doc = DocumentFile.fromTreeUri(app, tree) ?: error("not a tree")
            require(doc.exists() && doc.canRead()) { "unreadable" }
            dao.insert(SourceEntity(label = label.ifBlank { doc.name ?: "Folder" }, treeUri = tree.toString()))
        }
    }
    /** Re-validates persisted grants; returns sources whose permission was lost (shown as "Choose again"). */
    fun lostPermissions(sources: List<SourceEntity>): List<SourceEntity> {
        val granted = app.contentResolver.persistedUriPermissions.filter { it.isReadPermission }.map { it.uri.toString() }.toSet()
        return sources.filter { it.mode == SourceMode.INDEX_IN_PLACE && it.treeUri !in granted }
    }
}

@Composable
fun rememberFolderPicker(initial: Uri? = null, onPicked: (Uri) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { it?.let(onPicked) }
    return { launcher.launch(initial) }          // initial = the SD card root hint when known (DocumentsContract.buildRootUri is UNVERIFIED across OEMs)
}
```
Picker copy shown before the system dialog: **"Choose the folder 'new' on your SD card. The app reads it in place and does not move or delete your files."** On Android 11+ the system blocks choosing the root of a storage volume; the empty state explains: "Open the SD card, then choose the folder inside it."

```kotlin
sealed interface ScanState {
    data object Idle : ScanState
    data class Running(val files: Int, val folders: Int, val sourceLabel: String) : ScanState
    data class Done(val files: Int, val added: Int) : ScanState
    data class Failed(val reason: String) : ScanState
}

class ScanCoordinator(private val scope: CoroutineScope, private val sources: SourceDao, private val indexer: LibraryIndexer,
                      private val storage: StorageWatcher, private val messenger: TransientMessenger) {
    private val _state = MutableStateFlow<ScanState>(ScanState.Idle)
    val state = _state.asStateFlow()
    private var job: Job? = null

    fun scanAll(full: Boolean) {
        if (job?.isActive == true) return                                  // one scan at a time
        job = scope.launch(Dispatchers.IO) {
            var total = 0
            try {
                for (s in sources.enabled().filter { it.mode == SourceMode.INDEX_IN_PLACE }) {
                    if (storage.state.value == StorageState.OFFLINE) { _state.value = ScanState.Failed("SD card not available"); return@launch }
                    indexer.scanSource(s, full) { p -> total = p.files; _state.value = ScanState.Running(p.files, p.folders, s.label) }
                    sources.setScanned(s.id, System.currentTimeMillis())
                }
                _state.value = ScanState.Done(total, 0)
                messenger.show("Scan finished · $total files")
            } catch (e: CancellationException) { _state.value = ScanState.Idle; throw e
            } catch (e: Exception) { DiagLog.e("scan", "failed", e); _state.value = ScanState.Failed("Some folders could not be read") }
        }
    }
    fun cancel() { job?.cancel() }
}
```
`LibraryIndexer`, `SafScanner`, `MediaProbe` are in Part 04 §X-D (`MediaProbe` uses `MediaMetadataRetriever` with a 2 s timeout per file and max 2 concurrent). **Mark nothing missing when the scan could not read the tree** (guard in X-D). A scan starts automatically: after adding a source, on pull-to-refresh, when the SD card returns, and once at unlock if the last scan is older than 24 h (setting-free, silent, cancellable).

### F10.1 `.nomedia` (optional, explicit)

Offered as a **button in Sources**, never automatic: "Hide these folders from the gallery (adds a `.nomedia` file)". Use v5 Appendix C.4 for creation and **verification** (create → read back → show the result). If creation fails the popup says exactly why (read-only card, no write permission) and the library keeps working.

---

## F11. Opening items (list → player) — the only correct sequence

```kotlin
fun openVideo(c: AppContainer, nav: AppNavigator, listKey: String, items: List<VideoRow>, index: Int) {
    val row = items[index]
    c.scrollStore.markOpened(listKey, row.id)                                   // Part 02 §D: restore position + pulse
    c.playerQueue.set(items.map { it.toRef() }, index, listKey)
    nav.video()
}
fun openPhoto(c: AppContainer, nav: AppNavigator, listKey: String, id: Long, indexInAll: Int) {
    c.scrollStore.markOpened(listKey, id); nav.photo(indexInAll)
}
fun openAudio(c: AppContainer, nav: AppNavigator, items: List<MediaEntity>, index: Int, conn: AudioConnection) {
    c.playerQueue.set(items.map { it.toRef() }, index, "audio")
    conn.controller?.apply { setMediaItems(items.map { it.toMediaItem() }, index, 0); prepare(); play() }
    nav.audio()
}
fun MediaEntity.toMediaItem() = MediaItem.Builder().setMediaId(id.toString()).setUri(documentUri)
    .setMediaMetadata(MediaMetadata.Builder().setTitle(name.substringBeforeLast('.')).build()).build()
fun MediaEntity.toRef() = MediaRef(id, sourceId, documentId, documentUri, name, type, sizeBytes, modifiedAt, durationMs, width, height)
```
For the **video list**, the `items` passed in are the loaded snapshot of the current filter (`itemSnapshotList`), so Next/Previous follow the list order the user was looking at. In Incognito (`AuthState.Unlocked.incognito`) `touchOpened` and resume saving are skipped.

---

## F12. Foundation checklist (builder must tick before leaving R4)

| # | Check | Evidence |
|---|---|---|
| 1 | Manifest has no INTERNET and no READ_MEDIA/MANAGE_EXTERNAL_STORAGE | merged-manifest listing |
| 2 | `minSdk = 26`, applicationId unchanged | build file |
| 3 | Retrofit and Moshi absent | `grep -r "retrofit\|moshi" app/` returns nothing |
| 4 | DB version 3, schema JSON exported, migration test passes | `DbMigrationTest` |
| 5 | Legacy items still visible after migration | manual check |
| 6 | New PIN records are `v2$…`; old PIN still unlocks once and is upgraded | `PinHasherTest`, `AuthSessionTest` |
| 7 | Lockout survives app restart; clock changes do not bypass it | `LockoutPolicyTest` |
| 8 | Lock clears the back stack and `ScrollStore` | `AuthSessionTest` + device |
| 9 | `new` and `new2` can be added, scanned, rescanned; nothing is deleted or moved | device |
| 10 | Cover is drawn before any DB access | StrictMode log shows no disk read before first frame |
