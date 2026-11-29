# Uhr-Akku-Widget intern veröffentlichen (Intune / Managed Google Play)

Gleiches Verfahren wie bei easyTDD: Neue Versionen werden **nur** über den GitHub-Workflow
`.github/workflows/release-intern.yml` veröffentlicht. Er baut, prüft Signatur, Paketname und `versionCode`,
lädt zu Managed Google Play hoch (Intune holt die App von dort) und legt das APK zusätzlich als GitHub-Release ab.

## Feste Werte – nach der ersten Veröffentlichung niemals ändern

| Was | Wert |
|---|---|
| Paketname | `de.mod.uhrakkuwidget` |
| Signaturschlüssel | `uhrakkuwidget-release.jks`, liegt in `HiDrive\Sync\Schluessel\UhrAkkuWidget` |
| Quellcode lokal | `HiDrive\Sync\Android\uhrakkuwidget` (Git-Klon von olidoh/uhrakkuwidget) |
| Zertifikat SHA-256 | `a867bc938cf6bb744a247309e902ef559cd8f175c70f6d347bfa8bff043f79b9` (`EXPECTED_CERT_SHA256` im Workflow) |
| Play App Signing | **nicht einschalten** – sonst passen Play-Version und Direkt-APK nicht mehr zusammen |

## Einmalige Einrichtung

1. **Repo klonen:** `git clone https://github.com/olidoh/uhrakkuwidget` nach `HiDrive\Sync\Android\uhrakkuwidget`.
2. **Schlüssel anlegen:** dort in PowerShell `tools\release-schluessel-erstellen.ps1` ausführen und ein Passwort eintippen.
   Das Skript legt den Schlüssel in `HiDrive\Sync\Schluessel\UhrAkkuWidget` ab, schreibt `keystore.properties`
   (nicht im Git), zeigt den **Zertifikat-SHA-256** an und legt den Schlüssel als Base64 in die Zwischenablage.
3. **GitHub-Secrets** anlegen (Repo › Settings › Secrets and variables › Actions):

   | Secret | Inhalt |
   |---|---|
   | `KEYSTORE_BASE64` | aus der Zwischenablage (Schritt 2) |
   | `KEYSTORE_PASSWORD` | das Passwort aus Schritt 2 |
   | `KEY_ALIAS` | `uhrakkuwidget` |
   | `KEY_PASSWORD` | das Passwort aus Schritt 2 |
   | `PLAY_SERVICE_ACCOUNT_JSON` | dieselbe Dienstkonto-JSON wie bei easyTDD (`play-upload@easytdd-publish.iam.gserviceaccount.com`) |

4. **SHA-256 eintragen:** den Wert aus Schritt 2 (Kleinbuchstaben, ohne Doppelpunkte) als `EXPECTED_CERT_SHA256`
   im Workflow eintragen (oder Claude geben).
5. **Erste Version von Hand anlegen:** Die Google-Play-API kann nur Updates hochladen, keine neue App anlegen.
   Daher die allererste Version einmalig als private App hochladen. Das signierte APK erzeugt der Workflow mit
   „hochladen“ **aus** und `nur_github_release` **an**: Er legt das GitHub-Release `v<versionName>` mit dem APK an,
   ohne zu Google Play hochzuladen. APK dort herunterladen. Dann im Intune Admin Center › Apps › Android › Hinzufügen ›
   Managed Google Play-App › **Private Apps** › „+“ mit Titel „Uhr-Akku-Widget“ und dem APK anlegen
   (dauert bis zu 10 Minuten, bis sie erscheint). App genehmigen, synchronisieren und Gruppen zuweisen.
6. **Dienstkonto berechtigen:** In der Play Console (Entwicklerkonto der privaten Apps) unter *Nutzer und Berechtigungen*
   dem Dienstkonto auch für das Uhr-Akku-Widget Release-Rechte geben. Danach laufen alle weiteren Versionen automatisch.

## Ablauf „neue Version veröffentlichen“

1. Alle Änderungen sind auf `main` committet und gepusht.
2. `python tools/version_erhoehen.py` (1.0.0 → 1.0.1, 1 → 2) oder `--name 1.1.0` für größere Schritte.
3. Commit `Version 1.0.1 (2)` und auf `main` pushen.
4. Workflow starten:
   - **Claude / API:** `gh api -X POST repos/olidoh/uhrakkuwidget/actions/workflows/release-intern.yml/dispatches -f ref=main -f 'inputs[upload]=true' -f 'inputs[track]=production'`
   - **Von Hand:** GitHub › Actions › *Release intern* › **Run workflow** (Branch `main`).
5. Ergebnis prüfen: Workflow grün, Release `v1.0.1` mit APK vorhanden.

## Typische Fehler

| Meldung | Ursache / Lösung |
|---|---|
| `EXPECTED_CERT_SHA256 ist noch leer` | Einrichtung Schritt 4 fehlt. Bauen ohne Upload geht trotzdem. |
| `FALSCHE SIGNATUR` | Secrets enthalten einen anderen Schlüssel. **Nicht** den Sollwert ändern – richtigen Schlüssel hinterlegen. |
| `versionCode … nicht höher` | Version vergessen zu erhöhen → Ablauf Schritt 2. |
| `Version … bereits veröffentlicht` | Diese Version gibt es schon → Ablauf Schritt 2. |
| HTTP 404 `Package not found` | App existiert in Play noch nicht → Einrichtung Schritt 5. |
| HTTP 403 / `The caller does not have permission` | Dienstkonto hat für diese App keine Release-Rechte → Einrichtung Schritt 6. |

## Store-Eintrag

Texte, Symbol, Vorstellungsgrafik und Screenshots liegen im Ordner `play/`:

| Datei | Inhalt |
|---|---|
| `play/de-DE/titel.txt` | App-Name, max. 30 Zeichen |
| `play/de-DE/kurzbeschreibung.txt` | Kurzbeschreibung, max. 80 Zeichen |
| `play/de-DE/beschreibung.txt` | Vollständige Beschreibung, max. 4000 Zeichen |
| `play/en-US/…` | Englische Übersetzung (gleiche Dateinamen); eigene `feature-graphic.png` mit englischem Text. Deutsch ist Standardsprache. |
| `play/icon-512.png` | App-Symbol 512 × 512 |
| `play/feature-graphic.png` | Vorstellungsgrafik 1024 × 500 |
| `play/screenshots/telefon/` | Handy-Screenshots, 2 bis 8, alphabetisch sortiert |
| `play/screenshots/tablet7/`, `tablet10/` | optional, Tablet-Screenshots |

Ändern, pushen, dann Workflow `store-eintrag.yml` starten:

```
gh api -X POST repos/olidoh/uhrakkuwidget/actions/workflows/store-eintrag.yml/dispatches -f ref=main -f 'inputs[hochladen]=true'
```

Ohne `hochladen=true` prüft der Workflow nur (Längen, Bildgrößen) und zeigt den aktuellen Eintrag bei Google Play.
Er ersetzt jeweils alle Bilder eines Typs. Eine neue App-Version ist dafür nicht nötig.
