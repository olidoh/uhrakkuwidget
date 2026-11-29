# Hinweise für Claude

Android-Widget „Uhr-Akku-Widget“ (Kotlin, Paket `de.mod.uhrakkuwidget`): analoge Uhr mit Datum und Akkustand.

## Veröffentlichen (Intune / Managed Google Play)
- Ablauf und feste Werte: `docs/Veroeffentlichung.md`. Nur diesen Weg nutzen: `python tools/version_erhoehen.py` → Commit → Push auf `main` → Workflow `release-intern.yml` per API starten (`upload=true`, `track=production`). Tags nicht selbst anlegen, das macht der Workflow.
- Niemals ändern: `applicationId`, `signingConfigs`, `PACKAGE_NAME` im Workflow und – sobald eingetragen – `EXPECTED_CERT_SHA256`.
- Niemals lesen, ausgeben oder committen: `keystore.properties`, `*.jks`, Dienstkonto-JSON.
- Schlägt die Signaturprüfung fehl: abbrechen und dem Nutzer melden, nichts „reparieren“.
- `gh workflow run` geht nicht (GraphQL gesperrt), REST nutzen: `gh api -X POST repos/olidoh/uhrakkuwidget/actions/workflows/release-intern.yml/dispatches -f ref=main -f 'inputs[upload]=true' -f 'inputs[track]=production'`
- Store-Eintrag (Texte, Symbol, Grafik, Screenshots) liegt in `play/` und geht per Workflow `store-eintrag.yml` zu Google Play (`inputs[hochladen]=true`), siehe `docs/Veroeffentlichung.md`.
