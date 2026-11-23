package com.example.security

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R

/**
 * Publishes dynamic launcher shortcuts tailored strictly to the active DisguiseMode.
 * All shortcuts stay inside the cover utility (no vault terms, never bypass PIN/biometric auth).
 */
object DisguiseShortcutSync {

    const val EXTRA_COVER_ACTION = "extra_cover_action"

    private data class CoverShortcutSpec(
        val id: String,
        val shortLabel: String,
        val longLabel: String,
        val actionKey: String,
        val iconRes: Int
    )

    fun sync(context: Context) {
        runCatching {
            val sec = PinSecurityManager(context)
            if (!sec.isDisguiseShortcutSyncEnabled) {
                ShortcutManagerCompat.removeAllDynamicShortcuts(context)
                return
            }

            val mode = sec.disguiseMode
            val specs = when (mode) {
                DisguiseMode.CALCULATOR -> listOf(
                    CoverShortcutSpec(
                        id = "shortcut_calc_converter",
                        shortLabel = "Unit Converter",
                        longLabel = "Open Unit Converter",
                        actionKey = "calc_converter",
                        iconRes = R.mipmap.ic_launcher_calculator
                    ),
                    CoverShortcutSpec(
                        id = "shortcut_calc_history",
                        shortLabel = "History Tape",
                        longLabel = "View Calculation History",
                        actionKey = "calc_history",
                        iconRes = R.mipmap.ic_launcher_calculator
                    )
                )
                DisguiseMode.CLOCK -> listOf(
                    CoverShortcutSpec(
                        id = "shortcut_clock_timer",
                        shortLabel = "Quick Timer",
                        longLabel = "Open Countdown Timer",
                        actionKey = "clock_timer",
                        iconRes = R.mipmap.ic_launcher_clock
                    ),
                    CoverShortcutSpec(
                        id = "shortcut_clock_stopwatch",
                        shortLabel = "Stopwatch",
                        longLabel = "Open Lap Stopwatch",
                        actionKey = "clock_stopwatch",
                        iconRes = R.mipmap.ic_launcher_clock
                    )
                )
                DisguiseMode.NOTES -> listOf(
                    CoverShortcutSpec(
                        id = "shortcut_notes_new",
                        shortLabel = "New Note",
                        longLabel = "Create Quick Note",
                        actionKey = "notes_new",
                        iconRes = R.mipmap.ic_launcher_notes
                    )
                )
                DisguiseMode.WEATHER -> listOf(
                    CoverShortcutSpec(
                        id = "shortcut_weather_city",
                        shortLabel = "Switch City",
                        longLabel = "Change Weather Location",
                        actionKey = "weather_city",
                        iconRes = R.mipmap.ic_launcher_weather
                    )
                )
                DisguiseMode.SIM_SERVICE -> listOf(
                    CoverShortcutSpec(
                        id = "shortcut_sim_codes",
                        shortLabel = "Carrier Info",
                        longLabel = "Open SIM Utility",
                        actionKey = "sim_helpline",
                        iconRes = R.mipmap.ic_launcher
                    )
                )
            }

            val shortcuts = specs.map { spec ->
                val intent = Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(EXTRA_COVER_ACTION, spec.actionKey)
                }
                ShortcutInfoCompat.Builder(context, spec.id)
                    .setShortLabel(spec.shortLabel)
                    .setLongLabel(spec.longLabel)
                    .setIcon(IconCompat.createWithResource(context, spec.iconRes))
                    .setIntent(intent)
                    .build()
            }
            ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
        }
    }
}
