package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.request.CachePolicy
import com.example.data.background.VaultMaintenanceScheduler
import com.example.security.SecureTempFiles
import com.example.security.VaultBlobCoilFetcher
import com.example.ui.thumbs.ThumbnailGenerator

class VaultApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        val guard = com.example.core.CrashGuard(this)
        guard.install()
        com.example.core.SafeMode.active = guard.shouldEnterSafeMode()
        // Immediately scrub any legacy plaintext thumbnail cache and orphaned scratch files on boot
        runCatching { ThumbnailGenerator(this).purgeAllLegacyPlaintextThumbs() }
        runCatching { SecureTempFiles.purgeOrphanedScratchFiles(cacheDir) }
        com.example.security.VaultCustomizationStore.install(this)
        com.example.security.VaultExpiryStore.install(this)
        com.example.security.DecoyStarterVaultStore.install(this)
        com.example.security.SmartCollectionsStore.install(this)
        com.example.security.VaultNotePinsStore.install(this)
        VaultMaintenanceScheduler.schedule(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .diskCachePolicy(CachePolicy.DISABLED)
            .respectCacheHeaders(false)
            .components {
                add(VaultBlobCoilFetcher.Factory(this@VaultApplication))
            }
            .crossfade(true)
            .build()
    }
}
