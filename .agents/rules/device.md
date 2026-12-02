---
trigger: model_decision
globs: 'app/src/main/{java/dev/hoboware/boopbox/kiosk/**,java/dev/hoboware/boopbox/MainActivity.kt,AndroidManifest.xml}'
description: 'Hard rules for adb, phones and emulators, the kiosk and its exits, and debugging on the real phone.'
applyTo: 'app/src/main/{java/dev/hoboware/boopbox/kiosk/**,java/dev/hoboware/boopbox/MainActivity.kt,AndroidManifest.xml}'
---

# Devices and the Kiosk

## Hard rules for touching devices

- **Other devices may be connected to adb**, including a grown-up's daily phone
  and emulators that belong to other projects. Run `adb devices -l` first, then
  pass `-s <serial>` on **every** adb command.
- The only real device you may change is the spare Motorola. Confirm with
  `adb -s <serial> shell getprop ro.product.manufacturer` before the first
  install, and ask the owner if there's any doubt.
- For emulator work, use a separate AVD named `boopbox`. Leave other AVDs and
  running emulators alone.
- Ask the owner before: setting device owner on the real phone, disabling or
  uninstalling system apps, rebooting into recovery or the bootloader, or wiping
  anything.
- Never unlock the bootloader or flash anything.
- Never dial a real number, and never place a test emergency call.

## Not getting stuck

A kiosk bug can lock out the grown-ups too. These come before any lock task
code:

1. Debug builds are `testOnly`, so `adb shell dpm remove-active-admin` can
   remove device owner.
2. USB debugging stays on. Never set `DISALLOW_DEBUGGING_FEATURES`.
3. Never set `DISALLOW_FACTORY_RESET`. A factory reset from recovery stays the
   last way out.
4. Never set a screen lock PIN.
5. Both exits (parent menu and adb) are proven on an emulator before a kiosk
   change reaches the real phone, then proven again on the phone.

Every way out is listed in [docs/device-setup.md](../../docs/device-setup.md).

## How the kiosk works

- `.Home` is an activity alias with the `HOME` intent filter, so the app opens
  on boot and on every home press.
- `kiosk/Kiosk.kt` uses device owner to start lock task mode with no lock task
  features, and hides the status bar. Back is swallowed in `MainActivity`.
- `kiosk/Receivers.kt` holds the device admin receiver and the adb broadcasts
  that pause the kiosk or give the phone back.

## Install and open

```sh
adb -s <serial> install -r -t app/build/outputs/apk/debug/app-debug.apk   # debug is testOnly
adb -s <serial> install -r app/build/outputs/apk/release/app-release.apk
adb -s <serial> shell am start -n dev.hoboware.boopbox/.Home --es board <id>
```

Debug and release are signed with the same key, so they install over each
other. Opening a board only works if it is in today's list for the current age.

Exit test (needs `assembleDebugAndroidTest` installed too):

```sh
adb -s <serial> shell am instrument -w -e class dev.hoboware.boopbox.ExitTest \
  dev.hoboware.boopbox.test/androidx.test.runner.AndroidJUnitRunner
```

`ExitTest` fails on the real phone because of its lock screen; that is known
and not a regression. It runs clean on the emulator.

## Debugging on the real phone

- `am force-stop` does nothing under lock task. Kill the process instead
  (debug build): `adb -s <serial> shell run-as dev.hoboware.boopbox kill <pid>`.
- The app restarts itself. After editing `shared_prefs/boopbox.xml` through
  `run-as`, kill it again before it relaunches, or it writes the old prefs back.
- The lock screen can cover the app after the screen turns off. Send
  `input keyevent KEYCODE_WAKEUP`, then `wm dismiss-keyguard`, before a test.
- The USB link drops often. Run `adb devices` right before an install.
- Gesture navigation's edge swipes steal drags, so the test phone uses
  3-button navigation.
