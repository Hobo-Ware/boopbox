# boopbox

Turn a cheap or old Android phone into a digital busy board for a toddler, that grows into simple learning games up to age 7.

Plug it in once, and the phone becomes one thing: big buttons to press, numbers
that talk, animals that make noises and switches to flip. No calls, no browser,
no ads, no notifications, no way out for small fingers.

![Five boopbox boards: counting ladybugs, animal friends, peekaboo, a xylophone and a pretend phone](docs/screens.webp)

See it on the website: [boopbox.hoboware.dev](https://boopbox.hoboware.dev).

Thirteen toddler boards made of soft felt toys: counting ladybugs, animal
friends, peekaboo, feelings, shapes and colours, colour sort, a xylophone, a
panel of switches and knobs, a picture puzzle, finger paint, fishing with a net,
typing letters and emojis, and a pretend phone.
No points, no prizes, no way to fail, nothing that plays by itself.

It grows with the child. A grown-up picks an age group: Toddler (1 to 2),
Preschool (3 to 4) or School (5 to 7). Each group gets its own games, picked
from what children that age are expected to learn. Preschool counts, compares,
finds shapes and hears rhymes and first sounds. School adds and takes away to
20, makes ten, compares numbers to 100, reads tens and ones and the clock,
measures, codes a ladybug, builds words from letters,
sounds out and reads words and short stories, and talks about feelings. Every
question is spoken, wrong answers get a hint, and levels follow the child.
Every toddler game but finger paint goes on, harder, in Preschool.

Five themes (Felt, Clay, Wood, Paper, Crayon) redraw every picture in their
own material, or let it pick a new one each day. Boards and words come in
English, Romanian or Russian, each spoken in its own language. What each board may
help a child practise, with sources, is in [docs/learning.md](docs/learning.md).

Everything works offline. The pictures, voices and sounds were made for this
project; see [CREDITS.md](CREDITS.md).

## How it works

boopbox doesn't replace Android. It runs on top of it as a locked-down kiosk:

- it is the phone's home screen, so it opens on boot
- it is the phone's **device owner**, so it can hide the status bar, block the
  home and recents buttons and skip the lock screen
- it asks for no internet permission, so it can't send anything anywhere

Grown-ups get out through a hidden parent menu: hold both top corners for 3
seconds, then type the four numbers it shows as words. Settings sit in eight parts (Child,
Favourite games, Boards, Levels, Look, Sound and touch, Play time, Phone), each showing what is set now. You can see a theme on a
sample picture, watch what happens when play time is up, try any board before showing it, hear a
language and play a sample sound. Favourite games shows which boards the child plays most and for how
long. That history never leaves the phone. From the Phone part you can open Android settings for a moment,
or give the phone back for good.

## Install

1. Prepare the phone as in [docs/device-setup.md](docs/device-setup.md): a
   factory reset, no accounts, USB debugging on.
2. Download the APK from [Releases](https://github.com/Hobo-Ware/boopbox/releases)
   and install it: `adb -s <serial> install boopbox.apk`
3. Hand the phone over:
   `adb -s <serial> shell dpm set-device-owner dev.hoboware.boopbox/.kiosk.AdminReceiver`

Every way back out is listed in [docs/device-setup.md](docs/device-setup.md).

## Build it

Kotlin and Jetpack Compose, one Gradle module, no internet permission and no
third-party SDKs. You need JDK 17 and the Android SDK.

```sh
./gradlew testDebugUnitTest lintDebug    # checks
./gradlew assembleDebug                  # app/build/outputs/apk/debug
```

Builds are signed with your own key when
`~/Documents/boopbox/keys/keystore.properties` exists, and with the Android
debug key otherwise.

## Contributing

Read [AGENTS.md](AGENTS.md) and the rule files in [.agents/rules](.agents/rules)
first. They hold the code style, the toddler design rules and the hard rules
for working with a phone over adb. Humans and AI agents follow the same rules.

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
