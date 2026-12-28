# Why1Time — Benutzerhandbuch

Geschützte Bildschirm- und Audioaufnahmen auf gerooteten Android-12+-Telefonen mit Magisk.

## Schnellstart

1. Lade `Why1Time-installer-v*.zip` von den Releases herunter und entpacke es auf dem PC.
2. Aktiviere auf dem Telefon Entwickleroptionen und USB-Debugging und verbinde es mit dem PC.
3. Auf Magisk 31.1 oder neuer: Öffne Magisk, Tab Superuser, tippe auf + und aktiviere Shell. Auf älterem Magisk: bestätige die Root-Abfrage.
4. Starte `install-why1time.cmd` (Windows) oder `install-why1time.sh` (Linux/macOS).
5. Öffne nach dem Neustart Why1Time und prüfe, ob der Helper verbunden ist.

## So funktioniert die App

| Teil | Aufgabe | Rechte |
|---|---|---|
| Why1Time-App | Panel, Einstellungen, speichert Dateien | Normale App, kein Root |
| Helper | Nimmt Bildschirm und Audio auf | Systembenutzer (UID 1000) |
| Magisk-Modul | Startet den Helper beim Hochfahren | Root für wenige Sekunden |

Ablauf:

1. Der Helper wartet auf eine Geste oder einen Befehl der App.
2. Die App öffnet das Glas-Panel.
3. Wähle Screenshot, Video oder Audio.
4. Der Helper erstellt ein sicheres virtuelles Display und/oder nimmt Audio auf.
5. Die App speichert die Datei in MediaStore.

Stopp, Bildschirm aus oder App geschlossen: Der Helper beendet die Aufnahme und gibt alles frei. Die App hat kein Internet, keine Werbung und ruft nie `su` auf. Sie spricht über einen lokalen Socket mit dem Helper, und der Helper akzeptiert nur die installierte App.

## So funktioniert Root

1. Du entsperrst den Bootloader: Das löscht alle Daten des Telefons.
2. Du installierst Magisk durch Patchen des Boot-Images.
3. Du installierst das Why1Time-Modul (über den Installer oder die Magisk-App).
4. Bei jedem Start läuft `service.sh` als Root, startet den Helper mit `su 1000 -c ...` und beendet sich.
5. Der Helper prüft, ob er UID 1000 ist, und lehnt jede andere UID ab.

Kein Root-Prozess bleibt aktiv. Magisk ist systemless: Die Systempartition bleibt unverändert und die SELinux-Richtlinie wird nicht angefasst.

## Funktionen

### Aufnahme

| Funktion | Was sie macht | Datei |
|---|---|---|
| Screenshot | PNG in voller Auflösung, auch von `FLAG_SECURE`-Fenstern | `Pictures/Why1Time` |
| Video | H.264-MP4 mit 30 fps, Qualität Nativ/75 %/50 %, mit Audio wenn verfügbar | `Movies/Why1Time` |
| Audio | M4A (AAC), nur Ton | `Music/Why1Time` |

### Audioquellen

| Quelle | Was sie aufnimmt |
|---|---|
| Automatisch (Standard) | Wählt selbst zwischen System, Anrufen/VoIP und Mikrofon |
| System (Medien) | Videos, Sprachnachrichten, Musik |
| Anrufe und VoIP | Telefonate und WhatsApp/VoIP |
| Mikrofon | Das Telefonmikrofon |

System- und Anrufaudio wird auch bei Mediom-Lautstärke 0 aufgenommen; die Lautstärke ändert sich nicht.

### Panel öffnen

| Weg | Benutzung |
|---|---|
| Langdruck auf Recents | Quadratische Taste 0,4 s halten. Kurzes Tippen öffnet Recents. Nur bei 3-Tasten-Navigation. |
| Schwebende Blase | In den Einstellungen einschalten und antippen. Frei verschiebbar. Für Gestennavigation. |
| Quick-Settings-Kachel | Kachel Why1Time hinzufügen. Öffnet das Panel oder die App, wenn der Dienst aus ist. |
| Overlay anzeigen | Schaltfläche in der App. Braucht den aktiven Bedienungshilfen-Dienst. |

