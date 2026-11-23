package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.prefs.MiniAppStateStore
import com.example.security.DisguiseMode
import com.example.security.DisguiseShortcutSync
import com.example.security.PinSecurityManager

/**
 * Home Screen Disguise Widget showing cover utility telemetry (Clock alarms, Weather, Notes count,
 * Calculator history, or SIM status) with zero vault hints and cover-safe quick actions.
 */
class DisguiseGlanceWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateAppWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            updateAll(context)
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH"

        fun updateAll(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val component = ComponentName(context, DisguiseGlanceWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                ids.forEach { id ->
                    updateAppWidget(context, manager, id)
                }
            }
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val sec = PinSecurityManager(context)
            val store = MiniAppStateStore(context)
            val mode = sec.disguiseMode

            val views = RemoteViews(context.packageName, R.layout.widget_disguise_glance)

            var title = "SIM Utility"
            var subtitle = "Carrier Tools Ready"
            var btnLabel = "Open"
            var iconRes = R.mipmap.ic_launcher
            var coverAction: String? = null

            when (mode) {
                DisguiseMode.CLOCK -> {
                    iconRes = R.mipmap.ic_launcher_clock
                    title = "Desk Clock"
                    val alarms = store.getClockAlarms().filter { it.isEnabled }
                    subtitle = if (alarms.isNotEmpty()) {
                        val first = alarms.first()
                        "Next: ${first.displayTime12} ${first.period} • ${first.label}"
                    } else {
                        "No active alarms"
                    }
                    btnLabel = "Timer"
                    coverAction = "clock_timer"
                }
                DisguiseMode.WEATHER -> {
                    iconRes = R.mipmap.ic_launcher_weather
                    val cities = store.getCustomWeatherCities() + MiniAppStateStore.PRESET_CITIES
                    val selectedName = store.selectedWeatherCityName
                    val city = cities.find { it.name.equals(selectedName, ignoreCase = true) }
                        ?: MiniAppStateStore.PRESET_CITIES.first()
                    val useF = store.weatherUseFahrenheit
                    val tempDisplay = if (useF) "${(city.baseTempC * 9 / 5) + 32}°F" else "${city.baseTempC}°C"
                    title = city.name
                    subtitle = "$tempDisplay • ${city.condition}"
                    btnLabel = "Cities"
                    coverAction = "weather_city"
                }
                DisguiseMode.NOTES -> {
                    iconRes = R.mipmap.ic_launcher_notes
                    val notes = store.getDecoyNotes()
                    title = "My Notes"
                    val pinned = notes.firstOrNull { it.isPinned } ?: notes.firstOrNull()
                    subtitle = if (pinned != null) {
                        "${notes.size} notes • ${pinned.title}"
                    } else {
                        "Tap to write a note"
                    }
                    btnLabel = "New"
                    coverAction = "notes_new"
                }
                DisguiseMode.CALCULATOR -> {
                    iconRes = R.mipmap.ic_launcher_calculator
                    val history = store.getCalcHistory()
                    title = "Calculator"
                    subtitle = history.firstOrNull()?.let { "${it.expression} = ${it.result}" }
                        ?: "Scientific & Unit Tools"
                    btnLabel = "Units"
                    coverAction = "calc_converter"
                }
                DisguiseMode.SIM_SERVICE -> {
                    iconRes = R.mipmap.ic_launcher
                    title = "SIM Service"
                    subtitle = "Jazz & Zong Carrier Info"
                    btnLabel = "Open"
                    coverAction = null
                }
            }

            views.setImageViewResource(R.id.widget_icon, iconRes)
            views.setTextViewText(R.id.widget_title, title)
            views.setTextViewText(R.id.widget_subtitle, subtitle)
            views.setTextViewText(R.id.widget_action_btn, btnLabel)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val rootPending = PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 1,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, rootPending)

            val actionIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (coverAction != null) {
                    putExtra(DisguiseShortcutSync.EXTRA_COVER_ACTION, coverAction)
                }
            }
            val btnPending = PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 2,
                actionIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_action_btn, btnPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
