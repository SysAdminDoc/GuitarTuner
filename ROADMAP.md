# GuitarTuner Roadmap

Actionable work only. Historical and completed roadmap material is archived in CHANGELOG.md; blocked work is kept in Roadmap_Blocked.md.

- [ ] (P2) Baseline profile for cold start
  Why: a tuner is a 30-second utility, so cold start is most of the experience. Baseline profiles cut startup 15-40% in published case studies.
  Touches: new baselineprofile module (Macrobenchmark generator), app/build.gradle.kts.
  Acceptance: profile generated on a physical phone and bundled in the release; a macrobenchmark shows a measurable cold-start improvement.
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

## Research-Driven Additions

Evidence and sources for each item are in RESEARCH.md. Paths are relative to `app/src/main/java/com/sysadmindoc/guitartuner/` unless they start with `app/` or `gradle/`.

### P1

### P2

### P3

- [ ] (P3) Strobe turned by measured phase
  Why: the strobe's speed comes from the detected cents, so the stripes carry the detector's noise. A strobe turned by the signal's phase stands still when the string is in tune.
  Evidence: `ui/TunerMeterPanel.kt:295`, `pitch/PhaseRefiner.kt`, https://github.com/dsego/strobe-tuner, https://en.wikipedia.org/w/index.php?title=Electronic_tuner&action=raw
  Touches: `pitch/PhaseRefiner.kt`, `audio/AudioCaptureController.kt`, `ui/TunerMeterPanel.kt`.
  Acceptance: with a synthesized tone 1 cent sharp of the target the stripes drift at the beat rate the offset implies, and at 0 cents the measured drift over 5 seconds stays under a tenth of a stripe.
  Complexity: L
