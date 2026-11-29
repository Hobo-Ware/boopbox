# Device setup

Steps for the spare phone. Menu names differ a bit between Android versions.

## Part 1: before any code (done by a grown-up)

1. Back up anything you want to keep. The next step erases the phone.
2. Factory reset it.
3. Take out the SIM card.
4. Go through first-time setup and **skip the Google sign-in** and every other
   account. Don't set a PIN, pattern or fingerprint. Wi-Fi can be skipped too.
5. Open Settings > About phone and tap "Build number" 7 times.
6. In Developer options, turn on "USB debugging".
7. Connect the phone to the computer with a data cable and allow the
   debugging prompt ("Always allow from this computer").
8. Check that `adb devices -l` lists it as `device`.

## Part 2: close the gaps (during milestone M2)

Android's kiosk mode doesn't cover everything. Do these in the Settings app and
confirm each one by trying it. Setting names and any adb equivalents vary by
model, so record what worked in `docs/device.md`.

- **Emergency SOS: off.** Usually under Safety and emergency. A toddler mashing
  the power button must not start an emergency call.
- **Motorola gestures: all off.** In the Moto app: chop for torch, twist for
  camera and any others.
- **Camera shortcut on double press of power: off.**
- **Assistant on long press of power or home: off.**
- **Adaptive brightness:** your choice. A fixed medium level is calmer.
- **Airplane mode: on**, once the offline voice is confirmed to work.
- **Auto rotate: off.**

## Part 3: hand the phone to boopbox

Only after both exits have been proven on an emulator. The phone must have no
accounts.

```sh
adb -s <serial> install -t app-debug.apk
adb -s <serial> shell dpm set-device-owner dev.hoboware.boopbox/.AdminReceiver
```

## Getting the phone back

In order of preference:

1. Parent menu > "Give the phone back".
2. With a debug build:
   `adb -s <serial> shell dpm remove-active-admin dev.hoboware.boopbox/.AdminReceiver`
3. Factory reset from the recovery menu (the button combo depends on the model).
