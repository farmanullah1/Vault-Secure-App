package com.example.core

import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

data class AppLanguageOption(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean
)

/**
 * Manages application locale wrapping and RTL layout direction for English ("en")
 * and Urdu ("ur"). Works across API 26–36 without requiring AppCompatActivity.
 */
object LocaleHelper {

    const val LANG_ENGLISH = "en"
    const val LANG_URDU = "ur"

    val SUPPORTED_OPTIONS: List<AppLanguageOption> = listOf(
        AppLanguageOption(
            code = LANG_ENGLISH,
            nativeName = "English",
            englishName = "English (LTR)",
            isRtl = false
        ),
        AppLanguageOption(
            code = LANG_URDU,
            nativeName = "اردو",
            englishName = "Urdu (Full RTL)",
            isRtl = true
        )
    )

    fun normalizeLanguageCode(code: String?): String {
        return if (code.equals(LANG_URDU, ignoreCase = true)) LANG_URDU else LANG_ENGLISH
    }

    fun isRtl(code: String?): Boolean = normalizeLanguageCode(code) == LANG_URDU

    fun wrapContext(base: Context, languageCode: String): Context {
        val normalized = normalizeLanguageCode(languageCode)
        val locale = Locale.Builder().setLanguage(normalized).build()
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    /**
     * Wraps [base] for Jetpack Compose LocalContext without stripping its underlying
     * Activity/FragmentActivity identity, preserving BiometricPrompt and window access.
     */
    fun wrapContextForComposition(base: Context, languageCode: String): Context {
        val localized = wrapContext(base, languageCode)
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = localized.resources
            override fun getAssets(): AssetManager = localized.assets
        }
    }

    fun applyPlatformAppLocale(context: Context, languageCode: String) {
        val normalized = normalizeLanguageCode(languageCode)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val lm = context.getSystemService(LocaleManager::class.java)
                lm?.applicationLocales = LocaleList.forLanguageTags(normalized)
            }
        }
    }
}
