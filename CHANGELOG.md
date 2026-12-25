# Changelog

## Unreleased

- When a tuning won't save, the line above Save names the string and what to fix, like "String 6: check the name, pitch and frequency (20 to 1,400 Hz)." It used to say only "Check the field marked in red", and that field could be scrolled out of sight.

## GuitarTuner v0.3.0 - 2026-12-25

- Every screen got a design pass. Buttons, chips and panels share one set of corner sizes and borders, the main buttons carry icons, readings use even-width digits so they don't jitter, and colors fade between states instead of jumping.
- The meter needle springs to each reading and fades out when nothing is heard. The green band in the middle is as wide as your cents tolerance, so you can see what counts as in tune.
- In Auto mode, the string the tuner is hearing gets an outline in the row under the note before it's ticked.
- Full screen grows the note to fill the display so you can read it from across a room, and shows the cents under the direction.
- Settings are split into Display, Feedback and Behavior. Each stepper and each less obvious control has a line under it saying what it does, and the steppers line up in one column.
- The privacy line under the meter is one tappable row with a Details link. It replaces the separate Privacy details button.
- The Edit and favorite buttons name the tuning they act on, like "Edit Drop D".
- New tunings in the editor start from standard tuning, so you only change the strings that differ.
- The intonation check shows which step you're on, and it has a button to turn the microphone on when it's off. Before, it only said the mic was off.
- Measure A4 shows the new value when it hears a steady A and says so when it can't. It used to do nothing visible on a miss.
- Deleting a custom tuning shows a short confirmation, and Export says why it's greyed out when you have no custom tunings.
- Microphone errors show a short label at the top and the full message, with what to do next, in red on the meter. Error and status messages are plainer too, like "The microphone stopped. Tap Start listening to try again."
- Cents read as a plain signed number with a real minus sign, and the "In tune" label sits right under the center of the meter.
- The tuning editor's error named the wrong string. A bad value on the low E said string 1 instead of string 6.
- The app sets the status bar style from the theme it draws, so the light theme gets dark status bar icons.
- TalkBack no longer reads the status dot and each setting's checkbox a second time.
- Stop listening and Full screen stay the same height when a large font size wraps one of them.
- The microphone picker names each mic, like "Bottom mic" and "Back mic", and leaves out the phone call and screen recording inputs. A Galaxy S25 used to list its model name four times with no way to tell the buttons apart.
- A Bluetooth mic shows as "Bluetooth headset" in the picker. It used to say "Bluetooth SCO".
- Hints under the meter use a smaller size than the tune up, tune down and in tune directions, so a long hint fits on two lines and the privacy row stays in view. The silent-mic hint is shorter too.
- The input level no longer sends TalkBack and other accessibility services a stream of updates in a quiet room, and it reads "Mic 0%, peak 1%" where it used to read a slash.
- The tuning meter stops flooding TalkBack while a note rings. It reports its position in the same 5-cent steps it speaks, where it used to send a new value with every reading.
- The line under the input level names the mic that's listening and the sample rate, like "Bottom mic, 48 kHz". It used to show Android's audio source name, like "Voice recognition source, 48000 Hz".
- The cents tolerance setting is labeled Tolerance so it fits on one line. The value next to it still reads in cents.
- Status and hint text reads as plain sentences in all 8 languages. "Mic open; no sound reaching it" is now "Mic is open but hears nothing", and the mode helper is three short sentences instead of one stitched with semicolons.
- German, Spanish, French and Portuguese have their umlauts and accents back. The text had been typed without them, so German showed "Hoeher stimmen" where it now shows "Höher stimmen".
- The silent-mic hint points at the Input reading you can see on screen. It used to mention a "Mic" value that isn't shown anywhere.
- French uses "tu" throughout. A few strings had slipped into "vous".
- The stretch status shows the pass number and its result on two lines.
- Solfege note names now show on phones. With Solfege selected, the phone layout kept writing E2 while tablets wrote Mi2. The meter, fullscreen view, guided string buttons, session summary, screen reader labels and spoken feedback all follow the setting now.
- The tuning editor's error messages follow the phone's language. They were English only.
- The tuning editor accepts a frequency typed with a comma, like 82,41. German, Spanish, French and Portuguese keypads type a comma, and the editor used to reject it.
- The tuner now hears strings that a capo, the A4 setting or a custom tuning moves out of the usual range. With a capo at fret 6 the high E sits at 466 Hz, above the old 450 Hz limit, so it never registered. A custom string below 70 Hz had the same problem, and a Drop D low string more than a little flat went unheard.
- The build runs on Gradle 9.9.4 and checks the Gradle download against its published checksum. Version 9.5.1 was covered by twelve security advisories from this year.
- Stop always leaves the tuner stopped. A last bit of audio that arrived just after you tapped Stop could flip the screen back to Listening.
- Reference tones for low strings have overtones, like a plucked string. A phone speaker can't play much of a bass or low E fundamental, so the old pure tone was hard to hear. Tones above 250 Hz sound the same as before.
- Importing a tuning file adds its tunings to the ones you've saved. It used to replace the whole list. A tuning with the same id is updated, and the import message has an Undo button that brings the earlier list back.
- Bass and other low tunings are measured over a longer stretch of sound, so the low E and B strings read steadier. A loud overtone on a low string no longer nudges single readings off by a few cents.
- A microphone plugged in while the app is open shows up in the input list, and one you unplug leaves it. Picking a microphone while the tuner is listening switches to it right away.
- On phones without a raw microphone source, the tuner now switches off the phone's own gain control, noise suppression and echo cancelling while it listens. Noise suppression could swallow a held low note.
- Ten more presets: full step down, Drop C, double drop D, open D, open E, open A and 7-string standard for guitar, 5-string and Drop D for bass, and baritone ukulele. The tuning picker now lists presets under Guitar, Bass and Ukulele headings, with your own tunings in a group of their own.
- The first reading after a pluck no longer comes out a few cents sharp on low strings. The detector's first estimate leaned high (about 2 cents on a bass low B) until the next frame corrected it.
- Custom tunings can move any string up to 50 cents off its nominal pitch, for sweetened tunings. The meter and the reference tone aim at the shifted pitch, the target line shows the offset, and tuning files carry it as an optional `centsOffset`.
- Settings show the installed version, and a Check for updates button opens the latest release page in your browser. The app still never goes online by itself.
- Built-in tuning names and the low and high E strings are translated. A German phone shows "Halbton tiefer" and "Tiefes E" in the picker, on the meter and in screen reader labels instead of "Half-step down" and "Low E".
- The app targets Android 17 and is built with the newest stable Android Gradle Plugin (9.5.3), Kotlin (2.5.0) and Compose (BOM 2026.12.00), plus current AndroidX and serialization libraries.
- Chromatic mode can name notes with flats. A new Sharps or Flats setting picks A# or Bb (La# or Sib in solfege). Sharps stay the default.
- A4 can be set in 0.1 Hz steps by hand. The A4 row moves a whole hertz and a new Fine tune row moves 0.1 Hz, showing how many cents the setting sits from 440. The buttons used to move 0.5 Hz.
- Custom strings can go up to 1,400 Hz, so a mandolin or violin tuning fits. The limit was 500 Hz, below a violin's E string.
- Problems in an imported tuning file are now worded in the phone's language and name the tuning and string at fault, like "Tuning “Drop C”, string 6: the frequency has to be between 20 and 1,400 Hz."
- Auto mode shows the tuning's strings under the note and ticks each one that held in tune, so you can see which are done. The ticks clear when you stop listening or change tunings, and TalkBack reads a ticked string as in tune.
- On Android 10 and newer the "another app has the microphone" warning now comes straight from Android, so it shows up as soon as the mic is taken and clears as soon as it's handed back. Older phones still go by a run of silent reads. A source that's silent because another app holds the mic is no longer swapped for the next one at startup.
- New "Show over the lock screen" setting lets you tune between songs without unlocking the phone. Only the tuner shows and everything else stays locked. It's off by default.
- If the app crashes, it now keeps a short report on the phone with the error, the app version and the Android version. Only the last five are kept, and they never hold audio or anything you typed. The privacy screen lets you share or delete them.
- In Guided mode, a low string that keeps making sound for about five seconds without a reading now gets a hint to try the harmonic at the 12th fret, which reads as that string.
- When three different strings in a row read the same whole number of semitones off, the guidance line now says the whole guitar is that many semitones low or high, instead of telling you to fix each string.
- New 12-string standard preset. Guided mode walks it course by course, low string before its octave, and Auto mode reads the octave strings as themselves (the octave G no longer passes for high E).
- New intonation check (Check intonation, under Tuning). For each string you record the 12th-fret harmonic and then the fretted 12th, and it shows how many cents apart they are and whether to move the saddle toward or away from the neck.
- New Sound cues setting for tuning without looking: one low beep for flat, one high beep for sharp, two beeps for in tune.
- The tuner no longer hears its own voice. Readings are dropped while spoken feedback or a sound cue plays and for 400 ms after.
- The strobe meter now turns with the string's measured phase instead of the cents reading, so it stands still when the string is on pitch and drifts at the true beat rate when it's off, without the jitter it used to pick up from the detector.
- At large system font sizes (up to 200%), the guidance line, the detected string summary and the input source line now wrap instead of being cut off.
- **Play tone** makes a sound now. A check meant to catch a broken audio track turned away every working one, so the reference tone never played on a phone. Sound cues use the same player and play now too.
- Picking a mode, tuning, guided string or input while the tuner is stopped shows right away. The screen used to keep the old choice until you started listening.
- The app starts faster from cold. It now ships a baseline profile, so Android compiles the code it needs at startup ahead of time. On a Galaxy S25 the median cold start went from 195 ms to 150 ms. On a sideloaded install the speedup arrives once Android has compiled the app in the background, which it does while the phone sits idle and charging.

