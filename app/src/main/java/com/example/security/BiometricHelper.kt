package com.example.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometricHelper {

    fun isBiometricAvailable(context: Context): Boolean {
        val biometricManager = BiometricManager.from(context)
        val canAuth = biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        return canAuth == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun getHardwareMode(context: Context): BiometricHardwareMode {
        return BiometricCryptoManager.inspectHardwareMode(context)
    }

    fun showBiometricPrompt(
        activity: FragmentActivity,
        title: String = "Authenticate",
        subtitle: String = "Verify your fingerprint or face to proceed",
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        onFallbackToPin: () -> Unit
    ) {
        val mode = BiometricCryptoManager.inspectHardwareMode(activity)
        if (mode == BiometricHardwareMode.INVALIDATED_NEEDS_PIN) {
            onError("Biometric enrollment changed. Enter your Master PIN to re-enable biometrics.")
            onFallbackToPin()
            return
        }

        val cryptoObject = BiometricCryptoManager.createCryptoObject(activity)
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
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
                if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON || errorCode == BiometricPrompt.ERROR_USER_CANCELED) {
                    onFallbackToPin()
                } else {
                    onError(errString.toString())
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
            }
        })

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(
                if (cryptoObject != null) "$subtitle • Keystore Bound" else subtitle
            )
            .setNegativeButtonText("Use PIN")
        if (cryptoObject != null) {
            builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        }
        val promptInfo = builder.build()

        if (cryptoObject != null) {
            prompt.authenticate(promptInfo, cryptoObject)
        } else {
            prompt.authenticate(promptInfo)
        }
    }
}
