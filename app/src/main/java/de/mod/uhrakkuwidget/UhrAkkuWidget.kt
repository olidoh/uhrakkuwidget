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

/**
 * Widget mit analoger Uhr, Datum und Akkustand.
 *
 * Die Zeiger laufen von selbst (AnalogClock im Layout).
 * Zifferblatt, Datum und Akkustand zeichnet Zifferblatt.kt als ein Bild; das Bild erneuert dieser Provider: beim Anlegen, nach den Einstellungen und
 * ueber einen sparsamen Alarm alle 5 Minuten, der das Geraet nicht aufweckt.
 * (ACTION_BATTERY_CHANGED kann seit Android 8 nicht mehr im Manifest empfangen werden.)
 * Farben und Transparenz kommen aus den Einstellungen des jeweiligen Widgets; Tippen auf das Widget oeffnet sie.
 */
class UhrAkkuWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        aktualisieren(context, manager, ids)
        alarmPlanen(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, optionen: Bundle) {
        // Groesse geaendert: neu zeichnen (Zifferblatt und Zeiger passen sich selbst mittig ein)
        aktualisieren(context, manager, intArrayOf(id))
    }

    override fun onEnabled(context: Context) = alarmPlanen(context)

    override fun onDeleted(context: Context, ids: IntArray) = Einstellungen.loeschen(context, ids)

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(aktualisierenIntent(context))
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

        /** Die Zeigerfarbe laesst sich erst ab Android 12 per RemoteViews setzen. */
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
                // Tippen oeffnet die Einstellungen dieses Widgets (funktioniert mit jedem Startbildschirm)
                views.setOnClickPendingIntent(android.R.id.background, einstellungenIntent(context, id))
                manager.updateAppWidget(id, views)
            }
        }

        /** Baut das Widget mit den gegebenen Einstellungen (auch fuer die Vorschau in den Einstellungen). */
        fun ansichtErstellen(context: Context, e: Einstellungen): RemoteViews =
            RemoteViews(context.packageName, R.layout.widget_uhr).apply {
                setInt(R.id.hintergrund, "setColorFilter", e.hintergrundfarbe or 0xFF000000.toInt())
                setInt(R.id.hintergrund, "setImageAlpha", e.hintergrundAlpha)

                val prozent = akkuProzent(context)
                val akkuText = if (prozent in 0..100) "$prozent%" else context.getString(R.string.akku_unbekannt)
                setImageViewBitmap(R.id.zifferblatt, Zifferblatt.zeichnen(e.schriftfarbe or 0xFF000000.toInt(), akkuText))

                if (farbigeZeigerMoeglich) {
                    setIcon(R.id.uhr, "setHourHand", getoentesIcon(context, R.drawable.uhr_stundenzeiger, e.zeigerfarbe))
                    setIcon(R.id.uhr, "setMinuteHand", getoentesIcon(context, R.drawable.uhr_minutenzeiger, e.zeigerfarbe))
                }
            }

        private fun getoentesIcon(context: Context, res: Int, farbe: Int): Icon =
            Icon.createWithResource(context, res).setTint(farbe or 0xFF000000.toInt())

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

        fun einstellungenOeffnen(context: Context, widgetId: Int): Intent =
            Intent(context, EinstellungenActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                // eindeutige Daten, damit jedes Widget seinen eigenen PendingIntent bekommt
                .setData(android.net.Uri.parse("uhrakkuwidget://einstellungen/$widgetId"))

        private fun einstellungenIntent(context: Context, widgetId: Int): PendingIntent =
            PendingIntent.getActivity(
                context,
                widgetId,
                einstellungenOeffnen(context, widgetId).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        private fun aktualisierenIntent(context: Context): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, UhrAkkuWidget::class.java).setAction(AKTION_AKTUALISIEREN),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }
}
