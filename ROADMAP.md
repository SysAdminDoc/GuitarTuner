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

- [ ] (P1) The detector's search range ignores the capo, A4 and custom tunings
  Why: the range handed to the detector is a per-tuning constant (70 to 450 Hz by default). A capo at fret 6 puts high E at 466 Hz, a ukulele capo at fret 3 puts A at 523 Hz against a 520 Hz ceiling, and a custom string at 61.7 Hz is accepted by the editor but can never be heard.
  Evidence: `tuning/StandardGuitarTuning.kt` (`TuningDefinition` defaults, `withCapo`, `withA4Calibration`), `MainActivity.kt:101`, https://github.com/rohankhayech/Choona/issues/74, https://codeberg.org/thetwom/Tuner/issues/32
  Touches: `tuning/StandardGuitarTuning.kt`, `MainActivity.kt`, `audio/AudioCaptureController.kt` (`setTuning`), `pitch/YinPitchDetector.kt` config.
  Acceptance: a unit test walks every built-in tuning at capo 0 to 12 and A4 400 to 480 and finds each string target inside the range given to the detector with at least 300 cents to spare on both sides. A custom tuning with a 61.74 Hz string gets a floor below it. A synthesized 466.16 Hz tone reads as string 1 of Standard with the capo at 6.
  Complexity: M

