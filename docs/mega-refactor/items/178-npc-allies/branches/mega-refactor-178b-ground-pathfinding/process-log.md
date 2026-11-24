# Process log: mega-refactor-178b-ground-pathfinding

## Status

- State: active
- Goal: pathfinding strategies behind one abstraction (flyer strategy = today's grid search); a ground strategy on a TMX walk and fall graph; the bot walks to P1 by path
- Done: branch start; planning (brief approved 2026-11-24); steps 1 to 7
- Next: implementation, `PLAN.md` step 8 (README, live-map graph test), then step 9 (review)
- Brief: https://claude.ai/artifact/DJfpL6iBb7X8e4c772UQsN
- Blocked:

## Entries

Add one dated entry for each work session. Put the newest entry at the bottom.

## 2026-11-24

- Branch start on `master`; worktree `.worktrees/mega-refactor-178b-ground-pathfinding`.
- Planning: scan of the pathfinding seam, the 4 flyers, TMX block and death data, bot reset hooks (notes in
  `temp/mega-refactor-178b-ground-pathfinding/scan-tmx-and-hooks.md`); `SCOPE.md` drafted; brief rendered and published.
- Overlap: only `fix/auto-perf-freeze` touches `MegamanMaverickGame.kt` (other lines).
- Owner answered D1 to D4 (all as recommended; D2 with `TODO`s in the code); `SCOPE.md` approved; `PLAN.md` written
  (9 steps).

## 2026-11-24 (implementation)

- Steps 1 to 5 by subagents, one group at a time (step 1 and steps 2-3 in parallel in the same worktree).
- Commit mix-up: the step-1 commit `a2531d534` also holds the step-3 deletion of `MegaPathfinderFactory.kt` (shared
  index of the two parallel agents). Not rewritten; `e7aadaf10` (step 2) and `a2531d534` alone do not compile `core`,
  `90fc6d9d9` (step 3) does. Lesson: run parallel agents in one worktree only when at most one of them commits.
- Step 1: rooms `path_drop` (x 216-236), `path_ledges` (238-262), `path_pit` (264-286, `Death` in a new `sensors`
  layer), `path_high` (288-306); spawns `7` to `10`; map 308 tiles wide. Spawn check and render in
  `temp/mega-refactor-178b-ground-pathfinding/`.
- Steps 2-3: `IPathStrategy` (`runsInline`), `IPathDebugLines`, internal `PathSearch`; `PathServices` in
  `MegaServices.pathServices`; `FlyerPathStrategy`. Each flyer strategy makes its own default heuristic (the 4 flyers
  set their own). `engine:test` 782/0, `core:test` 3006/0, `lwjgl3:jar` built.
- Steps 4-5: `core/.../pathfinding/ground/`; graph in `LevelState.groundGraph`, built in `MegaLevelScreen.start`,
  cleared in `reset()`. FALL drift: `min(2, floor(4.5 * sqrt(2h / 75)))` extra columns (slowest run step, no fall
  clamp). Polygons solid by bounding box. Diagnostics entry `GroundPathStrategy`. `core:test` 3027/0.
- Mutation checks (steps 4-5): batch 1, 5 mutations (head room, label check, drift limit, nearest node, death at
  landing): 4 caught; the death-at-landing check was redundant with the swept-area check and was removed, with a new
  "death in the fall column" case. Batch 2, 1 mutation (swept-area death check): caught.
- Steps 6-7: `BotBrain`, `PathBrain` (context `PathBrainContext`, real one `MegaPlayersPathBrainContext`),
  `PathBrainDebugShapes`; `--bot path`, `--debugBot` (adds the `PathBrain` log tag; needs `--logLevels log`).
  Resets: `PLAYER_JUST_DIED`, `TURN_CONTROLLER_OFF`, `END_ROOM_TRANS` through the game's `onEvent`; warp and respawn by a
  feet jump over 4 tiles and by bot or P1 not live. Give-up: 1 s + 0.1 s per row of the link, render delta, not while
  paused. After a reset the brain waits for the next search. `core:test` 3045/0; both jars built. No mutation run;
  12 of 15 `PathBrainTest` cases failed on a broken fixture (no blocks), so they fail when no link is followed.
- Root `CLAUDE.md`: `--bot path`, `--debugBot`, and the pathfinding wording of `MegaServices` (QoL docs line).
