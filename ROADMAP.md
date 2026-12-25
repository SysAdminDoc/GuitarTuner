# GuitarTuner Roadmap

Actionable work only. Historical and completed roadmap material is archived in CHANGELOG.md; blocked work is kept in Roadmap_Blocked.md.

## Research-Driven Additions

Evidence and sources for each item are in RESEARCH.md. Paths are relative to `app/src/main/java/com/sysadmindoc/guitartuner/` unless they start with `app/` or `gradle/`.

### P1

### P2

### P3

## Owed from the v0.3.0 release

- **Check v0.3.0 with a ringing string.** The published APK was walked on the S25 right after the release: install and launch (cold start 162 ms), mic capture with the line reading "Bottom mic, 48 kHz", Tolerance on one line, the lock screen setting (Android marks the tuner as covering the keyguard only while it's on), the intonation screen and its "No steady reading" message, the tuning editor's create and error states, the privacy screen's crash report section and the strobe meter at rest, with nothing in the crash buffer. Still unchecked because each needs real sound: readings from a played note across the six strings, the strobe's motion, the session summary card, and sharing a crash report (needs a crash). Play tone can't stand in, because it stops the mic while it plays. Recommend: Matt tunes a guitar with the app on the S25 once, because only a real string drives the detector, the strobe and the summary end to end; fallback is reference tones from the PC speakers next to the S25 while it listens, at a time Matt is fine with sound from the PC.
