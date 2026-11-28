package de.mod.uhrakkuwidget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Zeichnet Zifferblatt (Ring + 12 Striche), Datum und Akkustand als ein quadratisches Bild.
 * Alle Masse sind relativ zum Radius, darum sitzen Datum und Akkustand bei jeder Groesse an derselben Stelle.
 * Koordinaten wie in den Zeiger-Grafiken: 200 x 200 Einheiten, Mitte 100/100, Ring-Radius 92.
 */
object Zifferblatt {
    private const val PIXEL = 600
    private const val EINHEITEN = 200f
    private const val RADIUS = 92f
    private const val STRICH = 11f
    private const val LINIE = 1.6f

    // Lage und Groesse der Texte, gemessen am Original-Widget (Anteil vom Radius)
    private const val DATUM_MITTE = -0.43f
    private const val AKKU_MITTE = 0.64f
    private const val TEXT_GROESSE = 0.22f
    private const val TEXT_MAX_BREITE = 1.25f

    fun zeichnen(farbe: Int, akkuText: String, jetzt: Date = Date()): Bitmap {
        val bild = Bitmap.createBitmap(PIXEL, PIXEL, Bitmap.Config.ARGB_8888)
        val c = Canvas(bild)
        val s = PIXEL / EINHEITEN
        c.scale(s, s)
        val m = EINHEITEN / 2

        val stift = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = farbe
            style = Paint.Style.STROKE
            strokeWidth = LINIE
            strokeCap = Paint.Cap.ROUND
        }
        c.drawCircle(m, m, RADIUS, stift)
        for (i in 0 until 12) {
            val w = Math.toRadians(i * 30.0)
            val sx = sin(w).toFloat()
            val cy = -cos(w).toFloat()
            c.drawLine(m + RADIUS * sx, m + RADIUS * cy, m + (RADIUS - STRICH) * sx, m + (RADIUS - STRICH) * cy, stift)
        }

        val schrift = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = farbe
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT
        }
        val datum = SimpleDateFormat("EE, d MMM", Locale.getDefault()).format(jetzt)
        text(c, schrift, datum, m, m + DATUM_MITTE * RADIUS)
        text(c, schrift, akkuText, m, m + AKKU_MITTE * RADIUS)
        return bild
    }

    /** Text waagerecht und senkrecht mittig auf (x, y); zu lange Texte werden verkleinert. */
    private fun text(c: Canvas, p: Paint, t: String, x: Float, y: Float) {
        p.textSize = TEXT_GROESSE * RADIUS
        val breite = p.measureText(t)
        val max = TEXT_MAX_BREITE * RADIUS
        if (breite > max) p.textSize *= max / breite
        val fm = p.fontMetrics
        c.drawText(t, x, y - (fm.ascent + fm.descent) / 2, p)
    }
}
