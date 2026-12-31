# QR & Barcode Scanner – Plan für die restlichen Steps

Stand: 2026-12-31
Basis: `main` auf `1.2.1` (`versionCode 13`) plus Step 1 bis Step 6

## Bereits erledigt

- **Step 0 – Git und Update-Repo:** `origin` zeigt auf `https://github.com/FynnJS/QR-Barcode-Scanner.git`. Das Repo ist öffentlich; anonyme GitHub-API und Release-APK liefern 200. Wartezeiten-Tags sind entfernt, `main` ist auf `origin/main` (v1.2.1) vorgezogen.
- **Step 1 – Update-Flow (`582927a`):** Update-Repo über `BuildConfig.UPDATE_REPO_OWNER`/`UPDATE_REPO_NAME`, SemVer-Härtung, Parser-Helfer, typisierte Install-Fehler mit lokalisierten Meldungen, Update-Dialog nutzt die App-Sprache, dismissbares Banner entfernt.
- **Step 2 – Generator (`16c414c`):** Request-basierte, debouncte Generierung mit `collectLatest` und `Dispatchers.Default`, `QrPayloadBuilder` mit Escaping für WLAN/vCard und `mailto:`-Encoding, Erhalt bestehender URL-Schemata, stabile WLAN-Verschlüsselungscodes, Fehlerzustand bei zu langem Inhalt, Tests.
- **Doku-Regel (`0cf361d`):** Keine Co-Author- oder AI-/Tool-Attribution in Commits, PRs, Kommentaren oder Doku (`Agents.md` Regel 15).

Bereits in 1.2.1 behoben und nicht erneut einplanen: Absturz bei Intent-Aktionen (jetzt `runCatching`), lokale Tagesgrenzen der History-Filter, Bestätigungsdialog für „Alles löschen“, `mailto:`-Query-Dekodierung, Schließen des ML-Kit-Scanners im Scanner-ViewModel, teilweise Lokalisierung und AutoMirrored-Icons.

## Arbeitsregeln für alle Steps

- Pro Step: `./gradlew.bat testDebugUnitTest assembleDebug` (Windows) ausführen und Fehler beheben.
- Commits und Pushes nur auf ausdrückliche Anweisung. Commit-Nachrichten ohne Co-Author-Trailer oder AI-/Tool-Attribution (`Agents.md` Regel 15).
- Keine Room-Schema-Änderung ohne sichere Migration.
- Sichtbare Texte in `values/strings.xml` und `values-de/strings.xml` pflegen.
- `README.md` und `Agents.md` aktualisieren, wenn sich Architektur, Verhalten oder Fallstricke ändern.

## Step 3 – History korrigieren

**Erledigt (2026-12-31):**

- [x] **Suche:** `_searchQuery` wird debounct, `uiState.searchQuery` kommt aber erst mit dem DB-Ergebnis. Suchtext sofort in den UI-State schreiben und nur die DB-Abfrage debouncen. Cursor-Sprünge und träges Tippen vermeiden.
- [x] **Statistik:** `StatisticsDialog(scans = uiState.scans)` nutzt die gefilterte Liste. Statistik über alle Scans berechnen (separater ungefilterter Flow oder Zähler aus dem Repository).
- [x] **Auswahl und Filter:** Beim Ändern von Suche, Kategorie, Datum oder Favoritenfilter `selectedIds` bereinigen bzw. auf sichtbare IDs schneiden und ggf. den Auswahlmodus beenden. Im Auswahlmodus muss ein Tippen auf jedes Element die Auswahl umschalten; Details nur öffnen, wenn der Auswahlmodus aus ist.
- [x] **Export im Auswahlmodus:** Ausgewählte Scans konsistent zu `selectedIds` exportieren, nicht nur die sichtbaren.
- [x] **Filter/Sortierung/Cutoff:** `cutoffFor` und `comparatorFor` als reine, testbare Funktionen mit übergebenem `now`/Zeitzone extrahieren. Heute = lokale Mitternacht; 7/30 Tage = lokale Tagesgrenzen.
- [x] **Warnung beseitigen:** Unchecked Cast in `HistoryViewModel.filtersFlow` durch typisierten `combine` ersetzen.
- [x] **Undo:** Löschen mit Undo-Snackbar umsetzen oder ungenutzte Strings `undo`/`scan_deleted` in Step 8 entfernen.

**Tests:** Unit-Tests für Filter, Sortierung und Cutoff; ViewModel-Tests mit `kotlinx-coroutines-test` für sofortigen Suchtext, debouncte Abfrage, Auswahlbereinigung und Statistik-Grundlage. Manuell: Suche, Filter, Auswahlmodus, Löschen.

**Commit-Vorschlag:** `Fix history search state, filters and destructive actions`

## Step 4 – Backup und Export härten

