# QR & Barcode Scanner – Plan für die restlichen Steps

Stand: 2026-12-31
Basis: `main` auf `1.2.1` (`versionCode 13`) plus Step 1 bis Step 9 (Version `1.2.2` veröffentlicht)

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

**Erledigt (2026-12-31):**

**Entscheidung:** History-Lock wird per `KeyguardManager.createConfirmDeviceCredentialIntent` (System-Geräte-Credential, keine neue Bibliothek) umgesetzt.

- [x] **Auto-Delete beim App-Start:** Cleanup aus `SettingsViewModel.init` in `AutoDeleteUseCase` und den Start-Pfad in `ScannerApp` verschoben; `setAutoDeleteDays` löst es zusätzlich sofort aus. Test mit Fake-Repository in `AutoDeleteUseCaseTest`.
- [x] **History-Lock:** Sperre beim Öffnen des Verlaufs über `HistoryLockGate` und System-Bestätigung umgesetzt. Der Verlauf wird erst nach erfolgreicher Authentifizierung angezeigt, beim Verlassen bzw. im Hintergrund (`ON_STOP`) wieder gesperrt, und bei fehlender Bildschirmsperre erscheint ein Hinweis mit Einstellungs-Button. `history_lock`-Text ist angepasst.
- [x] **Slider:** Beide Slider halten lokalen State und speichern erst in `onValueChangeFinished`. Duplikat-Fenster nutzt ein 1000-ms-Raster und Default 2000 ms in DataStore, UI-State und ScannerViewModel.
- [x] **Galerie-Speichern API 26–28:** `WRITE_EXTERNAL_STORAGE` wird bis SDK 28 zur Laufzeit angefragt; Ablehnung zeigt eine lokalisierte Meldung. Auf API 29+ bleibt es ohne Permission. `GeneratorScreen` nutzt Permission-Launcher, führt das Speichern auf `Dispatchers.IO` aus und zeigt Erfolg/Fehler aus dem Exporter-Ergebnis.
- [x] **`QrImageExporter`:** `compress()`-Ergebnis wird geprüft; bei Fehlern wird der Pending-Eintrag gelöscht und ein typisiertes Fehlerergebnis zurückgegeben. `share()` nutzt `runCatching`, lokalisierten Chooser-Titel und Fehlerfeedback; Datei-IO läuft auf `Dispatchers.IO`.

**Tests:** `AutoDeleteUseCaseTest` für Auto-Delete beim Start mit Fake-Repository; `HistoryLockGateTest` für den Lock-Zustand. Manuell offen: Auto-Delete nach Neustart ohne Settings öffnen, History-Lock, Slider, Galerie-Speichern auf API 26–28 (Emulator, falls verfügbar).

**Commit-Vorschlag:** `Fix auto-delete startup, gallery save permissions and settings behavior`

## Step 8 – Lokalisierung und Layout

**Erledigt (2026-12-31):**

- [x] **Hart codierte Texte:** History-Filter/Sortierung/Notiz-Platzhalter, Settings-Abschnitte/Auto-Delete-Labels und alle Generator-Platzhalter als Ressourcen in beiden Sprachen gepflegt. `QrImageExporter`-Chooser-Titel war bereits als Ressource vorhanden. Content-Descriptions geprüft; die Notiz-Aktion beschreibt jetzt Hinzufügen oder Bearbeiten.
- [x] **App-Name angleichen:** Beide Sprachdateien nutzen jetzt `QR & Barcode Scanner`.
- [x] **Sprache:** Standard ist `system`; in Settings gibt es die Option „Systemsprache“. `LocaleHelper` setzt dafür eine leere `LocaleListCompat` und lässt die App der Systemsprache folgen. Update-Notizen nutzen die effektive Sprache aus `LocalConfiguration`; die unnötige `languageCode`-Weitergabe an `MainScreen` und der ungenutzte `dark_mode`-String sind entfernt.
- [x] **Ungenutzte Strings:** Alte Generator-Styling-/Größen-Strings, generische Backup-Fehler, ungenutzte WLAN-Verschlüsselungs-Strings, `error_field_required` und `dark_mode` entfernt. `undo`/`scan_deleted` sind durch die Undo-Snackbar genutzt, `add_note` durch die Notiz-Aktion.
- [x] **Kontrast:** Batch-Chip nutzt im ausgewählten Zustand `primary`/`onPrimary` statt festem Weiß; das ausgewählte Navigationslabel nutzt im hellen Theme `primary`. `MainScreen` erhält das aufgelöste `darkTheme`, statt die Systemeinstellung erneut abzufragen.
- [x] **Layout:** Generator-Segmentleiste ohne Icons, QR-Vorschau und Platzhalter auf verfügbare Breite begrenzt mit 1:1-Seitenverhältnis; Auto-Delete- und Sprach-Chips als `FlowRow`; Erscheinungsbild-Karten zusammengeführt. Screens nutzen nur Top-/Horizontal-Insets, da die Bottom-Bar den unteren Inset bereits abdeckt.

