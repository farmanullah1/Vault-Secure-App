package com.example.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.fragment.app.FragmentActivity

/**
 * Safely unwraps wrapped contexts (e.g., locale or theme ContextWrappers)
 * to retrieve the hosting [Activity], or null if this context is non-UI.
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext?.findActivity()
    else -> null
}

/**
 * Safely unwraps wrapped contexts to retrieve the hosting [FragmentActivity]
 * required by Jetpack [androidx.biometric.BiometricPrompt].
 */
tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext?.findFragmentActivity()
    else -> null
}
