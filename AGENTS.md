# Agent guide

boopbox turns a spare Android phone into a toddler's busy board. Read
[PLAN.md](PLAN.md) before doing anything. Work through its milestones in order.

## Rules for touching devices

These are hard rules.

- **Other devices may be connected to adb**, including a grown-up's daily phone
  and emulators that belong to other projects. Run `adb devices -l` first, then
  pass `-s <serial>` on **every** adb command.
- The only real device you may change is the spare Motorola. Confirm with
  `adb -s <serial> shell getprop ro.product.manufacturer` before the first
  install, and ask the owner if there's any doubt.
- For emulator work, create a separate AVD named `boopbox`. Leave other AVDs and
  running emulators alone.
- Ask the owner before: setting device owner on the real phone, disabling or
  uninstalling system apps, rebooting into recovery or the bootloader, or wiping
  anything.
- Never unlock the bootloader or flash anything.
- Follow every rule in "Not getting stuck" in PLAN.md.
- Never dial a real number, and never place a test emergency call.

## This repo is public

- Never commit signing keys, keystores or their passwords. Keep them in
  `~/Documents/boopbox/keys/`.
- No device serial numbers, IMEIs, local IP addresses or personal details.
- No photos or recordings of the child or family, including parent voice clips.
- Only ship assets we made or that are CC0. List each one with its source in
  `CREDITS.md`. Don't ship speech made with macOS system voices.

## Building

- Android SDK: `~/Library/Android/sdk`. Use JDK 17:
  `JAVA_HOME=/opt/homebrew/opt/openjdk@17`.
- Use the Gradle wrapper and commit it.
- Document the build, test and install commands here once M1 exists.

## Proof

A milestone is done when its check in PLAN.md has been seen on a screen or
device. Use `adb -s <serial> exec-out screencap -p` for screenshots, and look at
them. Keep proof screenshots outside the repo unless they're for the README, and
compress any that get committed. Say plainly which checks need human hands and
haven't been done.
