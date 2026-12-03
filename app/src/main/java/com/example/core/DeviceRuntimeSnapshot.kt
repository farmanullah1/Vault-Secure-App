package com.example.core

import android.os.Build
import com.example.BuildConfig

data class DeviceRuntimeSnapshot(
    val appVersionName: String,
    val appVersionCode: Int,
    val deviceModel: String,
    val osVersion: String,
    val osApiLevel: Int
) {
    companion object {
        fun capture(): DeviceRuntimeSnapshot {
            val manufacturer = Build.MANUFACTURER.orEmpty().trim()
            val model = Build.MODEL.orEmpty().trim()
            val combinedModel = when {
                manufacturer.isEmpty() && model.isEmpty() -> "Unknown Device"
                model.startsWith(manufacturer, ignoreCase = true) -> model
                manufacturer.isEmpty() -> model
                else -> "$manufacturer $model"
            }
            val release = Build.VERSION.RELEASE.orEmpty().trim().ifEmpty { "Unknown" }
            return DeviceRuntimeSnapshot(
                appVersionName = BuildConfig.VERSION_NAME.ifBlank { "1.0" },
                appVersionCode = BuildConfig.VERSION_CODE,
                deviceModel = LogPrivacyScrubber.scrub(combinedModel, maxLength = 80),
                osVersion = release,
                osApiLevel = Build.VERSION.SDK_INT
            )
        }
    }
}
