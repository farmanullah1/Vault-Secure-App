package com.example.security

import android.os.Build
import java.util.Locale

/**
 * Decides whether `WindowManager.LayoutParams.FLAG_SECURE` should be applied.
 * Physical devices and all release builds always keep `FLAG_SECURE` enabled
 * when the user preference is on; only debug builds running inside a known
 * emulator/streaming VM bypass it so SurfaceFlinger does not black out the preview.
 */
object EmulatorSecurityPolicy {

    fun shouldApplyFlagSecure(
        userPreferenceEnabled: Boolean,
        isDebugBuild: Boolean,
        fingerprint: String = Build.FINGERPRINT.orEmpty(),
        model: String = Build.MODEL.orEmpty(),
        hardware: String = Build.HARDWARE.orEmpty(),
        product: String = Build.PRODUCT.orEmpty(),
        manufacturer: String = Build.MANUFACTURER.orEmpty()
    ): Boolean {
        if (!userPreferenceEnabled) return false
        if (!isDebugBuild) return true
        return !isRunningInEmulator(
            fingerprint = fingerprint,
            model = model,
            hardware = hardware,
            product = product,
            manufacturer = manufacturer
        )
    }

    fun isRunningInEmulator(
        fingerprint: String = Build.FINGERPRINT.orEmpty(),
        model: String = Build.MODEL.orEmpty(),
        hardware: String = Build.HARDWARE.orEmpty(),
        product: String = Build.PRODUCT.orEmpty(),
        manufacturer: String = Build.MANUFACTURER.orEmpty()
    ): Boolean {
        val fp = fingerprint.lowercase(Locale.ROOT)
        val mdl = model.lowercase(Locale.ROOT)
        val hw = hardware.lowercase(Locale.ROOT)
        val prod = product.lowercase(Locale.ROOT)
        val mfr = manufacturer.lowercase(Locale.ROOT)
        return fp.startsWith("generic") ||
            fp.startsWith("unknown") ||
            fp.contains("emulator") ||
            fp.contains("cuttlefish") ||
            (fp.contains("test-keys") && (prod.contains("sdk") || prod.contains("cf_"))) ||
            mdl.contains("google_sdk") ||
            mdl.contains("emulator") ||
            mdl.contains("android sdk built for") ||
            mdl.contains("cuttlefish") ||
            hw.contains("goldfish") ||
            hw.contains("ranchu") ||
            hw.contains("cutf_cvm") ||
            hw.contains("vsoc") ||
            prod.contains("sdk_gphone") ||
            prod.contains("sdk_google") ||
            prod.contains("emulator") ||
            prod.contains("simulator") ||
            prod.contains("vbox") ||
            prod.contains("cf_x86") ||
            prod.contains("aosp_cf") ||
            mfr.contains("genymotion")
    }
}
