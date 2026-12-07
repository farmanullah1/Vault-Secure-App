package com.example

import android.content.Context
import android.content.ContextWrapper
import androidx.fragment.app.FragmentActivity
import androidx.test.core.app.ApplicationProvider
import com.example.core.LocaleHelper
import com.example.core.findActivity
import com.example.core.findFragmentActivity
import com.example.security.BiometricHardwareMode
import com.example.security.BiometricHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CrashHardeningRegressionTest {

    @Test
    fun contextUnwrappingFindsHostActivityThroughLocaleWrappers() {
        val activity = Robolectric.buildActivity(FragmentActivity::class.java).setup().get()
        val urduCompositionCtx = LocaleHelper.wrapContextForComposition(activity, LocaleHelper.LANG_URDU)
        val nestedWrapper = ContextWrapper(ContextWrapper(urduCompositionCtx))

        assertSame(activity, nestedWrapper.findActivity())
        assertSame(activity, nestedWrapper.findFragmentActivity())
        assertEquals("ur", urduCompositionCtx.resources.configuration.locales[0].language)

        val appCtx = ApplicationProvider.getApplicationContext<Context>()
        assertNull(appCtx.findActivity())
        assertNull(appCtx.findFragmentActivity())
    }

    @Test
    fun biometricHelperFallsBackSafelyWhenFinishingOrUnavailable() {
        val controller = Robolectric.buildActivity(FragmentActivity::class.java).setup()
        val activity = controller.get()

        // Must never throw when probing availability or hardware mode under Robolectric
        BiometricHelper.isBiometricAvailable(activity)
        val hardwareMode = BiometricHelper.getHardwareMode(activity)
        assertNotNull(hardwareMode)
        assertTrue(hardwareMode in BiometricHardwareMode.entries)

        activity.finish()
        val fellBack = AtomicBoolean(false)
        BiometricHelper.showBiometricPrompt(
            activity = activity,
            onSuccess = {},
            onError = {},
            onFallbackToPin = { fellBack.set(true) }
        )
        assertTrue("Finishing activity must invoke PIN fallback instead of throwing", fellBack.get())
    }

    @Test
    fun sourceHardeningInvariantsRemainIntact() {
        val pdfControllerSrc = File("src/main/java/com/example/ui/screens/pdf/SerializedPdfController.kt").readText()
        assertTrue(pdfControllerSrc.contains("mutex.withLock"))
        assertTrue(pdfControllerSrc.contains("@Volatile"))
        assertTrue(pdfControllerSrc.contains("closeAsync()"))
        assertTrue(pdfControllerSrc.contains("runCatching { renderer.close() }"))

        val pdfViewerSrc = File("src/main/java/com/example/ui/screens/PdfViewerScreen.kt").readText()
        assertTrue(pdfViewerSrc.contains("SerializedPdfController"))
        assertTrue(pdfViewerSrc.contains("pdfController?.closeAsync()"))

        val zipSrc = File("src/main/java/com/example/ui/screens/filemanager/ZipArchiveViewerScreen.kt").readText()
        assertTrue(
            "ZipArchiveViewerScreen must use unique index+name LazyColumn keys",
            zipSrc.contains("itemsIndexed(") && zipSrc.contains("\${idx}_\${entry.name}_\${entry.isDirectory}")
        )

        val cameraSrc = File("src/main/java/com/example/ui/screens/PrivateCameraScreen.kt").readText()
        assertTrue(cameraSrc.contains("hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)"))
        assertTrue(cameraSrc.contains("hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)"))
        assertTrue(cameraSrc.contains("hasFlashUnit()"))
    }
}
