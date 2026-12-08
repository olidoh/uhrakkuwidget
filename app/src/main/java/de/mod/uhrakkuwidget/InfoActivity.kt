package de.mod.uhrakkuwidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Button
import android.widget.Toast

/** Kurze Erklaerung beim Oeffnen der App und Knopf, um das Widget direkt anzuheften. */
class InfoActivity : Activity() {

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        anleitungEintragen(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean =
        anleitungGewaehlt(item) || super.onOptionsItemSelected(item)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_info)
        findViewById<Button>(R.id.hinzufuegen).setOnClickListener { anheften() }
    }

    override fun onResume() {
        super.onResume()
        UhrAkkuWidget.alleAktualisieren(this)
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