- [ ] (P1) Gradle 9.5.1 is inside the range of twelve published advisories
  Why: two critical and ten high advisories from 2026 cover the wrapper's version, and the wrapper downloads its distribution without a checksum.
  Evidence: `gradle/wrapper/gradle-wrapper.properties`, https://github.com/gradle/gradle/security/advisories/GHSA-586q-8676-p43g, https://github.com/gradle/gradle/security/advisories/GHSA-3cfg-jpcr-gfp3, https://services.gradle.org/versions/current, https://docs.gradle.org/current/userguide/gradle_wrapper.html
  Touches: `gradle/wrapper/gradle-wrapper.properties`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/verification-metadata.xml`.
  Acceptance: the wrapper runs Gradle 9.9.4 or newer with `distributionSha256Sum` set, and `:app:testDebugUnitTest :app:assembleDebug` passes with strict dependency checksums.
  Complexity: S

### P2

- [ ] (P2) Bass and low tunings get too short an analysis window
  Why: every instrument is analyzed in 4,096-sample frames. At 48 kHz that holds about 3.5 periods of a bass low E and 2.6 of a 5-string's low B, and low strings are the most repeated failure in other tuners' trackers.
  Evidence: `audio/AudioCaptureController.kt` (`FrameSize`), https://codeberg.org/thetwom/Tuner/issues/33, https://github.com/MediaDoge666/BassTuner/blob/HEAD/README.en.md, https://github.com/audiojs/pitch, https://news.ycombinator.com/item?id=47280654
  Touches: `audio/AudioCaptureController.kt`, `pitch/YinPitchDetector.kt`, `pitch/PhaseRefiner.kt`.
  Acceptance: the frame length follows the lowest string in play, 8,192 or more when it sits below 50 Hz. Synthesized 41.20 Hz and 30.87 Hz string tones with a second harmonic louder than the fundamental read within 2 cents. Guitar and ukulele tunings keep the 4,096 frame.
  Complexity: M

- [ ] (P2) Stopping the tuner can leave the screen saying it's still listening
  Why: `stop()` clears `isListening` on the caller's thread while the capture thread sets it back to true after each read, and both use read-then-copy on the state flow. A read that returns just after the stop wins.
  Evidence: `audio/AudioCaptureController.kt` lines 90 to 100, 231 to 235, 289 to 294, 337 to 342.
  Touches: `audio/AudioCaptureController.kt`.
  Acceptance: a test whose fake reader delivers one more buffer after `stop()` ends with `isListening` false, and every state write goes through `update {}`.
  Complexity: S

- [ ] (P2) Importing a tuning file wipes the tunings already saved
  Why: import replaces the whole stored list with the file's contents. There's no merge and no way back.
  Evidence: `settings/CustomTuningRepository.kt` lines 65 to 73.
  Touches: `settings/CustomTuningRepository.kt`, `ui/TunerStateHolder.kt` (`processImport`), `ui/TuningFileMessage.kt`, strings in 8 locales.
  Acceptance: importing a file with 2 tunings into a store holding 3 others leaves 5, a tuning with the same id is replaced, and the import message carries an Undo that restores the earlier list.
  Complexity: S

- [ ] (P2) Microphones plugged in after launch never appear in the input list
  Why: the list is read once per controller, and choosing a device while listening does nothing until the next start.
  Evidence: `MainActivity.kt:86`, `audio/AudioCaptureController.kt` lines 164 to 166, https://developer.android.com/reference/android/media/AudioDeviceCallback, https://github.com/rohankhayech/Choona/issues/78
  Touches: `MainActivity.kt`, `audio/AudioCaptureController.kt`.
  Acceptance: a Robolectric test adds an input device after the screen is up and sees it in the list, removes it and sees it go. Picking a device while listening restarts capture on it.
  Complexity: S

- [ ] (P2) Phone voice processing stays on when the raw source isn't available
  Why: on phones without the UNPROCESSED source the app records from MIC or VOICE_RECOGNITION with gain control and noise suppression left as the phone set them. Noise suppression is reported to remove low notes.
  Evidence: `audio/AudioCaptureController.kt` lines 348 to 357, https://github.com/Marukiee/GuitarTuner, https://github.com/billthefarmer/tuner/issues/39, https://developer.android.com/reference/android/media/audiofx/NoiseSuppressor, https://developer.android.com/reference/android/media/audiofx/AutomaticGainControl
  Touches: `audio/AudioCaptureController.kt` (`buildAudioRecord`).
  Acceptance: after a recorder is built on any source other than UNPROCESSED, the gain control, noise suppressor and echo canceller on its session are disabled where the phone offers them, proven by a Robolectric test. A failure to create an effect never stops capture.
  Complexity: S

- [ ] (P2) More built-in tunings
  Why: seven presets is thin. Requests for common tunings are among the most discussed in other tuners' trackers, and commercial apps charge for them.
  Evidence: `tuning/StandardGuitarTuning.kt`, https://github.com/thetwom/Tuner/issues/77, https://github.com/rohankhayech/Choona, https://github.com/rohankhayech/Choona/issues/65, https://support.yousician.com/hc/en-us/articles/48504694872209-Frequently-Asked-Questions-GuitarTuna, https://github.com/brianhorn/Tunerly/issues/41
  Touches: `tuning/StandardGuitarTuning.kt`, `ui/TunerModeSettings.kt` (tuning grid), README.md.
  Acceptance: presets exist for full step down, Drop C, Double drop D, Open D, Open E, Open A, 7-string standard, 5-string bass, Drop D bass and baritone ukulele. The picker groups them by instrument. A unit test checks every preset's frequency against its note name at A4 = 440 within 0.05 Hz.
  Complexity: M

- [ ] (P2) Low reference tones are a plain sine
  Why: the reference tone has no harmonics, and other tuners use harmonic-rich or plucked tones for low strings because a phone speaker reproduces little of a 41 to 82 Hz fundamental.
  Evidence: `audio/TonePlayer.kt` lines 94 to 102, https://github.com/glamourless/freemium-tuner, https://github.com/MediaDoge666/BassTuner/blob/HEAD/README.en.md
  Touches: `audio/TonePlayer.kt`.
  Acceptance: the generated buffer for a 41.20 Hz tone carries measurable energy at 82.4, 123.6 and 164.8 Hz, never clips, and still starts and ends at silence. A unit test measures the partials.
  Complexity: S

- [ ] (P2) Per-string cents offsets on custom tunings
  Why: players who sweeten a tuning want a few cents per string. The paid Android strobe app sells fixed presets and its buyers ask for their own.
  Evidence: https://www.petersontuners.com/products/strobeAndroid/, https://github.com/ChrisRSnow/SkipjackTuner, https://github.com/thetwom/Tuner/issues/19, `tuning/CustomTuningJsonCodec.kt`
  Touches: `tuning/GuitarString.kt`, `tuning/CustomTuningJsonCodec.kt`, `tuning/TuningAnalyzer.kt`, `ui/TuningEditorScreen.kt`, strings in 8 locales, README.md (custom tuning JSON).
  Acceptance: a custom string takes an optional offset from -50 to 50 cents, default 0. Files without the field import unchanged. A tone 12 cents flat of the nominal pitch reads in tune on a string with a -12 offset. The offset shows beside the target.
  Complexity: M

- [ ] (P2) Target Android 17 (API 37)
  Why: API 37 is final and the app compiles and targets 36. None of the changes for apps targeting 37 touch it: the manifest sets no orientation limits and audio only plays while the app is on screen.
  Evidence: `app/build.gradle.kts`, https://developer.android.com/about/versions/17/behavior-changes-17, https://developer.android.com/about/versions/17/changes/bg-audio, https://developer.android.com/build/releases/about-agp
  Touches: `app/build.gradle.kts`, `gradle/verification-metadata.xml`.
  Acceptance: `compileSdk` and `targetSdk` are 37, the strict build and the unit tests pass, and the reference tone and spoken feedback still play on an Android 17 device or emulator.
  Complexity: S

- [ ] (P2) The build stack is several releases behind
  Why: AGP 9.2.1, Kotlin 2.3.21 and Compose BOM 2026.05.01 are each two or more stable releases old.
  Evidence: `build.gradle.kts`, `app/build.gradle.kts`, https://developer.android.com/build/releases/agp-9-5-0-release-notes, https://developer.android.com/develop/ui/compose/bom/bom-mapping, https://repo1.maven.org/maven2/org/jetbrains/kotlin/kotlin-stdlib/maven-metadata.xml
  Touches: `build.gradle.kts`, `app/build.gradle.kts`, `gradle/verification-metadata.xml`.
  Acceptance: AGP, Kotlin, the Compose BOM, activity, lifecycle, datastore, serialization and the CycloneDX plugin are on their newest stable versions, and `check assembleRelease :app:cyclonedxBom` passes with strict checksums.
  Complexity: M

- [ ] (P2) The app never shows its version or where to get updates
  Why: the APK is installed by hand, so the app is the only place a user can learn what they're running. A link opened in the browser needs no new permission.
  Evidence: no `versionName`, `BuildConfig` or `ACTION_VIEW` use under `ui/` (grep, 2026-12-25), README.md (Install), https://github.com/Marukiee/GuitarTuner
  Touches: `ui/PrivacyScreen.kt` or `ui/TunerSettingsPanel.kt`, strings in 8 locales.
  Acceptance: settings show the installed version and a button that opens https://github.com/SysAdminDoc/GuitarTuner/releases/latest in the browser. The manifest still asks for `RECORD_AUDIO` only.
  Complexity: S

- [ ] (P2) Preset and string names stay English in every language
  Why: "Half-step down", "Bass standard" and "Low E" are literals in the tuning catalog and are shown as they are, so 7 of the 8 languages mix in English.
  Evidence: `tuning/StandardGuitarTuning.kt`, `ui/TunerComponents.kt` lines 234 to 238.
  Touches: `tuning/StandardGuitarTuning.kt`, `ui/TunerComponents.kt`, `ui/TuningAccessibility.kt`, `MainActivity.kt` (spoken feedback), strings in 8 locales.
  Acceptance: on a German phone the tuning picker, the string labels, the screen reader labels and spoken feedback use German names for built-in tunings and strings.
  Complexity: M

### P3

- [ ] (P3) Sharp or flat spelling
  Why: chromatic mode names every accidental as a sharp while the half-step-down preset uses flats, so the same pitch is A# in one place and Bb in another.
  Evidence: `tuning/ChromaticNote.kt:8`, https://github.com/sk3y04/Resonance, https://github.com/Majkey25/Intoniva, https://codeberg.org/thetwom/Tuner/raw/branch/master/app/src/main/res/values/strings.xml
  Touches: `tuning/ChromaticNote.kt`, `settings/TunerSettings.kt`, `ui/TunerPreferenceSettings.kt`, strings in 8 locales.
  Acceptance: a Sharps or Flats setting changes chromatic names (A# or Bb, La# or Sib in solfege), and the default stays Sharps.
  Complexity: S

- [ ] (P3) Suggest the 12th-fret harmonic when a low string won't register
  Why: it's the fix players hand each other for low strings on every forum, and no tuner in the study offers it.
  Evidence: https://community.justinguitar.com/t/tuner-instability-or-guitar-issues/396968, https://music.stackexchange.com/questions/20218, https://music.stackexchange.com/questions/940, `tuning/TuningAnalyzer.kt` (second-harmonic candidate)
  Touches: `ui/TunerReadouts.kt` (guidance label), `tuning/TuningAnalyzer.kt`, strings in 8 locales.
  Acceptance: in Guided mode on a string below 100 Hz, after about 5 seconds of sound with no stable reading, the guidance line suggests the 12th-fret harmonic, and a tone at twice the target reads as that string in tune.
  Complexity: S

- [ ] (P3) A4 can't be set in 0.1 Hz steps by hand
  Why: README.md says "A4 calibration in 0.1 Hz steps" but the buttons move 0.5 Hz. Only measuring from the microphone lands on a tenth.
  Evidence: README.md line 35, `ui/TunerPreferenceSettings.kt` lines 167 to 172, https://github.com/thetwom/Tuner/issues/100
  Touches: `ui/TunerPreferenceSettings.kt`, strings, README.md.
  Acceptance: A4 can be typed or stepped to 440.1, the cents difference from 440 shows beside it, and the README matches what the control does.
  Complexity: S

- [ ] (P3) Tuning file import errors are English only
  Why: the codec's error strings are literals, and a failed import shows them as they are.
  Evidence: `tuning/CustomTuningJsonCodec.kt` lines 59 to 136, `ui/TunerStateHolder.kt` (`processImport`).
  Touches: `tuning/CustomTuningJsonCodec.kt`, `ui/TuningFileMessage.kt`, strings in 8 locales.
  Acceptance: importing a file with a 5 Hz string on a German phone shows a German message that names the tuning and the string.
  Complexity: S

- [ ] (P3) Custom strings stop at 500 Hz
  Why: the editor and the JSON codec reject anything above 500 Hz, which rules out a mandolin or violin E5 at 659 Hz.
  Evidence: `ui/TuningEditorScreen.kt`, `tuning/CustomTuningJsonCodec.kt`, https://github.com/rohankhayech/Choona/issues/72, https://codeberg.org/thetwom/Tuner/issues/39
  Touches: `ui/TuningEditorScreen.kt`, `tuning/CustomTuningJsonCodec.kt`, strings in 8 locales, README.md.
  Acceptance: a custom string up to 1,400 Hz saves, exports and imports, and a synthesized 659.26 Hz tone reads within 2 cents. Needs the detector range item first.
  Complexity: S

- [ ] (P3) Tick the strings already in tune in Auto mode
  Why: Guided mode keeps a result per string and Auto mode forgets each string as soon as the next one sounds.
  Evidence: `ui/TunerScreen.kt` (`sessionResults` is only written for the guided string), https://github.com/wanderwildwood/onsa/releases/tag/v0.1.59, https://github.com/guilhermefeitosa66/open-tuner
  Touches: `ui/TunerScreen.kt`, `ui/TunerComponents.kt`, `ui/TuningAccessibility.kt`.
  Acceptance: in Auto mode a string that held in tune shows a tick on its label until listening stops or the tuning changes, and the screen reader says it's tuned.
  Complexity: S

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

- [ ] (P3) 12-string courses
  Why: a 12-string's octave strings read as the wrong string in a 6-string tuner, and custom tunings hold 12 strings without knowing which ones are pairs.
  Evidence: https://github.com/brianhorn/Tunerly/issues/40, https://tunableapp.com/free-tuner/guitar/12-string/, https://guitarsocialclub.com/en/12-string-guitar-tuner/
  Touches: `tuning/StandardGuitarTuning.kt`, `tuning/TuningAnalyzer.kt`, `ui/TunerComponents.kt`.
  Acceptance: a 12-string preset walks 12 strings in course order in Guided mode, and in Auto mode the octave G reads as the octave G and not as high E.
  Complexity: M

- [ ] (P3) Say so when the whole guitar is shifted
  Why: a guitar tuned a fourth low reads as six wrong strings with no hint that every string is off by the same interval.
  Evidence: https://music.stackexchange.com/questions/113711, `tuning/TuningAnalyzer.kt`
  Touches: `tuning/TuningAnalyzer.kt`, `ui/TunerReadouts.kt`, strings in 8 locales.
  Acceptance: after three different strings in a row read the same whole number of semitones from their targets, the guidance line says the guitar is that many semitones low or high.
  Complexity: M

- [ ] (P3) Optional tuner over the lock screen
  Why: players tuning between songs don't want to get past the lock screen each time. Two open-source tuners offer it as a setting.
  Evidence: https://github.com/thetwom/Tuner/issues/95, https://codeberg.org/thetwom/Tuner/raw/branch/master/app/src/main/res/values/strings.xml, https://github.com/ChrisRSnow/SkipjackTuner
  Touches: `MainActivity.kt`, `settings/TunerSettings.kt`, `ui/TunerPreferenceSettings.kt`, strings in 8 locales.
  Acceptance: with the setting on, the tuner shows over the lock screen while it's the foreground app. The setting is off by default.
  Complexity: S

- [ ] (P3) Ask Android whether capture is silenced
  Why: a stolen microphone is inferred from 88 silent reads in a row, close to two seconds. Android reports it directly from API 29.
  Evidence: `audio/AudioCaptureController.kt` (`StolenMicZeroReads`), https://developer.android.com/reference/android/media/AudioRecordingConfiguration, https://developer.android.com/media/platform/sharing-audio-input
  Touches: `audio/AudioCaptureController.kt`.
  Acceptance: on API 29 and newer the warning follows `isClientSilenced()` through a recording callback, and the silent-read count stays as the fallback below API 29.
  Complexity: S

- [ ] (P3) Local crash log
  Why: there's no record of a crash that a user could attach to a report, and nothing leaves the phone today. A log kept on the phone keeps it that way.
  Evidence: no uncaught exception handler under `app/src/main` (grep, 2026-12-25).
  Touches: new `GuitarTunerApp.kt` application class, `app/src/main/AndroidManifest.xml`, `ui/PrivacyScreen.kt`, strings in 8 locales.
  Acceptance: an uncaught exception writes its stack trace, the app version and the Android version to a file in the app's private storage, capped at the last 5 crashes. The privacy screen can share or delete it. No audio and nothing typed by the user is in it.
  Complexity: S
