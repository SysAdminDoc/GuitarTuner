# GuitarTuner Roadmap

Actionable work only. Historical and completed roadmap material is archived in CHANGELOG.md; blocked work is kept in Roadmap_Blocked.md.

## Research-Driven Additions

Evidence and sources for each item are in RESEARCH.md. Paths are relative to `app/src/main/java/com/sysadmindoc/guitartuner/` unless they start with `app/` or `gradle/`.

### P1

### P2

### P3

## Before the v0.3.0 release

- **Phone walk of the polished screens not yet seen on a phone.** The 2026-12-25 polish pass walked the main screen, full screen, every settings section, the Light theme and the mic picker on the S25. The phone locked before the intonation check, the tuning editor (create and error states), the strobe meter's motion and the session summary card could be walked; those were only checked in Robolectric renders. Install the release candidate, walk each one in dark and light, and fix anything that differs from the renders. Recommend: do it as part of the v0.3.0 release's device check, because the signed APK has to go on a phone then anyway; fallback if both phones stay locked is a Robolectric render pass at 1x and 2x font, which already passed once.
