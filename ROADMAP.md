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

- [ ] (P3) Sound cues for tuning without the screen, and speech that stays out of the microphone
  Why: spoken feedback plays while the microphone is open. Tuners built for blind players use short tones for flat, sharp and in tune, and pause detection while speech plays.
  Evidence: `audio/SpokenFeedbackController.kt`, https://github.com/mmfarahmand/minituner, https://github.com/mmfarahmand/minituner/blob/HEAD/docs/accessibility.md, https://www.applevis.com/forum/app-development-programming/victoria-free-accessible-web-based-guitar-tuner, https://www.applevis.com/apps/ios/music/talking-tuner
  Touches: `audio/SpokenFeedbackController.kt`, `audio/TonePlayer.kt`, `audio/AudioCaptureController.kt`, `settings/TunerSettings.kt`, strings in 8 locales.
  Acceptance: an optional Sound cues setting plays one low tone for flat, one high tone for sharp and two for in tune. Readings taken while a cue or speech is playing, and for 400 ms after, are dropped.
  Complexity: M

- [ ] (P3) Intonation check
  Why: forum users ask which phone tuner is good enough to set intonation, and the only guided version found is a web page.
  Evidence: https://www.guitartunepro.com/intonation-checker, https://community.justinguitar.com/t/412558
  Touches: new `ui/IntonationScreen.kt`, `tuning/TuningAnalyzer.kt`, strings in 8 locales.
  Acceptance: for each string the screen records the 12th-fret harmonic, then the fretted 12th, shows the difference in cents and says which way to move the saddle. A test feeds both tones and checks the difference and the direction.
  Complexity: M

- [ ] (P3) Strobe turned by measured phase
  Why: the strobe's speed comes from the detected cents, so the stripes carry the detector's noise. A strobe turned by the signal's phase stands still when the string is in tune.
  Evidence: `ui/TunerMeterPanel.kt:295`, `pitch/PhaseRefiner.kt`, https://github.com/dsego/strobe-tuner, https://en.wikipedia.org/w/index.php?title=Electronic_tuner&action=raw
  Touches: `pitch/PhaseRefiner.kt`, `audio/AudioCaptureController.kt`, `ui/TunerMeterPanel.kt`.
  Acceptance: with a synthesized tone 1 cent sharp of the target the stripes drift at the beat rate the offset implies, and at 0 cents the measured drift over 5 seconds stays under a tenth of a stripe.
  Complexity: L
