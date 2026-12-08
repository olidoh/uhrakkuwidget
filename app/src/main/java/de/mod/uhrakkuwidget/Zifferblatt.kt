package de.mod.uhrakkuwidget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Zeichnet Zifferblatt (Ring + 12 Striche), Datum und Akkustand als ein quadratisches Bild.
 * Haengt das Geraet am Ladegeraet, steht links neben dem Akkustand ein kleiner Blitz.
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
    private const val BLITZ_HOEHE = 0.95f
    private const val BLITZ_SEITENVERHAELTNIS = 0.62f

    fun zeichnen(farbe: Int, akkuText: String, laedt: Boolean = false, jetzt: Date = Date()): Bitmap {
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
        val akkuY = m + AKKU_MITTE * RADIUS
        if (laedt) {
            // Blitz und Text gemeinsam mittig: Text um eine halbe Blitzbreite nach rechts
            val h = TEXT_GROESSE * RADIUS * BLITZ_HOEHE
            val b = h * BLITZ_SEITENVERHAELTNIS
            val abstand = h * 0.2f
            val breite = text(c, schrift, akkuText, m + (b + abstand) / 2, akkuY)
            blitz(c, farbe, m + (b + abstand) / 2 - breite / 2 - abstand - b, akkuY, b, h)
        } else {
            text(c, schrift, akkuText, m, akkuY)
        }
        return bild
    }

    /** Gefuellter Blitz (Breite b, Hoehe h), linke Kante bei x, senkrecht mittig auf y. */
    private fun blitz(c: Canvas, farbe: Int, x: Float, y: Float, b: Float, h: Float) {
        val o = y - h / 2
        val pfad = Path().apply {
            moveTo(x + 0.62f * b, o)
            lineTo(x + 0.02f * b, o + 0.58f * h)
            lineTo(x + 0.45f * b, o + 0.58f * h)
            lineTo(x + 0.32f * b, o + h)
            lineTo(x + 0.98f * b, o + 0.40f * h)
            lineTo(x + 0.55f * b, o + 0.40f * h)
            close()
        }
        c.drawPath(pfad, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = farbe; style = Paint.Style.FILL })
    }

    /** Text waagerecht und senkrecht mittig auf (x, y); zu lange Texte werden verkleinert. Liefert die Breite. */
    private fun text(c: Canvas, p: Paint, t: String, x: Float, y: Float): Float {
        p.textSize = TEXT_GROESSE * RADIUS
        val breite = p.measureText(t)
        val max = TEXT_MAX_BREITE * RADIUS
        if (breite > max) p.textSize *= max / breite
        val fm = p.fontMetrics
        c.drawText(t, x, y - (fm.ascent + fm.descent) / 2, p)
        return p.measureText(t)
    }
}
