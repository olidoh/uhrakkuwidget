# Uhr-Akku-Widget

Startbildschirm-Widget (2×2): schwarzes abgerundetes Quadrat mit analoger Uhr, darin oben das Datum („Sa., 28 Nov.“) und unten der Akkustand („78 %“).

- Uhrzeit und Datum aktualisiert das System selbst (`AnalogClock`, `TextClock`).
- Den Akkustand setzt `UhrAkkuWidget` beim Anlegen, beim Tippen auf das Widget und alle ca. 5 Minuten über einen Alarm, der das Gerät nicht aufweckt. Keine Berechtigungen nötig.
- Einstellungen je Widget (Tippen auf das Widget, in der App oder ab Android 12 über langes Drücken › „Widget-Einstellungen“): Hintergrundfarbe, Transparenz, Zeigerfarbe, Farbe von Zifferblatt und Schrift. Die Größe ist frei änderbar, die Uhr bleibt rund und mittig.
- Beim Öffnen der App erscheint eine kurze Anleitung mit einem Knopf, der das Widget direkt auf den Startbildschirm legt.

Bauen: `./gradlew assembleDebug`. Veröffentlichen: siehe [docs/Veroeffentlichung.md](docs/Veroeffentlichung.md).
