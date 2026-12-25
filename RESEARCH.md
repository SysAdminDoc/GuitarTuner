# GuitarTuner Research

Researched 2026-12-25 against commit `5ef64db` (v0.2.0 plus the unreleased fixes in CHANGELOG.md). Dates are US Eastern. Code paths are relative to `app/src/main/java/com/sysadmindoc/guitartuner/` unless they start with `app/` or `gradle/`. Quoted text was checked against the linked page on 2026-12-25. Nothing here was measured on a phone, so every claim about how the app behaves comes from reading its code.

## Executive Summary

GuitarTuner is a small Android tuner that asks for the microphone and nothing else. It has no ads, no account and no network access. Its v0.2.0 feature set covers what most open-source tuners offer and adds TalkBack labels, spoken feedback and 8 languages. Its closest open-source rivals are thetwom's Tuner (the most complete), Choona (guitar-first) and a wave of small 2026 projects that each do one thing well. Commercial apps keep alternate tunings behind subscriptions, a complaint that keeps coming up in forum threads.

The weak spots are at the edges of the pitch range. The detector searches a fixed band that doesn't move with the capo, the A4 setting or a custom tuning, and it analyzes the same short window for a bass as for a ukulele. Low strings are also the most repeated failure in other projects' trackers and in forum threads, so this is where the next work should go.

Top opportunities, in order:

1. **Make the detector's search range follow the strings in play.** A capo at fret 6 puts the high E target at 466 Hz, above the fixed 450 Hz ceiling, and custom tunings accept 20 to 500 Hz while only 70 to 450 Hz is ever searched (`tuning/StandardGuitarTuning.kt`, `MainActivity.kt:101`).
2. **Move the Gradle wrapper off 9.5.1.** Twelve 2026 advisories rated high or critical cover that version, and the wrapper has no distribution checksum (`gradle/wrapper/gradle-wrapper.properties`).
3. **Use a longer analysis window for bass and low tunings.** A 4,096-sample frame holds about 3.5 periods of a bass low E. thetwom's Tuner doubled its default window in December 2026 for the same reason.
4. **Fix three reliability bugs found in the code:** a stop that can leave the screen saying it's listening, a tuning import that wipes saved tunings, and an input device list that never refreshes.
5. **Turn off the phone's voice processing when the raw microphone source isn't available.** Two competitors do it and one tracker has a seven-comment thread about noise suppression eating low notes.
6. **Add the tunings people ask every tuner for.** Seven presets is thin next to Choona's "20+" and thetwom's 13-comment request thread.
7. **Per-string cents offsets on custom tunings.** Peterson charges $9.99 for sweetened presets on Android and buyers ask on its product page for their own. One optional field covers it.
8. **Reference tones a phone speaker can reproduce.** The tone is a plain sine. Other tuners use harmonic-rich tones for low notes because, by their account, a phone can't play the fundamental.
9. **Target Android 17 and refresh the build stack.** API 37 is final, and nothing in it breaks the app.
10. **Show the version and a releases link in the app.** People install the APK by hand and the app never tells them which version they have.

## Product Map

**Who it's for.** A guitarist, bassist or ukulele player who wants to tune in under a minute and close the app. After them come players in alternate tunings who are tired of paywalls, and blind and low-vision players, who get TalkBack labels, spoken feedback and a fullscreen view.

**Core workflow.** Open the app, tap Start, pluck a string, turn the peg the way the screen says, move to the next string. Guided mode walks the strings in order and advances when one holds in tune. Auto mode picks the nearest string. Chromatic mode names any note.

**Shipped features** (README.md, lines 30 to 38):

- Auto, Guided and Chromatic modes, with a session summary after a guided pass.
- Seven presets: Standard, Half-step down, Drop D, Open G, DADGAD, Bass standard and Ukulele standard (`tuning/StandardGuitarTuning.kt`).
- Custom tunings with 1 to 12 strings, built in the app or imported as JSON.
- A normal or strobe meter, a fullscreen view and a pitch history timeline.
- Capo 0 to 12, A4 calibration (including measuring it from the microphone), cents tolerance and a noise gate.
- Reference tones, spoken feedback, haptic confirmation, a left-handed layout.
- Scientific or solfege note names.
- TalkBack support and 8 languages (`app/src/main/res/values*/strings.xml`, 208 strings each).
- A quick-tune launcher shortcut, an input device picker and a stolen-microphone warning.

**Architecture.**

- `audio/AudioCaptureController.kt` owns an `AudioRecord` at 48 or 44.1 kHz mono 16-bit. It tries the UNPROCESSED source, then MIC, VOICE_RECOGNITION and VOICE_PERFORMANCE, and moves to the next when one delivers only zeros at start.
- `pitch/YinPitchDetector.kt` runs YIN with an FFT difference function over 4,096-sample frames hopped by 2,048, with an autocorrelation fallback. `pitch/PhaseRefiner.kt` sharpens the estimate from the phase advance between frames.
- `tuning/TuningAnalyzer.kt` picks the target string, including a second-harmonic candidate with hysteresis. `tuning/StableMeasurementSmoother.kt` drops attack frames and smooths.
- `ui/` is Jetpack Compose with Material 3. `ui/TunerViewModel.kt` keeps the selected tuning, mode and device across process death.
- `settings/` stores preferences and custom tunings in DataStore. Custom tunings travel as JSON through `tuning/CustomTuningJsonCodec.kt`.

