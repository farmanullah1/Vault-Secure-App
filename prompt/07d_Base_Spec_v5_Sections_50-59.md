# Private Vault — PART 3d — BASE MASTER SPECIFICATION v5, sections 50–59 and Appendix A–B

> **What is in this file:** Project scaffold, manifest, navigation architecture, data layer contracts, UI state, control inventory (§55), pitfalls register (§56), test plan, CI, definition of done, icon source.
>
> **Reference map (this file belongs to a set of numbered files):** "Part 1" / "Spec v6" / "v6 §N" → **01**. "Part 2" / "Code Pack" (sections A–F) → **02**; (sections G–K) → **03**. "Part 2B" / "X-n" / "2B.n" → **04**. "Part 02", "Part 03", "Part 04", "file 05", "file 06" → the files with those numbers (05 = app foundation code, 06 = screens code). "Part 3" / "v5 §N" / "v5 Appendix" → **07a** (§0–30), **07b** (§31–41), **07c** (§42–49), **07d** (§50–59, Appendix A–B), **07e** (Appendix C–E). "Part 4" / "up_in_till_now" → **08**. Anything that says "attach these files" or "give this entire file" is obsolete: follow **00_START_HERE.md**.
> **Precedence when two files disagree:** 01 > 04 > 05/06 > 02/03 > 07a–e > 08.

---

## 50. Project Scaffold & Verified Baseline

### 50.1 Version baseline (taken from Google's release pages on 2026-10-22)

| Item | Version / value | Note |
|---|---|---|
| Android Gradle Plugin | **9.4.0** (stable; 9.5 is preview) | Requires **Gradle 9.6.0** and **JDK 17**; supports compile SDK up to 37 |
| Build tools | 36.0.0 | AGP default |
| `compileSdk` / `targetSdk` | **36 / 36** | Raise to 37 only after reviewing Android 17 behavior changes |
| `minSdk` | **26** | Android 8.0 (PiP needs 26; PBKDF2-SHA256 needs 26) |
| Compose | **UI 1.12.1** via the matching Compose BOM | Use the BOM that maps to UI 1.12.x |
| Media3 | **1.11.1** | `exoplayer`, `ui`, `session`, `common`, `datasource` |
| Room | **2.8.5** | KSP, schema export on |
| CameraX | **1.6.2** | `camera-core`, `camera-camera2`, `camera-lifecycle` |
| DataStore | **1.3.0** | preferences |
| WorkManager | **2.12.0** | |
| Navigation | **2.10.2** | Navigation Compose |
| Lifecycle | **2.11.0** | runtime-compose, viewmodel-compose, process |
| Activity | **1.13.0** | `activity-compose` |
| Core / Core-splashscreen | **1.19.1 / 1.2.0** | |
| DocumentFile | **1.1.0** | convenience only; scanning uses `ContentResolver` |
| Window | **1.5.1** | window size classes, fold posture |
| ExifInterface | **1.4.2** | |
| Biometric | **1.1.0** (stable) | Newer versions are alpha; do not use them |
| Fragment (needed by Biometric) | latest stable that matches Activity 1.13 | `MainActivity` must extend `FragmentActivity` |

**Not confirmed on that date (the builder must resolve and record them):** Kotlin and the matching Kotlin-Compose plugin, KSP (its version must match the Kotlin version), Coil 3, Material 3 (comes with the Compose BOM), and the Fragment version. **Rules:** choose the latest stable versions that are mutually compatible; the KSP version must start with the chosen Kotlin version; print a "Version resolution table" at the start of Phase 1 listing every choice and why; record it in `TECHNICAL_DECISIONS.md`; never leave a placeholder in the final catalog.
**Caveats:** (1) these were the latest stable versions on that date, not a guarantee of compatibility with each other; the first successful Gradle sync is the proof. (2) AGP 9 changed some defaults (for example how Kotlin is applied and stricter DSL); if a plugin block copied from older examples fails, follow the AGP migration notes instead of inventing syntax. (3) If the owner's Android Studio is too old for AGP 9.4, either update Android Studio or pin an older AGP that the IDE supports, and record that choice.

### 50.2 `gradle/libs.versions.toml` structure
```toml
[versions]
agp = "9.4.0"
kotlin = "RESOLVE"          # latest stable compatible with AGP and the Compose plugin
ksp = "RESOLVE"             # must start with the Kotlin version
composeBom = "RESOLVE"      # BOM that maps to Compose UI 1.12.x
media3 = "1.11.1"
room = "2.8.5"
camerax = "1.6.2"
datastore = "1.3.0"
work = "2.12.0"
navigation = "2.10.2"
lifecycle = "2.11.0"
activity = "1.13.0"
coreKtx = "1.19.1"
splash = "1.2.0"
documentfile = "1.1.0"
window = "1.5.1"
exif = "1.4.2"
biometric = "1.1.0"
fragment = "RESOLVE"
coil = "RESOLVE"            # Coil 3
junit = "4.13.2"
turbine = "RESOLVE"
coroutinesTest = "RESOLVE"

[libraries]
androidx-core-ktx = { module = "androidx.core:core-ktx", version.ref = "coreKtx" }
androidx-core-splashscreen = { module = "androidx.core:core-splashscreen", version.ref = "splash" }
androidx-activity-compose = { module = "androidx.activity:activity-compose", version.ref = "activity" }
androidx-fragment-ktx = { module = "androidx.fragment:fragment-ktx", version.ref = "fragment" }
androidx-lifecycle-runtime-compose = { module = "androidx.lifecycle:lifecycle-runtime-compose", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { module = "androidx.lifecycle:lifecycle-viewmodel-compose", version.ref = "lifecycle" }
androidx-lifecycle-process = { module = "androidx.lifecycle:lifecycle-process", version.ref = "lifecycle" }
androidx-navigation-compose = { module = "androidx.navigation:navigation-compose", version.ref = "navigation" }
compose-bom = { module = "androidx.compose:compose-bom", version.ref = "composeBom" }
compose-ui = { module = "androidx.compose.ui:ui" }
compose-ui-tooling-preview = { module = "androidx.compose.ui:ui-tooling-preview" }
compose-ui-tooling = { module = "androidx.compose.ui:ui-tooling" }
compose-material3 = { module = "androidx.compose.material3:material3" }
compose-material3-window-size = { module = "androidx.compose.material3:material3-window-size-class" }
compose-material-icons-extended = { module = "androidx.compose.material:material-icons-extended" }
androidx-window = { module = "androidx.window:window", version.ref = "window" }
media3-exoplayer = { module = "androidx.media3:media3-exoplayer", version.ref = "media3" }
media3-ui = { module = "androidx.media3:media3-ui", version.ref = "media3" }
media3-session = { module = "androidx.media3:media3-session", version.ref = "media3" }
media3-common = { module = "androidx.media3:media3-common", version.ref = "media3" }
room-runtime = { module = "androidx.room:room-runtime", version.ref = "room" }
room-ktx = { module = "androidx.room:room-ktx", version.ref = "room" }
room-compiler = { module = "androidx.room:room-compiler", version.ref = "room" }
room-paging = { module = "androidx.room:room-paging", version.ref = "room" }
room-testing = { module = "androidx.room:room-testing", version.ref = "room" }
datastore-preferences = { module = "androidx.datastore:datastore-preferences", version.ref = "datastore" }
work-runtime-ktx = { module = "androidx.work:work-runtime-ktx", version.ref = "work" }
biometric = { module = "androidx.biometric:biometric", version.ref = "biometric" }
documentfile = { module = "androidx.documentfile:documentfile", version.ref = "documentfile" }
exifinterface = { module = "androidx.exifinterface:exifinterface", version.ref = "exif" }
camerax-core = { module = "androidx.camera:camera-core", version.ref = "camerax" }
camerax-camera2 = { module = "androidx.camera:camera-camera2", version.ref = "camerax" }
camerax-lifecycle = { module = "androidx.camera:camera-lifecycle", version.ref = "camerax" }
coil-compose = { module = "io.coil-kt.coil3:coil-compose", version.ref = "coil" }
junit = { module = "junit:junit", version.ref = "junit" }
turbine = { module = "app.cash.turbine:turbine", version.ref = "turbine" }
coroutines-test = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-test", version.ref = "coroutinesTest" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
```
- Add `org.jetbrains.kotlin.android` **only if** the chosen AGP still requires it.
- Add paging (`androidx.paging:paging-compose` and `paging-runtime`) with a version resolved the same way, for the large library lists.
- Video seek-bar previews, thumbnails and Coil share one image-loading setup (Section 43); Coil is used for images, while video and SAF thumbnails go through the custom fetcher of Appendix C.5.

### 50.3 Gradle setup (single module `:app`)
`settings.gradle.kts`: `pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }`, `dependencyResolutionManagement { repositories { google(); mavenCentral() } }`, `rootProject.name = "SimService"`, `include(":app")`.

