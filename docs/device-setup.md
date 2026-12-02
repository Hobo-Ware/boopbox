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
- **Navigation: 3-button.** Gesture navigation turns a swipe in from the left
  or right edge into "back", which steals drags near the edges. With 3 buttons
  there is no edge swipe. Home and recents are hidden in kiosk mode, and the app
  ignores back. A swipe up from the bottom shows only the back button, and a
  swipe down from the top shows nothing because the status bar is off.
  `adb -s <serial> shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton`
  (undo with `...navbar.gestural`). Settings: System, Gestures, System navigation.

## Part 3: hand the phone to boopbox

Only after both exits have been proven on an emulator. The phone must have no
accounts.

```sh
adb -s <serial> install boopbox.apk
adb -s <serial> shell dpm set-device-owner dev.hoboware.boopbox/.kiosk.AdminReceiver
```

The lock starts at once. Press home if the phone still shows another app.

## Getting the phone back

In order of preference:

1. Parent menu: hold both top corners for 3 seconds, type the four numbers,
   then "Give the phone back" and tap it again to confirm.
2. Over adb, any build:
   `adb -s <serial> shell am broadcast -a dev.hoboware.boopbox.GIVE_BACK -n dev.hoboware.boopbox/.kiosk.AdbReceiver`
3. Over adb, a debug build:
   `adb -s <serial> shell dpm remove-active-admin dev.hoboware.boopbox/.kiosk.AdminReceiver`
4. Factory reset from the recovery menu (the button combo depends on the model).

To lift the lock for a moment without removing anything, use the parent menu's
Phone part, "Open Android settings", or
`adb -s <serial> shell am broadcast -a dev.hoboware.boopbox.PAUSE -n dev.hoboware.boopbox/.kiosk.AdbReceiver`.
Pressing home brings the lock back.
