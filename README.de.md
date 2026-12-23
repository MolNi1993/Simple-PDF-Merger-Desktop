<p align="center">
  <img src="docs/icon.png" width="112" alt="App-Symbol von Simple PDF Merger">
</p>

<h1 align="center">Simple PDF Merger Desktop</h1>

<p align="center">
  <b>PDF-Dateien unter Windows und Linux zusammenfügen – sortiert, mit Lesezeichen, komplett offline</b><br>
  Ordner- oder Dateiauswahl · Gliederung aus Dateinamen · Arbeit im Hintergrund · 11 Oberflächensprachen
</p>

<p align="center">
  <a href="LICENSE"><img alt="Lizenz: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Windows 10 und 11, 64 Bit" src="https://img.shields.io/badge/Windows-10%20%7C%2011%20x64-0078D4">
  <img alt="Linux x86-64" src="https://img.shields.io/badge/Linux-x86--64-FCC624">
  <a href="../../releases/latest"><img alt="Version 5.0" src="https://img.shields.io/badge/Version-5.0-success"></a>
  <img alt="Keine Internetverbindung nötig" src="https://img.shields.io/badge/Internet-not%20required-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.fr.md">Français</a> ·
  <b>Deutsch</b> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

Simple PDF Merger fügt mehrere PDF-Dateien zu einer einzigen zusammen. Die Dateien werden alphabetisch nach Dateinamen sortiert, und jede kann in der neuen Datei ein eigenes Lesezeichen mit ihrem ursprünglichen Namen bekommen. Alles geschieht auf dem eigenen Computer: Das Programm baut nie eine Internetverbindung auf.

Dies ist die Desktop-Ausgabe der Android-App [Simple PDF Merger](../../../Simple-PDF-Merger), mit denselben Funktionen und derselben Versionsnummer. Windows und Linux teilen sich einen Quellcode, deshalb verhalten sich beide Ausgaben gleich.

**Download:** Die Dateien für Windows und Linux liegen auf der [Release-Seite](../../releases/latest). Benötigt Windows 10 oder 11 (64 Bit) oder eine 64-Bit-Linux-Distribution (x86-64, glibc 2.17 oder neuer).

| | |
|---|---|
| <img src="docs/screenshots/de/1-language.png" alt="Sprachwahl beim ersten Start"> | <img src="docs/screenshots/de/2-main.png" alt="Hauptfenster"> |
| Sprachwahl beim ersten Start | Hauptfenster |
| <img src="docs/screenshots/de/3-progress.png" alt="Fortschritt"> | <img src="docs/screenshots/de/4-settings.png" alt="Einstellungen"> |
| Fortschritt | Einstellungen |

## Funktionen

- **Ordner oder Dateien:** einen Ordner (einschließlich Unterordnern) oder einzelne PDFs wählen oder beides ins Fenster ziehen. Weitere Dateien ergänzen die Liste; doppelte werden übersprungen.
- **Alphabetische Reihenfolge** nach Dateinamen.
- **Gliederung aus Dateinamen** (standardmäßig an): Buchstaben und Ziffern bleiben erhalten, Sonderzeichen werden entfernt. Ist sie ausgeschaltet, enthält das Ergebnis überhaupt keine Gliederung.
- **Ausgabeordner** nach Wahl, der für das nächste Mal gespeichert bleibt; sonst landet die Datei in „Downloads“.
- **Fortschritt** in Prozent mit vergangener Zeit und geschätzter Restzeit, unter Windows auch auf der Schaltfläche in der Taskleiste.
- **Arbeit im Hintergrund:** Das Fenster lässt sich schließen, während die Verarbeitung im Infobereich weiterläuft (minimiert, wenn der Desktop keinen hat). Der Computer bleibt so lange wach, und eine Benachrichtigung meldet das Ende.
- **Große Aufträge:** Arbeitsdaten liegen in temporären Dateien, deshalb brauchen auch PDFs von mehreren Gigabyte wenig Arbeitsspeicher. Ein unvollständiges Ergebnis bleibt nie zurück.
- **11 Oberflächensprachen:** Englisch, Deutsch, Mandarin (vereinfachtes Chinesisch), Hindi, Spanisch, Französisch, Arabisch, Bengali, Portugiesisch, Russisch und Urdu. Arabisch und Urdu werden von rechts nach links dargestellt.
- **Debug-Protokoll**, das sich selbst wieder abschaltet (siehe unten).

## Installation

| Datei | Für |
|---|---|
| `Simple-PDF-Merger-Desktop-v5.0-Windows-Setup.exe` | Windows, Installation für das eigene Benutzerkonto, ohne Administratorrechte |
| `Simple-PDF-Merger-Desktop-v5.0-Windows-portable.zip` | Windows ohne Installation: entpacken und `Simple PDF Merger.exe` starten. Die Einstellungen bleiben im Ordner `data` daneben |
| `Simple-PDF-Merger-Desktop-v5.0-Linux-x86_64.AppImage` | jede Linux-Distribution |
| `Simple-PDF-Merger-Desktop-v5.0-Linux-amd64.deb` | Debian, Ubuntu, Linux Mint und verwandte |

