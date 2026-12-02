Before implementing anything, find which area you are working in and read the
matching rule file from `.agents/rules/` (only the core rules auto-load via
AGENTS.md):

- Anything that runs `adb`, touches a phone or emulator, or changes `kiosk/`,
  `MainActivity` or the manifest: read `device.md`. Its rules are hard rules.
- Boards, games, levels, themes, sounds, voice lines, haptics or touch
  (`boards/**`, `play/**`, `ui/**`, `app/src/main/assets/**`): read `boards.md`
- Version bumps, signed builds, tags and GitHub releases: read `release.md`
- Tests: `testing.md` (already loaded as core)
- Everything else: `project.md`, `code-principles.md`, `implementation.md`
  (already loaded as core)

@AGENTS.md
