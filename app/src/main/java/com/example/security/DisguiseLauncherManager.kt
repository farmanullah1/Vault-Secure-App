package com.example.security

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Dynamic disguise launcher switcher.
 * Enables the corresponding activity-alias and disables non-active aliases
 * to camouflage the app title and launcher icon on the Android Home Screen.
 */
object DisguiseLauncherManager {

    val ALIAS_MAP = mapOf(
        DisguiseMode.SIM_SERVICE to "com.example.AliasSimService",
        DisguiseMode.CALCULATOR to "com.example.AliasCalculator",
        DisguiseMode.NOTES to "com.example.AliasNotes",
        DisguiseMode.WEATHER to "com.example.AliasWeather",
        DisguiseMode.CLOCK to "com.example.AliasClock"
    )

    fun applyDisguise(context: Context, mode: DisguiseMode) {
        val pm = context.packageManager
        val packageName = context.packageName
        val targetAlias = ALIAS_MAP[mode] ?: "com.example.AliasSimService"

        // Guarantee base target activity stays enabled before toggling launcher aliases
        runCatching {
            val mainComp = ComponentName(packageName, "com.example.MainActivity")
            if (pm.getComponentEnabledSetting(mainComp) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                pm.setComponentEnabledSetting(
                    mainComp,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }

        ALIAS_MAP.values.forEach { aliasName ->
            val comp = ComponentName(packageName, aliasName)
            val desiredState = if (aliasName == targetAlias) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            try {
                if (pm.getComponentEnabledSetting(comp) != desiredState) {
                    pm.setComponentEnabledSetting(
                        comp,
                        desiredState,
                        PackageManager.DONT_KILL_APP
                    )
                }
            } catch (e: Exception) {
                // Silently swallow in sandbox or testing environments
            }
        }
        DisguiseShortcutSync.sync(context)
        com.example.widget.DisguiseGlanceWidgetProvider.updateAll(context)
    }
}
