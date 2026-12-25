# GuitarTuner Roadmap

Actionable work only. Historical and completed roadmap material is archived in CHANGELOG.md; blocked work is kept in Roadmap_Blocked.md.

## Research-Driven Additions

Evidence and sources for each item are in RESEARCH.md. Paths are relative to `app/src/main/java/com/sysadmindoc/guitartuner/` unless they start with `app/` or `gradle/`.

### P1

### P2

### P3

## Owed from the v0.3.0 release

- **Device check of the published v0.3.0 APK.** v0.3.0 went out 2026-12-25 with a green gate and a verified signature, but no phone ran the signed APK: the S25 was in a live call through the whole release, the S22 was offline and RAM had no room for an emulator. Install `GuitarTuner-v0.3.0.apk` from the release page and check:
  - it launches and Start listening opens the mic; the line under the input level reads like "Bottom mic, 48 kHz"
  - Settings shows "Tolerance" on one line
  - Guided mode on the A, D, G, B and high E strings while Play tone plays (the tone doesn't pause readings, so the phone measures its own speaker); each should land within a couple of cents
  - the screens only seen in Robolectric renders, in dark and light: intonation check, tuning editor (create and error state), strobe motion, session summary card
  - the lock screen option sets the window flag (`dumpsys window` shows it with the setting on; locking the S25 needs Matt's PIN)

  Fix anything that fails and ship it as v0.3.1. Recommend: run it on the S25 the next time it's free, because it's the phone the rest of this release was checked on and it can play the tones; fallback is the S22 for everything but the tones.