## GuitarTuner v0.2.0 - 2026-11-15

- Tuning files exported by a newer version of the app now import into older ones. Fields the older app doesn't know about are skipped (`ignoreUnknownKeys = true`) instead of failing the import.
- A stored tuning list with one bad entry in it no longer loses every custom tuning. The valid ones still load.
- Translated the session summary strings for de, es, fr, ja, ko, pt and zh-CN. All 8 locales now have all 167 strings.
- The session summary card reads its text from string resources, so it follows the device language instead of always showing English.
- Fullscreen text is capped by the screen's height as well as its width, which keeps it from overflowing on small phones.
- Dropped the fixed minimum heights on the meter panel and readout text that left blank space on compact screens.
- Blocked roadmap items moved to their own list, so ROADMAP.md only holds work that can start now.
- The strobe meter gets the same TalkBack support the normal meter already had (content description, state description, range info and a live region).
- Fullscreen mode has a live region now, so TalkBack reads out note and direction changes.
- Haptic confirmation works on API 26-29 devices. The CONFIRM effect only exists from API 30 on, so older phones fall back to LONG_PRESS.
- Device type and audio source labels in the mic picker and diagnostics come from string resources, translated into all 8 locales.
- PhaseRefiner no longer takes an unused `sampleRate` constructor parameter. Every call to `refine()` passes `sampleRate` itself.
- TunerScreen had the stretch-mode toggle logic written out twice. It's one shared lambda now.
- TalkBack describes the tuning trend shown on the pitch history timeline.
- Long-press the launcher icon for a "Quick tune" shortcut that starts listening right away. Its label is localized in all 8 languages.
- TalkBack reads each string row on the session summary card as a single phrase.
- The status dot in the tuner header has a content description, which helps color-blind users.
- A4 calibration now goes down to 0.1 Hz. Measuring from the mic rounds to 0.1 Hz, the stepper moves in 0.5 Hz steps, and the display shows decimals when the value isn't a whole number.
- The pitch history timeline keeps its points in a circular FloatArray buffer. Each frame costs O(1) now, where the old SnapshotStateList paid O(n) for `removeAt(0)`.
- Moved tuner state out of TunerRoute into a new TunerViewModel. AudioCaptureController, TonePlayer, SpokenFeedbackController and the repositories survive rotation and other configuration changes, and tuning mode, guided string and selected tuning come back after process death through SavedStateHandle.
- New left-handed layout toggle that reverses the guided string grid. It's saved with your other preferences and localized in all 8 languages.
- `./gradlew :app:cyclonedxBom` writes a CycloneDX bill of materials (JSON) listing the libraries that ship in the release APK.
- The YIN difference function runs on FFT-based autocorrelation now, O(N log N) instead of O(N^2). That's roughly 10x less CPU per audio frame on the pitch detection path, and every existing pitch test passes unchanged.
- 10 new tests check detection in Drop D, Open G, DADGAD, half-step down, bass standard and ukulele standard, using synthetic guitar-like signals.
- Added a capo stepper (frets 0 to 12) that shifts every target pitch up by that many semitones. The setting is saved and localized in all 8 languages.
- Note names can switch between scientific pitch (C4, E2) and solfege (Do4, Mi2) in settings. Every chromatic note maps across, sharps and flats included, using Do, Re, Mi, Fa, Sol, La and Si. Available in all 8 languages.
- You can create, edit and delete custom tunings inside the app without writing any JSON. Each string gets a name, pitch and frequency, and a tuning can have anywhere from 1 to 12 strings. The editor is localized in all 8 languages.

