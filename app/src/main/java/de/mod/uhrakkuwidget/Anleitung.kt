package de.mod.uhrakkuwidget

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.view.Menu
import android.view.MenuItem

/** Anleitung auf der Projektseite */
private const val ANLEITUNG_URL = "https://olidoh.github.io/uhrakkuwidget/"

private const val ANLEITUNG_ID = 0x41

/** Eintrag „Anleitung“ oben rechts in der Titelleiste. */
fun Activity.anleitungEintragen(menu: Menu) {
    menu.add(Menu.NONE, ANLEITUNG_ID, Menu.NONE, R.string.anleitung)
        .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
}

/** Öffnet die Anleitung im Browser, wenn der Eintrag gewählt wurde. */
fun Activity.anleitungGewaehlt(item: MenuItem): Boolean {
    if (item.itemId != ANLEITUNG_ID) return false
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ANLEITUNG_URL))) }
    return true
}
