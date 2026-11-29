# boopbox

Turn a cheap or old Android phone into a digital busy board for a toddler.

Plug it in once, and the phone becomes one thing: big buttons to press, numbers
that talk, animals that make noises and switches to flip. No calls, no browser,
no ads, no notifications, no way out for small fingers.

> **Status:** planning. There's no app yet. See [PLAN.md](PLAN.md).

## How it works

boopbox doesn't replace Android. It runs on top of it as a locked-down kiosk:

- it is the phone's home screen, so it opens on boot
- it is the phone's **device owner**, so it can hide the status bar, block the
  home and recents buttons and skip the lock screen
- it asks for no internet permission, so it can't send anything anywhere

Grown-ups get out through a hidden parent menu.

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
