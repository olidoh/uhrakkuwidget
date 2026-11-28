package de.mod.uhrakkuwidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.SystemClock
import android.widget.RemoteViews

/**
 * Widget mit analoger Uhr, Datum und Akkustand.
 *
 * Uhrzeit und Datum laufen von selbst (AnalogClock und TextClock im Layout).
 * Den Akkustand setzt dieser Provider: beim Anlegen, beim Tippen auf das Widget und
 * ueber einen sparsamen Alarm alle 5 Minuten, der das Geraet nicht aufweckt.
 * (ACTION_BATTERY_CHANGED kann seit Android 8 nicht mehr im Manifest empfangen werden.)
 */
class UhrAkkuWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        aktualisieren(context, manager, ids)
        alarmPlanen(context)
    }

    override fun onEnabled(context: Context) = alarmPlanen(context)

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(aktualisierenIntent(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            AKTION_AKTUALISIEREN, Intent.ACTION_MY_PACKAGE_REPLACED -> alleAktualisieren(context)
            else -> super.onReceive(context, intent)
        }
    }

    companion object {
        const val AKTION_AKTUALISIEREN = "de.mod.uhrakkuwidget.AKTUALISIEREN"
        private const val INTERVALL_MS = 5 * 60 * 1000L

        fun alleAktualisieren(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, UhrAkkuWidget::class.java))
            if (ids.isNotEmpty()) {
                aktualisieren(context, manager, ids)
                alarmPlanen(context)
            }
        }

        private fun aktualisieren(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val prozent = akkuProzent(context)
            val text = if (prozent in 0..100) "$prozent%" else context.getString(R.string.akku_unbekannt)
            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_uhr).apply {
                    setTextViewText(R.id.akku, text)
                    setOnClickPendingIntent(android.R.id.background, aktualisierenIntent(context))
                }
                manager.updateAppWidget(id, views)
            }
        }

        private fun akkuProzent(context: Context): Int =
            context.getSystemService(BatteryManager::class.java)
                ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1

        private fun alarmPlanen(context: Context) {
            val alarm = context.getSystemService(AlarmManager::class.java) ?: return
            // Ungenau und ohne Aufwecken: kostet praktisch keinen Akku, braucht keine Sonderberechtigung.
            alarm.setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + INTERVALL_MS,
                INTERVALL_MS,
                aktualisierenIntent(context),
            )
        }

        private fun aktualisierenIntent(context: Context): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, UhrAkkuWidget::class.java).setAction(AKTION_AKTUALISIEREN),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }
}