`app/build.gradle.kts` essentials:
```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example.simservice"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.example.simservice"   // owner may change once, before first release
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    flavorDimensions += "network"
    productFlavors {
        create("privacy") { dimension = "network"; buildConfigField("boolean", "CONNECTED", "false") }
        create("connected") { dimension = "network"; buildConfigField("boolean", "CONNECTED", "true") }
    }
    buildFeatures { compose = true; buildConfig = true }
    buildTypes {
        debug { isMinifyEnabled = false }
        release { isMinifyEnabled = true; isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro") }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    lint { abortOnError = true; warningsAsErrors = false }
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }
```
Also set the Kotlin JVM target to 17 the way the chosen Kotlin/AGP version expects, and add the dependencies from the catalog. **`privacy` is the default variant** (select `privacyDebug` in Android Studio's Build Variants). The `connected` flavor adds `app/src/connected/AndroidManifest.xml` (Section 47, 51.6).

### 50.4 Decisions fixed for reliability
- **Dependency injection: manual.** An `AppContainer` created in `App.onCreate()` holds singletons (database, repositories, `AuthSession`, `SettingsRepository`, `PlaybackQueueHolder`, thumbnail loader). ViewModels receive dependencies through a `ViewModelProvider.Factory` that reads the container. **No Hilt, no Koin** (fewer moving parts for the builder).
- **Single activity** (`MainActivity : FragmentActivity`) with Compose. **Biometric needs a `FragmentActivity`, not a plain `ComponentActivity`.**
- **Coroutines + Flow.** UI collects with `collectAsStateWithLifecycle()`. No `GlobalScope`.
- **Language:** Kotlin only. **UI:** Compose only (no XML layouts; XML is used only for manifest, themes, backup rules, icons and strings).

### 50.5 Project File Manifest (tick each file off; "Phase" = Section 41.1)
Paths are relative to `app/src/main/java/com/example/simservice/` unless they start with `res/`, `xml/` or a repo-level path.

| Area | File | Purpose | Phase |
|---|---|---|---|
| Root | `App.kt` | `Application`; builds `AppContainer`; registers lifecycle observers | 1 |
| Root | `AppContainer.kt` | Manual DI container | 1 |
| Root | `MainActivity.kt` | `FragmentActivity`; window flags; `setContent`; PiP/Kids Lock hooks | 1 |
| core | `core/Result.kt`, `core/Dispatchers.kt` | Result type, injectable dispatchers | 1 |
| core | `core/Formatters.kt` | Size, duration, date formatting | 1 |
| core | `core/SafeLog.kt` | Local-only logger that never prints names, paths, PINs | 1 |
| core | `core/ErrorCategory.kt` | Sanitized error enum (Section 38) | 1 |
| ui/theme | `ui/theme/Color.kt`, `Type.kt`, `Shape.kt`, `Dimens.kt`, `Motion.kt`, `Theme.kt` | Design tokens (Sections 7, 34) | 1 |
| ui/components | `ui/components/AppButton.kt`, `AppTextField.kt`, `AppChip.kt`, `AppCard.kt`, `AppTopBar.kt`, `AppBottomBar.kt`, `Skeleton.kt`, `EmptyState.kt`, `ErrorState.kt`, `ConfirmDialog.kt`, `ReauthSheet.kt`, `PermissionRow.kt`, `ProgressRow.kt`, `ThumbnailImage.kt`, `Snackbars.kt` | Shared components (45.4) | 1 |
| nav | `nav/Routes.kt`, `nav/AppNavHost.kt`, `nav/AuthGate.kt`, `nav/BackPolicy.kt` | Navigation (Section 52) | 1–2 |
| data/db | `data/db/AppDatabase.kt`, `entities/*.kt`, `dao/*.kt`, `Converters.kt`, `Migrations.kt` | Room (Section 53) | 2–4 |
| data/settings | `data/settings/SettingsKeys.kt`, `SettingsRepository.kt`, `SettingsModels.kt` | Registry (53.4) | 2 |
| data/security | `data/security/PinHasher.kt`, `CredentialStore.kt`, `LockoutPolicy.kt`, `LockoutStore.kt`, `AuthSession.kt`, `AutoLockManager.kt`, `BiometricGate.kt`, `ScreenPrivacy.kt` | Security (Section 9, C.1–C.3) | 2 |
| data/storage | `data/storage/SafAccess.kt`, `SourceRepository.kt`, `Scanner.kt`, `NoMediaManager.kt`, `StorageDiagnostics.kt` | SAF and sources (Sections 11, 44) | 4 |
| data/storage | `data/storage/FileOperations.kt`, `CopyVerifyEngine.kt`, `OperationJournal.kt`, `TrashManager.kt`, `ExportShare.kt` | File operations (Section 14) | 4, 7 |
| data/media | `data/media/MediaRepository.kt`, `MetadataExtractor.kt`, `PlaybackMemoryRepository.kt`, `QueueHolder.kt` | Library data | 5 |
| data/thumbs | `data/thumbs/ThumbnailRepository.kt`, `ThumbnailGenerator.kt`, `ThumbnailFetcher.kt`, `ThumbnailCache.kt` | Thumbnails (Section 43) | 5 |
| data/intruder | `data/intruder/IntruderRepository.kt`, `IntruderCapture.kt` | Intruder photo (Section 32) | 8 |
| service | `service/PlaybackService.kt`, `service/ImportWorker.kt`, `service/ScanWorker.kt`, `service/ThumbnailWorker.kt`, `service/Notifications.kt` | Background work | 6–7 |
| player | `player/PlayerFactory.kt`, `HeadphoneGuard.kt`, `PhoneLockGuard.kt`, `LoopController.kt`, `SleepTimer.kt`, `AudioEffects.kt`, `PipHelper.kt`, `KidsLock.kt`, `WindowControls.kt` | Player engine helpers (Appendix C) | 6 |
| player/ui | `player/ui/VideoPlayerScreen.kt`, `GestureLayer.kt`, `SwipeClassifier.kt`, `GestureConfig.kt`, `PlayerOverlay.kt`, `PlayerHud.kt`, `SeekBar.kt`, `QuickRail.kt`, `SubtitleSheet.kt`, `AudioTrackSheet.kt`, `LoopSheet.kt`, `MoreMenu.kt`, `FileInfoSheet.kt`, `EndCard.kt` | Video player UI (Section 42) | 6, 8 |
| player/ui | `player/ui/AudioPlayerScreen.kt`, `MiniPlayer.kt`, `QueueSheet.kt` | Audio UI | 6 |
| ui/cover | `ui/cover/CoverScreen.kt`, `CoverViewModel.kt`, `PostAuthPanel.kt`, `CarrierActions.kt` | Section 8.1, 10 | 3 |
| ui/auth | `ui/auth/PinScreen.kt`, `PinViewModel.kt`, `Keypad.kt` | Section 9, 10.5 | 2 |
| ui/onboarding | `ui/onboarding/OnboardingScreen.kt`, `OnboardingViewModel.kt`, `PermissionChecklist.kt` | Section 9.8, 44 | 2, 4 |
| ui/home | `ui/home/HomeScreen.kt`, `HomeViewModel.kt`, `IntruderAlertSheet.kt` | Section 8.3 | 5 |
| ui/library | `ui/library/LibraryScreen.kt`, `LibraryViewModel.kt`, `MediaGrid.kt`, `MediaList.kt`, `SelectionBar.kt`, `SearchScreen.kt`, `FilterSheet.kt` | Section 8.4, 13 | 5 |
| ui/viewer | `ui/viewer/PhotoViewerScreen.kt`, `PhotoViewerViewModel.kt`, `ZoomableImage.kt` | Section 12.1 | 6 |
| ui/files | `ui/files/FilesScreen.kt`, `FilesViewModel.kt`, `TrashScreen.kt`, `SourcesScreen.kt`, `ActivityCenter.kt`, `PropertiesSheet.kt`, `AlbumsScreen.kt` | Sections 14, 44 | 5, 7 |
| ui/settings | `ui/settings/SettingsScreen.kt`, `SettingsViewModel.kt`, `pages/*.kt` (one per page, 45.6), `PermissionsPage.kt`, `ResetFlow.kt`, `AboutPrivacyPage.kt`, `LicensesPage.kt` | Sections 16, 36 | 2–8 |
| ui/storage | `ui/storage/StorageDashboard.kt`, `GalleryChecklist.kt` | Sections 15, 46 | 7 |
| res | `res/values/strings.xml` (+ `values-ur/strings.xml`), `themes.xml`, `colors.xml`, `res/xml/data_extraction_rules.xml`, `backup_rules.xml`, `res/mipmap-*` + adaptive icon, `res/drawable/*` (SIM glyph, icons), `res/font/*` | Resources (Section 51, Appendix D) | 1 |
| config | `app/src/main/AndroidManifest.xml`, `app/src/connected/AndroidManifest.xml`, `app/proguard-rules.pro`, `gradle/libs.versions.toml`, `build.gradle.kts`, `settings.gradle.kts` | Build config | 1 |
| docs | `README.md`, `brain.md`, `TEST_PLAN.md`, `REQUIREMENTS_TRACEABILITY.md`, `TECHNICAL_DECISIONS.md`, `SECURITY_AND_PRIVACY.md`, `CHANGELOG.md` | Section 40 | all |
| tests | `src/test/...` and `src/androidTest/...` per Section 57 | Tests | all |
| CI | `.github/workflows/android.yml` | Section 58 | 11 |

---

## 51. Manifest, Resources & Platform Configuration

### 51.1 `AndroidManifest.xml` skeleton (default `privacy` flavor)
```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <!-- Permissions: ONLY these in the privacy flavor. NO INTERNET. -->
    <uses-permission android:name="android.permission.USE_BIOMETRIC" />
    <uses-permission android:name="android.permission.CAMERA" />                 <!-- intruder photo; requested only when the feature is enabled -->
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />     <!-- Android 13+, requested in context -->
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />   <!-- long imports/exports -->
    <!-- NOT requested: READ/WRITE_EXTERNAL_STORAGE, MANAGE_EXTERNAL_STORAGE, READ_MEDIA_*, INTERNET, BLUETOOTH_CONNECT, RECORD_AUDIO, location, contacts. -->

    <uses-feature android:name="android.hardware.camera" android:required="false" />
    <uses-feature android:name="android.hardware.camera.front" android:required="false" />
    <uses-feature android:name="android.hardware.fingerprint" android:required="false" />

    <application
        android:name=".App"
        android:label="@string/app_name"
        android:icon="@mipmap/ic_launcher"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:theme="@style/Theme.App.Starting"
        android:allowBackup="false"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:fullBackupContent="@xml/backup_rules"
        android:supportsRtl="true"
        android:enableOnBackInvokedCallback="true"
        android:largeHeap="false">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:launchMode="singleTask"
            android:windowSoftInputMode="adjustResize"
            android:configChanges="orientation|screenSize|smallestScreenSize|screenLayout|keyboardHidden|uiMode|density"
            android:supportsPictureInPicture="true"
            android:resizeableActivity="true"
            android:taskAffinity="">
            <!-- No intent filter here: the launcher entry is the alias below. -->
        </activity>

        <activity-alias
            android:name=".LauncherAlias"
            android:targetActivity=".MainActivity"
            android:exported="true"
            android:label="@string/app_name"
            android:icon="@mipmap/ic_launcher"
            android:roundIcon="@mipmap/ic_launcher_round">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity-alias>

        <service
            android:name=".service.PlaybackService"
            android:exported="true"
            android:foregroundServiceType="mediaPlayback">
            <intent-filter>
                <action android:name="androidx.media3.session.MediaSessionService" />
            </intent-filter>
        </service>

        <!-- WorkManager foreground-service type for long file jobs (Android 14+). -->
        <service
            android:name="androidx.work.impl.foreground.SystemForegroundService"
            android:foregroundServiceType="dataSync"
            tools:node="merge" />

        <provider
            android:name="androidx.core.content.FileProvider"
            android:authorities="${applicationId}.fileprovider"
            android:exported="false"
            android:grantUriPermissions="true">
            <meta-data android:name="android.support.FILE_PROVIDER_PATHS" android:resource="@xml/file_paths" />
        </provider>
    </application>
</manifest>
```
Notes (the builder must follow them):
1. Add `xmlns:tools="http://schemas.android.com/tools"` on the root.
2. **Why an activity alias:** the launcher entry points at an alias so a future "disguise" feature (changing the visible label/icon) can enable/disable aliases without moving the real activity. Only one alias is enabled in this release. The activity itself has **no** launcher intent filter.
3. **`allowBackup="false"` and extraction rules:** nothing from the app (database, DataStore, credential keys, thumbnails, intruder photos) is backed up or transferred to another device (51.2). A restored phone starts with the first-run setup.
4. **Media3 service:** `PlaybackService` extends `MediaSessionService`; export is required for system media controls; **the service must not expose private file names in notification titles** (Section 31.2, C.14). The video player's session uses a neutral label.
5. **Foreground service rules (Android 14/15):** each foreground service needs a declared type and the matching permission; `mediaPlayback` services can only be started from the foreground or via a MediaSession-controlled path; `dataSync` jobs have a time limit, so long imports must be **resumable** (journal, 14.6) and must handle `onTimeout`.
6. **PiP and configuration changes:** the activity handles configuration changes itself so playback does not restart on rotation; `supportsPictureInPicture` is set but PiP is requested only when the PiP setting is on (default off, Section 42.5).
7. **Queries:** none needed. External player hand-off uses `Intent.ACTION_VIEW` with a chooser and does not require `<queries>`.
8. **No exported components other than the activity, alias and Media3 service.**
9. **Release hardening:** `android:debuggable` must be false in release (default), no `usesCleartextTraffic`.

### 51.2 Backup and data-extraction rules
`res/xml/data_extraction_rules.xml`:
```xml
<data-extraction-rules>
    <cloud-backup><exclude domain="root" /><exclude domain="file" /><exclude domain="database" /><exclude domain="sharedpref" /><exclude domain="external" /></cloud-backup>
    <device-transfer><exclude domain="root" /><exclude domain="file" /><exclude domain="database" /><exclude domain="sharedpref" /><exclude domain="external" /></device-transfer>
</data-extraction-rules>
```
`res/xml/backup_rules.xml` (Android 11 and lower): `<full-backup-content><exclude domain="root" /><exclude domain="file" /><exclude domain="database" /><exclude domain="sharedpref" /></full-backup-content>`.
`res/xml/file_paths.xml`: `<paths><cache-path name="shared" path="shared/" /></paths>` (exports and shares are copied to `cacheDir/shared/` and cleaned on lock and on a schedule).

### 51.3 Themes, splash and window
- `Theme.App.Starting` (parent `Theme.SplashScreen`): `windowSplashScreenBackground = #000000`, `windowSplashScreenAnimatedIcon` = the SIM glyph (**no app name text**), `postSplashScreenTheme = Theme.App`. `installSplashScreen()` runs before `super.onCreate()`.
- `Theme.App`: no action bar, black window background (`#000000`) so there is never a white flash, status/navigation bars are transparent (edge-to-edge via `enableEdgeToEdge()`).
- Dynamic color is **off** for the cover and PIN screens (they must look exactly as in Section 8.1); inside the vault Material 3 dark theme with the app's tokens (Section 7).
- **`FLAG_SECURE`** is applied in `MainActivity.onCreate` from the stored setting, updated live when the setting changes (C.2). The splash and the cover are always secure.
- Adaptive icon: `mipmap-anydpi-v26/ic_launcher.xml` with `ic_launcher_background` (light-gray squircle tone), `ic_launcher_foreground` (vector SIM) and monochrome layer for themed icons; export sizes from Appendix A.

### 51.4 Notification channels (created in `App.onCreate`, API 26+)

| Channel id | Name (user-visible, neutral) | Importance | Used for |
|---|---|---|---|
| `playback` | "Playback" | Low | Media3 media notification |
| `transfer` | "File activity" | Low | Imports/exports/moves/scans |
| `alerts` | "Security alerts" | High | Intruder alert (only if the user enabled lock-screen alerts); text is neutral, e.g. "SIM Service: new alert" |

Rules: notification titles/texts never contain file names, folder names or the word "vault"; visibility on the lock screen is `VISIBILITY_PRIVATE` (or `SECRET`) with a neutral public version.

### 51.5 ProGuard / R8 rules (`proguard-rules.pro`)
- Keep Room-generated classes (KSP handles most; add `-keep class * extends androidx.room.RoomDatabase`), keep `@Serializable`/enum names only if reflection is used, keep Media3 `PlaybackService` (manifest-referenced, automatic), keep CameraX use-cases (library consumer rules apply).
- Do **not** add `-dontwarn` blindly; add a rule only when R8 reports a specific missing class.
- Release builds must be smoke-tested (open cover → PIN → play one video) because R8 breakages show only in release.

### 51.6 `connected` flavor overlay (only if the owner wants it, Section 47)
`app/src/connected/AndroidManifest.xml` adds `INTERNET` and `ACCESS_NETWORK_STATE`, and `res/xml/network_security_config.xml` that **disallows cleartext** (`cleartextTrafficPermitted="false"`). It must not change any code path of the `privacy` flavor. The CI permission check (58.2) asserts that `privacyRelease` contains no INTERNET permission.

---

## 52. Navigation Architecture

### 52.1 Route table (Navigation Compose, type-safe routes with `@Serializable` objects or string routes; pick one and keep it consistent)

| Route | Screen | Gate | Back behavior |
|---|---|---|---|
| `cover` | Black SIM Service cover (start destination) | none | Exit app (moves task to back); never goes "up" |
| `pin?target={carrier}` | PIN/biometric entry | none | Back returns to `cover` |
| `post_auth` | Post-auth panel (carrier action panel) | **auth** | Back returns to `cover` and **locks** |
| `onboarding` | First-run setup + permission checklist | **auth** (after PIN creation) | Back asks to exit setup (does not skip) |
| `home` | Vault home | **auth** | Back returns to `post_auth` (or exits to cover if auth lost) |
| `library/{type}` | Photos / Videos / Audio library | **auth** | Back → `home` |
| `folder/{sourceId}/{pathHash}` | Folder browse | **auth** | Back → parent folder / `library` |
| `search` | Search | **auth** | Back → previous |
| `viewer/photo/{contextId}/{index}` | Photo viewer | **auth** | Back → previous; exits full-screen first if in immersive |
| `player/video/{contextId}/{index}` | Video player | **auth** | Back order: close sheet → unlock touch lock (ignored if locked) → exit full-screen → PiP if enabled → pop |
| `player/audio/{contextId}/{index}` | Audio player (full) | **auth** | Back → previous (mini-player remains) |
| `files` | File manager | **auth** | Back → `home` |
| `sources` | Source folders (`new`, `new2`, others) | **auth** | Back → previous |
| `trash` | Trash | **auth** | Back → `files` |
| `activity` | Activity Center (operations journal) | **auth** | Back → previous |
| `storage` | Storage dashboard / gallery-leak checklist | **auth** | Back → previous |
| `intruders` | Intruder log | **auth + re-auth** | Back → previous |
| `settings` | Settings home | **auth** | Back → `home` |
| `settings/{page}` | One page per group (45.6) | **auth** | Back → `settings` |
| `settings/licenses` | Open-source licences | **auth** | Back → `settings/about` |
| `reset` | Reset / Forgot PIN flow (37.4) | none (explains data impact) | Back → `pin` |

### 52.2 Auth gate (a single mechanism)
- `AuthSession` exposes `StateFlow<AuthState>` (`Locked`, `Unlocked(untilElapsed: Long?)`). `AppNavHost` observes it. **When the state becomes `Locked` while a gated route is on the stack, the entire back stack is cleared to `cover`** with `popUpTo(0)`, so Back can never reveal a private screen after a lock.
- A gated screen's **ViewModel must not load private data while `Locked`**; it observes the session and clears in-memory lists and thumbnails on lock (C.3).
- Deep links: **none**. No route is reachable from outside the app. Intents from other apps (share target, Section 31) go to a neutral import screen that requires auth first.
- Process death: the app returns to `cover` (state is not restored); the player's position is restored through `PlaybackMemory` only after auth.
- Predictive back: use `BackHandler`/`PredictiveBackHandler` only where listed in the table; do not intercept Back anywhere else; the cover screen's Back behavior is the system default (finish).

### 52.3 Queue contexts (what "next" means)
- `PlaybackQueueHolder` (in `AppContainer`, in memory only) stores a `QueueContext(id, type, items: List<MediaId>, source: Folder|Album|Search|AllOfType, sort, startIndex)` keyed by a random `contextId` that routes carry. It is cleared on lock.
- Next/Previous move within `items`; "Play next in folder" is the default context when opening an item from a folder grid; opening from search uses the search results; opening from Recents uses the recents list.
- If an item in the queue is missing at play time, **skip it, show a snackbar "Skipped unavailable file", and continue**; if the queue becomes empty, close the player with a clear message.
- The audio player's queue is editable (reorder, remove, add) and persisted only as in-memory state; saved playlists are separate (Room).

### 52.4 Transitions and window behavior
- Screen transitions: shared-axis fade/slide, 200–300 ms, respecting "Reduce motion". Player enter/exit: fade. No transition may show content before auth completes.
- The bottom bar (45.3) is shown on `home`, `library`, `files`, `settings` only; it is hidden inside viewers, players and onboarding. Window-size classes decide bottom bar vs navigation rail (Section 34).

---

## 53. Data Layer Contracts

### 53.1 Room database `AppDatabase` (version 1, `exportSchema = true`, schema folder in the repo)
Entities and indexes (all ids are `Long` auto-generated unless noted; timestamps are epoch millis UTC):

| Entity (table) | Columns | Indexes / constraints |
|---|---|---|
| `SourceEntity` (`sources`) | `id`, `treeUri` (String), `displayName`, `kind` (`NEW`, `NEW2`, `CUSTOM`), `enabled` (Boolean), `permissionOk` (Boolean), `lastScanAt` (Long?), `lastScanStatus` | unique `treeUri` |
| `MediaEntity` (`media`) | `id`, `sourceId` (FK→sources, cascade), `documentUri` (String), `relativePath`, `name`, `mimeType`, `type` (`PHOTO`,`VIDEO`,`AUDIO`), `sizeBytes`, `modifiedAt`, `durationMs` (Long?), `width`, `height`, `rotation`, `orientation`, `takenAt` (Long?), `fingerprint` (String: size + modified + name hash), `thumbState` (`NONE`,`PENDING`,`READY`,`FAILED`,`HIDDEN`), `missing` (Boolean), `favorite` (Boolean), `inTrash` (Boolean), `trashedAt` (Long?), `albumId` (Long?), `lastPlayedAt` (Long?), `playCount` (Int), `titleTag`, `artistTag`, `albumTag` | unique (`sourceId`,`relativePath`); indexes on (`type`,`modifiedAt`), (`type`,`name`), (`inTrash`), (`favorite`) |
| `AlbumEntity` (`albums`) | `id`, `name`, `coverMediaId` (Long?), `createdAt`, `locked` (Boolean) | unique `name` |
| `PlaylistEntity` / `PlaylistItemEntity` | playlist: `id`, `name`, `createdAt`; item: `playlistId`, `mediaId`, `position` | composite PK (`playlistId`,`position`) |
| `PlaybackMemoryEntity` (`playback_memory`) | `mediaId` (PK), `positionMs`, `durationMs`, `finished` (Boolean), `audioTrackId`, `subtitleTrackId`, `subtitleOffsetMs`, `audioDelayMs`, `speed` (Float), `aspectMode`, `loopMode`, `updatedAt` | |
| `BookmarkEntity` (`bookmarks`) | `id`, `mediaId`, `positionMs`, `label`, `createdAt` | index on `mediaId` |
| `OperationEntity` (`operations`) | `id`, `type` (`IMPORT`,`MOVE`,`COPY`,`DELETE`,`RESTORE`,`EXPORT`,`SCAN`,`THUMBS`,`HASH`), `state` (`QUEUED`,`RUNNING`,`PAUSED`,`SUCCESS`,`PARTIAL`,`FAILED`,`CANCELLED`,`NEEDS_REVIEW`), `totalItems`, `doneItems`, `bytesTotal`, `bytesDone`, `errorCategory`, `startedAt`, `finishedAt` | index on `state` |
| `OperationItemEntity` (`operation_items`) | `id`, `operationId` (FK, cascade), `sourceUri`, `targetUri`, `step` (`PLANNED`,`COPIED`,`VERIFIED`,`SOURCE_DELETED`,`DONE`,`FAILED`), `bytes`, `errorCategory` | index on (`operationId`,`step`) |
| `IntruderEntity` (`intruders`) | `id`, `capturedAt`, `fileName` (in app-private storage), `reason` (`WRONG_PIN`,`LOCKOUT`,`BIOMETRIC_FAIL`), `attemptNumber`, `seen` (Boolean) | index on `seen` |
| `SearchHistoryEntity` | `term`, `usedAt` | PK `term`; capped at 20; cleared on lock when "clear on lock" setting is on |

- DAOs expose `Flow` for observed lists and `suspend` for writes; list screens use **Paging 3** (`PagingSource` from Room) with `pageSize = 60`.
- **Migrations:** version 1 has none. Every future schema change adds a `Migration` and a migration test (`MigrationTestHelper`). `fallbackToDestructiveMigration()` is **forbidden** (it would delete the index and journal).
- The database lives in app-private storage; **it holds no PIN data**. Media files are never copied into the database.
- The index is a cache: "Rebuild index" (Settings → Advanced) deletes `media` rows (not files) and rescans.

### 53.2 DataStore (preferences) files
- `settings` (all user settings, key list in 53.4).
- `security` (credential record: salt, hash, iteration count, version; lockout counters; **no PIN in plain form**). Written with `Dispatchers.IO` and `commit` semantics via `edit {}`. A corrupted file is treated as "no credential set" only after an explicit user-visible recovery flow (Reset), **never silently**.

### 53.3 Repository interfaces (names fixed so screens and tests agree)
`SettingsRepository`, `CredentialStore`, `AuthSession`, `SourceRepository`, `MediaRepository`, `ThumbnailRepository`, `FileOperations`, `TrashManager`, `OperationJournal`, `PlaybackMemoryRepository`, `IntruderRepository`, `StorageDiagnostics`. Each has an interface (for fakes in tests) and one implementation; screens only talk to ViewModels, ViewModels only to repositories.

### 53.4 Complete settings key list (every key has a UI control in Section 55; every control reads/writes exactly one key)

| Key | Type | Default | Where in the UI |
|---|---|---|---|
| `autolock.mode` | enum `IMMEDIATE, M1, M2, M5, M30, UNTIL_CLOSED` | `M1` | Security → Auto-lock |
| `security.flagSecure` | Boolean | `true` | Security → Hide in recent apps / block screenshots |
| `security.biometricEnabled` | Boolean | `false` until the user enables it after PIN setup | Security → Fingerprint |
| `security.lockOnScreenOff` | Boolean | `true` | Security |
| `security.lockoutPolicy` | enum `STANDARD` | `STANDARD` | Security (read-only description) |
| `security.reauthForSensitive` | Boolean | `true` | Security |
| `intruder.enabled` | Boolean | `false` until consent and camera permission | Security → Intruder photo |
| `intruder.threshold` | Int 1–5 | `2` | Security → Intruder photo |
| `intruder.notifyOnLogin` | Boolean | `true` | Security → Intruder photo |
| `privacy.neutralNotifications` | Boolean | `true` | Privacy |
| `privacy.hideThumbnails` | Boolean | `false` | Appearance → Thumbnails (Section 43.6) |
| `privacy.blurThumbnails` | Boolean | `false` | Appearance → Thumbnails |
| `privacy.clearSearchOnLock` | Boolean | `true` | Privacy |
| `privacy.clearRecentsOnLock` | Boolean | `false` | Privacy |
| `appearance.theme` | enum `SYSTEM, DARK, LIGHT, AMOLED` | `DARK` | Appearance |
| `appearance.density` | enum `COMFORTABLE, COMPACT` | `COMFORTABLE` | Appearance |
| `appearance.gridSize` | enum `SMALL, MEDIUM, LARGE` | `MEDIUM` | Library → view options |
| `appearance.reduceMotion` | Boolean | follows system | Appearance |
| `appearance.language` | enum `SYSTEM, EN, UR` | `SYSTEM` | Appearance |
| `library.sort.<type>` | enum | `DATE_DESC` | Library sort menu |
| `library.view.<type>` | enum `GRID, LIST` | `GRID` | Library view menu |
| `library.showHiddenSystemFiles` | Boolean | `false` | Advanced |
| `storage.source.newEnabled` / `storage.source.new2Enabled` | Boolean | `true` / `true` | Sources |
| `storage.verifyAfterCopy` | enum `SIZE, CHECKSUM` | `SIZE` | Storage |
| `storage.trashRetentionDays` | Int | `30` | Storage → Trash |
| `storage.deleteOriginalsAfterImport` | enum `ASK, ALWAYS_VERIFIED, NEVER` | `ASK` | Storage |
| `thumbs.cacheMaxMb` | Int | `256` | Storage → Thumbnails |
| `thumbs.pregenerate` | Boolean | `true` (runs while the app is open or the device is charging) | Storage → Thumbnails |
| `player.video.decoder` | enum `AUTO, HW, SW` | `AUTO` | Player |
| `player.video.defaultAspect` | enum `FIT, FILL, CROP, STRETCH, ORIGINAL, R16_9, R4_3` | `FIT` | Player |
| `player.video.orientation` | enum `AUTO, PORTRAIT, LANDSCAPE, SENSOR` | `AUTO` | Player |
| `player.video.resume` | enum `ASK, ALWAYS, NEVER` | `ASK` | Player |
| `player.video.gestures.*` | Boolean per gesture (seek, brightness, volume, zoom, speed-hold) | all `true` | Player → Gestures |
| `player.video.gesture.sensitivity` | enum `LOW, NORMAL, HIGH` | `NORMAL` | Player → Gestures |
| `player.video.doubleTapSeekSec` | Int 5–60 | `10` | Player → Gestures |
| `player.video.longPressSpeed` | Float | `2.0` | Player → Gestures |
| `player.video.pip` | Boolean | `false` | Player |
| `player.video.backgroundAudio` | Boolean | `false` | Player |
| `player.video.allowBackgroundAudioWhenLocked` | Boolean | `false` | Player |
| `player.video.keepScreenOn` | Boolean | `true` while playing | Player |
| `player.video.subtitle.*` | size, color, background, edge, position, delay default | defaults in 42.4 | Player → Subtitles |
| `player.video.kidsLock.pinRequired` | Boolean | `false` | Player → Kids Lock |
| `player.loop.default` | enum `OFF, ONE, ALL` | `OFF` | Player → Loop |
| `player.loop.counted.default` | Int 1–99 | `3` | Player → Loop |
| `player.audio.loop.default` | enum `OFF, ONE, ALL` | `OFF` | Player |
| `player.audio.shuffle` | Boolean | `false` | Player |
| `player.audio.gapless` | Boolean | `true` | Player |
| `player.audio.sleepTimerDefaultMin` | Int | `30` | Player |
| `player.headphoneGuard` | Boolean | `true` | Privacy → Headphone safety |
| `player.pauseOnPhoneLock` | Boolean | `true` | Privacy → Phone-lock behavior |
| `onboarding.completed` | Boolean | `false` | internal |
| `cover.carrierLabels.*` | String | "Jazz", "Zong" | internal (not editable) |
| `diagnostics.localLogEnabled` | Boolean | `false` | Advanced |

Rules: unknown/invalid stored values fall back to the default and are logged locally (no content); the settings screen shows **only settings that have a working implementation**; an unimplemented setting is hidden or shown as "Not available in this build" with no toggle.

---

## 54. UI State and Event Contracts
Each screen has one immutable `UiState` data class, one sealed `UiEvent` (user actions), and one sealed `UiEffect` (one-shot: navigate, snackbar, share, permission request). ViewModels expose `StateFlow<UiState>` and `SharedFlow<UiEffect>`; composables render state and send events.

| Screen | UiState fields (minimum) | Key events | Key effects |
|---|---|---|---|
| Cover | `carrierRows` (Jazz, Zong), `pendingCarrier?` | `RowTapped(carrier)`, `BackTapped` | `NavigateToPin(carrier)`, `ExitApp` |
| PIN | `mode` (`ENTER`, `CREATE`, `CONFIRM`, `LOCKED_OUT`), `digitsEntered`, `error?`, `lockoutRemainingMs`, `biometricAvailable`, `showForgot` | `Digit(d)`, `Backspace`, `Submit`, `UseBiometric`, `ForgotTapped` | `NavigateToPostAuth`, `NavigateToReset`, `ShakeError`, `Haptic` |
| Post-auth panel | `carrier`, `actions` | `ActionTapped`, `OpenVault` | `NavigateToHome`, `LaunchDialer` (see 10) |
| Onboarding | `steps`, `currentStep`, `permissions` (each `Granted/Denied/NotNeeded/PermanentlyDenied`), `sourcesChosen` | `Next`, `Back`, `RequestPermission(p)`, `PickFolder(slot)`, `OpenSettings`, `Finish` | `LaunchPermission`, `LaunchFolderPicker(slot)`, `NavigateToHome` |
| Home | `recents`, `counts`, `storageSummary`, `intruderAlert?`, `scanState` | `OpenLibrary(type)`, `Rescan`, `DismissAlert`, `OpenIntruders` | `Navigate…` |
| Library | `type`, `sort`, `view`, `items` (Paging), `selection`, `thumbPolicy`, `emptyReason?` | `ItemTapped`, `LongPress`, `SelectAll`, `Sort`, `ChangeView`, `Move`, `Delete`, `Favorite`, `AddToAlbum` | `OpenViewer/Player`, `ConfirmDialog`, `Snackbar` |
| Photo viewer | `index`, `item`, `zoom`, `slideshow`, `chromeVisible` | `Next`, `Prev`, `Zoom`, `Rotate`, `Share`, `Delete`, `Info` | `Share`, `Close` |
| Video player | `playback` (state, position, duration, speed), `controlsVisible`, `locked` (touch lock), `kidsLock`, `aspect`, `loop`, `subtitles`, `audioTracks`, `decoder`, `sheet?`, `hud?`, `error?` | all controls in Section 55 (V-xx) | `EnterPip`, `SetOrientation`, `Close`, `Snackbar` |
| Audio player | `queue`, `current`, `isPlaying`, `position`, `loop`, `shuffle`, `sleepTimer`, `speed` | all AP-xx | `Close` |
| Files | `path`, `entries`, `selection`, `clipboard?`, `operation?` | `Open`, `Rename`, `NewFolder`, `Move`, `Copy`, `Delete`, `Paste`, `Properties` | `Snackbar`, `Confirm` |
| Sources | `sources` (name, path, status, counts, lastScan) | `Add`, `Rescan`, `Disable`, `Remove`, `Repick` | `LaunchFolderPicker` |
| Trash | `items`, `retention`, `selection` | `Restore`, `DeleteForever`, `EmptyTrash` | `Confirm` |
| Activity Center | `operations` | `Retry`, `Cancel`, `Resolve`, `Clear` | |
| Settings pages | page-specific state mirroring 53.4 keys | `Toggle`, `Select`, `Reset` | |
| Intruders | `entries`, `selection` | `Open`, `Delete`, `DeleteAll` | `ReauthRequired` |

Rules: (1) no screen touches `Context`, `ContentResolver`, `Uri` parsing or SAF directly; (2) every `UiState` has a **Loading, Content, Empty (with reason), Error (with category and retry)** representation where data is loaded asynchronously; (3) configuration changes and process death never lose in-progress file operations (journal and WorkManager own them).

---

## 55. Control Inventory (every control, what it does, and what happens when it fails)
**Rule:** a control that appears in this table must exist, be reachable, perform exactly the action listed, and show the listed failure behavior. A control that is not in this table must not exist. A control whose feature is `Deferred` must be hidden or disabled with a reason; it must never be a no-op. Minimum touch target 48 dp; every control has a content description and a visible focus/pressed state.
**Acceptance for this section:** each row is a test case (`PV-CI-<id>`); the builder lists in each phase report which rows are done.

### 55.1 Cover, authentication and setup (A-, C-, P-, O-)

| ID | Control | Action | Result | Failure / edge behavior |
|---|---|---|---|---|
| C-01 | Cover back arrow | Exit the app (system default) | App leaves foreground, no animation of vault content | None; it never opens anything |
| C-02 | Jazz row | Open `pin?target=jazz` | PIN screen; after success, the Jazz panel (Section 10) | If no PIN exists yet, goes to **create PIN** flow first |
| C-03 | Zong row | Same with `zong` | Same | Same |
| A-01 | Digit keys 0–9 | Append a digit (4–12 digits allowed; dots shown) | Dot appears; haptic tick | Beyond max length ignored |
| A-02 | Backspace | Remove last digit | Dot removed | No-op when empty |
| A-03 | Submit / OK (appears from 4 digits) | Verify with PBKDF2 off the main thread | Success → post-auth; wrong → shake + message | Wrong: increments counter; intruder capture at threshold; lockout per 9.5 |
| A-04 | Fingerprint button | Show `BiometricPrompt` (strong, with PIN fallback hidden because the PIN pad is already present) | Success → unlock | Unavailable/none enrolled → button hidden; lockout/sensor error → snackbar "Use your PIN" and focus stays on the pad |
| A-05 | "Forgot PIN?" link | Open `reset` | Reset flow (37.4) states clearly that resetting **erases the app's index, settings and intruder photos but not your media files** | If the user cancels, return to PIN screen |
| A-06 | Create-PIN step 1/2 | Enter new PIN, then confirm | Match → stored; offer biometric enable | Mismatch → "PINs do not match", restart step 2; weak PIN (all same digit, 1234, 0000) → rejected with message |
| A-07 | Lockout countdown text | Show remaining time, disables keypad | Keypad re-enables at zero | Time uses `elapsedRealtime`; survives rotation; clock change cannot shorten it |
| O-01 | Onboarding "Next" | Move to the next step when the current step is valid | Step changes | Invalid step shows inline reason; never silently skips |
| O-02 | Permission "Allow" (notifications, camera when needed) | Launch the system permission dialog | Row turns Granted | Denied → row shows Denied with "Open settings" (O-03); the feature that depends on it stays off and says why |
| O-03 | "Open settings" | App details settings screen | Returning re-checks permissions on resume | — |
| O-04 | "Choose folder" for `new` / `new2` | `OpenDocumentTree` with initial URI hint | Persistable permission taken; folder verified by name and writeability; `.nomedia` created (with name verification, C.4) | Cancel → unchanged; wrong/root/Android-data folder → message from Section 11.3; no write access → explain and re-pick |
| O-05 | "Skip" on an optional step | Mark the feature off | Settings show it as Off | A **required** step has no Skip |
| O-06 | "Finish" | Set `onboarding.completed` and go to `home` | Home loads and starts the first scan | If no source was chosen, home shows the empty state with "Choose folder" |

### 55.2 Post-auth panel and home (P-, H-)

| ID | Control | Action | Result | Failure / edge behavior |
|---|---|---|---|---|
| P-01 | Call carrier | Open the dialer with the stored carrier number if the owner set one; otherwise show the carrier action list only | `ACTION_DIAL` (no CALL_PHONE permission) | No dialer app → snackbar "No dialer available" |
| P-02 | Open vault | Go to `home` | Vault opens | — |
| P-03 | Lock now | Lock and return to `cover` | Back stack cleared | — |
| H-01 | Photos / Videos / Audio cards | Open `library/{type}` | Library for that type, with counts | Count 0 → empty state with "Choose folder"/"How to add files" |
| H-02 | Recent items row | Open the item in the viewer/player | Context = Recents | Missing file → snackbar and item removed from recents |
| H-03 | Rescan (pull-to-refresh and a button) | Run `ScanWorker` for enabled sources | Progress chip; counts update | Source permission lost → banner "Re-select folder" (H-05); never leaves a spinner running forever (timeout + cancel) |
| H-04 | Storage summary card | Open `storage` | Dashboard | — |
| H-05 | Banner "Re-select folder" | Launch folder picker for that source | Permission restored; rescan | Cancel keeps banner |
| H-06 | Intruder alert sheet (shown once after unlock when `seen=false`) | Show count/time/thumbnail (respecting hide-thumbnails) with "View" / "Dismiss" | View → `intruders` (re-auth); Dismiss marks seen | — |
| H-07 | Search icon | Open `search` | Search screen | — |
| H-08 | Bottom bar / rail destinations | Switch top-level destinations | State of each destination preserved | — |
| H-09 | Overflow: Lock now, Settings, Sources, Trash, Activity | Navigate or lock | As named | — |

### 55.3 Library, folders and selection (L-, S-)

| ID | Control | Action | Result | Failure / edge behavior |
|---|---|---|---|---|
| L-01 | Sort menu | Choose Name/Date/Size/Duration (asc/desc) | List reorders; persisted per type | — |
| L-02 | Grid/List toggle | Switch view | Persisted per type | — |
| L-03 | Grid size (S/M/L) | Changes columns (Section 34) | Persisted | — |
| L-04 | Filter sheet | Filter by source (`new`/`new2`), date range, size, favorites, "recently played", "unfinished" | Chips shown with "Clear all" | Zero results → empty state "No items match" with Clear |
| L-05 | Item tap | Open viewer/player with queue context | Opens | File missing → mark `missing`, snackbar, remain in list greyed with "Remove from index" |
| L-06 | Item long-press | Enter selection mode | Selection bar appears | — |
| L-07 | Select all / Invert / Clear | Update selection | Count updates | — |
| L-08 | Selection: Move to… | Folder/album picker → `FileOperations.move` with journal | Progress in Activity Center and snackbar with Undo where possible | Cross-volume → copy-verify-delete; failure leaves source intact (14.6) |
| L-09 | Selection: Copy to… | Same without delete | — | — |
| L-10 | Selection: Delete | Confirm dialog → move to trash | Snackbar "Moved to trash" with **Undo** | Trash failure → files unchanged + error |
| L-11 | Selection: Favorite / Add to album / Share / Export | As named | Share/export go through `ExportShare` with the privacy warning (Section 31) | Export failure keeps vault copy |
| L-12 | Selection: Properties | Open `PropertiesSheet` | Name, path, size, dates, codec/resolution/duration/EXIF (**location shown only if present and the user taps "Show location"**) | — |
| L-13 | Empty-state CTA | "Choose folder" / "How to add files" | Opens Sources or the help sheet | — |
| L-14 | Thumbnail tap target | Same as item tap | — | When thumbnails are hidden, a type icon + file name is shown instead (Section 43.6) |
| S-01 | Search field | Debounced 250 ms query over name, album, tags | Results with type chips | Clears when the app locks (if the setting is on) |
| S-02 | Search result tap | Opens with search context | — | — |
| S-03 | Recent searches chips | Re-run; "Clear" empties | — | — |

### 55.4 Photo viewer (V-ph) and Video player (V-)

| ID | Control | Action | Result | Failure / edge behavior |
|---|---|---|---|---|
| VP-01 | Pinch / double-tap zoom, pan | Zoom 1×–8× with bounds | Smooth, no crash on huge images (sampled decode) | Decode failure → error card with "Open info" |
| VP-02 | Swipe left/right | Prev/next in queue | — | End of queue: gentle bounce |
| VP-03 | Rotate, Share, Info, Delete, Favorite, Slideshow | As named | Delete → trash with Undo | — |
| VP-04 | Single tap | Toggle chrome (bars) | — | — |
| V-01 | Back arrow (top-left) | Close player (obeys the back order in 52.1) | Position saved to memory | — |
| V-02 | Title | Show file name (setting can hide names in the title: "Hide file names in player") | — | — |
| V-03 | Decoder chip (HW / HW+ shown as "HW" / SW) | Cycle Auto → HW → SW, reload at the same position | Chip label updates and a toast explains | Decoder init failure → automatically falls back to the other mode with a snackbar; never loops |
| V-04 | Subtitles button | Open `SubtitleSheet`: Off, embedded tracks, "Add file…" (SAF picker for `.srt/.vtt/.ass/.ssa`), style, timing offset | Applies immediately | Unsupported file → clear message; no crash |
| V-05 | Audio tracks button | `AudioTrackSheet` lists tracks with language/codec/channels; selection applies at once | — | Single track → disabled with "Only one track" |
| V-06 | Loop button | Cycle Off → One → All → A-B → Counted (or opens `LoopSheet`) with icon + badge | State persists per file when "Remember" is on | Counted at the last repetition → end card or next item (42.2) |
| V-07 | PiP button | Enter PiP if the setting is on and the device allows | Window shrinks; controls remote actions (play/pause, ±10 s) | Not supported/off → button hidden |
| V-08 | Kids Lock | Confirm dialog → `startLockTask()` and consume Back/volume; unlock by the shown gesture | Honest limit note (42.4-D) | If pinning is refused by the OS → inline overlay lock only and a message that Home/Recents can still exit |
| V-09 | Touch lock (padlock) | Ignore all touches except the unlock icon (long-press 1 s) | Gestures disabled; HUD shows a lock chip | — |
| V-10 | More (⋮) | Menu: Sleep timer, Speed, Equalizer, Volume boost, Audio delay, Subtitle delay, Screenshot (disabled when `FLAG_SECURE`), Bookmark, Info, Share/Export, Delete, Open with…, Settings | Each item works or is not listed | — |
| V-11 | Play/Pause center and bottom | Toggle playback | Icon animates | Player error → error overlay with Retry and "Open with…" |
| V-12 | Seek bar | Drag to seek; thumbnail preview if available; chapter ticks if present; A/B markers | Time labels update | Seek on non-seekable → disabled with message |
| V-13 | Previous / Next | Move in queue | — | Disabled at ends unless Loop All |
| V-14 | ±10 s buttons (configurable) | Seek relative | HUD shows +10 s | — |
| V-15 | Speed button | 0.25–4× (presets and slider) | Pitch preserved | — |
| V-16 | Aspect button | Cycle Fit/Fill/Crop/Stretch/Original/16:9/4:3; toast shows the mode | Persisted per file when "Remember" on | — |
| V-17 | Rotation lock/orientation button | Auto/Portrait/Landscape/Sensor | `requestedOrientation` updated | — |
| V-18 | Brightness gesture (left half, vertical drag) | Window brightness 0–100 % with HUD | Restored on exit | Auto-brightness toggled only on explicit control |
| V-19 | Volume gesture (right half, vertical drag) | Stream volume; above 100 % uses the loudness boost up to 200 % only when enabled | HUD with % | Boost may distort: warn once |
| V-20 | Horizontal drag | Seek with live time label | — | Dead zone 24 dp, axis lock 1.5 |
| V-21 | Double-tap left/right/center | Seek back/forward; center toggles Fit/Fill | Ripple and HUD | — |
| V-22 | Long-press | Temporary speed (default 2×) while held | Releases to normal | — |
| V-23 | Two-finger pinch | Zoom/crop mode; reset button visible when zoomed | — | — |
| V-24 | Loop A-B set buttons | Set A, set B, clear | Markers on the seek bar | B before A is rejected |
| V-25 | Resume dialog | "Resume at mm:ss" / "Start over" | Per `player.video.resume` | — |
| V-26 | End card (loop Off) | Replay, Next, Close | — | — |
| V-27 | Bookmark | Save current position with label | Appears in Properties/Bookmarks | — |

### 55.5 Audio player (AP-)

| ID | Control | Action | Result | Failure / edge behavior |
|---|---|---|---|---|
| AP-01 | Play/Pause, Previous, Next | Standard | Notification and lock-screen controls (neutral text) | — |
| AP-02 | Seek bar, ±10 s/±30 s | Seek | — | — |
| AP-03 | Loop (Off/One/All) and counted | Cycle; badge | — | — |
| AP-04 | Shuffle | Toggle | Queue order shuffled with the current item first | — |
| AP-05 | Speed | 0.5–2× | — | — |
| AP-06 | Sleep timer | 5/10/15/30/45/60 min, "End of track", custom | Fades out over 10 s, then pauses | Cancel/extend from the sheet |
| AP-07 | Queue sheet | Reorder (drag), remove (swipe), jump | — | Empty queue → closes player |
| AP-08 | Equalizer | Presets and bands if the device supports it | — | Unsupported → control hidden |
| AP-09 | Mini-player | Persistent bar across library screens while audio plays | Tap opens full player; X stops | Hidden when locked |
| AP-10 | Artwork/title | Embedded art if present else a generic icon; titles hidden when "Hide file names" is on | — | — |

### 55.6 Files, sources, trash, activity, storage, intruders (F-, SO-, T-, AC-, ST-, I-)

| ID | Control | Action | Result | Failure / edge behavior |
|---|---|---|---|---|
| F-01 | Breadcrumb | Navigate up | — | — |
| F-02 | New folder | Name dialog (valid characters, no duplicates) | Folder created, `.nomedia` inherited rule (14.2) | Name collision → inline error |
| F-03 | Rename | Dialog with extension protection | Index updated | Rename fails on SAF → keep old name + message |
| F-04 | Move/Copy/Paste/Delete | As in 55.3 | — | — |
| F-05 | Properties | Same as L-12 | — | — |
| F-06 | "Open in file manager" hint | Shows the exact path text with a Copy button (no intent leaving the app) | — | — |
| SO-01 | Add source | Folder picker (named slot `new`, `new2`, or custom) | Verified and scanned | Duplicate tree → "Already added" |
| SO-02 | Source toggle | Enable/disable scanning and display | Items from disabled sources are hidden (not deleted) | — |
| SO-03 | Rescan source | Run scan | Per-source progress and last-scan time | — |
| SO-04 | Re-pick source | Permission renewal | — | — |
| SO-05 | Remove source | Confirm; **does not delete files**; removes index rows, releases persisted permission | — | — |
| SO-06 | Health row | Shows `.nomedia` present ✔/✘ with "Fix" button | Fix creates and verifies it | Fix fails → explains that media may appear in Gallery |
| T-01 | Restore / Delete forever / Empty trash | As named; confirm for permanent actions | — | Permanent delete cannot be undone: says so |
| T-02 | Retention picker | 7/14/30/60 days or Never auto-delete | Auto-purge by a worker | — |
| AC-01 | Operation row | Shows state, progress, errors; actions Retry/Cancel/Resolve | — | `NEEDS_REVIEW` explains the exact next step |
| AC-02 | Clear finished | Removes finished rows | — | — |
| ST-01 | Storage dashboard | Per-type usage, per-source usage, cache sizes | — | — |
| ST-02 | Clear thumbnail cache | Confirm | Cache cleared and regenerated lazily | — |
| ST-03 | Gallery-leak checklist | Steps to confirm files are not visible in Gallery/Photos/Files, with "I checked" per step (no claim of guarantees) | — | — |
| I-01 | Intruder log item | Full-screen photo (re-auth required) | Shows time, attempt number, reason | Delete / Delete all with confirm |
| I-02 | Intruder settings | Enable (consent dialog + camera permission), threshold, notify on login | Toggle persists | Camera denied → switch off with explanation |

### 55.7 Settings (ST- pages; one page per group, Section 45.6)

| ID | Page → control | Key | Behavior |
|---|---|---|---|
| ST-10 | Security → Change PIN | — | Requires current PIN; new PIN rules as A-06 |
| ST-11 | Security → Auto-lock | `autolock.mode` | Six options with the default marked; applies immediately |
| ST-12 | Security → Fingerprint | `security.biometricEnabled` | Enabling requires successful biometric prompt; disabling immediate |
| ST-13 | Security → Block screenshots / recent preview | `security.flagSecure` | Applies live |
| ST-14 | Security → Lock when screen turns off | `security.lockOnScreenOff` | Works with the receiver (C.3) |
| ST-15 | Security → Intruder photo | `intruder.*` | I-02 |
| ST-16 | Security → Reset app data | — | Typed-confirmation dialog; erases index/settings/intruders; never deletes media files |
| ST-20 | Privacy → Neutral notifications | `privacy.neutralNotifications` | Always neutral text; toggle shows a preview |
| ST-21 | Privacy → Hide thumbnails / Blur thumbnails | `privacy.hideThumbnails`, `privacy.blurThumbnails` | Section 43.6; takes effect immediately in every list |
| ST-22 | Privacy → Clear search/recents on lock | keys | As named |
| ST-23 | Privacy → Headphone safety / Phone-lock behavior | `player.headphoneGuard`, `player.pauseOnPhoneLock` | Section 33; each toggle has a one-line explanation |
| ST-30 | Appearance → Theme, density, language, reduce motion | keys | Apply live; Urdu strings complete or the language option hidden |
| ST-40 | Library → defaults, hidden system files | keys | As named |
| ST-50 | Storage → Sources, verify mode, trash retention, delete-originals policy, thumbnail cache size and pre-generation | keys | As named |
| ST-60 | Player → Video: decoder, aspect, orientation, resume, gestures, sensitivity, double-tap seek, long-press speed, PiP, background audio, subtitles style, Kids Lock | keys | As in 42 |
| ST-61 | Player → Audio: loop, shuffle, gapless, sleep timer default | keys | As in 33 |
| ST-70 | Advanced → Rebuild index, Clear caches, Local diagnostics log toggle and "Export log (no personal data)" | keys | Log contains error categories and counts only |
| ST-80 | About → Version, Privacy statement (Appendix D), Licences, "What this app does not do" (honesty statement, Section 9.10) | — | Static pages that work offline |
| ST-81 | About → Open-source licences | — | A scrollable list generated from the dependency list; the builder must include each library's name, version and licence |

---

## 56. Android, Compose and Media3 Pitfalls Register (read before writing code)
Each item is a mistake that language models commonly make. **The builder must avoid every one and state in the phase report that it checked this list.**

### 56.1 Build and platform
1. **Do not use `kapt`**; use KSP for Room. Do not mix Hilt/Dagger (manual DI is specified).
2. **`MainActivity` must extend `FragmentActivity`** (BiometricPrompt requires it); `ComponentActivity` crashes at prompt time.
3. **`compileSdk` 36 requires AGP 9.x**; do not set `compileSdk` above what AGP supports.
4. **Never request `MANAGE_EXTERNAL_STORAGE`** or `READ/WRITE_EXTERNAL_STORAGE`/`READ_MEDIA_*`. SAF only.
5. Calling `startForegroundService` from the background crashes on Android 12+; start long jobs through **WorkManager expedited/foreground-info** or from a visible UI action; playback through the Media3 session only.
6. Android 14+ foreground services **must declare a type** and permission; missing type = `MissingForegroundServiceTypeException`.
7. `POST_NOTIFICATIONS` is runtime on Android 13+; the app must work with it denied.
8. Edge-to-edge is enforced on target 35+: **handle window insets** (`WindowInsets.safeDrawing`, `systemBars`, `ime`) on every screen; no hard-coded status-bar heights.
9. Predictive back: use `enableOnBackInvokedCallback="true"` and Compose `BackHandler`; do not override `onBackPressed()`.
10. Do not use deprecated `startActivityForResult`, `onRequestPermissionsResult`, `ProgressDialog`, `AsyncTask`, `LocalBroadcastManager`, `accompanist` modules replaced by Compose (system UI controller, pager, insets, navigation animation).
11. Use `collectAsStateWithLifecycle`, not `collectAsState`, for flows from ViewModels.
12. No `runBlocking` on the main thread; no I/O in composables; no `GlobalScope`.
13. `remember` heavy objects only with correct keys; hoist state; use `rememberSaveable` for UI-only state; **never** store PINs, Uris of private files or thumbnails in saved instance state.
14. Do not hard-code strings in composables; use `stringResource` (Appendix D).
15. Do not use `android:requestLegacyExternalStorage`.

### 56.2 Storage Access Framework
16. A **tree URI is not a document URI**. Build child URIs with `DocumentsContract.buildChildDocumentsUriUsingTree` and `buildDocumentUriUsingTree`; never string-concatenate.
17. **Do not use `DocumentFile.listFiles()` to scan thousands of files** (one query per file). Use a single `ContentResolver.query` over the children URI with a projection and recurse.
18. `takePersistableUriPermission` must be called with the flags returned by the picker (`READ|WRITE`) immediately in the result callback; verify with `contentResolver.persistedUriPermissions`.
19. Android 11+ cannot select a volume root, `Download`, or `Android/data|obj`; guide the user to pick/create the dedicated folder (Section 11.3).
20. Creating `.nomedia`: use `DocumentsContract.createDocument` with a MIME type that does not append an extension (`application/octet-stream` may append `.bin` on some providers); **after creation, query the display name and verify it is exactly `.nomedia`**; if it is not, delete it and show the failure (C.4).
21. `moveDocument` works only within the same provider/volume tree; otherwise copy → verify → delete (Section 14).
22. FAT32/exFAT: 4 GB file limit on FAT32; invalid characters; case-insensitive names; timestamps are 2-second granular and may be local time. Do not use modified time alone as identity (use fingerprint).
23. SAF calls can be slow or throw `SecurityException`, `FileNotFoundException`, `IllegalArgumentException`, `UnsupportedOperationException`; catch each, map to `ErrorCategory`, never crash.
24. Never log URIs, names or paths.

### 56.3 Media3 / playback
25. Create the player in the **service** for audio, and in the player screen for video; release in `onDestroy`/`DisposableEffect`; **one player per screen**.
26. `MediaSessionService.onGetSession` must return a session; call `session.release()` and `player.release()` in `onDestroy`.
27. Use `setHandleAudioBecomingNoisy(true)` **and** the `AudioDeviceCallback` guard (C.9); the former does not cover Bluetooth disconnect events on every device.
28. `setAudioAttributes(attrs, handleAudioFocus = true)` for correct focus; pause on transient loss for video.
29. Do not poll the player on the main thread at high frequency; update the seek bar at ≤ 10 Hz while visible and not at all while hidden.
30. Seek and position values are in **milliseconds as Long**; `C.TIME_UNSET` must be handled before formatting.
31. `PlayerView` inside Compose needs `AndroidView` with `useController = false` (custom controls); keep the surface in the composition across recomposition (avoid re-creating it).
32. Subtitle side-loading needs `MediaItem.SubtitleConfiguration` with correct MIME (`MimeTypes.APPLICATION_SUBRIP`, `TEXT_VTT`, `TEXT_SSA`); ASS styling is limited, so say "basic styling" in the UI.
33. Decoder fallback: enable `DefaultRenderersFactory.setEnableDecoderFallback(true)` and `EXTENSION_RENDERER_MODE_OFF` (no extension decoders in this release); "SW" mode means preferring software decoders via a custom `MediaCodecSelector`, not a separate engine.
34. Audio effects (`Equalizer`, `LoudnessEnhancer`) attach to the **audio session id** after it is available; handle `UnsupportedOperationException` and release them.
35. PiP: `setAutoEnterEnabled`/`enterPictureInPictureMode(params)` only when playing and allowed; hide custom UI in PiP (`onPictureInPictureModeChanged`); pause when the PiP window is closed.
36. `startLockTask()` requires the user to confirm pinning; it can be dismissed by the OS combination; do not promise more (Section 42.4-D).
37. Keep the screen on with `FLAG_KEEP_SCREEN_ON` only while video plays; clear it otherwise.

### 56.4 Compose and UI quality
38. Every clickable has `minimumInteractiveComponentSize` ≥ 48 dp and a `contentDescription` or text.
39. Lists use `key = { it.id }` and `contentType`; grids use `GridCells.Adaptive`/window-size-based fixed counts; no nested scrollables in the same direction.
40. **Never print** PINs, hashes, URIs or file names to Logcat; use `SafeLog` that accepts only enums and counts.
41. Preview annotations must not be shipped with fake private data.
42. Image loading: thumbnails are `ImageBitmap` from the cache; **never decode full-size originals for a grid**.
43. Animations respect reduce-motion; avoid `animateContentSize` on large lists.
44. Dark theme is the default; check contrast ≥ 4.5:1 for body text and 3:1 for UI components.
45. Text sizes use `sp`, layout uses `dp`; the layout must survive font scale 200 % without clipping (test it).

### 56.5 Security
46. PBKDF2WithHmacSHA256, random 16-byte salt per credential, **at least 210,000 iterations** (target ~250 ms on the device, measured once and stored), constant-time comparison (`MessageDigest.isEqual`), no PIN in memory longer than needed (clear `CharArray`).
47. Lockout state is stored with `elapsedRealtime` plus boot-count awareness: if the device rebooted (elapsed time reset), treat the remaining lockout as **its full duration** (fail safe).
48. `FLAG_SECURE` is applied before the first frame; verify the recent-apps thumbnail is blank.
49. Auto-lock timestamps use `SystemClock.elapsedRealtime()`, never `System.currentTimeMillis()`.
50. The intruder photo is saved only in app-private storage, **never** to MediaStore or shared storage, and is excluded from backup.

---

## 57. Test Plan (named tests, not general promises)
### 57.1 Unit tests (JVM, `src/test`)

| Test class | Must prove |
|---|---|
| `PinHasherTest` | Same PIN + salt → same hash; different salt → different; wrong PIN rejected; iteration count stored |
| `LockoutPolicyTest` | Attempt thresholds, durations, reboot fail-safe, reset on success |
| `AutoLockPolicyTest` | Each mode locks at the right elapsed time; `UNTIL_CLOSED` locks on process end/task removal; backgrounding timer |
| `SettingsRepositoryTest` | Defaults, invalid values fallback, every key in 53.4 round-trips |
| `LoopControllerTest` | Off/One/All/A-B/Counted transitions; counted N = total plays; end-of-queue behavior |
| `SwipeClassifierTest` | Dead zone, axis lock 1.5, left/right-half mapping, double-tap windows (300 ms), long-press (400 ms) |
| `FormatterTest` | Durations, sizes, dates, `TIME_UNSET` |
| `ThumbnailPolicyTest` | Hide/blur settings produce the right UI model for every section |
| `QueueHolderTest` | Context creation, next/prev, missing item skipping, clear on lock |
| `FileNameSanitizerTest` | Invalid characters, FAT limits, collisions |
| `CopyVerifyEngineTest` (with fake SAF) | Crash after each step leaves source intact; resume works; failed verify never deletes source |
| `ErrorMapperTest` | Each exception → `ErrorCategory` and user message key |

### 57.2 Instrumented tests (`src/androidTest`)
`RoomMigrationTest` (schema export), `DaoTests` (indexes, trash filters), `NoMediaManagerTest` (name verification on a test provider), `ScannerTest` (3,000 fake documents under 5 s on a mid-range device is a **target to measure**, not a claim), `PlaybackServiceTest` (service starts, session available), `FlagSecureTest`, `NavGateTest` (lock clears back stack), `ComposeScreenTests` for PIN, Library empty/error states, Settings toggles.

### 57.3 Manual device test script (owner runs; results recorded in `TEST_PLAN.md`)
1. Fresh install → splash black, cover appears, no app name leaks in recents.
2. Create PIN → weak PIN rejected → strong PIN accepted → biometric offer.
3. Choose `new` and `new2` → `.nomedia` present in both (check with a file manager showing hidden files) → paste media → Rescan → thumbnails for photos, videos and audio.
4. Open Google Photos, the system Gallery, WhatsApp/Instagram pickers → **files must not appear** (record per app; if one appears, follow 46.1).
5. Wrong PIN ×threshold → intruder photo saved → correct PIN → alert shown → log opens only after re-auth.
6. Auto-lock each option (Immediate, 1, 2, 5, 30 min, until closed) with a stopwatch.
7. Play video: all gestures, loop modes, PiP (if enabled), Kids Lock, subtitles, audio track.
8. Headphones: wired unplug and Bluetooth off during video and audio → playback pauses and volume 0 (record device model).
9. Lock the phone during video → pauses; during music → continues.
10. Rotation during playback keeps position; font scale 200 %; dark/light; Urdu if included.
11. Import, move, delete, restore, rename; yank the SD card during a copy → no data loss; resumable.
12. Release build smoke test.
Each step is recorded as `Verified on Device` (with date/device) or left `Not verified`.

---

## 58. Build, CI and Release

### 58.1 Commands (owner runs in Android Studio's terminal)
- Debug APK: `./gradlew :app:assemblePrivacyDebug`
- Unit tests: `./gradlew :app:testPrivacyDebugUnitTest`
- Lint: `./gradlew :app:lintPrivacyDebug`
- Instrumented tests: `./gradlew :app:connectedPrivacyDebugAndroidTest` (device/emulator attached)
- Release (signed): `./gradlew :app:assemblePrivacyRelease`
- Install: `adb install -r app/build/outputs/apk/privacy/debug/app-privacy-debug.apk`

### 58.2 GitHub Actions `.github/workflows/android.yml` (optional but recommended)
```yaml
name: android
on: [push, pull_request]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: 17 }
      - uses: gradle/actions/setup-gradle@v4
      - run: ./gradlew :app:testPrivacyDebugUnitTest :app:lintPrivacyDebug :app:assemblePrivacyDebug
      - name: Verify no INTERNET permission in privacy flavor
        run: |
          APK=$(ls app/build/outputs/apk/privacy/debug/*.apk | head -n1)
          $ANDROID_HOME/build-tools/36.0.0/aapt dump permissions "$APK" | tee perms.txt
          ! grep -q "android.permission.INTERNET" perms.txt
      - uses: actions/upload-artifact@v4
        with: { name: apk, path: app/build/outputs/apk/privacy/debug/*.apk }
```
(Pin the action versions to current majors when committing; if a step name is outdated the builder should say so rather than invent one.)

### 58.3 Signing and versioning
- Release keystore is created by the owner (never generated or committed by the builder); the build reads `keystore.properties` (git-ignored). **Losing the keystore means the app cannot be updated** over the installed copy; the README says to back it up.
- `versionCode` increments for every release; `versionName` follows `MAJOR.MINOR.PATCH`; `CHANGELOG.md` is updated each phase.

### 58.4 Licences and notices
Include the Apache-2.0/BSD/MIT notices of every dependency on the Licences page (ST-81) and in `NOTICE`; no MX Player, Google Photos or Jazz/Zong logos or brand assets are bundled (Sections 42.0, 8.1).

---

## 59. Definition of "Done" and the Zero-Dead-Control Procedure
A phase or the whole app is **Done** only when every line below is true and written in the report with evidence (file names and line counts, test names, or the owner's device note). Do not write "Done" otherwise.

1. **Manifest check:** every file in Section 50.5 for this phase exists and is complete (no stubs, no `TODO`, no "unchanged").
2. **Control check:** for every Section 55 row in this phase, the builder names the composable and handler (`file:function`) implementing it. A row with no implementation is either implemented now or hidden and marked `Deferred`.
3. **Settings check:** every key in 53.4 has exactly one UI control and one consumer; list the consumer file for each (a setting nobody reads is a bug).
4. **Navigation check:** every route in 52.1 is registered and reachable; the lock clears the stack.
5. **Strings check:** no hard-coded user-visible text outside `strings.xml`; the honesty statements match Appendix D word for word.
6. **Permission check:** the merged manifest contains exactly the permissions in 51.1 (and none for the privacy flavor beyond them).
7. **Error check:** each `ErrorCategory` has a message, a recovery action and a test.
8. **Privacy check:** no PIN/URI/name in logs, notifications, recents or backups.
9. **Honesty check:** "Hidden" is never described as "encrypted" or "secure from everyone"; no performance number is stated as fact.
10. **Verification statement:** list what was compiled/run (AI Studio normally cannot compile Android, so write **"Not compiled in this environment"**) and what the owner must run next (58.1).
11. **Open items:** anything unfinished is listed in `brain.md` with the reason, the affected control IDs, and the next step.

**Final owner sign-off (Section 41.4 + criteria 1–68 + this section):** the app is "complete" only after the owner has run Section 57.3 on the real phone and recorded the results.

---

## Appendix A — Icon master source (`sim_service_icon.svg`)

```svg
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">
  <defs>
    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#2E3035"/><stop offset="1" stop-color="#1C1D21"/></linearGradient>
    <linearGradient id="squircle" x1="0.15" y1="0" x2="0.85" y2="1"><stop offset="0" stop-color="#F1F2F4"/><stop offset="0.55" stop-color="#D9DCE1"/><stop offset="1" stop-color="#BFC3CA"/></linearGradient>
    <linearGradient id="sim" x1="0.2" y1="0" x2="0.8" y2="1"><stop offset="0" stop-color="#232427"/><stop offset="1" stop-color="#0B0B0D"/></linearGradient>
    <linearGradient id="gold" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFE08A"/><stop offset="0.35" stop-color="#F7B84A"/><stop offset="0.7" stop-color="#EE8E2A"/><stop offset="1" stop-color="#C96A16"/></linearGradient>
    <linearGradient id="sheen" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#FFF" stop-opacity="0"/><stop offset="0.5" stop-color="#FFF" stop-opacity="0.35"/><stop offset="1" stop-color="#FFF" stop-opacity="0"/></linearGradient>
  </defs>
  <rect width="1024" height="1024" fill="url(#bg)"/>
  <rect x="152" y="152" width="720" height="720" rx="210" fill="url(#squircle)"/>
  <rect x="156" y="156" width="712" height="712" rx="206" fill="none" stroke="#FFF" stroke-opacity="0.55" stroke-width="3"/>
  <g transform="translate(0 52)">
    <path d="M375 255 H585 L665 335 V645 Q665 665 645 665 H375 Q355 665 355 645 V275 Q355 255 375 255 Z" fill="url(#sim)" stroke="url(#sim)" stroke-width="14" stroke-linejoin="round"/>
    <path d="M375 262 H582 L658 338 V645 Q658 658 645 658 H375 Q362 658 362 645 V275 Q362 262 375 262 Z" fill="none" stroke="#3A3C41" stroke-opacity="0.6" stroke-width="2.5"/>
    <g transform="translate(0 -27)">
      <rect x="417" y="402" width="190" height="170" rx="28" fill="url(#gold)"/>
      <rect x="417" y="402" width="190" height="170" rx="28" fill="none" stroke="#A3540F" stroke-opacity="0.7" stroke-width="3"/>
      <g stroke="#8A4710" stroke-opacity="0.6" stroke-width="5" stroke-linecap="round" fill="none">
        <path d="M417 459 H472 M552 459 H607 M417 515 H472 M552 515 H607 M472 402 V459 M552 402 V459 M472 515 V572 M552 515 V572"/>
        <rect x="472" y="459" width="80" height="56" rx="12"/>
      </g>
      <rect x="417" y="402" width="190" height="170" rx="28" fill="url(#sheen)" opacity="0.7"/>
      <path d="M440 414 H584" stroke="#FFF" stroke-opacity="0.5" stroke-width="4" stroke-linecap="round"/>
    </g>
  </g>
</svg>
```

---

## Appendix B — What was merged from where

| Area | From my v3 spec | From the ChatGPT addendum | Result in v4 |
|---|---|---|---|
| Product, UI, cover screen, icon, players, loop, headphone/lock rules, intruder photo, layout system, file manager features, settings catalogue | ✔ (sole source) | — | Kept intact (Sections 1–35) |
| Builder rules and status vocabulary | Partial (honesty rules) | ✔ detailed workflow and 7-status vocabulary | Section 0 |
| Release priorities P0–P3 | — | ✔ | Section 2.2 mapped onto every feature |
| Existing-project audit workflow | — | ✔ | Section 0.1-B |
| Dependency compatibility | "Verify latest" | ✔ "no blind upgrades" | Section 2.3 |
| State model, migrations, threading | Partial | ✔ | Sections 4.1–4.4 |
| Security model clarity, auth state machine, task-snapshot caveat, disguise/decoy honesty | Partial | ✔ | Section 9.10 |
| Operation semantics, copy-verify-delete, journal, trash, `.nomedia` consent, scan quality | Partial (basic ops) | ✔ | Sections 14.4–14.9 |
| Intruder guardrails | ✔ feature design | ✔ best-effort rules | Sections 32 and 32.7 |
| Playback state model and precedence | ✔ rules | ✔ lifecycle model | Section 33.5 |
| Settings registry | ✔ long catalogue | ✔ registry discipline | Section 36 |
| Import/export/share/backup/reset flows | Partial | ✔ | Section 37 |
| Error UX, tests, device evidence, build evidence, Definition of Done | Partial | ✔ | Sections 38–39 |
| Traceability, documentation set, threat model | `brain.md` only | ✔ | Section 40 |
| Phases, change control, final report | 10 + 1 phases | 10 different phases | One unified plan, Section 41 |
| Conflicts (21) | — | — | Section 2.1 (rows 13–21 come from your player briefs and testing) |
| Video player: look, loop options, gestures, bars, touch model, engine, subtitles, audio, PiP, Kids Lock, file integration | — | ✔ (your three player briefs) | Section 42, written as one canonical spec; vendor claims and impossible items handled in 42.8 |
| Thumbnails everywhere + hide option | Basic caching | ✔ (your testing: video thumbnails missing) | Section 43 with root-cause list |
| `new` and `new2` source folders | Single folder | ✔ (your request) | Section 44 |
| Navigation, buttons, UX, extra options | Partial | ✔ (your request) | Sections 45 and 46 |
| Internet features (subtitles, streaming, casting) | Excluded | ✔ (your player briefs) | Optional `connected` flavor, Section 47 |

---
