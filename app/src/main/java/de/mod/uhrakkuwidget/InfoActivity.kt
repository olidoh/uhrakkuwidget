package de.mod.uhrakkuwidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Startseite der App: Erklaerung, Versionsnummer, Knopf zum Anheften und
 * fuer jedes platzierte Widget ein Knopf zu dessen Einstellungen.
 */
class InfoActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_info)
        findViewById<Button>(R.id.hinzufuegen).setOnClickListener { anheften() }
        val version = packageManager.getPackageInfo(packageName, 0).versionName
        findViewById<TextView>(R.id.version).text = getString(R.string.info_version, version)
    }

    override fun onResume() {
        super.onResume()
        UhrAkkuWidget.alleAktualisieren(this)
        widgetListeZeigen()
    }

    private fun widgetListeZeigen() {
        val ids = AppWidgetManager.getInstance(this)
            .getAppWidgetIds(ComponentName(this, UhrAkkuWidget::class.java))
        val liste = findViewById<LinearLayout>(R.id.widget_liste)
        liste.removeAllViews()
        findViewById<TextView>(R.id.widget_ueberschrift).text =
            getString(if (ids.isEmpty()) R.string.info_keine_widgets else R.string.info_widgets)
        ids.forEachIndexed { i, id ->
            liste.addView(Button(this).apply {
                text = if (ids.size == 1) getString(R.string.info_einstellen)
                else getString(R.string.info_einstellen_nr, i + 1)
                setOnClickListener { startActivity(UhrAkkuWidget.einstellungenOeffnen(this@InfoActivity, id)) }
            })
        }
    }

    private fun anheften() {
        val manager = getSystemService(AppWidgetManager::class.java)
        if (manager != null && manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(ComponentName(this, UhrAkkuWidget::class.java), null, null)
        } else {
            Toast.makeText(this, R.string.info_nicht_unterstuetzt, Toast.LENGTH_LONG).show()
        }
    }
}