**Erledigt (2026-12-31):**

- [x] **Backup-Export ist leer:** `SettingsViewModel.exportBackup` liest `_scans.value` von einem `WhileSubscribed`-State ohne Abonnenten. Stattdessen `repository.getAllScans().first()` verwenden.
- [x] **IO aus dem Main-Thread:** Backup-Export/-Import und CSV-Export auf `Dispatchers.IO` ausführen. `BackupManager`/`ExportManager` als suspendierende Funktionen mit Ergebnis-Typen gestalten oder über Use-Cases kapseln.
- [x] **CSV:** Alle Felder (`rawValue`, `type`, `category`, `note`) RFC-4180-konform escapen (Anführungszeichen verdoppeln, Felder mit Komma, Anführungszeichen oder Zeilenumbruch quoten), UTF-8-BOM für Excel voranstellen, einheitliche Zeilenenden.
- [x] **Feedback und Fehler:** Export/Import mit Ergebnissen (`Success`, `Error`, leer/ungültig) und Snackbar-Feedback in Settings/History; lokalisierte Fehlermeldungen, keine rohen Exception-Texte. Import mit leerer oder kaputter Datei darf nicht still scheitern.
- [x] **Backup-Validierung:** Pflichtfelder prüfen, Kategorie-Fallback absichern, JSON-Fehler abfangen.

**Tests:** Unit-Tests für CSV-Escaping (Umlaute, Anführungszeichen, Kommas, Zeilenumbrüche) und Backup-Roundtrip (dafür `org.json:json` als Testabhängigkeit oder Serialisierung herausziehen); ViewModel-Test mit Fake-Repository, dass Export die Repository-Daten nutzt. Manuell: Export/Import mit Umlauten, Anführungszeichen und Zeilenumbrüchen.

**Commit-Vorschlag:** `Fix empty backup export and harden export formats`

## Step 5 – Scanner und Kamera stabilisieren

**Erledigt (2026-12-31):**

- [x] **`CameraPreview` Lifecycle:** Executor und ML-Kit-Scanner im `onDispose` nicht sofort mit laufenden Tasks abschalten. Listener auf Main-Executor posten oder In-Flight-Tasks verfolgen und sauber abschließen; `ImageProxy.close()` in jedem Pfad garantieren, auch wenn der Executor bereits beendet ist.
- [x] **Fehler sichtbar machen:** Fehler bei `ProcessCameraProvider`, fehlende Kamera für das gewählte Objektiv und Bind-Fehler an die UI melden (lokalisierte Meldung statt schwarzer Vorschau).
- [x] **Berechtigung:** Bei dauerhaft verweigerter Kamera-Berechtigung klaren Hinweis mit Einstellungen-Button zeigen (PermissionDialog/Accompanist-Status prüfen).
- [x] **`ScanFrame`:** `BlendMode.Clear` mit `CompositingStrategy.Offscreen` (oder alternativer Ausschnitt-Form) absichern, damit das Loch auf allen Geräten sauber ist. Visuell hell/dunkel prüfen.
- [x] **Galerie-Scan:** `InputImage.fromFilePath` auf `Dispatchers.IO` dekodieren; ersten Barcode mit `rawValue != null` wählen (nicht `barcodes[0]`); wenn kein Barcode mit Wert gefunden wird, lokalisierte Fehlermeldung zeigen.
- [x] **ViewModel und Repository:** `ScanDao`-Direktzugriff im `ScannerViewModel` durch das Repository ersetzen. ML-Kit-Client wird in `onCleared` geschlossen (bereits vorhanden, erhalten).
- [x] **Batch-Zähler:** Im Privatmodus werden Scans nicht gespeichert, aber als „gespeichert“ gezählt. Zähler nur für gespeicherte Scans erhöhen oder Text auf „gescannt“ umstellen, damit Anzeige und Verhalten passen. (Umgesetzt: Text „gescannt“, Zähler zählt alle Scans.)

**Tests:** Unit-Test für die Auswahl des richtigen Barcodes aus der ML-Kit-Liste. Manuell: schneller Tab-Wechsel, Vorder-/Rückkamera, Rotation, Hintergrund/Vordergrund, Galerie-Scan mit großem Bild, Logcat auf offene `ImageProxy` prüfen.

**Commit-Vorschlag:** `Harden camera lifecycle and gallery scan handling`

## Step 6 – Scan-Aktionen und ContentParser

**Erledigt (2026-12-31):**

**Entscheidung:** WLAN-Aktion wird beides: Daten kopieren und echte Verbindung anbieten (je nach Nutzerwahl).

