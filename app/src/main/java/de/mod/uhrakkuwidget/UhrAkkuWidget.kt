package de.mod.uhrakkuwidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.widget.RemoteViews
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Widget mit analoger Uhr, Datum und Akkustand.
 *
 * Uhrzeit und Datum laufen von selbst (AnalogClock und TextClock im Layout).
 * Den Akkustand setzt dieser Provider: beim Anlegen, beim Tippen auf das Widget und
 * ueber einen sparsamen Alarm alle 5 Minuten, der das Geraet nicht aufweckt.
 * (ACTION_BATTERY_CHANGED kann seit Android 8 nicht mehr im Manifest empfangen werden.)
 * Farben und Transparenz kommen aus den Einstellungen des jeweiligen Widgets.
 */
class UhrAkkuWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        aktualisieren(context, manager, ids)
        alarmPlanen(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, optionen: Bundle) {
        // Groesse geaendert: Uhr wieder quadratisch und mittig ausrichten
        aktualisieren(context, manager, intArrayOf(id))
    }

    override fun onEnabled(context: Context) = alarmPlanen(context)

    override fun onDeleted(context: Context, ids: IntArray) = Einstellungen.loeschen(context, ids)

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

        /** Zeiger- und Zifferblattfarbe lassen sich erst ab Android 12 per RemoteViews setzen. */
        val farbigeZeigerMoeglich: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

        fun alleAktualisieren(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, UhrAkkuWidget::class.java))
            if (ids.isNotEmpty()) {
                aktualisieren(context, manager, ids)
                alarmPlanen(context)
            }
        }

        fun aktualisieren(context: Context, manager: AppWidgetManager, ids: IntArray) {
            for (id in ids) {
                val views = ansichtErstellen(context, Einstellungen.laden(context, id))
                quadratischAusrichten(context, views, manager.getAppWidgetOptions(id))
                views.setOnClickPendingIntent(android.R.id.background, aktualisierenIntent(context))
                manager.updateAppWidget(id, views)
            }
        }

        /** Baut das Widget mit den gegebenen Einstellungen (auch fuer die Vorschau in den Einstellungen). */
        fun ansichtErstellen(context: Context, e: Einstellungen): RemoteViews =
            RemoteViews(context.packageName, R.layout.widget_uhr).apply {
                setInt(R.id.hintergrund, "setColorFilter", e.hintergrundfarbe or 0xFF000000.toInt())
                setInt(R.id.hintergrund, "setImageAlpha", e.hintergrundAlpha)

                setTextColor(R.id.datum, e.schriftfarbe)
                setTextColor(R.id.akku, e.schriftfarbe)

                val prozent = akkuProzent(context)
                setTextViewText(
                    R.id.akku,
                    if (prozent in 0..100) "$prozent%" else context.getString(R.string.akku_unbekannt),
                )

                if (farbigeZeigerMoeglich) {
                    setIcon(R.id.uhr, "setHourHand", getoentesIcon(context, R.drawable.uhr_stundenzeiger, e.zeigerfarbe))
                    setIcon(R.id.uhr, "setMinuteHand", getoentesIcon(context, R.drawable.uhr_minutenzeiger, e.zeigerfarbe))
                    setIcon(R.id.uhr, "setDial", getoentesIcon(context, R.drawable.uhr_zifferblatt, e.schriftfarbe))
                }
            }

        private fun getoentesIcon(context: Context, res: Int, farbe: Int): Icon =
            Icon.createWithResource(context, res).setTint(farbe or 0xFF000000.toInt())

        /** Padding so setzen, dass Uhr und Texte in einem mittigen Quadrat liegen, egal wie gross das Widget ist. */
        private fun quadratischAusrichten(context: Context, views: RemoteViews, optionen: Bundle?) {
            optionen ?: return
            // Hochformat: Breite = MIN_WIDTH, Hoehe = MAX_HEIGHT (so dokumentiert fuer AppWidgetManager)
            val breiteDp = optionen.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            val hoeheDp = optionen.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
            if (breiteDp <= 0 || hoeheDp <= 0) return
            val dichte = context.resources.displayMetrics.density
            val rand = (6 * dichte).roundToInt()
            val breite = (breiteDp * dichte).roundToInt()
            val hoehe = (hoeheDp * dichte).roundToInt()
            val seite = min(breite, hoehe)
            val x = max(0, (breite - seite) / 2) + rand
            val y = max(0, (hoehe - seite) / 2) + rand
            views.setViewPadding(R.id.inhalt, x, y, x, y)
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
