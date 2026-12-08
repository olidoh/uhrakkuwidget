package de.mod.uhrakkuwidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

/**
 * Einstellungen eines Widgets: Hintergrundfarbe, Transparenz, Zeigerfarbe, Schrift-/Zifferblattfarbe.
 * Wird ab Android 12 ueber langes Druecken auf das Widget › „Widget-Einstellungen" geoeffnet.
 */
class EinstellungenActivity : Activity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var einstellungen = Einstellungen()

    private lateinit var vorschau: FrameLayout
    private lateinit var transparenzWert: TextView
    private val farbReihen = mutableMapOf<String, LinearLayout>()

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        anleitungEintragen(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean =
        anleitungGewaehlt(item) || super.onOptionsItemSelected(item)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Abbrechen (Zurueck) aendert nichts; beim ersten Platzieren vor Android 12 wird das Widget dann nicht angelegt.
        setResult(RESULT_CANCELED)

        widgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setContentView(R.layout.activity_einstellungen)
        einstellungen = Einstellungen.laden(this, widgetId)
        vorschau = findViewById(R.id.vorschau)
        transparenzWert = findViewById(R.id.transparenz_wert)

        farbReihe(R.id.farben_hintergrund, "hintergrund", HINTERGRUNDFARBEN) { einstellungen.hintergrundfarbe }
        farbReihe(R.id.farben_zeiger, "zeiger", VORDERGRUNDFARBEN) { einstellungen.zeigerfarbe }
        farbReihe(R.id.farben_schrift, "schrift", VORDERGRUNDFARBEN) { einstellungen.schriftfarbe }

        if (!UhrAkkuWidget.farbigeZeigerMoeglich) {
            findViewById<View>(R.id.bereich_zeiger).visibility = View.GONE
            findViewById<View>(R.id.hinweis_alt).visibility = View.VISIBLE
        }

        findViewById<SeekBar>(R.id.transparenz).apply {
            max = 90 // ganz unsichtbar waere nicht mehr bedienbar
            progress = einstellungen.transparenz.coerceAtMost(90)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, wert: Int, vomNutzer: Boolean) {
                    einstellungen = einstellungen.copy(transparenz = wert)
                    vorschauZeigen()
                }
                override fun onStartTrackingTouch(s: SeekBar) {}
                override fun onStopTrackingTouch(s: SeekBar) {}
            })
        }

        findViewById<Button>(R.id.zuruecksetzen).setOnClickListener {
            einstellungen = Einstellungen()
            findViewById<SeekBar>(R.id.transparenz).progress = 0
            alleReihenMarkieren()
            vorschauZeigen()
        }
        findViewById<Button>(R.id.speichern).setOnClickListener { speichern() }

        vorschauZeigen()
    }

    private fun speichern() {
        einstellungen.speichern(this, widgetId)
        UhrAkkuWidget.aktualisieren(this, AppWidgetManager.getInstance(this), intArrayOf(widgetId))
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        finish()
    }

    private fun vorschauZeigen() {
        vorschau.removeAllViews()
        vorschau.addView(UhrAkkuWidget.ansichtErstellen(this, einstellungen).apply(this, vorschau))
        transparenzWert.text = getString(R.string.einst_prozent, einstellungen.transparenz)
    }

    // --- Farbauswahl: Reihe runder Farbtupfer, der gewaehlte ist umrandet ---

    private val aktuell = mutableMapOf<String, () -> Int>()

    private fun farbReihe(id: Int, name: String, farben: IntArray, gewaehlt: () -> Int) {
        val reihe = findViewById<LinearLayout>(id)
        farbReihen[name] = reihe
        aktuell[name] = gewaehlt
        val groesse = (36 * resources.displayMetrics.density).toInt()
        val abstand = (6 * resources.displayMetrics.density).toInt()
        for (farbe in farben) {
            reihe.addView(View(this).apply {
                tag = farbe
                contentDescription = String.format("#%06X", farbe and 0xFFFFFF)
                layoutParams = LinearLayout.LayoutParams(groesse, groesse).apply { marginEnd = abstand }
                setOnClickListener {
                    einstellungen = when (name) {
                        "hintergrund" -> einstellungen.copy(hintergrundfarbe = farbe)
                        "zeiger" -> einstellungen.copy(zeigerfarbe = farbe)
                        else -> einstellungen.copy(schriftfarbe = farbe)
                    }
                    reiheMarkieren(name)
                    vorschauZeigen()
                }
            })
        }
        reiheMarkieren(name)
    }

    private fun alleReihenMarkieren() = farbReihen.keys.forEach { reiheMarkieren(it) }

    private fun reiheMarkieren(name: String) {
        val reihe = farbReihen[name] ?: return
        val gewaehlt = aktuell[name]?.invoke()
        val dichte = resources.displayMetrics.density
        for (i in 0 until reihe.childCount) {
            val v = reihe.getChildAt(i)
            val farbe = v.tag as Int
            v.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(farbe)
                val markiert = farbe == gewaehlt
                setStroke(((if (markiert) 3 else 1) * dichte).toInt(), if (markiert) Color.parseColor("#FF1A73E8") else Color.GRAY)
            }
        }
    }

    companion object {
        private val HINTERGRUNDFARBEN = intArrayOf(
            Color.BLACK, 0xFF424242.toInt(), 0xFF9E9E9E.toInt(), Color.WHITE,
            0xFF0D47A1.toInt(), 0xFF1976D2.toInt(), 0xFF00796B.toInt(), 0xFF2E7D32.toInt(),
            0xFFB71C1C.toInt(), 0xFFE65100.toInt(), 0xFF6A1B9A.toInt(), 0xFF4E342E.toInt(),
        )
        private val VORDERGRUNDFARBEN = intArrayOf(
            Color.WHITE, 0xFFBDBDBD.toInt(), Color.BLACK, 0xFFFFD600.toInt(),
            0xFFFF9800.toInt(), 0xFFF44336.toInt(), 0xFFE91E63.toInt(), 0xFF4CAF50.toInt(),
            0xFF00BCD4.toInt(), 0xFF2196F3.toInt(), 0xFF9C27B0.toInt(),
        )
    }
}