## GuitarTuner v0.1.0 - 2026-06-15

- Version bump to v0.1.0, reflecting feature-complete MVP status.
- Eliminated per-frame heap allocation in YinPitchDetector by reusing pre-allocated buffers for DC-offset removal and YIN difference computation (~37 KB/frame saved at ~21 fps).
- Custom tuning import now accepts 1-12 strings (was hardcoded to exactly 6), enabling bass and ukulele custom tuning imports. Minimum frequency lowered to 20 Hz for 5-string bass coverage.
- Added new-string stretch-and-settle mode in Guided: activates multi-pass walkthrough with per-string drift tracking between passes. Reports max drift in cents and declares "strings settled" when drift falls within tolerance. Localized in all 8 languages.
- Added tuning session summary card: when a guided walkthrough completes (last string hits in-tune), a summary card shows each string's final cents offset with color-coded accuracy.
- Added AudioCaptureController lifecycle and concurrency tests covering state transitions, permission flow, settings mutations, start/stop cycles, and idle-state robustness.

## GuitarTuner v0.0.5 (audit) - 2026-06-15

- Fixed locale config to declare all 8 supported locales (was missing pt/fr/ja/ko/zh) so Android per-app language settings shows all available translations.
- Fixed thread safety in SpokenFeedbackController: synchronized speak/stop/close methods and marked ready field volatile to prevent concurrent access corruption.
- Fixed thread visibility in TonePlayer: marked track field volatile so playback completion callback sees consistent state across threads.
- Fixed keepScreenOn cleanup in TunerScreen: replaced LaunchedEffect with the reusable KeepScreenOn DisposableEffect composable so the flag is properly cleared when the composable leaves composition.
- Added frequency validation to GuitarString constructor to reject negative, zero, NaN, or infinite frequencies that would corrupt pitch detection math.
- Made guidedTuningStep return nullable to handle empty string lists without crashing; updated all call sites and added empty-strings test coverage.
- Fixed strobe meter animation: cents value was captured once when detection started and never updated, freezing the drift speed. Now reads live cents each frame so strobe speed tracks the actual pitch offset.

