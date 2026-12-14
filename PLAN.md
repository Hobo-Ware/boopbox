# boopbox plan

## Goal

A spare Motorola phone that is only a busy board for a toddler. The one thing
that matters most: **the app always opens by itself and takes over the phone.**
Fun content comes second.

## Approach

Keep Android and lock it down. Replacing the OS would need an unlocked
bootloader and a custom ROM for that exact model, with a real chance of a dead
phone, and the child would see no difference.

| Layer | What it gives us |
| --- | --- |
| Home screen app (`HOME` intent filter) | Opens on boot and on every home press |
| Device owner (set once over adb) | Lets the app lock the phone without asking |
| Lock task mode | Blocks home, recents, notifications, status bar and the power menu |
| Keyguard off | Pressing power goes straight back to the board |
| Phone settings | Closes the gaps Android's kiosk mode doesn't cover |

Device owner can only be set on a phone with **no accounts**, so setup starts
with a factory reset and skips the Google sign-in.

## Tech choices

- Kotlin and Jetpack Compose, one activity, one Gradle module.
- `applicationId`: `dev.hoboware.boopbox`.
- `minSdk` 28 (needed for the lock task feature flags). Set `compileSdk` and
  `targetSdk` to the newest installed platform. Check the Motorola's Android
  version before scaffolding.
- `SoundPool` for short sounds, so a tap makes noise at once.
- Android's built-in text-to-speech for spoken words, using an offline voice. A
  bundled or parent-recorded clip wins over text-to-speech when there is one.
- No `INTERNET` permission, no third party SDKs. The play history behind
  Favourite games stays on the phone.
- Emoji come from the system font. Anything else we ship is made by us or is
  CC0, listed in `CREDITS.md`.
- One signing key for every build that goes on the phone, so updates install
  over each other. It lives outside the repo.

## Design rules for toddlers

1. Every touch does something within 100 ms.
2. Several fingers and whole-palm presses work. Nothing waits for one clean tap.
3. No reading needed. No menus, dialogs, scores, timers on screen or ways to
   fail.
4. Targets are at least 2 cm wide.
5. Mashing is fine: cap how many sounds overlap, and let a new one replace the
   oldest.
6. No flashing faster than 3 times a second.
7. Volume has a ceiling set by a parent. The volume buttons do nothing.
8. Nothing sits at the very edge of the screen, where a gripping hand rests.

## Content

Switching boards: a bar of big picture buttons at the bottom. Switching by
accident is harmless.

| Board | What happens |
| --- | --- |
| Numbers | Press 0 to 9, hear the number, see that many things pop in |
| Animals | Press an animal, hear its sound and its name, watch it wiggle |
| Faces | Big emoji that react: laugh, sneeze, snore, blow a kiss |
| Colours and shapes | Press to hear the name while it grows and spins |
| Pretend phone | Dial anything, it rings, an animal "answers". Nothing real is called |
| Music | Xylophone and drums that work with many fingers |
| Switches | The classic busy board: light switches, dials, sliders, a zipper, a doorbell |
| Bubbles | Pop them |
| Doodle | Finger painting, shake to wipe |
| Haptic playground | Touch, hold and drag to feel the phone buzz in different ways |

Pretend phone uses its own screen and sounds. It never starts a real call or
opens the system dialer.

### Haptic playground

A board where feeling comes first. Each toy pairs a buzz pattern with a big
picture, movement and sound, so it still works if she doesn't notice the buzz.

| Toy | What she feels |
| --- | --- |
| Heart | Two quick thumps, again and again while held |
| Sleepy cat | A purr that lasts as long as she strokes it |
| Bumpy road | A tick for every bump her finger drags across |
| Zipper | Fast ticks that follow the speed of her finger |
| Popcorn | Random little pops, more of them the longer she holds |
| Bee | A buzz that follows her finger around |
| Counting taps | Press 3, feel three buzzes |

The spare moto g53 5G's motor can only be switched on or off. It reports no
strength control, built-in effects or composition primitives. Build every
feeling from timing (`VibrationEffect.createWaveform` with off and on
durations), not from `amplitude` or `VibrationEffect.Composition`. Very short
pulses may not be felt at all, so tune them on the phone by hand.

- Buzzing stops as soon as the finger lifts, the board changes or the app
  pauses.
- No pattern runs on its own for more than a few seconds.
- With several fingers down, the newest touch picks the pattern.
- The parent menu can turn vibration off.
- It needs the `VIBRATE` permission.

## Parent menu