### Panel und App

| Element | Was es macht |
|---|---|
| Glas-Panel | Screenshot, Video, Audio, Alles stoppen, Schließen; sichtbarer Status während der Aufnahme |
| App — Status | Helper verbunden und Version, Bedienungshilfen an/aus, Schaltflächen Bedienungshilfen und Overlay anzeigen |
| Schnellaufnahme | Dieselben Schaltflächen Screenshot, Video und Audio |
| Einstellungen | Audioquelle, Videoqualität, schwebende Blase |
| Letzte Aufnahmen und Info | Liste der letzten Dateien; App-/Helper-Version, Unlicense, kein Tracking |

Dateien heißen `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Das Helper-Log liegt in `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Vorteile

- Nimmt `FLAG_SECURE`-Fenster auf, etwa WhatsApp-View-once-Fotos und -Videos.
- Nimmt System- und Anruf-/VoIP-Audio auch bei Lautstärke 0 auf.
- Keine Internet-Berechtigung, keine Werbung, keine Telemetrie.
- Die App hat kein Root; Root wird nur beim Start verwendet, um den Helper zu starten.
- Magisk lässt sich leicht entfernen: keine Änderungen an der Systempartition.

## Nachteile und Grenzen

- Braucht Android 12+, einen entsperrten Bootloader und Magisk.
- Bootloader-Entsperrung löscht Daten und kann Play Integrity brechen (Banken, Zahlungen).
- DRM-Inhalte (Netflix und ähnliche) bleiben schwarz.
- Standbild = ein Videobild; Drehung während der Aufnahme wird nicht unterstützt.
- Einige Prüfungen auf einem echten Magisk-Telefon sind offen: Modulstart, WhatsApp View-once, echte Anrufe, VoIP-Audio, Lautsprecher während eines Anrufs.

## Risiken

- Root gibt volle Kontrolle über das Telefon: Ein bösartiges Modul oder eine App kann alles lesen und ändern.
- Entsperrter Bootloader = weniger sicheres Telefon bei Verlust oder Leihe.
- Shell für ADB freizugeben gibt jedem PC mit USB-Debugging Root.
- Aufnahmen sind nicht verschlüsselt und können sensible Daten enthalten.
- Ein entsperrter Bootloader kann Banking-Apps und OTA-Updates ablehnen.

## Rückgängig machen

1. Starte `uninstall-why1time.cmd` (Windows) oder `uninstall-why1time.sh` (Linux/macOS) mit verbundenem Telefon.
2. Oder: Entferne das Modul Why1Time in Magisk, schalte "Why1Time overlay" in den Bedienungshilfen aus und deinstalliere die App.
3. Starte das Telefon neu: Der Helper stoppt und das Modul ist weg.
4. Um Magisk zu entfernen: Stelle das originale Boot-Image wieder her (Magisk-Backup oder Firmware) und starte neu.
5. Der Bootloader bleibt entsperrt; ein erneutes Sperren löscht die Daten erneut.

Aufgenommene Dateien bleiben in `Pictures/Why1Time`, `Movies/Why1Time` und `Music/Why1Time`. Das Modul liegt nur in `/data/adb/modules/why1time` (und in `modules_update` vor dem Neustart).

## Wenn etwas fehlschlägt

- `Magisk was not found` → Installiere Magisk auf einem Telefon mit entsperrtem Bootloader.
- `Root access was denied` → Erlaube Shell in Magisk (Superuser, +).
- `Helper nicht verbunden` → Prüfe, ob das Modul Why1Time in Magisk aktiv ist, und starte neu.
- Schwarzes Video oder schwarzer Screenshot → DRM-Inhalt.
- Installation fehlgeschlagen → Lies `[ERROR]` und `[SOLUTION]` und folge den Schritten.

## Nächster Schritt

Öffne die Why1Time-App und prüfe, ob oben "Helper verbunden" steht.
