---
trigger: glob
globs: '**'
description: 'What boopbox is, the stack, layout, commands, commits and the rules for a public repo.'
applyTo: '**'
---

# Project Guidelines

## What this is

boopbox turns a spare Android phone into a toddler's busy board that grows into
simple learning games up to age 7. The one thing that matters most: the app
always opens by itself and takes over the phone. Fun content comes second.
[PLAN.md](../../PLAN.md) is the product plan.

## Stack

- Kotlin and Jetpack Compose, one activity (`MainActivity`, with the `.Home`
  alias as the home screen), one Gradle module (`app`).
- `applicationId` `dev.hoboware.boopbox`. `minSdk` 28, `compileSdk` and
  `targetSdk` 36.
- Kiosk: home screen app + device owner + lock task mode.
- `SoundPool` for short sounds; bundled Ogg voice lines for speech.
- No `INTERNET` permission, no third-party SDKs, nothing leaves the phone. Keep it that
  way. Play history (`play/PlayLog.kt`) is a local file for the parent menu.

## Layout

```
app/src/main/java/dev/hoboware/boopbox/
  boards/   # one file per board or group; Board.kt lists boards and their ages
  play/     # prefs, ages, levels (Ladder), words, maths, sounds, haptics (Buzz), art loading
  ui/       # shell and board bar, parent menu, touch modifiers, themes (Look), motion
  kiosk/    # lock task, device owner, adb receivers
app/src/main/assets/
  img/      # Felt pictures (.webp); clay/, wood/, paper/, crayon/ hold the same names per theme
  sound/    # sound effects
  voice/    # English lines; ro/ and ru/ for Romanian and Russian
app/src/test/         # JVM unit tests
app/src/androidTest/  # ExitTest: both ways out of the kiosk
```

## Commands

Use JDK 17 and the Gradle wrapper. Android SDK at `~/Library/Android/sdk`.

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk@17
./gradlew testDebugUnitTest lintDebug        # checks: run before every push
./gradlew assembleDebug assembleRelease      # builds
./gradlew assembleDebugAndroidTest           # exit test APK
```

CI runs `testDebugUnitTest lintDebug assembleDebug assembleRelease
assembleDebugAndroidTest` on pushes to main and on pull requests that are not
drafts. Installing on a device is in `device.md`.

## Commits

- Conventional Commits with the board or area as scope: `feat(count): ...`,
  `fix(shapes): ...`, `fix(boards): ...`, `chore: version 0.9.1`.
- One logical change per commit. Plain hyphens only; no em or en dashes.
- Stage explicit paths, never `git add -A` or `git add .`.

## This repo is public

- Never commit signing keys, keystores or their passwords. They live in
  `~/Documents/boopbox/keys/`.
- No device serial numbers, IMEIs, local IP addresses or personal details.
- No photos or recordings of the child or family, including parent voice clips.
- Only ship assets we made or that are CC0. List each one with its source in
  `CREDITS.md`. Don't ship speech made with macOS system voices.
- Never commit a raw PNG. Compress anything that gets committed.

## Rule files

YAML frontmatter values (`globs`, `applyTo`, `description`) use single quotes.
Always keep `applyTo` so Copilot reads the file too.