**Tests:** `./gradlew.bat testDebugUnitTest assembleDebug` erfolgreich. Manuell offen: beide Sprachen auf allen Screens, kleines Display, hell/dunkel.

**Commit-Vorschlag:** `Localize UI and fix responsive layout issues`

## Step 9 – Release, Doku und optionale Härtung

- [x] **Version:** Auf `1.2.2` / `versionCode 14` gebumpt; `RELEASE_NOTES.md`, `Agents.md` und `README.md` aktualisiert.
- [x] **Release:** Tag `v1.2.2` und GitHub-Release `Release v1.2.2` mit APK-Asset `QR_Barcode_Scanner_v1.2.2.apk` im öffentlichen Repo `FynnJS/QR-Barcode-Scanner` veröffentlicht (freigegeben durch den Nutzer). Update-Flow mit echtem neueren Release getestet.
- [x] **Optional – Backup-Regeln:** `scan_database` (inkl. WAL/SHM/Journal) und `datastore/settings.preferences_pb` sind in `backup_rules.xml` und `data_extraction_rules.xml` vom Cloud-Backup ausgeschlossen; `allowBackup` bleibt für Gerätetransfer und explizites JSON-Backup aktiv und ist dokumentiert.
- [x] **Optional – Room:** `exportSchema = true` mit `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` aktiviert, Schema `2.json` unter `app/schemas/` eingecheckt. Migration `1 -> 2` auf dem Emulator mit einer v1-Datenbank getestet: `LegacyScan` und Notiz blieben erhalten, neue Spalten wurden angelegt.
- [x] **Optional – CSV-Formel-Injection:** Führende `=`, `+`, `-`, `@`, Tab- oder CR-Zeichen werden mit einem Apostroph entschärft; Test in `CsvFormatterTest`.
- [x] **Optional – Deep Links:** `MainActivity` nutzt `singleTop`, behandelt Deep Links in `onCreate` (nur bei Neustart) und `onNewIntent` und navigiert nur, wenn die Zielroute nicht bereits offen ist. Der Parser `deepLinkTarget` in `util/DeepLinkParser.kt` wertet das Ziel nach `qrscanner://` aus (nicht per `contains`, weil das Schema selbst `scan` enthält) und ist durch `DeepLinkParserTest` abgedeckt.
- [x] **Qualität:** Unit-Tests, `assembleDebug` und `assembleRelease` erfolgreich. Auf dem Emulator (Pixel 9 und Pixel 9a mit 840×1900, API 37) geprüft: alle Tabs, Englisch/Deutsch/Systemsprache, Generator, Galerie-Speichern, Galerie-Scan, Kopieren, Verlauf, Löschen mit Undo, History-Lock ohne Bildschirmsperre, Deep Links ohne doppelte Route, Migration 1→2, Upgrade Debug→Release mit erhaltenen Daten. Gerätetest auf API 26–28 bleibt offen.

**Commit-Vorschlag:** `Prepare release 1.2.2`

**Hinweis:** Veröffentlichung (Tag, GitHub-Release, APK-Upload) erst nach ausdrücklicher Freigabe.

## Offene Produktentscheidungen

- **WLAN verbinden:** In Step 6 entschieden und umgesetzt: API-29+-Systemdialog (`WifiNetworkSuggestion`/`ACTION_WIFI_ADD_NETWORKS`), für Android 8/9 nur Kopieren mit Hinweis.
- **History-Lock:** In Step 7 entschieden und umgesetzt: `KeyguardManager.createConfirmDeviceCredentialIntent` (System-Geräte-Credential, keine neue Bibliothek).
- **Release-Version:** In Step 9 auf `1.2.2` (`versionCode 14`) festgelegt und als `v1.2.2` veröffentlicht.
