# Plan: mega-refactor-185c-games-layout

Waves of subagents. Gradle runs once per wave in the main thread (an agent compiles only when its brief says so,
and never while another agent of the wave compiles).

## Steps

### 1. Levels and screens per title (wave 1, agent A1)

- Changes: `LevelDefinition` enum becomes a data class of level definitions held in a map per title (owner
  request 2026-11-24); the level type becomes a `String` that the title interprets through hooks; level exits
  return screen keys; title hooks for the game-over, pause-exit and ending screens; Maverick screens registered by
  `MaverickTitle`; `--level` and `--screen` resolve against the title; `GameState` stores level names.
- Check: `core:test`, `lost-memories-core:compileKotlin`.
- Done: no

### 2. Lost Memories mock entities (wave 1, agent B, parallel to 1)

- Changes: new classes in the LM module only: mock enemies, hazards, a gimmick, 2 bosses, with reused sprites.
  A manifest in `temp/185c/mock-content.md` (class, layer, spawn props, size).
- Check: compile in wave 2.
- Done: no

### 3. Spawn names, fight plans, audio, test roots (wave 2, agent A2)

- Changes: package roots per title for spawn names (5 sites); a title adds fight plans; audio keyed by `IAsset`
  and a title asset list; smoke and constructor tests scan each game module.
- Check: `core:test core:smokeTest`.
- Done: no

### 4. Lost Memories mock levels and menus (wave 2, agents C and D)

- C: 2 mock TMX levels with the `level-builder` skill, painted tiles, boss rooms.
- D: title menu, level picker, LM level registry (X6 intro + 2 mock levels), exits to LM screens.
- Check: `lost-memories-desktop:jar`, the LM smoke test.
- Done: no

### 5. Layout move (wave 3, agent E)

- Changes: `games/mega-man-maverick/core` and `games/mega-man-maverick/desktop` (from `lwjgl3`); Maverick-only code
  out of `core` where shared code has no reference to it; scripts, CI, build files.
- Check: the full automated checks.
- Done: no

### 6. Docs (wave 3, after 5)

- Changes: root `CLAUDE.md`, `README.md`, `games/README.md` (multi-game setup, how to add a game), the
  `titles/README.md`.
- Done: no

### 7. Review before the play test, play scripts, Diffity

- Done: no
