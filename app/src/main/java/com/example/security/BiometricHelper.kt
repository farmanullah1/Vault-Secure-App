package com.example.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.core.DiagLog

object BiometricHelper {

    private const val ALLOWED_ANY_BIOMETRIC =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

    fun isBiometricAvailable(context: Context): Boolean {
        return runCatching {
            val biometricManager = BiometricManager.from(context)
            biometricManager.canAuthenticate(ALLOWED_ANY_BIOMETRIC) == BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
    }

    fun getHardwareMode(context: Context): BiometricHardwareMode {
        return runCatching {
            BiometricCryptoManager.inspectHardwareMode(context)
        }.getOrDefault(BiometricHardwareMode.UNAVAILABLE)
    }

    fun showBiometricPrompt(
        activity: FragmentActivity,
        title: String = "Authenticate",
        subtitle: String = "Verify your fingerprint or face to proceed",
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        onFallbackToPin: () -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onFallbackToPin()
            return
        }

        val mode = getHardwareMode(activity)
        if (mode == BiometricHardwareMode.INVALIDATED_NEEDS_PIN) {
            onError("Biometric enrollment changed. Enter your Master PIN to re-enable biometrics.")
            onFallbackToPin()
            return
        }

        val cryptoObject = runCatching { BiometricCryptoManager.createCryptoObject(activity) }.getOrNull()
        val executor = ContextCompat.getMainExecutor(activity)

        val prompt = runCatching {
            BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    val verified = if (cryptoObject != null) {
                        BiometricCryptoManager.verifyAuthenticatedCryptoResult(activity, result)
                    } else {
                        true
                    }
                    if (verified) {
                        onSuccess()
                    } else {
                        onError("Hardware biometric key invalidated. Verify with Master PIN.")
                        onFallbackToPin()
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NO_BIOMETRICS ||
                        errorCode == BiometricPrompt.ERROR_HW_NOT_PRESENT ||
                        errorCode == BiometricPrompt.ERROR_HW_UNAVAILABLE
                    ) {
                        onFallbackToPin()
                    } else {
                        onError(errString.toString())
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                }
            })
        }.getOrElse { t ->
            DiagLog.w("Biometric", "BiometricPrompt init failed: ${t.javaClass.simpleName}")
            onError("Biometric prompt unavailable on this device state.")
            onFallbackToPin()
            return
        }

        val promptInfo = runCatching {
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title.ifBlank { "Authenticate" })
                .setSubtitle(
                    if (cryptoObject != null) "$subtitle • Keystore Bound" else subtitle
                )
                .setNegativeButtonText("Use PIN")
                .setAllowedAuthenticators(
                    if (cryptoObject != null) {
                        BiometricManager.Authenticators.BIOMETRIC_STRONG
                    } else {
                        ALLOWED_ANY_BIOMETRIC
                    }
                )
                .build()
        }.getOrElse { t ->
            DiagLog.w("Biometric", "PromptInfo build failed: ${t.javaClass.simpleName}")
            onFallbackToPin()
            return
        }

        runCatching {
            if (cryptoObject != null) {
                prompt.authenticate(promptInfo, cryptoObject)
            } else {
                prompt.authenticate(promptInfo)
            }
        }.onFailure { t ->
            DiagLog.w("Biometric", "prompt.authenticate failed: ${t.javaClass.simpleName}")
            onError(t.message ?: "Unable to launch biometric prompt.")
            onFallbackToPin()
        }
    }
}