- **Open:** hold both top corners for 3 seconds.
- **Prove you're an adult:** type three digits that are written out as words
  ("seven, two, nine"). No PIN to forget.
- **Settings:** volume ceiling, vibration on or off, language, which boards
  show, how hard each game is, the name for Typing, play session length.
- **Exits:** open Android settings (stops lock task until the app is opened
  again), and "give the phone back", which removes device owner for good after a
  second confirmation.
- When a play session ends, a sleeping animal appears and the screen turns off
  soon after.

## Not getting stuck

A kiosk bug can lock out the grown-ups too. These rules come before any lock
task code:

1. Debug builds set `android:testOnly="true"`, so
   `adb shell dpm remove-active-admin` can remove device owner.
2. USB debugging stays on. Never set `DISALLOW_DEBUGGING_FEATURES`.
3. Never set `DISALLOW_FACTORY_RESET`. A factory reset from the recovery menu
   stays the last way out.
4. Never set a screen lock PIN.
5. Both exits (parent menu and adb) are proven on an emulator before device
   owner is set on the real phone, then proven again on the phone.

## Milestones

Each one ends with something checked on a screen, not just code that compiles.

### M0: Meet the phone

- The owner finishes the first part of [docs/device-setup.md](docs/device-setup.md).
- Record model, Android version, screen size, density and whether an offline
  text-to-speech voice is installed, in `docs/device.md`. Leave out the serial
  number and IMEI.
- **Check:** `adb devices -l` shows the Motorola as `device`.

### M1: Something to press

- Gradle project, full screen activity, the Numbers board with sound.
- Unit tests and lint run with one command, plus a GitHub Actions check.
- **Check:** installed on the phone, 0 to 9 speak in airplane mode, and four
  fingers at once all register.

### M2: Take over (the main goal)

- `HOME` intent filter, device admin receiver, device owner policies, lock task
  with no features enabled, keyguard off, screen stays on while in use.
- Parent menu with both exits.
- Safety rules above, tried on an emulator first.
- Phone settings from the second part of the setup guide.
- **Check:** every row of the takeover checklist below passes on the phone.

### M3: The fun boards

- Animals, Faces, Colours and shapes, board bar.
- Sound files with their sources in `CREDITS.md`.
- **Check:** screenshots of each board, and the owner has pressed everything.

### M4: Real busy board

- Pretend phone, Music, Switches, Bubbles, Doodle, with vibration.
- Haptic playground.
- **Check:** a 5 minute mashing run (`adb shell monkey` limited to our package,
  plus real hands) with no crash, no stuck sound, no stuck buzzing and no way
  out. The owner has felt every haptic toy and can tell them apart.

### M5: Grown-up comforts

- Full parent menu: volume ceiling, languages, board picker, play sessions.
- Optional: record your own voice saying numbers and animal names. This needs
  the microphone permission, used only inside the parent menu.
- **Check:** settings survive a reboot.

### M6: Ship it

- App icon, screenshots in the README, signed release APK on GitHub Releases.
- A card on [hoboware.dev](https://hoboware.dev) (follow "Add a project" in the
  `hobo-www-are` repo).
- **Check:** a clean setup from a factory reset works by following only the
  setup guide.

## Takeover checklist

| Try this | Expected |
| --- | --- |
| Reboot the phone | Board appears with no taps |
| Press home, back, recents (buttons and swipes) | Nothing leaves the board |
| Swipe down from the top | No notification shade or quick settings |
| Press power, then power again | Straight back to the board, no lock screen |
| Hold power for 3 seconds | No power menu, no assistant |
| Press power 5 times fast | No emergency SOS, no countdown, no call |
| Double press power | No camera |
| Press volume up and down | Volume doesn't change |
| Hold power and a volume button briefly | Nothing leaves the board (a screenshot is fine) |
| Shake, chop or twist the phone | No torch, no camera |
| Plug in and unplug USB | No dialog takes over |
| Let the battery run low | No dialog takes the child out of the board |
| Kill the app with adb | It comes back |
| Open the parent menu and use each exit | Both work |

Holding power for about 10 seconds forces a restart. That can't be blocked, and
it's fine because the board comes back on boot.

Test the SOS row with care: it must be checked in settings first, and be ready
to cancel any countdown.

## Open questions for the owner

- Which languages should it speak? Default until answered: English, with the
  code ready for Romanian and Dutch.
- How old is she? This changes how hard the counting and shape boards can be.
- Portrait only? Default: yes.
- Should play sessions have a time limit? Default: off.
