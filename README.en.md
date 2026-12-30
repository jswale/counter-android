<img src="design/logo-instants-v2.png" alt="Instants icon" width="128">

# Instants — Android counters

[Français](README.md) · **English**

[![Version](https://img.shields.io/github/v/release/jswale/counter-android?label=version)](https://github.com/jswale/counter-android/releases/latest)
[![Last commit](https://img.shields.io/github/last-commit/jswale/counter-android?label=last%20commit)](https://github.com/jswale/counter-android/commits/main)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Java 17](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
[![MIT License](https://img.shields.io/badge/license-MIT-blue)](LICENSE)

Native Android app with no account and no network connection. The app interface is in French; widget units also support English. Compatible with Android 8.0 (API 26) and later.

The app theme automatically follows the phone's light/dark setting, including input dialogs and date/time pickers. Counter text colors are adjusted to keep a readable contrast on light backgrounds, without changing the saved color. Widgets have a background filled entirely with the counter's color, with no border, and white or black text chosen automatically to maximize contrast.

- List of stopwatches and countdowns, stored locally.
- Optional name with emojis, six colors to choose from.
- Adaptive display: seconds, minutes, hours, then days.
- Detail screen: edit the name, type, color and date/time; reset with confirmation; delete with confirmation.
- Reset for stopwatches only: restarts from now. Countdowns keep their due date, which can be changed from the detail screen.
- Stopwatch history: each reset records the elapsed time with its dates. The detail screen shows the average, not counting the current run; tapping that line opens the list.
- Compact home screen: title and “+” button, then cards with the name and “↗ Depuis” (since) or “↘ À venir” (upcoming) right before the duration. No slogan, date or help text; tapping a card opens its detail screen.
- Four display styles (icon next to “+”): Classic, Mosaic, Rings and Typographic. A countdown ring fills up to the deadline; a stopwatch ring follows the current 24 hours.
- Widgets from 1 × 1, resizable in both directions, with several widgets possible for the same counter. The actual size depends on the launcher's grid.
- Tapping a widget opens the detail screen of its counter directly.

## Download

**[Download the APK (latest version)](https://github.com/jswale/counter-android/releases/latest/download/Instants.apk)** — Android 8.0 or later. Android may ask you to allow app installs from your browser.

Instants does not connect to the internet, so it cannot tell you about new versions. To be notified, install [Obtainium](https://github.com/ImranR98/Obtainium) and add the address `https://github.com/jswale/counter-android`: it watches published versions and offers to install them. From version 1.2 onwards, updates keep your counters. From an earlier version, you must uninstall Instants first, which deletes your counters, because the signing key has changed.

## Screenshots

<p align="center">
  <img src="docs/captures/classique.png" alt="Classic display, light theme" width="24%">
  <img src="docs/captures/mosaique.png" alt="Mosaic display, light theme" width="24%">
  <img src="docs/captures/anneaux.png" alt="Rings display, dark theme" width="24%">
  <img src="docs/captures/typographique.png" alt="Typographic display, dark theme" width="24%">
  <img src="docs/captures/fiche.png" alt="Countdown detail screen, Rings display" width="24%">
  <img src="docs/captures/fiche-mosaique.png" alt="Stopwatch detail screen, Mosaic display" width="24%">
  <img src="docs/captures/apercu.png" alt="Widget preview before adding it" width="24%">
  <img src="docs/captures/widgets.png" alt="Widgets on the home screen" width="24%">
</p>

## Usage

Tap **Ajouter un compteur** (Add a counter), choose the type and, for a countdown, a due date in the future. The name is optional; you can type emojis with the Android keyboard.

From the detail screen, **Ajouter un widget** (Add a widget) asks the launcher to add it. You can also long-press the home screen, choose **Widgets → Instants**, then select a counter. Then long-press the widget to resize it.

The widget shows the start of the name on a single line (with “…” if needed), then a whole number on its own, then its unit on the next line. If the name is empty, its line is hidden. The unit is the largest that applies: seconds under 60 seconds, minutes under an hour, hours under a day, then days. The number is rounded down. Units follow the phone's language: `sec`, `min`, `heure(s)`, `jour(s)` in French; `sec`, `min`, `hour(s)`, `day(s)` in English and all other languages. Changing the language refreshes the widgets.

The refresh is scheduled for the next change of number or unit; visual updates do not wake the phone. Battery saving may delay them. A countdown's due date uses an alarm that can wake the system to freeze its value at zero. On Android 12, if the exact alarm permission is denied, updates may be delayed. No sound or notification is produced.

## Build

Open this folder in Android Studio, set up Android SDK 36 and use **Java 17 or 21** for Gradle. The wrapper uses Gradle 8.14.3 and the Android plugin 8.13.0. `local.properties` contains the SDK path on your machine and is excluded from Git.

```powershell
.\gradlew.bat assembleDebug lintDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`. It is signed with the development key.

For a release APK, create `keystore.properties` at the project root (excluded from Git):

```properties
storeFile=C:/Users/you/.android/instants-release.jks
storePassword=…
keyAlias=instants
```

```powershell
.\gradlew.bat assembleRelease
```

APK: `app/build/outputs/apk/release/app-release.apk`. Keep a backup of the key and its password: without them, no update can be installed over an existing version.

## Emulator checks

The instrumented tests, which have no external dependencies, check format thresholds, future/past dates, resets, saving with emojis and color, the absence of duplicates when editing, deletion, navigation to the detail screen and widget configuration. They restore any existing counters after running.

```powershell
.\gradlew.bat assembleDebug assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w fr.instants.app.test/fr.instants.app.CounterChecks
```

Technical references: [Android widgets](https://developer.android.com/develop/ui/views/appwidgets/advanced), [RemoteViews](https://developer.android.com/reference/android/widget/RemoteViews), [alarms and permissions](https://developer.android.com/develop/background-work/services/alarms).

## Scripts

The `scripts` folder automates these steps on Windows (messages are in French). Run them from the project root; `Get-Help .\scripts\publier.ps1 -Full` shows the help of each one.

| Script | When to run it | What it does |
| --- | --- | --- |
| `verifier.ps1` | After each code change, before committing | Builds, runs lint and all the tests on an emulator |
| `compiler.ps1` | To get an APK to install yourself, without publishing | Produces the signed `app/build/Instants.apk` and checks its signature |
| `tester-mise-a-jour.ps1` | After `compiler.ps1`, when the way counters are saved has changed | Installs the APK over the latest published version and checks that a counter is kept |
| `captures.ps1` | When the look has changed, before publishing | Retakes the eight screenshots in `docs/captures` with demo counters |
| `publier.ps1 1.5` | When everything is committed and ready to go out | Bumps the version, runs the first three scripts, asks for confirmation, then commits, pushes and publishes on GitHub |

`commun.ps1` holds the shared functions and is not run on its own.

To publish: commit your changes, write the release notes in `notes.md` at the root (ignored by Git), then run `.\scripts\publier.ps1 1.5`. Nothing is sent until you answer “oui”.

You need `JAVA_HOME` (Java 17 or 21), the Android SDK, a virtual device and, for signed builds and publishing, `keystore.properties` and [GitHub CLI](https://cli.github.com) signed in. The emulator runs without a window and read-only: your virtual device is not modified. `captures.ps1` needs an image with the Pixel launcher (Google APIs or Google Play).

## License

Distributed under the [MIT](LICENSE) license.
