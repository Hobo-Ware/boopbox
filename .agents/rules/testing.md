---
trigger: glob
globs: 'app/src/{test,androidTest}/**'
description: 'Unit tests, the exit test, and how to prove a claim on a real screen.'
applyTo: 'app/src/{test,androidTest}/**'
---

# Testing Guidelines

## What to test

- **JVM unit tests** (`app/src/test`, one `<Board>Test.kt` per board or area):
  the pure rules. Right and wrong answers, level steps, which boards show for
  an age, word and number picks, theme lookups. Pass in a seeded `Random` and a
  fixed date so results are stable.
- **`AssetsTest`** checks that every line a board says ships in every language,
  every theme redraws every picture, and assets stay under the 60 MB budget. Add new assets so it
  keeps passing; never raise the budget without the owner.
- **`ExitTest`** (`app/src/androidTest`) proves both ways out of the kiosk. It
  runs on a device; see `device.md`.
- Test behaviour, not implementation.

## Waiting

Never wait with a fixed sleep. Wait for the condition with a deadline.

## Proof on a screen

A change to what a child sees or hears is done only when it has been seen on a
screen: `adb -s <serial> exec-out screencap -p > shot.png`, then look at the
image. Keep proof screenshots outside the repo unless they are for the README,
and compress any that get committed.

## Claiming something works

- A pass claim needs the command's own exit code, read without a pipe.
- Claim only what the check covered. A unit test on level rules does not prove
  the board feels right.
- A touch claim (drag, multi-finger, palm) needs that input driven on a device
  or emulator.
- Say plainly which checks need human hands (how a buzz feels, how loud a
  sound is, whether a toddler gets it) and have not been done.
- "Fails on main too" needs the same failure on main, not a guess.
