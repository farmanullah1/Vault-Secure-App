# SIM Service (Vault-Secure-App) Release R8 / ProGuard Rules

# Preserve SourceFile, LineNumberTable, and com.example.* package names so offline
# ErrorCauseClassifier and scrubbed crash logs continue identifying app stack frames.
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile
-keeppackagenames com.example.**

# Keep Kotlin metadata & enums used with .name / .valueOf() / .entries
-keepclassmembers class * extends java.lang.Enum {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep class com.example.security.DisguiseMode { *; }
-keep class com.example.data.model.** { *; }
-keep class com.example.data.backup.** { *; }
-keep class com.example.data.health.** { *; }

# Room database, entities, DAOs, migrations, and generated *_Impl classes
-keep class * extends androidx.room.RoomDatabase
-keep class * extends androidx.room.RoomDatabase$Callback
-keep class com.example.data.db.VaultDatabase { *; }
-keep class com.example.data.db.VaultDatabase_Impl { *; }
-keep class com.example.data.dao.** { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }

# Far-Gallery protocol contract & integration models
-keep class com.example.integration.FarGalleryIntegrationContract { *; }
-keep class com.example.integration.FarGalleryIntegrationContract$** { *; }

# Cryptographic & biometric helpers
-keep class com.example.security.MasterVaultCipher { *; }
-keep class com.example.security.SecretWalletCrypto { *; }
-keep class com.example.security.BiometricCryptoManager { *; }
-keep class com.example.security.SecurityTestHooks { *; }
-keep class com.example.security.VaultCryptoException { *; }

# Media3 ExoPlayer & MediaSession
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.ui.** { *; }
-keep class androidx.media3.session.** { *; }
-keep class androidx.media3.datasource.** { *; }
-dontwarn androidx.media3.**

# CameraX & Camera2 provider metadata
-keep class androidx.camera.** { *; }
-keepclassmembers class * implements androidx.camera.core.CameraXConfig$Provider {
    public androidx.camera.core.CameraXConfig getCameraXConfig();
}
-dontwarn androidx.camera.**

# Biometric prompt & Coil
-keep class androidx.biometric.** { *; }
-keep class coil.** { *; }

# AndroidManifest components (services, widgets, activity aliases)
-keep class com.example.VaultApplication { *; }
-keep class com.example.MainActivity { *; }
-keep class com.example.data.background.VaultMaintenanceJobService { *; }
-keep class com.example.data.background.FarGallerySyncJobService { *; }
-keep class com.example.security.VaultLockTileService { *; }
-keep class com.example.widget.DisguiseGlanceWidgetProvider { *; }
