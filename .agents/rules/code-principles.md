---
trigger: glob
globs: '**/*.kt'
description: 'Kotlin and Compose code principles: pure logic, immutability, early returns, null safety, state and comment discipline.'
applyTo: '**/*.kt'
---

# Code Principles

## Pure logic, side effects at the edges

- Game rules (what counts as right, the next level, which board shows today,
  maths and word picks) are pure functions: data in, data out. They live in
  `play/` or as top-level functions next to the board, and they are what the
  unit tests cover.
- Sound, haptics, prefs, the clock, randomness and Android services are side
  effects. Pass them in (a `Random`, a `today` date, a lambda) instead of
  reaching for them inside a rule.

## Immutability

- `val` over `var`. Read-only `List`, `Map` and `Set` over mutable ones.
- `data class` with `copy()` for state. Collection operators (`map`, `filter`,
  `fold`) for simple transforms; a plain loop when it reads clearer.

## Early returns and flat code

- Check the bad cases first and return. No nested `if` pyramids.
- Model fixed sets of cases as `enum` or `sealed` types and use exhaustive
  `when` without `else`, so a new case breaks the build until it is handled.

## Null safety

- Never use `!!`. Use `?.`, `?:`, `let`, or an early return.
- `getOrNull(i)` and `firstOrNull` over indexing that can throw.

## Functions

- One function, one job, named for what it does.
- 3 or more parameters of the same type: call with named arguments, or group
  them in a small data class.
- Declare helpers above the code that calls them. Files read top-down.

## Compose

- Hoist state: composables take state and callbacks; the board owns its game
  state.
- Wrap values computed from state in `remember` or `derivedStateOf` when they
  are costly. Do not allocate paths, paints or lists inside `Canvas` draw
  lambdas on every frame.
- A `Canvas` does not clip. Clamp anything that moves with `Offset.keptInside()` from
  `ui/Touch.kt` so it stays on its board.
- Use the `Modifier.fingers()` touch modifier from `ui/Touch.kt` so several fingers and palm presses
  work. Never wait for one clean tap.

## Simplicity

Readability over cleverness. Do not add a dependency for something a few lines
can do; every dependency adds size and review to a kiosk app.

## Comment discipline

Default: write no comment. Names and types carry the intent. If code needs a
comment to explain what it does, rewrite the code.

Do not write restatements, step labels, history (`// replaces the old ...`),
justifications, commented-out code, or a bare TODO without an issue.

Acceptable: a hidden constraint from something we cannot change (an Android or
device-owner quirk, a vendor bug on the phone), a workaround with a link, a
lint suppression with its reason. Before finishing, re-read every comment you
added and delete the ones the diff and commit message already explain.