**Windows:** Die Dateien sind nicht signiert, deshalb zeigt SmartScreen beim ersten Start eine Warnung („Weitere Informationen“ → „Trotzdem ausführen“).

**AppImage:** die Datei ausführbar machen und starten:

```sh
chmod +x Simple-PDF-Merger-Desktop-v5.0-Linux-x86_64.AppImage
./Simple-PDF-Merger-Desktop-v5.0-Linux-x86_64.AppImage
```

**Debian-Paket:** Das Programm erscheint danach im Anwendungsmenü:

```sh
sudo apt install ./Simple-PDF-Merger-Desktop-v5.0-Linux-amd64.deb
```

Java muss nicht installiert sein, die Pakete bringen es mit. Wer möchte, vergleicht den Download mit `SHA256SUMS.txt` aus demselben Release. Beim ersten Start die Sprache wählen. Sie lässt sich später unter **Einstellungen** ändern.

## Bedienung

1. **Ordner wählen** oder **PDFs wählen** anklicken oder Ordner und PDFs ins Fenster ziehen.
2. Bei Bedarf einen Ausgabeordner festlegen und die Gliederung ein- oder ausschalten.
3. **PDFs jetzt zusammenfügen** anklicken. Während der Verarbeitung kann man das Fenster schließen und **Im Hintergrund weiter** wählen.
4. Danach **Letzte PDF öffnen** oder **Im Ordner anzeigen** anklicken. Die Datei heißt `zusammengefuegt_<Datum>_<Uhrzeit>.pdf`.

PDFs, die sich nur mit Passwort öffnen lassen, müssen vorher entsperrt werden. Dateien und Ordner auf der Befehlszeile werden in die Liste übernommen.

## Debug-Protokoll

- Aktiv in den ersten 24 Stunden nach der Installation, danach nur für einen wählbaren Zeitraum nach jedem Start (standardmäßig 1 Minute, bis hin zu dauerhaft).
- Lässt sich über das Menü ⋮ oder in den Einstellungen sofort einschalten und bleibt dann an, bis man es ausschaltet.
- Ein Zusammenfügen, das bei aktivem Protokoll beginnt, wird bis zu seinem Ende protokolliert.
- Pro Start und pro Zusammenfügen entsteht eine UTF-8-Textdatei. Sie lässt sich im Programm ansehen und exportieren. Dateien älter als 30 Tage werden automatisch gelöscht, höchstens 100 bleiben erhalten.
- Die Protokolle sind auf Englisch, damit Fehlerberichte in jeder Sprache gleich aussehen.

## Datenschutz

- Keine Internetverbindung, keine Werbung, kein Tracking, kein Konto.
- Protokolle enthalten Dateinamen mit ihren Ordnern, Schritte, Zeiten, das Betriebssystem und Fehler – nie PDF-Inhalte – und bleiben auf dem Computer. Vor dem Weitergeben ein Protokoll bitte durchsehen.
- Einstellungen und Protokolle liegen in `%APPDATA%\Simple-PDF-Merger` (Windows) oder `~/.config/simple-pdf-merger` (Linux), temporäre Dateien in `%LOCALAPPDATA%\Simple-PDF-Merger` oder `~/.cache/simple-pdf-merger`. Beim Deinstallieren bleiben die Einstellungen erhalten.

## Aus dem Quellcode bauen

Programm und Tests brauchen JDK 25 und Maven 3.9:

```sh
mvn package
java --enable-native-access=ALL-UNNAMED -jar target/simple-pdf-merger.jar
```

`packaging/build-packages.sh` baut unter Linux alle Pakete für beide Systeme und legt sie in `target/release` ab. Die nötigen Werkzeuge stehen am Anfang des Skripts. Auch die Windows-Pakete entstehen so; geprüft wurden sie mit Wine.

| Ordner | Inhalt |
|---|---|
| `src/main/java` | das Programm; `Merger.java` enthält die PDF-Verarbeitung |
| `src/test/java` | automatische Tests und das Werkzeug, das die Bildschirmfotos zeichnet |
| `packaging` | Starter und Installer für Windows, AppImage und Debian-Paket |
| `tools` | Texte der Oberfläche |

## Übersetzungen

Alle Texte der Oberfläche stehen in `tools/strings_data.py`. Nach einer Änderung schreibt `python3 tools/gen_strings.py` die Textdateien in `src/main/resources` neu und prüft, ob die Platzhalter übereinstimmen.

## Lizenz

Apache License 2.0 – siehe [LICENSE](LICENSE) und [NOTICE](NOTICE). Das Programm verwendet Apache PDFBox und FlatLaf (beide Apache License 2.0). Die Pakete enthalten außerdem eine Java-Laufzeit (Eclipse Temurin, GPL 2 mit Classpath Exception). Einzelheiten: [THIRD-PARTY-NOTICES.txt](licenses/THIRD-PARTY-NOTICES.txt).

---

<sub>Diese Seite und die Übersetzungen des Programms wurden mit KI-Unterstützung erstellt. Korrekturen sind willkommen.</sub>
