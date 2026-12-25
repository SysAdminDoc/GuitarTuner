# GuitarTuner

<p align="center">
  <img src="https://raw.githubusercontent.com/SysAdminDoc/GuitarTuner/refs/heads/main/logo.png" width="300" alt="GuitarTuner logo">
</p>

![Version](https://img.shields.io/badge/version-v0.3.0-blue)
![License](https://img.shields.io/badge/license-MIT-green)
![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-lightgrey)

<p align="center">
  <a href="https://ko-fi.com/X8K126YVER">
    <img height="42" src="https://storage.ko-fi.com/cdn/kofi2.png?v=3" alt="Buy me a coffee on Ko-fi" />
  </a>
</p>

<p align="center">
  <sub><em>If this project helps you, a coffee helps me keep working on it.</em></sub>
</p>

GuitarTuner is an open-source Android tuner for acoustic guitar. It listens through the microphone, works out which open string you played, and tells you whether it's flat or sharp and which way to turn the peg. Everything runs on the phone. There are no accounts or ads, and the app doesn't have network permission.

<p align="center">
  <img src="docs/screenshots/tuner-stable-controls.png" alt="Tuner screen, ready to listen" width="260">
  <img src="docs/screenshots/tuner-main.png" alt="Tuner screen while listening to the microphone" width="260">
  <img src="docs/screenshots/tuner-settings.png" alt="Tuning presets grouped by instrument" width="260">
</p>

## Features

- Auto, Guided and Chromatic modes. Guided walks you from low E to high E and moves to the next string once the current one holds in tune. If a low string won't register, it suggests the 12th-fret harmonic. Auto ticks each string that held in tune until you stop listening. When three strings in a row are off by the same number of semitones, the tuner tells you the whole guitar is shifted.
- 18 presets grouped by instrument. Guitar has standard, half and full step down, Drop D, Drop C, double drop D, open G, D, E and A, DADGAD, 7-string and 12-string (walked course by course, with the octave strings named as such). Bass has 4-string, 5-string and Drop D. Ukulele has standard and baritone.
- Custom tunings with 1 to 12 strings from 20 to 1,400 Hz, so a mandolin or violin fits too. Build them in the app or import them as JSON.
- A normal or strobe meter, a fullscreen stage view and a pitch history timeline. The strobe turns with the string's own phase, so it stands still when you're on pitch and drifts at the beat rate when you're not.
- Capo from fret 0 to 12, A4 calibration in 1 Hz or 0.1 Hz steps (with its distance from 440 in cents), and adjustable cents tolerance and noise gate.
- Reference tones, spoken feedback, haptic confirmation and a left-handed layout. Optional sound cues beep low for flat, high for sharp and twice for in tune, and the tuner stops listening while a beep or spoken feedback plays so it never hears itself.
- An intonation check that has you play each string's 12th-fret harmonic and then the fretted 12th, shows the gap in cents and says which way to move the saddle.
- An optional setting to show the tuner over the lock screen, so you can tune between songs without unlocking. It's off until you turn it on.
- Scientific (E2) or solfege (Mi2) note names.
- TalkBack support, with the app translated into English, German, Spanish, Portuguese, French, Japanese, Korean and Simplified Chinese.
- Follows the phone's dark or light setting out of the box. You can also pin the AMOLED black dark theme or the light theme under Display.

## Install

You need Android 8.0 or newer.

1. Download the APK from the [latest release](https://github.com/SysAdminDoc/GuitarTuner/releases/latest).
2. Open it on your phone. If Android asks, let your browser or file manager install unknown apps.
3. Later releases install over the top and keep your settings.

## Verify the download

Each release ships a `SHA256SUMS.txt`. Compare it against the APK you downloaded:

```bash
sha256sum -c SHA256SUMS.txt
```

On Windows, `Get-FileHash <file>.apk -Algorithm SHA256` gives the same hash.

The APK is signed with this certificate (SHA-256):

```
DB:A1:AA:88:E3:7B:90:15:5F:CA:31:35:CA:3B:78:1D:E9:2C:22:51:07:E4:7C:98:06:E7:5B:F8:80:55:FD:D8
```

`apksigner verify --print-certs <file>.apk` prints it.

## Use

Tap **Start listening**, pluck one open string and turn the peg the way the tuner says (tune up or tune down). Pick a tuning before you start if you aren't in standard. Long-pressing the launcher icon gives you a Quick tune shortcut that starts listening straight away.

If **Input** stays at `0.0%` while listening, Android is handing the app silence. Check the microphone privacy toggle, the app's microphone permission, and whether another app is holding the mic. If Input moves but no string shows up, sound is getting through, so move closer, play one string at a time, or lower the noise gate.

Emulator audio isn't reliable for this. Test on a real phone.

## Custom tuning JSON

The Import button takes a file shaped like this:

```json
{
  "schemaVersion": 1,
  "tunings": [
    {
      "id": "custom_open_g",
      "name": "Open G",
      "strings": [
        { "stringNumber": 6, "name": "D", "note": "D2", "frequencyHz": 73.42 },
        { "stringNumber": 5, "name": "G", "note": "G2", "frequencyHz": 98.0 },
        { "stringNumber": 4, "name": "D", "note": "D3", "frequencyHz": 146.83 },
        { "stringNumber": 3, "name": "G", "note": "G3", "frequencyHz": 196.0 },
        { "stringNumber": 2, "name": "B", "note": "B3", "frequencyHz": 246.94, "centsOffset": -3 },
        { "stringNumber": 1, "name": "D", "note": "D4", "frequencyHz": 293.66 }
      ]
    }
  ]
}
```

`centsOffset` is optional. It moves that string's target up to 50 cents either way, for players who sweeten a tuning, and leaving it out means 0. The editor has the same field next to each string's frequency.

## Privacy

The manifest asks for `RECORD_AUDIO` and nothing else. Audio is analyzed in memory while the tuner is on screen and is never saved or uploaded. Settings and custom tunings stay on the phone and go away when you clear the app's data or uninstall it.

If the app crashes, it keeps a short report on the phone (the error, the app version and the Android version, never audio or anything you typed). Only the last five are kept. The privacy screen shows how many there are and lets you share or delete them, and nothing leaves the phone unless you share it.

## Build

You'll need JDK 21 and Android SDK platform 37.2. The Gradle wrapper handles the rest.

```powershell
$env:JAVA_HOME = "<path to JDK 21>"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat check assembleDebug
```

For a signed release build, set `GUITARTUNER_KEYSTORE_PATH`, `GUITARTUNER_KEYSTORE_PASSWORD`, `GUITARTUNER_KEY_ALIAS` and `GUITARTUNER_KEY_PASSWORD`, then run `.\gradlew.bat assembleRelease`. Without those four, Gradle still finishes but writes an unsigned `app-release-unsigned.apk`.

`.\gradlew.bat :app:cyclonedxBom` writes a CycloneDX bill of materials.

Release builds ship a baseline profile from `app/src/release/generated/baselineProfiles`, so Android compiles the code a cold start needs ahead of time. On a Galaxy S25 it cut the median cold start from 195 ms to 150 ms. To regenerate it, connect one phone running Android 9 or newer, set `ANDROID_SERIAL` to it and run `.\gradlew.bat :app:generateReleaseBaselineProfile "-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.enabledRules=BaselineProfile"`. `StartupBenchmark` in the `baselineprofile` module measures the difference.

## Credits

Pitch detection is built on the YIN algorithm by Alain de Cheveigné and Hideki Kawahara (2002).

## License

MIT. See [LICENSE](LICENSE).