## GuitarTuner v0.0.5 - 2026-06-15

- Moved TalkBack accessibility descriptions to string resources so tuning state is announced in the device language (en/de/es) instead of hardcoded English.
- Derived the UI silence threshold from the detector's configured noise gate so the "no sound reaching mic" state and pitch detector silence gate agree at all user-chosen noise gate settings.
- Added auto-advance in Guided mode: after a string holds in-tune for 1.5 seconds, the walkthrough moves to the next string with optional haptic confirmation. Togglable in settings (default on).
- Eliminated per-frame heap allocation in the audio capture loop by using a pre-allocated analysis buffer instead of `copyOf()`.
- Added SECURITY.md with APK verification instructions and release artifact integrity guidance.
- Added fastlane `title.txt` for IzzyOnDroid metadata completeness.
- Enabled keep-screen-on during active listening so the phone does not dim or lock mid-tuning.
- Added Portuguese (Brazilian) and French localizations covering all UI and accessibility strings.
- Added synthetic noise-profile tests covering white noise, quiet ambient, impulse clicks, loud noise, and guitar-in-noise scenarios to verify the detector rejects non-musical signals.
- Added a scrolling pitch history timeline below the cents meter showing recent cents-over-time during active tuning.
- Added spoken tuning feedback using Android TextToSpeech: announces note, direction, and cents offset after each stable detection with 2-second debouncing. Localized for en/de/es/pt/fr. Works independently of TalkBack.
- Added inter-frame octave hysteresis to the second-harmonic correction in TuningAnalyzer. When the previous frame resolved to one octave, requires 40 cents stronger evidence to switch, suppressing G3/G4 and low-E octave flips.
- Added optional strobe precision meter: phase-scrolling bands that drift proportional to cents offset and freeze at in-tune. Toggleable Normal/Strobe setting; default meter unchanged.
- Added Japanese, Korean, and Simplified Chinese localizations covering all UI and accessibility strings.

