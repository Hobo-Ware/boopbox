# boopbox

Turn a cheap or old Android phone into a digital busy board for a toddler.

Plug it in once, and the phone becomes one thing: big buttons to press, numbers
that talk, animals that make noises and switches to flip. No calls, no browser,
no ads, no notifications, no way out for small fingers.

![Five boopbox boards: counting ladybugs, peekaboo, a light switch house, a xylophone and a pretend phone call](docs/screens.webp)

Sixteen boards made of soft felt toys: counting ladybugs, typing letters and
emojis, animal friends,
peekaboo, feelings, shapes and colours, a xylophone, two boards to feel with
your fingers (a beating heart, a purring cat, a bumpy road, a zipper), a light
switch house, a panel of switches and knobs, a picture puzzle, spinning gears,
bubbles, finger paint and a pretend phone. No points, no prizes,
no way to fail, nothing that plays by itself. What each board may help a child
practise, with sources, is in [docs/learning.md](docs/learning.md).

Everything works offline. The pictures, voices and sounds were made for this
project; see [CREDITS.md](CREDITS.md).

## How it works

boopbox doesn't replace Android. It runs on top of it as a locked-down kiosk:

- it is the phone's home screen, so it opens on boot
- it is the phone's **device owner**, so it can hide the status bar, block the
  home and recents buttons and skip the lock screen
- it asks for no internet permission, so it can't send anything anywhere

Grown-ups get out through a hidden parent menu: hold both top corners for 3
seconds, then type the four numbers it shows as words. From there you can
change loudness, vibration, a play timer and which boards show, open Android
settings for a moment, or give the phone back for good.

## Install

1. Prepare the phone as in [docs/device-setup.md](docs/device-setup.md): a
   factory reset, no accounts, USB debugging on.
2. Download the APK from [Releases](https://github.com/Hobo-Ware/boopbox/releases)
   and install it: `adb -s <serial> install boopbox.apk`
3. Hand the phone over:
   `adb -s <serial> shell dpm set-device-owner dev.hoboware.boopbox/.kiosk.AdminReceiver`

Every way back out is listed in [docs/device-setup.md](docs/device-setup.md).
Build steps are in [AGENTS.md](AGENTS.md).

## Safety first

- **Use a spare phone only.** Setup starts with a factory reset, which erases
  everything on it.
- **A phone with no SIM can still call emergency numbers.** boopbox has to block
  every route to the dialer, including the power button SOS gesture. See
  [docs/device-setup.md](docs/device-setup.md).
- Take out the SIM, turn on airplane mode and never leave the phone charging
  while a child has it.

This is a hobby project, not a certified child safety product.

## License

[MIT](LICENSE)
