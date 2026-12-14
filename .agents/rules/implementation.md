---
trigger: glob
globs: '**'
description: 'How to approach a change: find existing patterns, no regressions, review bots and keeping these rules current.'
applyTo: '**'
---

# Implementation Approach

## Before writing code

1. Read the part of `PLAN.md` the change touches, and `docs/learning.md` for
   anything a board teaches.
2. Search for an existing pattern first. Boards share helpers for challenges
   (`Challenges.kt`, `Quiz.kt`), levels (`play/Ladder.kt`, `play/Climb.kt`), touch
   (`ui/Touch.kt`), motion and themes. Use them before writing a new one.
3. Two plausible readings of a request: name both and ask. Do not pick one
   silently.

## A fix never regresses what already works

Before changing behaviour, keep a set of cases known to be right (passing tests,
boards the owner approved on the phone) next to the broken ones. Run the change
against both: the broken cases must improve and no good case may newly fail.

## Naming

- PascalCase for types, composables and files (`CountBoard.kt`).
- camelCase for functions and values. `UPPER_SNAKE` for `const val` only.
- Board files are named for the board; a file that holds several related boards
  is named for the group (`NumberBoards.kt`).

## Modules

A helper moves to `play/` or `ui/` when a second board needs it. Until then it
stays private in the board's file.

## Review bots never change the approved design

An AI reviewer sees one diff at a time and does not know what the owner picked.
A fix that removes or replaces something the owner chose is not routine: reply
`Leaving as-is - <reason>` or ask the owner. Stop a review loop once a round
finds no real bug.

## After writing code

When a change sets a new pattern (a second similar helper, a naming rule, a fix
for a mistake that keeps coming back), add it to the matching rule file. Keep
examples abstract: placeholder names, the smallest snippet, the reason, one or
two real files as references. One-off scripts never reach main.
