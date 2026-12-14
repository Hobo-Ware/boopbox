# The test phone

What we learned on the real phone. Serial numbers and other identifiers stay out
of this repo.

## Phone

- Motorola moto g53 5G, Android 14, 720 x 1600 at 280 dpi, no SIM, no accounts.
- Offline text to speech has local en-US voices, but boopbox ships its own
  recorded lines (see [CREDITS.md](../CREDITS.md)), so it does not need them.

## Settings that close the gaps

Checked with `adb -s <serial> shell settings get <table> <key>`:

| what | setting | value |
|---|---|---|
| Emergency SOS on 5 power presses | `secure emergency_gesture_enabled` | `0` |
| Camera on double power press | `secure camera_double_tap_power_gesture_disabled` | `1` |
| Auto rotate | `system accelerometer_rotation` | `0` |
| Airplane mode | `global airplane_mode_on` | `1` |

## Removed apps

An earlier clean-up disabled about 100 bundled apps. On this phone
`pm disable-user` does not always survive a restart, so the apps that matter
were removed for the user instead (the APK stays, so this can be undone):

```sh
adb -s <serial> shell pm uninstall -k --user 0 com.motorola.actions
adb -s <serial> shell pm uninstall -k --user 0 com.motorola.actions.overlay
adb -s <serial> shell pm uninstall -k --user 0 com.motorola.gesture
```

Moto Actions owns chop-for-torch and twist-for-camera. They stayed gone after a
restart. To bring one back: `adb -s <serial> shell pm install-existing --user 0 <package>`.

## What the lock covers on this phone

Proven on the phone with boopbox as device owner:

- Home, back and recents do nothing; the status bar and shade are blocked.
- Long press of power shows no power menu.
- The phone restarts straight into locked boopbox.
- Settings chosen in the parent menu survive a restart.
- Both parent-menu exits work: "Open Android settings" lifts the lock until
  home is pressed, and "Give the phone back" removes boopbox as device owner.
- The adb exits work: the `PAUSE` and `GIVE_BACK` broadcasts, and
  `dpm remove-active-admin` on debug builds.

Not tested on purpose: five power presses (SOS is off, and a test emergency call
must never be placed).

## Speed

Release build, 3.7 MB. A scripted tour of all twelve boards: median frame 16 ms,
90th percentile 24 ms, 3% janky frames (`dumpsys gfxinfo`). Cold start could not
be timed, because Android does not let you force-stop a device owner app.

## Play history

boopbox keeps one line per stay at a board, in its own private storage: start time, board, age group, level,
seconds of play and number of touches. Time counts only while the child touches the board. The parent menu
shows it under Favourite games. To read it all from a computer while boopbox is open:

```sh
adb -s <serial> shell dumpsys activity dev.hoboware.boopbox plays
```

The history stays through updates. Removing the app or giving the phone a factory reset deletes it.