**Stack.** Kotlin 2.3.21, AGP 9.2.1, Gradle 9.5.1, Compose BOM 2026.05.01, compileSdk and targetSdk 36, minSdk 26 (`build.gradle.kts`, `app/build.gradle.kts`). Dependencies are pinned by SHA-256 in `gradle/verification-metadata.xml`. The release build ships a CycloneDX SBOM and a `SHA256SUMS.txt`.

**Tests.** 25 unit test classes under `app/src/test`, including six WAV fixtures for the standard guitar strings (`app/src/test/resources/guitar-fixtures/`). Two of the classes are Robolectric Compose tests that render real screens. There are no instrumented tests and no fixtures for bass, ukulele, a capo or a noisy room.

## Competitive Landscape

### Open source

Stars, licenses and push dates come from each repo's API record on 2026-12-25.

| Project | Stars | License | Last push | Detection | What it has that GuitarTuner doesn't |
|---|---|---|---|---|---|
| [thetwom/Tuner](https://codeberg.org/thetwom/Tuner) (on Codeberg, with a [GitHub mirror](https://github.com/thetwom/Tuner) frozen at 307 stars) | 31 on Codeberg | GPL-3.0 | 2026-12-22 | Own autocorrelation and spectrum library, rewritten in v10.0.0 (2026-12-04) | Spectrum view, a sharp or flat preference, "Display on lock screen", WAV capture of the last seconds, temperaments |
| [rohankhayech/Choona](https://github.com/rohankhayech/Choona) | 89 | GPL-3.0 | 2026-04-15 | Not stated | "Choose from 20+ common guitar, bass and ukulele tunings." and a favourites list |
| [billthefarmer/tuner](https://github.com/billthefarmer/tuner) | 199 | none declared | 2026-04-02 | Not stated | A "Transposition option", a staff display, scope and spectrum views |
| [brianhorn/Tunerly](https://github.com/brianhorn/Tunerly) | 62 | GPL-3.0 | 2023-08-22 | TarsosDSP | A longer preset list. Stale. |
| [gstraube/cythara](https://github.com/gstraube/cythara) | 143 | GPL-3.0 | archived | TarsosDSP | Violin, cello, banjo and oud presets |
| [Marukiee/GuitarTuner](https://github.com/Marukiee/GuitarTuner) | 2 | MIT | 2026-12-05 | Hand-written McLeod Pitch Method | Window sized per instrument ("seven periods of the lowest note"), and it "disables `AutomaticGainControl`, `NoiseSuppressor` and `AcousticEchoCanceler` on its own session" |
| [ChrisRSnow/SkipjackTuner](https://github.com/ChrisRSnow/SkipjackTuner) | 0 | not recognized by the API | 2026-12-21 | Its own detector, with a SwiftF0 network as a second opinion | Per-string offsets ("each string's target can move by tenths of a cent"), "shows over the lock screen", and a detector "scored on about 3,000 recorded plucked notes" |
| [mmfarahmand/minituner](https://github.com/mmfarahmand/minituner) | 0 | MIT | 2026-12-21 | McLeod Pitch Method | "Audible two-beep feedback" for flat, sharp and in tune. It also "Suspends pitch detection during active accessibility speech" ([accessibility.md](https://github.com/mmfarahmand/minituner/blob/HEAD/docs/accessibility.md)) |
| [MediaDoge666/BassTuner](https://github.com/MediaDoge666/BassTuner) | 2 | MIT | 2026-11-04 | "YIN with a 16384-sample window (8192 for guitar)" | A bass-first design with a reference tone "re-plucked every 1.8 s" ([README.en.md](https://github.com/MediaDoge666/BassTuner/blob/HEAD/README.en.md)) |
| [wanderwildwood/onsa](https://github.com/wanderwildwood/onsa) | 3 | GPL-3.0 | 2026-12-22 | Built on thetwom's Tuner | "78 more tunings" in [v0.1.59](https://github.com/wanderwildwood/onsa/releases/tag/v0.1.59), where "a string last heard in tune carries a tick" |
| [Majkey25/Intoniva](https://github.com/Majkey25/Intoniva) | 4 | MIT | 2026-12-24 | Not checked | "Choose sharps or flats", a searchable tuning library. Also a metronome and chords. |
| [manalejandro/Afinador](https://github.com/manalejandro/Afinador) | 0 | MIT | 2026-12-24 | "YIN with anti-rumble filtering" | A global cents offset and a plucked reference tone |
| [sk3y04/Resonance](https://github.com/sk3y04/Resonance) | 1 | GPL-3.0 | 2026-11-19 | YIN | Accidental spelling choice, typed A4 entry |
| [guilhermefeitosa66/open-tuner](https://github.com/guilhermefeitosa66/open-tuner) | 3 | Apache-2.0 | 2026-12-20 | Not checked | A tick on each tuned string until "Start over" |
| [glamourless/freemium-tuner](https://github.com/glamourless/freemium-tuner) | 1 | MIT | 2026-11-29 | Not checked | "psychoacoustic missing-fundamental reference tones" |
| [dsego/strobe-tuner](https://github.com/dsego/strobe-tuner) (desktop) | 44 | GPL-3.0 | 2026-12-23 | Subharmonic summation | A strobe turned by measured phase, and a public list of [known failures](https://github.com/dsego/strobe-tuner/blob/HEAD/KNOWN_ISSUES.md) |
| [DonBraulio/tuneo](https://github.com/DonBraulio/tuneo) | 125 | source-available only | 2025-05-14 | YIN in C++ | Nothing to take. Its license says "redistribution as a competing commercial app is prohibited". |

GuitarTuner already matches these on the microphone picker, the active source label, input level, freeze after decay, auto-advance and a startup tuning. thetwom added its microphone picker in [v10.1.0](https://codeberg.org/thetwom/Tuner/releases/tag/v10.1.0), which came after v10.0.0 on 2026-12-04.

Most of the strongest projects are GPL. GuitarTuner is MIT, so their ideas are usable and their code isn't. Of the MIT projects, Marukiee, minituner and BassTuner are the ones to read closely.

### Commercial

| App | Model | Worth learning from | Worth avoiding |
|---|---|---|---|
| GuitarTuna (Yousician) | Free standard tuning, "other tunings are included in the GuitarTuna Tools membership" ([FAQ](https://support.yousician.com/hc/en-us/articles/48504694872209-Frequently-Asked-Questions-GuitarTuna)) | Its free web tuner covers "111 tunings across 15 instruments, 27 for guitar alone" ([page](https://guitartuna.com/online-guitar-tuner)) | The "bombardment of ads" one reviewer describes ([roundup](https://americansongwriter.com/best-guitar-tuner-apps/)) |
| Peterson Strobe for Android | $9.99 | Sweetened tunings. Its [catalog](https://www.petersontuners.com/sweeteners/) has presets for 12-string, baritone and 5-string bass. | No user-made presets. A buyer writes "Wish it had the ability for user-created sweetened tunings like the Stroboclip" ([product page](https://www.petersontuners.com/products/strobeAndroid/)) |
| BOSS Tuner | Free | "the app can sound reference pitches for tuning by ear" | A vendor news feed inside a tuner ([page](https://www.boss.info/us/products/boss_tuner_app/)) |
| Simply Tune | "100% free" ([page](https://www.hellosimply.com/simply-tune)) | Proof that a free tuner with no paywall has an audience | |
| Tunable | Free web tuner | A 12-string mode: "Six courses, ten pitches. Each string read against the right one." ([page](https://tunableapp.com/free-tuner/guitar/12-string/)) | |
| Roadie 3 (hardware) | $109 | "You can even customize the reference pitch and tune with a capo on." ([page](https://www.roadiemusic.com/roadie3)) | |

Roundups still tell readers that phone tuners struggle in a noisy room. Guitar World says the microphone is "susceptible to all the external noise going on around you" ([feature](https://www.guitarworld.com/features/the-best-guitar-tuners)), and another puts it as "The microphone hears everything, and the reading jumps." ([roundup](https://zoundroom.com/en/blog/best-guitar-tuner-apps)).

## Reported Issues

GuitarTuner's own tracker is empty: no issues, pull requests or discussion threads, open or closed, on 2026-12-25 (`gh issue list --state all`, `gh pr list --state all`). The demand picture below comes from other tuners' trackers and from forums. Comment counts are as of 2026-12-25.

### Low strings and wrong octaves

- thetwom [#88 "Random jumps between G3 and G4"](https://github.com/thetwom/Tuner/issues/88), 17 comments, open since 2024-08-05.
- thetwom [#114 "Bug: Not sticking to the right note/string."](https://github.com/thetwom/Tuner/issues/114), 7 comments, open.
- thetwom on Codeberg [#23 "Quick kctave swithiching"](https://codeberg.org/thetwom/Tuner/issues/23), open.
- billthefarmer [#45 "V1.38 now confused by electric bass?"](https://github.com/billthefarmer/tuner/issues/45), 4 comments.
- Hacker News: "The low b on my 5 string bass is often identified as an f by electric tuners." ([thread](https://news.ycombinator.com/item?id=47280654)) and "they don't register my double bass very well" ([comment](https://news.ycombinator.com/item?id=28802306)).
- Music Stack Exchange: "Tuners don't always detect the right octave very reliably." ([question](https://music.stackexchange.com/questions/80357)) and a C5 read as F2 because "C5 is the sixth harmonic of F2" ([question](https://music.stackexchange.com/questions/132471)).
- The workaround players pass around is the harmonic: "using a 12th fret harmonic usually gives a more stable reading" ([JustinGuitar](https://community.justinguitar.com/t/tuner-instability-or-guitar-issues/396968)), "try tuning it from the 12th fret E, or use the E harmonic" ([question](https://music.stackexchange.com/questions/20218)), "Some tuners don't pick up the lower-pitched strings well" ([question](https://music.stackexchange.com/questions/940)).

### Range and presets

- thetwom [#77 "allow for different common guitar tunings"](https://github.com/thetwom/Tuner/issues/77), 13 comments, open since 2024-02-18.
- Choona [#72 "[FEATURE] Tuning Presets"](https://github.com/rohankhayech/Choona/issues/72), [#74 "Feature: Configurable Tuning Range"](https://github.com/rohankhayech/Choona/issues/74) and [#65 "[FEATURE] addition of a Guitalele tunings preset"](https://github.com/rohankhayech/Choona/issues/65).
- thetwom on Codeberg [#39 "High E, violin tuning problems"](https://codeberg.org/thetwom/Tuner/issues/39), 19 comments, and [#32 "App gets stuck when measuring high frequency tone"](https://codeberg.org/thetwom/Tuner/issues/32). After the v10 detector the reporter wrote "This feels like a massive improvement."
- Tunerly [#40 "Difficulty tuning 12 string guitar"](https://github.com/brianhorn/Tunerly/issues/40) and [#41 "DADGAD tuning 1st string to wrong note"](https://github.com/brianhorn/Tunerly/issues/41), a preset that shipped wrong.
- A whole guitar tuned a fourth low with no hint from the tuner: "tuner says I'm off by fourths" ([question](https://music.stackexchange.com/questions/113711)).

### Noise and the microphone

- thetwom [#72 "Too jittery with background noise"](https://github.com/thetwom/Tuner/issues/72), 34 comments, open since 2023-11-12.
- billthefarmer [#39 "Any way to bypass wind noise suppression?"](https://github.com/billthefarmer/tuner/issues/39), 7 comments. The phone's own noise suppression removed low notes.
- thetwom [#85 "Android 14 April update breaks the app"](https://github.com/thetwom/Tuner/issues/85), 27 comments. A silent microphone after a system update.
- Choona [#40](https://github.com/rohankhayech/Choona/issues/40), 11 comments, a crash reading "Buffer size too small", and [#79 "Bug: choona can't use correctly microphone on graphene os"](https://github.com/rohankhayech/Choona/issues/79).
- Choona [#78 "Option to pick a microphone"](https://github.com/rohankhayech/Choona/issues/78) and thetwom on Codeberg [#33 "Audio input source"](https://codeberg.org/thetwom/Tuner/issues/33). GuitarTuner has the picker. Its list goes stale, which is on the roadmap.
- Hacker News: "The needle can also appear twitchy or jump around and lag, making it harder to tune accurately." ([thread](https://news.ycombinator.com/item?id=45165245)). A user with an audio interface can't pick the input: "I have my microphone in input 1 and my guitar in input 2" ([comment](https://news.ycombinator.com/item?id=47323119)).

### Money and bloat

- "I had a $15 monthly subscription to a guitar tuner app" ([comment](https://news.ycombinator.com/item?id=36068126)).
- "it requires an account and a subscription now if you want to tune your guitar" ([comment](https://news.ycombinator.com/item?id=36645834)).
- "it's awfully hard to find a free app that does the same without bloat due to any kind of ads" ([comment](https://news.ycombinator.com/item?id=33150260)).

GuitarTuner has no ads and no account, so it already answers all three, and that should stay true.

### Accessibility

- A blind guitarist built a web tuner with audio guidance and asks testers "whether it is truly practical to tune a guitar without needing to see the screen" ([AppleVis](https://www.applevis.com/forum/app-development-programming/victoria-free-accessible-web-based-guitar-tuner)).
- Talking Tuner "will speak the note name, and how many cents sharp or flat the end of the note is estimated to be", which keeps speech out of the microphone ([AppleVis](https://www.applevis.com/apps/ios/music/talking-tuner)).
- Fender Tune earned praise because it "plays a tone when the string is in tune" ([AppleVis](https://www.applevis.com/forum/ios-ipados/looking-guitar-tuner-app)).
- cythara [#28 "Please consider a colorblind mode"](https://github.com/gstraube/cythara/issues/28). GuitarTuner already pairs color with text and direction.
- strobe-tuner [#19 "Tuning by ear"](https://github.com/dsego/strobe-tuner/issues/19), the developer's own note about sound cues.

### Smaller signals

- Intonation: "when testing at the 12th for intonation, the apps ive tried dont seem anywhere near as good" ([JustinGuitar](https://community.justinguitar.com/t/412558)). A free web page walks through it: "Play the 12th-fret harmonic, then the fretted 12th, on each string." ([page](https://www.guitartunepro.com/intonation-checker)).
- Lock screen: thetwom [#95 "Feature request: show application on lock screen"](https://github.com/thetwom/Tuner/issues/95), 4 comments.
- Decimal commas: thetwom [#104](https://github.com/thetwom/Tuner/issues/104), "the validation is locale aware, but the parsing is not". GuitarTuner's tuning editor had the same bug, fixed in `5ef64db`.
- A4 in cents: thetwom [#100 "feature request: calibrate using cents not hertz"](https://github.com/thetwom/Tuner/issues/100).
- Animations off: billthefarmer [#56 "Some features are unusable when animation are turned off"](https://github.com/billthefarmer/tuner/issues/56). GuitarTuner's strobe runs on the frame clock (`ui/TunerMeterPanel.kt`), so it shouldn't share this.

## Security, Privacy, Reliability

**Build toolchain.** The wrapper pins Gradle 9.5.1 (`gradle/wrapper/gradle-wrapper.properties`). The Gradle project published these advisories in 2026 with affected ranges that include 9.5.1:

| Advisory | Severity | Published | Fixed in |
|---|---|---|---|
| [GHSA-586q-8676-p43g](https://github.com/gradle/gradle/security/advisories/GHSA-586q-8676-p43g), code injection through Kotlin DSL plugin accessors | critical | 2026-12-10 | 9.9.4 |
| [GHSA-882j-w269-vr32](https://github.com/gradle/gradle/security/advisories/GHSA-882j-w269-vr32), `includeModule` repository filters match by regular expression | high | 2026-12-10 | 9.9.4 |
| [GHSA-3cfg-jpcr-gfp3](https://github.com/gradle/gradle/security/advisories/GHSA-3cfg-jpcr-gfp3), code injection through version catalog accessors | critical | 2026-11-10 | 9.9.1 |
| [GHSA-7f7r-77ff-fr6f](https://github.com/gradle/gradle/security/advisories/GHSA-7f7r-77ff-fr6f), checksum checks skip transitive snapshot dependencies | high | 2026-11-19 | 9.9.2 |

Eight more rated high cover the daemon, TestKit, SFTP repositories and repository fallback (the full list is at the [advisories page](https://github.com/gradle/gradle/security/advisories)). The exposure is on the build machine, never in the shipped APK, and the project's SHA-256 pinning narrows it. It's still the cheapest security fix on the list. The current release is 9.9.4, built 2026-12-10 ([versions endpoint](https://services.gradle.org/versions/current)). The wrapper also has no `distributionSha256Sum`, which Gradle's [wrapper guide](https://docs.gradle.org/current/userguide/gradle_wrapper.html) describes for checking the downloaded distribution.

**App dependencies.** The GitHub advisory database returned nothing for the runtime libraries at their pinned versions (kotlinx-serialization-json 1.11.0, kotlin-stdlib 2.3.21, datastore-preferences 1.2.1, activity-compose 1.13.0) on 2026-12-25.

**Privacy.** One permission, `RECORD_AUDIO`. No network permission, `allowBackup="false"`, audio analyzed in memory and never written (`app/src/main/AndroidManifest.xml`, README.md). Capture stops on pause (`MainActivity.kt`, lines 207 to 231), so there's nothing to fix here. Any feature that needs the network would end the single-permission promise, which is why an in-app update check is in Rejected Ideas.

**Reliability findings from the code.**

- **Detector range.** `TuningDefinition` defaults to 70 to 450 Hz. `withCapo` and `withA4Calibration` move string targets and leave the range alone, and `MainActivity.kt:101` hands that range to the detector. Out of range today: standard high E from capo 6 (466 Hz), ukulele A from capo 3 (523 Hz against a 520 Hz ceiling), a Drop C low string (65.4 Hz) or a 7-string low B (61.7 Hz) in a custom tuning.
- **Stop race.** `stop()` sets `isListening = false` on the caller's thread while the capture thread writes `_state.value = _state.value.copy(isListening = true, ...)` after each read (`audio/AudioCaptureController.kt`, lines 90 to 100, 289 to 294, 337 to 342). A read that returns just after `stop()` flips the flag back, and the cancelled loop never clears it (lines 231 to 235).
- **Import replaces everything.** `replaceFromJson` overwrites the stored list with the file's contents (`settings/CustomTuningRepository.kt`, lines 65 to 73). There's no merge and no undo.
- **Stale device list.** `MainActivity.kt:86` reads input devices once per controller. `setPreferredDevice` only stores the id, so a change during listening waits for the next start (`audio/AudioCaptureController.kt`, lines 164 to 166).
- **Voice processing.** When UNPROCESSED isn't supported the app falls back to MIC and VOICE_RECOGNITION (`audio/AudioCaptureController.kt`, lines 348 to 357) and never touches `AutomaticGainControl` or `NoiseSuppressor`. Android documents both as pre-processors attached to a capture session ([NoiseSuppressor](https://developer.android.com/reference/android/media/audiofx/NoiseSuppressor), [AutomaticGainControl](https://developer.android.com/reference/android/media/audiofx/AutomaticGainControl)). minituner avoids VOICE_RECOGNITION altogether "because recording with them can disrupt TalkBack on Android devices" ([doc](https://github.com/mmfarahmand/minituner/blob/HEAD/docs/microphone-compatibility.md)), a claim worth testing since GuitarTuner supports TalkBack.
- **Stolen microphone.** The app infers it from 88 silent reads. Android reports it directly through `AudioRecordingConfiguration.isClientSilenced()` since API 29 ([reference](https://developer.android.com/reference/android/media/AudioRecordingConfiguration), [sharing rules](https://developer.android.com/media/platform/sharing-audio-input)).
- **No crash record.** There's no uncaught exception handler and no log a user could attach to a report. With an empty tracker there's no evidence of crashes either way.

**Platform.** Android 17 (API 37) is final, with 37.1 and 37.2 following, and the app targets 36. Changes for apps targeting 37 that touch a tuner: orientation and resizability limits are ignored on large screens (the manifest sets none), and background audio is restricted ([behavior changes](https://developer.android.com/about/versions/17/behavior-changes-17)). Playback from the background would "fail silently without throwing an" exception ([background audio](https://developer.android.com/about/versions/17/changes/bg-audio)). The reference tone and spoken feedback only play while the app is on screen. AGP 9.1.1 or newer builds against API 37.0 and 9.4.0 against 37.2 ([AGP compatibility](https://developer.android.com/build/releases/about-agp)).

**Dependency currency** (newest stable on 2026-12-25, from the Google and Maven Central indexes):

| Component | In use | Newest stable | Published |
|---|---|---|---|
| Gradle | 9.5.1 | 9.9.4 | 2026-12-10 |
| Android Gradle plugin | 9.2.1 | 9.5.3 | 2026-11-25 |
| Kotlin | 2.3.21 | 2.5.0 | 2026-12-02 |
| Compose BOM | 2026.05.01 | 2026.12.00 | 2026-12-02 |
| activity-compose | 1.13.0 | 1.13.1 | 2026-12-18 |
| lifecycle | 2.10.0 | 2.11.1 | 2026-11-19 |
| datastore-preferences | 1.2.1 | 1.3.0 | 2026-10-21 |
| kotlinx-serialization-json | 1.11.0 | 1.13.0 | 2026-11-11 |
| CycloneDX Gradle plugin | 2.3.1 | 3.6.1 | 2026-11-13 |

AGP 9.5 needs Gradle 9.6.0 or newer ([release notes](https://developer.android.com/build/releases/agp-9-5-0-release-notes)), so the Gradle move comes first.

## Architecture Assessment

**What's sound.** The split between capture, detection, analysis and UI is clean, and each layer has unit tests. The detector's FFT-based YIN with a phase refiner is the same family the better open-source tuners use. Custom tunings already tolerate unknown JSON fields, so an optional field can be added without breaking older versions.

**Where it's fragile.**

- **One window for every instrument.** `FrameSize = 4_096` in `audio/AudioCaptureController.kt`. At 48 kHz that's about 7 periods of a guitar low E, 3.5 of a bass low E and 2.6 of a 5-string's low B. thetwom wrote of 8,192 samples: "For new installations with version 10 this will be the default" ([issue](https://codeberg.org/thetwom/Tuner/issues/33)). BassTuner uses 16,384 for bass. A pitch library's comparison table gives "~4 periods" as the minimum window for most methods ([audiojs/pitch](https://github.com/audiojs/pitch)), which a bass low E barely misses today.
- **Range as a constant.** Covered above. The range should be derived from the strings in play, with the window sized from the range's floor.
- **Shared mutable state across threads.** The session state is a `MutableStateFlow` written with read-then-copy from two threads. `update {}` and a single owner for `isListening` would close the stop race.
- **Strobe driven by the detector.** `ui/TunerMeterPanel.kt:295` sets strobe speed from detected cents. The author of a strobe tuner lists that as the design whose stripes "drift with the detector's noise while the note holds" and drives that project's strobe from measured phase instead ([README](https://github.com/dsego/strobe-tuner)). Wikipedia says of LED tuners with a simulated strobe mode that their accuracy "is no better than in any other mode" ([article source](https://en.wikipedia.org/w/index.php?title=Electronic_tuner&action=raw)). `pitch/PhaseRefiner.kt` already computes single-bin phase, so the raw material exists.
- **Reference tone.** `audio/TonePlayer.kt` writes a single decaying sine (lines 94 to 102). freemium-tuner's README says it "Handles smartphone MEMS bass roll-off" with "psychoacoustic missing-fundamental reference tones", and BassTuner replays a plucked tone. Whether a plain sine is audible at 41 Hz on a given phone wasn't measured here.
- **English baked into data.** Preset and string names are literals in `tuning/StandardGuitarTuning.kt` and are shown as they are (`ui/TunerComponents.kt`, lines 234 to 238). Import errors are literals in `tuning/CustomTuningJsonCodec.kt` (lines 59 to 136).
- **Sharps only.** `tuning/ChromaticNote.kt:8` names every accidental as a sharp while the half-step-down preset uses flats.

**Tests.** The six WAV fixtures cover standard guitar. The range and window work needs synthesized low notes with a weak fundamental and stiff partials, since that's where other tuners fail. One Stack Exchange answer describes the method: "Feed those test signal to your tuner" ([answer](https://dsp.stackexchange.com/questions/28388)). SkipjackTuner scores itself on about 3,000 recorded notes, which is the standard to aim at later.

**Refactors that would pay off.** Deriving range and window from the tuning is the only structural change the roadmap needs. The rest are local fixes.

**Considered and left alone.** Multi-user, plugin systems, migration paths and telemetry don't apply to a single-user offline tuner. Upgrades keep settings because releases are signed with the same key and install over the top (README.md). Tuners that changed keys made their users reinstall, so the key should never change.

## Rejected Ideas

| Idea | Where it came from | Why not |
|---|---|---|
| Neural pitch detection | [SwiftF0](https://github.com/lars76/swift-f0) (its [paper](https://export.arxiv.org/abs/2508.18440) reports "SwiftF0 requires only 95,842 parameters"), SkipjackTuner | Its range is "46.875 Hz and 2093.75 Hz", which leaves out a bass low E. "Streaming needs 176 ms of lookahead." SkipjackTuner uses it only to veto wrong notes. Revisit if wrong-octave reports ever arrive. |
| PESTO | [paper](https://export.arxiv.org/abs/2508.01488), [repo](https://github.com/SonyCSLParis/pesto) | LGPL-3.0, which doesn't fit an MIT app. |
| Oboe or native capture | thetwom v10 ([build file](https://codeberg.org/thetwom/Tuner/raw/branch/master/app/build.gradle.kts)) | thetwom changed its detector and its default window in the same release, so the improvement can't be credited to Oboe. Marukiee and SkipjackTuner do their work in plain Kotlin. |
| Temperament suites | thetwom [#19](https://github.com/thetwom/Tuner/issues/19), 39 comments | Its own developer wrote ">99% of the users never heard of such temperaments". Per-string offsets serve guitarists better. |
| Polyphonic strum check | TC PolyTune, strobe-tuner [#33](https://github.com/dsego/strobe-tuner/issues/33) | A reviewer found the phone version "flickers on and off so that I cannot get a good fix on which strings are flat or sharp" ([review](http://www.rexbass.com/2013/07/tc-electronic-polytune-iphone-guitar.html)). On the pedal a string "needs to be off by at least 3 cents before polyphonic mode will display it as out of tune" ([review](https://drkevguitar.com/2012/07/18/polytune-a-practical-review/)). The strobe author says "The tracks can't part them either". |
| Metronome, chords, lessons, recorder | Intoniva, Choona [#26](https://github.com/rohankhayech/Choona/issues/26) | Choona's request has 2 comments since 2023. Apps that added these turned into practice suites. |
| Background or always-on microphone | Tunerly [#38 "It uses the microphone in the background"](https://github.com/brianhorn/Tunerly/issues/38) | Users file it as a bug. |
| In-app update check over the network | Marukiee ("to tell you when a new build is out") | Needs the INTERNET permission. A version label and a browser link do the job without it. |
| Wallpaper-based colors | Choona, Marukiee | The AMOLED black theme with a fixed accent is the app's look, and a tuner's in-tune color shouldn't change with the wallpaper. |
| Transposed note names, staff, spectrum view | billthefarmer, thetwom | They serve wind and orchestral players and don't belong in a guitar tuner. |
| Global cents offset | Afinador | The A4 setting already does this. |
| Tuning favourites list | Choona, Intoniva | The startup tuning and custom tunings cover it at today's list size. Revisit if the preset list passes about 30. |
| Accelerometer sensing | [Hacker News](https://news.ycombinator.com/item?id=48058260) builder | The builder concluded it didn't work. |
| Ads, subscriptions, accounts, paywalled tunings | Most commercial apps | The main grievance in the market. |
| A published cents-accuracy figure | Vendor pages | None of the vendors describes a test method. Don't join them without one. |
| Copying code from GPL tuners | thetwom, Choona, strobe-tuner, TarsosDSP | GuitarTuner is MIT. |
| Home screen widget, cloud sync, animated needle gauge, rotation lock, separate build flavors | Earlier research pass | Nothing new changes those calls. The fullscreen view answers the "big dial" requests. |

## Sources

**Open-source tuners**

- https://codeberg.org/thetwom/Tuner
- https://github.com/thetwom/Tuner
- https://codeberg.org/thetwom/Tuner/releases/tag/v10.0.0
- https://codeberg.org/thetwom/Tuner/releases/tag/v10.1.0
- https://codeberg.org/thetwom/Tuner/raw/branch/master/app/src/main/res/values/strings.xml
- https://github.com/rohankhayech/Choona
- https://github.com/rohankhayech/Choona/releases/tag/v1.6.1
- https://github.com/billthefarmer/tuner
- https://github.com/brianhorn/Tunerly
- https://github.com/gstraube/cythara
- https://github.com/DonBraulio/tuneo
- https://github.com/Marukiee/GuitarTuner
- https://github.com/manalejandro/Afinador
- https://github.com/sk3y04/Resonance
- https://github.com/mmfarahmand/minituner
- https://github.com/mmfarahmand/minituner/blob/HEAD/docs/accessibility.md
- https://github.com/mmfarahmand/minituner/blob/HEAD/docs/microphone-compatibility.md
- https://github.com/ChrisRSnow/SkipjackTuner
- https://github.com/wanderwildwood/onsa/releases/tag/v0.1.59
- https://github.com/Majkey25/Intoniva
- https://github.com/MediaDoge666/BassTuner/blob/HEAD/README.en.md
- https://github.com/guilhermefeitosa66/open-tuner
- https://github.com/glamourless/freemium-tuner
- https://github.com/ntainy/open-guitar-tuner
- https://github.com/wanderwildwood/onsa
- https://codeberg.org/thetwom/Tuner/raw/branch/master/app/build.gradle.kts

**Adjacent projects and libraries**

- https://github.com/dsego/strobe-tuner
- https://github.com/dsego/strobe-tuner/blob/HEAD/KNOWN_ISSUES.md
- https://github.com/lars76/swift-f0
- https://github.com/lars76/pitch-benchmark
- https://github.com/SonyCSLParis/pesto
- https://github.com/audiojs/pitch
- https://github.com/sevagh/pitch-detection
- https://github.com/JorenSix/TarsosDSP

**Issue trackers**

- https://codeberg.org/thetwom/Tuner/issues/23
- https://codeberg.org/thetwom/Tuner/issues/32
- https://codeberg.org/thetwom/Tuner/issues/33
- https://codeberg.org/thetwom/Tuner/issues/39
- https://github.com/thetwom/Tuner/issues/19
- https://github.com/thetwom/Tuner/issues/47
- https://github.com/thetwom/Tuner/issues/72
- https://github.com/thetwom/Tuner/issues/77
- https://github.com/thetwom/Tuner/issues/85
- https://github.com/thetwom/Tuner/issues/88
- https://github.com/thetwom/Tuner/issues/95
- https://github.com/thetwom/Tuner/issues/100
- https://github.com/thetwom/Tuner/issues/104
- https://github.com/thetwom/Tuner/issues/114
- https://github.com/rohankhayech/Choona/issues/26
- https://github.com/rohankhayech/Choona/issues/40
- https://github.com/rohankhayech/Choona/issues/65
- https://github.com/rohankhayech/Choona/issues/72
- https://github.com/rohankhayech/Choona/issues/74
- https://github.com/rohankhayech/Choona/issues/78
- https://github.com/rohankhayech/Choona/issues/79
- https://github.com/billthefarmer/tuner/issues/39
- https://github.com/billthefarmer/tuner/issues/45
- https://github.com/billthefarmer/tuner/issues/56
- https://github.com/brianhorn/Tunerly/issues/38
- https://github.com/brianhorn/Tunerly/issues/40
- https://github.com/brianhorn/Tunerly/issues/41
- https://github.com/gstraube/cythara/issues/28
- https://github.com/dsego/strobe-tuner/issues/19
- https://github.com/dsego/strobe-tuner/issues/33

**Commercial tuners and roundups**

- https://support.yousician.com/hc/en-us/articles/48504694872209-Frequently-Asked-Questions-GuitarTuna
- https://guitartuna.com/online-guitar-tuner
- https://www.petersontuners.com/products/strobeAndroid/
- https://www.petersontuners.com/products/istrobosoft/
- https://www.petersontuners.com/sweeteners/
- https://www.boss.info/us/products/boss_tuner_app/
- https://www.hellosimply.com/simply-tune
- https://tunableapp.com/free-tuner/guitar/12-string/
- https://guitarsocialclub.com/en/12-string-guitar-tuner/
- https://www.guitartunepro.com/intonation-checker
- https://www.roadiemusic.com/roadie3
- https://americansongwriter.com/best-guitar-tuner-apps/
- https://zoundroom.com/en/blog/best-guitar-tuner-apps
- https://www.songtive.com/blog/best-tuner-apps/
- https://www.guitarworld.com/features/the-best-guitar-tuners
- http://www.rexbass.com/2013/07/tc-electronic-polytune-iphone-guitar.html
- https://drkevguitar.com/2012/07/18/polytune-a-practical-review/

**Forums and Q&A**

- https://news.ycombinator.com/item?id=28802306
- https://news.ycombinator.com/item?id=33150260
- https://news.ycombinator.com/item?id=36068126
- https://news.ycombinator.com/item?id=36645834
- https://news.ycombinator.com/item?id=45165245
- https://news.ycombinator.com/item?id=47280654
- https://news.ycombinator.com/item?id=47323119
- https://news.ycombinator.com/item?id=48058260
- https://music.stackexchange.com/questions/940
- https://music.stackexchange.com/questions/20218
- https://music.stackexchange.com/questions/80357
- https://music.stackexchange.com/questions/113711
- https://music.stackexchange.com/questions/132471
- https://dsp.stackexchange.com/questions/19379
- https://dsp.stackexchange.com/questions/28388
- https://community.justinguitar.com/t/412558
- https://community.justinguitar.com/t/tuner-instability-or-guitar-issues/396968
- https://www.applevis.com/apps/ios/music/talking-tuner
- https://www.applevis.com/forum/app-development-programming/victoria-free-accessible-web-based-guitar-tuner
- https://www.applevis.com/forum/ios-ipados/looking-guitar-tuner-app

**Papers, references and write-ups**

- https://export.arxiv.org/abs/2508.18440
- https://export.arxiv.org/abs/2508.01488
- https://export.arxiv.org/abs/0906.0127
- https://29a.ch/2020/04/15/guitar-tuner
- https://en.wikipedia.org/w/index.php?title=Electronic_tuner&action=raw

**Android platform**

- https://developer.android.com/about/versions/17/behavior-changes-17
- https://developer.android.com/about/versions/17/changes/bg-audio
- https://developer.android.com/build/releases/about-agp
- https://developer.android.com/build/releases/agp-9-5-0-release-notes
- https://developer.android.com/develop/ui/compose/bom/bom-mapping
- https://developer.android.com/media/platform/sharing-audio-input
- https://developer.android.com/reference/android/media/AudioRecordingConfiguration
- https://developer.android.com/reference/android/media/AudioDeviceCallback
- https://developer.android.com/reference/android/media/MediaRecorder.AudioSource
- https://developer.android.com/reference/android/media/audiofx/NoiseSuppressor
- https://developer.android.com/reference/android/media/audiofx/AutomaticGainControl

**Security advisories and release indexes**

- https://github.com/gradle/gradle/security/advisories
- https://github.com/gradle/gradle/security/advisories/GHSA-586q-8676-p43g
- https://github.com/gradle/gradle/security/advisories/GHSA-882j-w269-vr32
- https://github.com/gradle/gradle/security/advisories/GHSA-3cfg-jpcr-gfp3
- https://github.com/gradle/gradle/security/advisories/GHSA-7f7r-77ff-fr6f
- https://services.gradle.org/versions/current
- https://docs.gradle.org/current/userguide/gradle_wrapper.html
- https://dl.google.com/dl/android/maven2/com/android/tools/build/group-index.xml
- https://dl.google.com/dl/android/maven2/androidx/compose/group-index.xml
- https://repo1.maven.org/maven2/org/jetbrains/kotlin/kotlin-stdlib/maven-metadata.xml
- https://repo1.maven.org/maven2/org/jetbrains/kotlinx/kotlinx-serialization-json/maven-metadata.xml
- https://plugins.gradle.org/m2/org/cyclonedx/bom/org.cyclonedx.bom.gradle.plugin/maven-metadata.xml
- https://github.com/robolectric/robolectric/releases/tag/robolectric-4.18.1

## Open Questions

1. **Does GuitarTuner misread low strings on real phones?** Other tuners' users report it constantly, and the code has the short-window risk. Nobody has reported it here and no recording proves it. Recommend: record each string of a real guitar and bass through a phone into `app/src/test/resources/guitar-fixtures/` before tuning the detector any further, so changes are judged on real notes.
2. **Should the app ship named sweetened presets?** Recommend no. Peterson's values are its product and players dispute what the popular ones even are. Let people type their own offsets.
3. **Does VOICE_RECOGNITION capture disturb TalkBack on Samsung phones?** One project says it does on Android in general. It needs a TalkBack session on a real phone. Recommend testing when the voice-processing item is built, and dropping that source if the claim holds.
4. **How does Android fold a two-input USB interface into the mono stream the app asks for?** One user wants to choose the input channel. It needs an interface to test with. Recommend leaving it until someone with the hardware asks.
5. **When should the unreleased fixes ship?** Recommend a release once the range fix and the Gradle move are in, since both change what a user or a builder gets.
