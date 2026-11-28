package de.mod.uhrakkuwidget

import android.content.Context
import android.graphics.Color

/** Einstellungen eines einzelnen Widgets (jedes Widget auf dem Startbildschirm hat eigene). */
data class Einstellungen(
    val hintergrundfarbe: Int = Color.BLACK,
    /** 0 = deckend, 100 = unsichtbar */
    val transparenz: Int = 0,
    val zeigerfarbe: Int = Color.WHITE,
    /** Farbe fuer Datum, Akkustand und Zifferblatt */
    val schriftfarbe: Int = Color.WHITE,
) {
    /** Deckkraft 0..255 fuer den Hintergrund */
    val hintergrundAlpha: Int get() = (255 * (100 - transparenz.coerceIn(0, 100))) / 100

    fun speichern(context: Context, widgetId: Int) {
        prefs(context).edit()
            .putInt(schluessel(widgetId, "hintergrund"), hintergrundfarbe)
            .putInt(schluessel(widgetId, "transparenz"), transparenz)
            .putInt(schluessel(widgetId, "zeiger"), zeigerfarbe)
            .putInt(schluessel(widgetId, "schrift"), schriftfarbe)
            .apply()
    }

    companion object {
        private const val DATEI = "widget_einstellungen"

        private fun prefs(context: Context) = context.getSharedPreferences(DATEI, Context.MODE_PRIVATE)
        private fun schluessel(widgetId: Int, name: String) = "w${widgetId}_$name"

        fun laden(context: Context, widgetId: Int): Einstellungen {
            val p = prefs(context)
            val s = Einstellungen()
            return Einstellungen(
                hintergrundfarbe = p.getInt(schluessel(widgetId, "hintergrund"), s.hintergrundfarbe),
                transparenz = p.getInt(schluessel(widgetId, "transparenz"), s.transparenz),
                zeigerfarbe = p.getInt(schluessel(widgetId, "zeiger"), s.zeigerfarbe),
                schriftfarbe = p.getInt(schluessel(widgetId, "schrift"), s.schriftfarbe),
            )
        }

        fun loeschen(context: Context, widgetIds: IntArray) {
            val p = prefs(context)
            val e = p.edit()
            for (id in widgetIds) p.all.keys.filter { it.startsWith("w${id}_") }.forEach { e.remove(it) }
            e.apply()
        }
    }
}
