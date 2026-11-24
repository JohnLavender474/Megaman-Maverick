# Notes: mega-refactor-185c-games-layout

## Decisions

All 2026-11-24. Owner decisions are in the item `ITEM.md`; these are the branch decisions.

- D1 (owner): folder names `games/mega-man-x-lost-memories/` and `games/mega-man-maverick/`.
- D2 (owner accepted the recommendation): 3 layers, no merge of `engine` and `core`.
- D3 (owner accepted the recommendation): all 6 blockers in this branch.
- D4 (Claude, `/go-with-recs`): X content stays in `core`; both titles list `X6_INTRO`.
- D5 (Claude, `/go-with-recs`): mock content reuses existing sprites and tilesets; each mock class has a `TODO`
  that names the temporary art.
- D6 (Claude, `/go-with-recs`): no HTML brief, as `185a`.
- D7 (Claude, `/go-with-recs`): step 6 runs in this branch, as the last code wave, while other branches are active.
  Git follows the renames in later merges; a branch that edits a moved file gets a rename conflict only where both
  sides change the same lines.

## Overlap with other branches

Files changed against `master` at the branch start:

| Branch | Files | Overlap |
|---|---|---|
| `178b-ground-pathfinding` (active) | 51 | `engine/pathfinding`, `players/bots`, `pathfinding/ground`, 4 enemies: moved enemies get rename merges |
| `183d-gravity-turn-flash` (tentative) | 19 | `screens/levels` 3, `entities/special` 2 |
| `compactor-level` | 8 | a level, a hazard, a TMX |
| `fix/projectiles-ignore-death` | 7 | `entities/projectiles` 4, `contracts` 1 |
| `fix/auto-perf-freeze` | 3 | `MegamanMaverickGame.kt`, `state/` |
| `060k`, `078f` | 2 each | art only |