- [x] **ContentParser – Groß-/Kleinschreibung:** Präfixe überall case-insensitiv behandeln und beim Entfernen korrekt abschneiden (`TEL:`/`tel:`, `MAILTO:`/`mailto:`, `WIFI:`, `BEGIN:VCARD`, `MATMSG:`).
- [x] **WLAN-Parser:** Escapes (`\;`, `\,`, `\:`, `\\`, `\"`), Feldreihenfolge und fehlende Felder robust parsen; unescape; kompatibel zur Ausgabe von `QrPayloadBuilder`. Offene Netze (`T:nopass`) korrekt darstellen.
- [x] **vCard:** Gefaltete Zeilen (Fortsetzung mit Leerzeichen/Tab) entfalten, Escapes (`\n`, `\,`, `\;`, `\\`) auflösen, `FN`, `N`, `ORG`, `TEL` (auch mit Parametern wie `TEL;TYPE=CELL:`) und `EMAIL` robust lesen.
- [x] **E-Mail:** `mailto:`-Query dekodieren (jetzt ohne Android-`Uri` im Parser) und `MATMSG:` mit Escapes parsen; Parser ist reines Kotlin und JVM-testbar.
- [x] **Telefon:** Präfix case-insensitiv entfernen und Nummer trimmen.
- [x] **Aktionen im Ergebnis-Sheet:**
  - [x] „Text kopieren“ kopiert und schließt das Sheet mit Feedback.
  - [x] „Google-Suche“ startet `Intent(Intent.ACTION_WEB_SEARCH)` mit `SearchManager.QUERY`; Fallback auf Browser-Suche.
  - [x] WLAN: „WLAN-Daten kopieren“ mit Feedback und „Mit WLAN verbinden“ als echte Aktion. Android 10+ nutzt `WifiNetworkSuggestion` mit `Settings.ACTION_WIFI_ADD_NETWORKS`; Berechtigungen (`CHANGE_WIFI_STATE`, Standort auf API 29–32, Nähe-WLAN auf API 33+) sind deklariert und werden vor dem Verbinden angefragt. Android 8/9 kopiert die Daten mit klarer Meldung; WEP und ungültige Daten fallen ebenfalls sauber auf Kopieren mit Hinweis zurück.
  - [x] Sheet nach jeder Aktion schließen; Kopieren mit Feedback; alle Intents weiterhin mit `runCatching` und lokalisierter Fehlermeldung.
  - [x] Kontakt-Intent: leere Extras werden nicht gesetzt; Organisation wird mitgegeben.

**Tests:** Unit-Tests für `ContentParser` (URL, E-Mail inkl. Query-Escapes, Telefon, WLAN mit Escapes/offen, vCard gefaltet/escaped, Groß-/Kleinschreibung) in `ContentParserTest`. Manuell: URL, E-Mail, Telefon, Kontakt, Google-Suche, WLAN kopieren/verbinden.

**Commit-Vorschlag:** `Fix scan actions and improve content parsing`

## Step 7 – Einstellungen und Speichern

**Entscheidung:** History-Lock wird implementiert.

**Offen:**

- [ ] **Auto-Delete beim App-Start:** Cleanup aus `SettingsViewModel.init` in einen Start-Up-Pfad (Application/Startup-Use-Case) verschieben, damit es auch ohne Öffnen der Einstellungen läuft. Test mit Fake-Repository.
- [ ] **History-Lock:** Sperre beim Öffnen des Verlaufs implementieren. Vorschlag: System-Bestätigung per `KeyguardManager.createConfirmDeviceCredentialIntent` (API 26+, keine neue Bibliothek) oder `BiometricPrompt` mit Geräte-Credential-Fallback. Verlauf erst nach erfolgreicher Authentifizierung anzeigen, beim Verlassen/Hintergrund wieder sperren; Hinweis, wenn kein Gerätesperrbildschirm eingerichtet ist. String `history_lock` von „(für Authentifizierung vorbereitet)“ auf echte Sperre umformulieren. Lock-Zustand testbar kapseln.
- [ ] **Slider:** Lokalen State im Composable halten und erst in `onValueChangeFinished` speichern. Duplikat-Fenster auf 1000-ms-Raster und Default angleichen (z. B. Default 2000 ms statt 2500 ms; Defaults in DataStore, Settings-UI-State und ScannerViewModel zusammen ändern).
- [ ] **Galerie-Speichern API 26–28:** `WRITE_EXTERNAL_STORAGE` zur Laufzeit anfragen (bis SDK 28), bei Ablehnung lokalisierte Meldung. Auf API 29+ weiter ohne Permission. In `GeneratorScreen` Permission-Launcher einbauen, Speichern nicht auf dem Main-Thread ausführen und Erfolg/Fehler aus dem Exporter-Ergebnis anzeigen (nicht `backup_error`).
- [ ] **`QrImageExporter`:** Rückgabewert von `compress()` prüfen; bei Fehler Pending-Eintrag (`IS_PENDING`) löschen und `false`/Fehler zurückgeben. Fehlermeldung statt `backup_error`/falschem `qr_saved`; `share()` mit `runCatching`, lokalisiertem Chooser-Titel und Fehlerfeedback; Datei-IO auf `Dispatchers.IO`.

