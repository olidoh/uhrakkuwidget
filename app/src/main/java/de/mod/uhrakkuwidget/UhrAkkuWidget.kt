package de.mod.uhrakkuwidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Icon
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.widget.RemoteViews
import java.util.Calendar

/**
 * Widget mit analoger Uhr, Datum und Akkustand.
 *
 * Die Zeiger laufen von selbst (AnalogClock im Layout).
 * Zifferblatt, Datum, Akkustand und Ladesymbol zeichnet Zifferblatt.kt als ein Bild; das Bild erneuert dieser Provider:
 * - beim Anlegen, beim Tippen auf das Widget und bei Zeit-/Zeitzonen-/Sprachwechsel,
 * - ueber einen Alarm, der das Geraet nicht aufweckt: jede Minute beim Laden, sonst alle 5 Minuten,
 * - ueber einen Alarm kurz nach Mitternacht (neues Datum),
 * - ueber einen Job, der beim Einstecken des Ladegeraets startet (LadenJob).
 * (ACTION_BATTERY_CHANGED und ACTION_POWER_CONNECTED kann man seit Android 8 nicht mehr im Manifest empfangen.)
 * Farben und Transparenz kommen aus den Einstellungen des jeweiligen Widgets.
 */
class UhrAkkuWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        aktualisieren(context, manager, ids)
        weiterPlanen(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, optionen: Bundle) {
        // Groesse geaendert: neu zeichnen (Zifferblatt und Zeiger passen sich selbst mittig ein)
        aktualisieren(context, manager, intArrayOf(id))
    }

    override fun onEnabled(context: Context) = weiterPlanen(context)

    override fun onDeleted(context: Context, ids: IntArray) = Einstellungen.loeschen(context, ids)

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.let {
            it.cancel(aktualisierenIntent(context))
            it.cancel(aktualisierenIntent(context, ANFRAGE_MITTERNACHT))
        }
        LadenJob.abbrechen(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            AKTION_AKTUALISIEREN, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_LOCALE_CHANGED,
            -> alleAktualisieren(context)
            else -> super.onReceive(context, intent)
        }
    }

    companion object {
        const val AKTION_AKTUALISIEREN = "de.mod.uhrakkuwidget.AKTUALISIEREN"
        private const val INTERVALL_MS = 5 * 60 * 1000L
        private const val INTERVALL_LADEN_MS = 60 * 1000L
        private const val ANFRAGE_TAKT = 0
        private const val ANFRAGE_MITTERNACHT = 1

        /** Die Zeigerfarbe laesst sich erst ab Android 12 per RemoteViews setzen. */
        val farbigeZeigerMoeglich: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

        fun alleAktualisieren(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, UhrAkkuWidget::class.java))
            if (ids.isNotEmpty()) {
                aktualisieren(context, manager, ids)
                weiterPlanen(context)
            }
        }

        fun aktualisieren(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val akku = akkuLesen(context)
            for (id in ids) {
                val views = ansichtErstellen(context, Einstellungen.laden(context, id), akku)
                views.setOnClickPendingIntent(android.R.id.background, aktualisierenIntent(context))
                manager.updateAppWidget(id, views)
            }
        }

        /** Baut das Widget mit den gegebenen Einstellungen (auch fuer die Vorschau in den Einstellungen). */
        fun ansichtErstellen(context: Context, e: Einstellungen, akku: Akku = akkuLesen(context)): RemoteViews =
            RemoteViews(context.packageName, R.layout.widget_uhr).apply {
                setInt(R.id.hintergrund, "setColorFilter", e.hintergrundfarbe or 0xFF000000.toInt())
                setInt(R.id.hintergrund, "setImageAlpha", e.hintergrundAlpha)

                val akkuText = if (akku.prozent in 0..100) "${akku.prozent}%" else context.getString(R.string.akku_unbekannt)
                setImageViewBitmap(R.id.zifferblatt, Zifferblatt.zeichnen(e.schriftfarbe or 0xFF000000.toInt(), akkuText, akku.amLadegeraet))
                setContentDescription(
                    R.id.zifferblatt,
                    if (akku.amLadegeraet) context.getString(R.string.akku_laedt_beschreibung, akkuText) else akkuText,
                )

                if (farbigeZeigerMoeglich) {
                    setIcon(R.id.uhr, "setHourHand", getoentesIcon(context, R.drawable.uhr_stundenzeiger, e.zeigerfarbe))
                    setIcon(R.id.uhr, "setMinuteHand", getoentesIcon(context, R.drawable.uhr_minutenzeiger, e.zeigerfarbe))
                }
            }

        private fun getoentesIcon(context: Context, res: Int, farbe: Int): Icon =
            Icon.createWithResource(context, res).setTint(farbe or 0xFF000000.toInt())

        /** Akkustand in Prozent (-1 = unbekannt) und ob ein Ladegeraet angeschlossen ist. */
        data class Akku(val prozent: Int, val amLadegeraet: Boolean)

        fun akkuLesen(context: Context): Akku {
            // Klebriger Broadcast: registerReceiver(null, …) liest nur den letzten Stand, ohne etwas anzumelden.
            val status = context.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val eingesteckt = (status?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
            var prozent = context.getSystemService(BatteryManager::class.java)
                ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            if (prozent !in 0..100 && status != null) {
                val stand = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val skala = status.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (stand >= 0 && skala > 0) prozent = stand * 100 / skala
            }
            return Akku(prozent, eingesteckt)
        }

        /** Naechste Aktualisierungen planen: Takt (beim Laden kuerzer), Mitternacht und Lade-Job. */
        private fun weiterPlanen(context: Context) {
            val alarm = context.getSystemService(AlarmManager::class.java) ?: return
            val laedt = akkuLesen(context).amLadegeraet
            // Ungenau und ohne Aufwecken: kostet praktisch keinen Akku, braucht keine Sonderberechtigung.
            // Einmal-Alarm statt Wiederholung, damit der Takt sich nach dem Ladezustand richtet.
            val takt = if (laedt) INTERVALL_LADEN_MS else INTERVALL_MS
            alarm.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + takt, aktualisierenIntent(context))

            // Datum: kurz nach Mitternacht neu zeichnen (Fenster 1 Minute, ohne Aufwecken)
            val mitternacht = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 1)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            alarm.setWindow(AlarmManager.RTC, mitternacht, 60_000L, aktualisierenIntent(context, ANFRAGE_MITTERNACHT))

            // Nicht am Ladegeraet: Job bereithalten, der beim Einstecken sofort aktualisiert.
            // Am Ladegeraet erkennt der Minutentakt das Abstecken.
            if (laedt) LadenJob.abbrechen(context) else LadenJob.planen(context)
        }

        private fun aktualisierenIntent(context: Context, anfrage: Int = ANFRAGE_TAKT): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                anfrage,
                Intent(context, UhrAkkuWidget::class.java).setAction(AKTION_AKTUALISIEREN),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }
}
