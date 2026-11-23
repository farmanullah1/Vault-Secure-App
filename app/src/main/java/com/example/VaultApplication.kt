package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.data.background.VaultMaintenanceScheduler
import com.example.security.VaultBlobCoilFetcher

class VaultApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        VaultMaintenanceScheduler.schedule(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VaultBlobCoilFetcher.Factory(this@VaultApplication))
            }
            .crossfade(true)
            .build()
    }
}