**Tests:** ViewModel-/Use-Case-Test für Auto-Delete beim Start mit Fake-Repository; Unit-Tests für Lock-Zustand; manuell: Auto-Delete nach Neustart ohne Settings öffnen, History-Lock, Slider, Galerie-Speichern auf API 26–28 (Emulator, falls verfügbar).

**Commit-Vorschlag:** `Fix auto-delete startup, gallery save permissions and settings behavior`

## Step 8 – Lokalisierung und Layout

**Offen:**

- [ ] **Hart codierte Texte:** History (`Alle`, `Heute`, `7 Tage`, `30 Tage`, `Neueste`, `Älteste`, `Typ`, `Gedächtnisstütze...`), Settings (`Erscheinungsbild`, `Datenschutz & Verlauf`, `Daten & Backup`, `Feedback & Scanner`, `Nie`, `Tage`), `QrImageExporter`-Chooser-Titel und weitere sichtbare Texte/Content-Descriptions in `values/strings.xml` und `values-de/strings.xml` verschieben.
- [ ] **App-Name angleichen:** `QR Scanner` vs. `QR & Barcode Scanner` in beiden Sprachen prüfen.
- [ ] **Sprache:** Standard `"en"` fest eingestellt; auf Systemsprache umstellen oder Option „System“ ergänzen. Locale-Anwendung (DataStore vs. `Locale.getDefault()` vs. `AppCompatDelegate`) konsistent machen und toten Code entfernen.
- [ ] **Ungenutzte Strings:** Nach Steps 3–7 nicht mehr genutzte Strings entfernen (z. B. `undo`, `scan_deleted`, alte WLAN-Strings) oder Features fertig verdrahten.
- [ ] **Kontrast:** Batch-Chip im hellen Theme (weißer Text auf hellem Cyan) korrigieren; Theme-abhängige Textfarbe nutzen.
- [ ] **Layout:** Generator-Segmentleiste/FlowRow, Settings-Chips und schmale Displays auf Umbruch und Erreichbarkeit prüfen; Edge-to-Edge/Insets kontrollieren.

**Tests:** Manuell beide Sprachen auf allen Screens, kleines Display, hell/dunkel; `assembleDebug`.

**Commit-Vorschlag:** `Localize UI and fix responsive layout issues`

## Step 9 – Release, Doku und optionale Härtung

- [ ] **Version:** `versionCode`/`versionName` in `app/build.gradle.kts` bumpen (z. B. `1.2.2` / `versionCode 14`), `RELEASE_NOTES.md` mit neuem Top-Eintrag (Added/Changed/Fixed) ergänzen, `Agents.md` (Current Version) und `README.md` aktualisieren.
- [ ] **Release:** Tag und GitHub-Release mit APK-Asset im öffentlichen Repo `FynnJS/QR-Barcode-Scanner` veröffentlichen (nur nach ausdrücklicher Freigabe). Update-Flow mit echtem neueren Release testen.
- [ ] **Optional – Backup-Regeln:** Scan-Datenbank (und ggf. DataStore) in `backup_rules.xml` und `data_extraction_rules.xml` von Cloud-Backup ausschließen; `allowBackup`-Strategie dokumentieren.
- [ ] **Optional – Room:** `exportSchema = true` mit Schema-Verzeichnis aktivieren, Schemas einchecken und Migration `1 -> 2` testen.
- [ ] **Optional – CSV-Formel-Injection:** Zellen mit führendem `=`, `+`, `-`, `@`, Tab oder CR beim CSV-Export entschärfen.
- [ ] **Optional – Deep Links:** `onNewIntent` in `MainActivity` behandeln und doppelte Scanner-Route bei bereits offenem Scanner vermeiden (`singleTop`/Navigation prüfen).
- [ ] **Qualität:** Compiler-Warnungen beseitigen, kompletter Unit-Test-Lauf, `assembleDebug`, Smoke-Test aller Tabs.

**Commit-Vorschlag:** `Prepare release 1.2.2`

## Offene Produktentscheidungen

- **WLAN verbinden:** In Step 6 entschieden und umgesetzt: API-29+-Systemdialog (`WifiNetworkSuggestion`/`ACTION_WIFI_ADD_NETWORKS`), für Android 8/9 nur Kopieren mit Hinweis.
- **History-Lock:** Umsetzung mit System-Geräte-Credential (ohne neue Bibliothek) oder `BiometricPrompt` (mit neuer Abhängigkeit) in Step 7 festlegen.
- **Release-Version:** `1.2.2` oder `1.3.0` in Step 9 festlegen.
