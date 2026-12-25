# GuitarTuner Roadmap

Actionable work only. Historical and completed roadmap material is archived in CHANGELOG.md; blocked work is kept in Roadmap_Blocked.md.

- [ ] (P2) Baseline profile for cold start
  Why: a tuner is a 30-second utility, so cold start is most of the experience. Baseline profiles cut startup 15-40% in published case studies.
  Touches: new baselineprofile module (Macrobenchmark generator), app/build.gradle.kts.
  Acceptance: profile generated on a physical phone and bundled in the release; a macrobenchmark shows a measurable cold-start improvement.
  Complexity: S

- [ ] (P2) Solfege note names only show in the wide layout
  Why: the phone layout never passes the note-name setting to the meter panel, and fullscreen, the guided prompt, the string buttons, the session summary and spoken feedback always use scientific names.
  Where: ui/TunerScreen.kt, ui/FullscreenTunerView.kt, ui/TunerMeterPanel.kt, ui/TunerComponents.kt, ui/SessionSummaryCard.kt, MainActivity.kt.
  Acceptance: with Solfege selected, every note shown or spoken on a phone reads Mi2, not E2.
  Complexity: S

- [ ] (P3) Tuning editor error messages are English only
  Why: the four validation messages and the Hz field label in ui/TuningEditorScreen.kt are hard-coded, so they ignore the device language.
  Touches: ui/TuningEditorScreen.kt, strings.xml in all 8 locales.
  Acceptance: saving an invalid tuning on a German phone shows a German message.
  Complexity: S

- [ ] (P3) Fullscreen sizing on small phones and tablets
  Why: v0.2.0 caps fullscreen text by height as well as width, but it hasn't been looked at on a small phone or a tablet.
  Where: ui/FullscreenTunerView.kt.
  Acceptance: no clipping or overflow on a 360dp phone and a tablet-sized window.
  Complexity: S

- [ ] (P3) Font scaling to 200%
  Why: Android lets users scale fonts system-wide up to 200%. The fixed `fontSize = 92.sp` in fullscreen and the compact readout metrics may clip at large scales.
  Touches: `FullscreenTunerView.kt`, `TunerReadouts.kt`, `TunerMeterPanel.kt`.
  Acceptance: all text readable and unclipped at font scale 200% on a 360dp phone.
  Complexity: S