## GuitarTuner v0.0.4 - 2026-06-15

- Stabilized the listening controls so Stop listening and Full screen no longer jump as live pitch detection updates the tuner panel.
- Preserved string-break overshoot warnings through stable-frame smoothing so dangerous sharp readings cannot degrade into ordinary tune-down guidance.
- Respected analyzer-classified in-tune states during smoothing so relaxed cents tolerance settings remain authoritative.
- Reset freeze-last-note state when listening stops or tuning/analyzer context changes, preventing stale measurements from reappearing after mode, tuning, or calibration changes.
- Hardened reference tone playback against invalid frequencies, failed `AudioTrack` initialization, and incomplete static-buffer writes.
- Recovered custom tunings and tuner preferences to empty/default state after DataStore read failures or corruption instead of breaking startup flows.
- Made settings toggle rows fully tappable with checkbox semantics and removed dead session/error and string resources from earlier UI revisions.

## GuitarTuner v0.0.3 - 2026-06-15

- Hardened microphone capture start/stop handling so canceled capture loops cannot attach to a newer job, stale recorders are stopped promptly, and cancellation does not surface as a false microphone failure.
- Fixed phase refinement to use the recorder's actual sample rate, with fallback 44.1 kHz regression coverage for devices that do not capture at 48 kHz.
- Rejected custom tuning imports that collide with any built-in tuning id, not only Standard, and kept the README custom tuning example aligned with that rule.
- Added defensive tuning-analysis guards for invalid, non-finite, and empty-string-set pitch paths so malformed estimates settle into a no-string state instead of reaching logarithm/nearest-string assumptions.
- Sanitized persisted peg-turn direction data by dropping malformed entries and impossible string numbers before settings are re-encoded.
- Bounded custom tuning import reads while streaming from Android document URIs and added a specific file-too-large feedback state instead of a generic read error.
- Aligned microphone permission button labels and tuning guidance with the actual permanent-denial state, so retryable denials do not misleadingly say to open Android settings.
- Added Back handling for Privacy and Full screen modes plus screen-reader progress semantics for the microphone input meter.
- Hardened release signing behavior by ignoring blank signing env vars in Gradle and avoiding direct secret conditionals in the GitHub Actions decode step.

