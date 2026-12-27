---
trigger: model_decision
globs: 'app/src/main/{java/dev/hoboware/boopbox/{boards,play,ui}/**,assets/**}'
description: 'Boards, ages and levels, toddler design rules, touch, sound, voice, haptics and assets.'
applyTo: 'app/src/main/{java/dev/hoboware/boopbox/{boards,play,ui}/**,assets/**}'
---

# Boards

## Ages

`boards/Board.kt` lists every board and the ages it shows for: Toddler (1 to
2), Preschool (3 to 4), School (5 to 7). Each age gets games picked from what
children that age are expected to learn; [docs/learning.md](../../docs/learning.md)
names what each board may help with, with sources. Keep it in step when a board
changes what it teaches.

## Toddler design rules

1. Every touch does something within 100 ms.
2. Several fingers and whole-palm presses work. Nothing waits for one clean
   tap.
3. No reading needed. No menus, dialogs, scores, timers on screen or ways to
   fail.
4. Targets are at least 2 cm wide.
5. Mashing is fine: cap how many sounds overlap, and let a new one replace the
   oldest.
6. No flashing faster than 3 times a second.
7. Volume has a ceiling set by a parent. The volume buttons do nothing.
8. Nothing sits at the very edge of the screen, where a gripping hand rests.

Also:

- Toddler boards never speak tasks or commands. They only name what was
  tapped.
- Nothing plays by itself. No points, no prizes.
- The pretend phone never starts a real call or opens the system dialer.

## Levels

- Levels follow the child and live in prefs (`play/Ladder.kt`, `play/Prefs.kt`).
- A toddler game with levels uses `play/Climb.kt`: one entry holds the last
  toddler level and the top. Levels past the toddler top show only in
  Preschool. Put a level there when it needs memory, two rules at once, a rule
  that changes, letters or bigger numbers, and write the source or "our
  judgement" in `docs/learning.md`. `ShapesBoard.kt` is the reference.
- A free toy offers its harder rounds with `rememberInvite` (`Invites.kt`):
  silent, only after some free play, and gone again when ignored. An ignored
  round never changes the level. `PhoneBoard.kt` is the reference.
- A level starts at the game as it plays today and only gets harder from there.
- Wrong answers get a hint, never a fail sound or a score.
- A toddler round never has an empty answer or a spot that counts nothing:
  every tap on a target finds or fills something (`PeekabooBoard.kt`,
  `CountBoard.kt`).

## Touch and motion

- Use `Modifier.fingers()` for touch and `Offset.keptInside()` for anything that
  moves, so dragged pieces never leave their board or slide under the board
  bar.

## Sound, voice and haptics

- Short sounds go through `SoundPool` so a tap makes noise at once.
- Voice lines are bundled Ogg files: `assets/voice/<key>.ogg` for English,
  `assets/voice/ro/` and `assets/voice/ru/` for Romanian and Russian. Every line
  a board says must exist in every language (`AssetsTest` checks). The Romanian
  and Russian voices are male, so their lines use boy word forms.
- Voice lines are made outside the repo; only the finished Ogg files are
  committed. Match the existing level and format (mono Vorbis at the same
  loudness as the other lines).
- The test phone's motor is on/off only: no amplitude control and no
  primitives. Build buzz patterns from timings.

## Pictures and themes

- Pictures are `.webp` in `assets/img/` (the Felt theme). Each other theme
  (`clay/`, `wood/`, `paper/`, `crayon/`) redraws them under the same file
  names; a missing one falls back to Felt.
- Painted backdrops are in `assets/place/`, with the same theme folders. Load
  them with `rememberPlace` (`play/Places.kt`), which keeps only three in
  memory, and load the next one early. Draw things on them with `drawStanding`
  (`ui/Stage.kt`) so feet and shadows touch the ground. `PuzzleScenes.kt` and
  `PeekPlaces.kt` are the references.
- A backdrop never shows the thing being counted or hunted: no apples painted
  in the apple tree.
- Stickers for the emoji keyboard are in `assets/sticker/<friend>_<thing>.webp`,
  one look for every theme, loaded on demand by `play/Stickers.kt`. Both halves
  of the name must be emojis in `boards/Emojis.kt`.
- Every shipped asset is ours or CC0 and is listed in `CREDITS.md`.
- All assets together stay under the 60 MB budget in `AssetsTest`.
