# Always-loaded core (small, project-wide)

@.agents/rules/project.md

@.agents/rules/code-principles.md

@.agents/rules/implementation.md

@.agents/rules/testing.md

# Domain rules - load on demand

Domain rules are not auto-imported, to keep the baseline small. Read the
matching file from `.agents/rules/` when the work enters that area (`CLAUDE.md`
holds the routing map):

- `device.md` - hard rules for adb, phones and emulators; kiosk, device owner
  and every way out; debugging tricks on the real phone
- `boards.md` - boards, ages and levels, toddler design rules, touch, motion,
  sound, voice, haptics and assets
- `release.md` - versioning, signed builds and GitHub releases

The product plan is [PLAN.md](PLAN.md). Device setup and exits are in
[docs/device-setup.md](docs/device-setup.md); what the test phone can and can't
do is in [docs/device.md](docs/device.md); what each board teaches is in
[docs/learning.md](docs/learning.md).