## GuitarTuner v0.0.2 - 2026-06-15

- Split the tuner UI into focused Compose modules for screen chrome, meter panel, live readouts, settings sections, fullscreen mode, privacy, and state-holder logic.
- Added a premium AMOLED tuner surface with a tick-based cents meter, compact frequency/cents/confidence/input readouts, clearer target hierarchy, and an always-visible local-audio trust signal.
- Refined settings into independent scan-friendly sections with calmer selected states, consistent rectangular 8 dp controls, safer long-label wrapping, and stronger touch-target consistency.
- Removed the duplicate active listening stop action by replacing the old Pause/Stop pair with one clear Stop listening action plus Full screen.
- Replaced corrupted fullscreen tuning symbols with localized text states, safer overshoot wording, and a tap-to-return hint.
- Improved privacy screen spacing and screen-reader grouping while keeping the app's microphone-only, no-network privacy model explicit.
- Added `.kotlin/` to `.gitignore` so Gradle/Kotlin build caches stay out of source control.

## GuitarTuner v0.0.1 - 2026-06-12

- Created local repository planning baseline.
- Added scaffold roadmap for an offline, open-source acoustic guitar tuner for Android.
- Captured initial product direction: microphone pitch detection, guided acoustic guitar tuning, privacy-first permissions, and configurable peg-direction guidance.
- Scaffolded the Android app with Gradle 9.5.1, AGP 9.2.1, Kotlin/Compose, Material 3, minSdk 26, release shrinking, and launcher placeholders.
- Added an in-project YIN pitch detector, standard six-string tuning model, lifecycle-bound `AudioRecord` capture controller, and Compose tuner screen.
- Added a merged-manifest gate that fails the build if any Android permission other than `RECORD_AUDIO` or any microphone foreground service is declared.
- Added JVM tests for standard strings, harmonic-rich low E, noisy low E, and G3/G4 octave-regression coverage.
- Added live tuning meter accessibility descriptions with stable cents buckets for TalkBack.
- Added persisted startup tuning behavior for standard, last-used, and favorite tuning modes.
- Added an in-app privacy screen and README Play Data Safety draft for local-only microphone processing.
- Added custom tuning JSON import/export with validation and persisted custom tuning selection.
- Added localization-ready tuner strings with initial Spanish and German resources.
- Added env-driven release signing config and a tagged GitHub Actions release workflow with SHA-256 checksums.
- Added adaptive single-column and wide two-column tuner layouts with phone, split-screen, tablet, and foldable Compose previews.
- Added an optional freeze-last-note setting that keeps the last stable measurement visible after note decay.
- Added a JVM boundary test that keeps core pitch, tuning, and settings packages free of phone UI dependencies for later Wear reuse.
- Added an explicit high-noise audio state alongside silence, clipping, permission denial, and no-string feedback.
- Verified debug microphone capture startup on a connected Samsung SM-S938B with adb install, `RECORD_AUDIO` grant, foreground launch, active Pause/Stop UI, and an empty crash buffer.
- Added stable-frame smoothing after pluck attack to reduce jumpy cents/frequency feedback without smearing target-string changes.
- Added second-harmonic octave correction so weak-fundamental guitar strings map back to the intended open string instead of a nearby higher string.
- Added an explicit `PitchResult` contract exposing frequency, nearest note, cents offset, confidence, and signal state.
- Added Guided and Auto tuning modes, including a guided string selector that locks analysis to one target string and an auto path that keeps nearest-string detection.
- Added a persisted A4 calibration setting with a 440 Hz default and per-Hz stepper controls that scale built-in and custom tuning targets.
- Added confidence to the main tuner readout alongside note, string, frequency, and cents feedback.
- Added a step-by-step Guided walkthrough from low E to high E with Previous/Next controls and highlighted target strings.
- Added per-string peg-direction calibration so left/right turn guidance appears only after the selected string has a tune-up direction.
- Added explicit empty, permission-required, high-noise, clipped-input, and no-string-detected guidance states.
- Added built-in Half-step down, Drop D, Open G, and DADGAD tunings alongside Standard and existing custom tuning import/export.
- Added a persisted cents tolerance setting that updates the analyzer's in-tune window.
- Added a persisted noise gate setting that updates microphone sensitivity for the pitch detector.
- Added a persisted System/Dark/Light theme setting backed by the existing AMOLED dark and light color schemes.
- Added a first-screen privacy note that states microphone audio never leaves the device.
- Added a local standard-guitar WAV fixture set and golden target regression tests for pitch and tuning results.
- Added README screenshots captured from the Android app running on a physical Samsung SM-S938B.
- Expanded signed release build documentation with local keystore, GitHub secret, APK/AAB, and checksum commands.
- Prepared the GitHub release workflow to publish or update a tagged release once a remote and signing secrets exist.
- Refined the tuner UI with first-screen listening actions, guided target empty states, sectioned settings, accessible selectable controls, stronger privacy copy, fuller theme tokens, and refreshed physical-device screenshots.
- Fixed real-use detection startup by making Auto mode the default, lowering the default microphone noise gate, preferring the reliable microphone source, using the recorder's actual sample rate, and adding quiet-input pitch regression coverage.
- Hardened live string detection with overlapping microphone analysis windows, a YIN autocorrelation fallback, a more sensitive default gate, explicit AudioRecord read errors, live input-level feedback, and live-sized WAV fixture regression coverage.
- Added raw microphone RMS/peak diagnostics, Android input source/sample-rate visibility, real-time performance source fallback, clearer silent-input guidance, launcher branding from the new logo, and GitHub-ready repository copy.

