<p align="center">
  <img src="docs/icon.png" width="112" alt="Simple PDF Merger app icon">
</p>

<h1 align="center">Simple PDF Merger Desktop</h1>

<p align="center">
  <b>Merge PDF files on Windows and Linux – sorted, with bookmarks, fully offline</b><br>
  Folder or file selection · bookmarks from file names · background processing · 11 interface languages
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Windows 10 and 11, 64-bit" src="https://img.shields.io/badge/Windows-10%20%7C%2011%20x64-0078D4">
  <img alt="Linux x86-64" src="https://img.shields.io/badge/Linux-x86--64-FCC624">
  <a href="../../releases/latest"><img alt="Version 5.0" src="https://img.shields.io/badge/Version-5.0-success"></a>
  <img alt="No internet connection required" src="https://img.shields.io/badge/Internet-not%20required-lightgrey">
</p>

<p align="center">
  <b>English</b> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

Simple PDF Merger combines several PDF files into one. The files are sorted alphabetically by file name, and each of them can get its own bookmark in the new document, named after the original file. Everything happens on your computer: the program never connects to the internet.

This is the desktop edition of the Android app [Simple PDF Merger](../../../Simple-PDF-Merger), with the same functions and the same version number. Windows and Linux share one source code, so both editions behave the same.

**Download:** the files for Windows and Linux are on the [Releases page](../../releases/latest). Requires Windows 10 or 11 (64-bit) or a 64-bit Linux distribution (x86-64, glibc 2.17 or newer).

| | |
|---|---|
| <img src="docs/screenshots/en/1-language.png" alt="Language selection on first start"> | <img src="docs/screenshots/en/2-main.png" alt="Main window"> |
| Language selection on first start | Main window |
| <img src="docs/screenshots/en/3-progress.png" alt="Progress"> | <img src="docs/screenshots/en/4-settings.png" alt="Settings"> |
| Progress | Settings |

## Features

- **Folder or files:** pick a folder (subfolders included) or individual PDFs, or drag both into the window. Further files are added to the list; duplicates are skipped.
- **Alphabetical order** by file name.
- **Bookmarks from file names** (on by default): letters and digits are kept, special characters are removed. When switched off, the result has no outline at all.
- **Output folder** of your choice, kept for next time; otherwise the file goes to Downloads.
- **Progress** in percent with elapsed time and estimated time left, on Windows also on the taskbar button.
- **Background processing:** close the window and the merge continues in the notification area, or minimised on desktops without one. The computer stays awake until it is done, and a notification tells you when.
- **Large jobs:** working data goes to temporary files, so even PDFs of several gigabytes need little memory. An incomplete result is never left behind.
- **11 interface languages:** English, German, Mandarin Chinese (simplified), Hindi, Spanish, French, Arabic, Bengali, Portuguese, Russian and Urdu. Arabic and Urdu are shown right to left.
- **Debug log** that switches itself off (see below).

## Installation

| File | For |
|---|---|
| `Simple-PDF-Merger-Desktop-v5.0-Windows-Setup.exe` | Windows, installed for the current user, no administrator rights needed |
| `Simple-PDF-Merger-Desktop-v5.0-Windows-portable.zip` | Windows without installation: unpack and start `Simple PDF Merger.exe`. Settings stay in the folder `data` next to it |
| `Simple-PDF-Merger-Desktop-v5.0-Linux-x86_64.AppImage` | every Linux distribution |
| `Simple-PDF-Merger-Desktop-v5.0-Linux-amd64.deb` | Debian, Ubuntu, Linux Mint and relatives |

**Windows:** the files are not code-signed, so SmartScreen shows a warning on first start (“More info” → “Run anyway”).

**AppImage:** make the file executable and start it:

```sh
chmod +x Simple-PDF-Merger-Desktop-v5.0-Linux-x86_64.AppImage
./Simple-PDF-Merger-Desktop-v5.0-Linux-x86_64.AppImage
```

**Debian package:** the program appears in the application menu afterwards:

```sh
sudo apt install ./Simple-PDF-Merger-Desktop-v5.0-Linux-amd64.deb
```

A Java installation is not needed; the packages bring their own. If you like, compare your download with `SHA256SUMS.txt` from the same release. On first start, choose your language. You can change it later under **Settings**.

## How to use

1. Click **Choose folder** or **Choose PDFs**, or drag folders and PDFs into the window.
2. Optionally set an output folder and switch the bookmarks on or off.
3. Click **Merge PDFs now**. You can close the window while it works and choose **Continue in background**.
4. When it is done, click **Open last PDF** or **Show in folder**. The file is called `merged_<date>_<time>.pdf`.

PDFs that need a password to open have to be unlocked first. Files and folders given on the command line are added to the list.

## Debug log

- On during the first 24 hours after installation, afterwards only for a chosen period after each start (1 minute by default, up to permanently).
- Can be switched on at once from the ⋮ menu or in the settings; it then stays on until you switch it off.
- A merge that starts while logging is on is logged until it ends.
- One UTF-8 text file per start and per merge. You can view and export it in the program. Files older than 30 days are deleted automatically, at most 100 are kept.
- Logs are written in English, so that bug reports look the same in every language.

## Privacy

- No internet connection, no ads, no tracking, no account.
- Logs contain file names with their folders, steps, times, the operating system and errors – never PDF contents – and stay on your computer. Look through a log before you share it.
- Settings and logs are in `%APPDATA%\Simple-PDF-Merger` (Windows) or `~/.config/simple-pdf-merger` (Linux), temporary files in `%LOCALAPPDATA%\Simple-PDF-Merger` or `~/.cache/simple-pdf-merger`. Uninstalling keeps the settings.

## Build from source

Program and tests need JDK 25 and Maven 3.9:

```sh
mvn package
java --enable-native-access=ALL-UNNAMED -jar target/simple-pdf-merger.jar
```

`packaging/build-packages.sh` builds all packages for both systems on Linux and puts them into `target/release`. The tools it needs are listed at the top of the script. The Windows packages are made this way too; they were checked with Wine.

| Folder | Content |
|---|---|
| `src/main/java` | the program; `Merger.java` holds the PDF processing |
| `src/test/java` | automatic tests and the tool that draws the screenshots |
| `packaging` | launcher and installer for Windows, AppImage and Debian package |
| `tools` | texts of the interface |

## Translations

All interface texts are in `tools/strings_data.py`. After a change, `python3 tools/gen_strings.py` rewrites the text files in `src/main/resources` and checks that the placeholders match.

## License

Apache License 2.0 – see [LICENSE](LICENSE) and [NOTICE](NOTICE). The program uses Apache PDFBox and FlatLaf (both Apache License 2.0). The packages also contain a Java runtime (Eclipse Temurin, GPL 2 with Classpath Exception). Details: [THIRD-PARTY-NOTICES.txt](licenses/THIRD-PARTY-NOTICES.txt).

---

<sub>This page and the translations of the program were created with AI assistance. Corrections are welcome.</sub>