## Roadmap archive, 2026-08-10 (ROADMAP.md)

<details>
<summary>Original roadmap snapshot</summary>

```markdown
# GuitarTuner Roadmap

Project version: GuitarTuner v0.1.0

This roadmap contains incomplete work only. GuitarTuner is an offline, open-source Android acoustic guitar tuner. The first implementation target is standard six-string acoustic guitar tuning by microphone.

Blocked items live in `Roadmap_Blocked.md` (gitignored). Move items back here when the blocker is resolved.

## Product Constraints

- Android-first, native Kotlin and Jetpack Compose.
- Minimum SDK 26.
- No network permission.
- Microphone permission only when the tuner is active.
- AMOLED dark theme by default, plus light theme when practical.
- Beginner guidance must use tune-up / tune-down as the source of truth; left/right peg guidance must be configurable because headstock layout and string winding direction vary.

## Target Standard Tuning

| String | Note | Frequency |
|---|---:|---:|
| 6 | E2 | 82.41 Hz |
| 5 | A2 | 110.00 Hz |
| 4 | D3 | 146.83 Hz |
| 3 | G3 | 196.00 Hz |
| 2 | B3 | 246.94 Hz |
| 1 | E4 | 329.63 Hz |

## Research-Driven Additions (2026-06-19)

## MVP Acceptance Criteria

- The app can tune standard acoustic guitar strings from E2 through E4.
- The app can automatically identify the strummed open string when reasonably close to target.
- Guided mode avoids dangerous or ambiguous string misidentification.
- The UI clearly tells the user whether to tune up, tune down, or stop.
- Left/right peg instructions are not shown until the user completes peg-direction setup.
- The app works fully offline and requests no permission except microphone access.
```

</details>
