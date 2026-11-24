# Process log: mega-refactor-178b-ground-pathfinding

## Status

- State: active
- Goal: pathfinding strategies behind one abstraction (flyer strategy = today's grid search); a ground strategy on a TMX walk and fall graph; the bot walks to P1 by path
- Done: branch start; planning (brief approved 2026-11-24); steps 1 to 11
- Next: owner play test (`temp/play/`, 12 checks) and Diffity review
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
- Step 8: pathfinding `README.md`; `GroundGraphLiveMapsSmokeTest` (in `smokeTest`: the TMX loader needs natives) over
  39 levels: max build 12.3 ms (`INTRO_STAGE`, cold JIT), others under 5 ms; 24317 nodes, 47616 links; no level with
  0 nodes. Mutation: `isStandingCell` always false fails every level. All contract checks passed (`engine:test` 782,
  `core:test` 3045, `core:smokeTest` 521, both jars, `detektMain`, `verifyRandomRule`).
- Step 9: one Sonnet review agent. Findings: `TEST_1 --room room12|room_1|room29` have no player spawn (the map has
  one spawn, in `room35`); the `path_high` warp cannot show (room 18 tiles, the bot stays in view); the gate check had
  no command; `PathBrain` took the first link with the bot on no node; `--debugBot` shapes grew off the level screen;
  `ObjectSet.contains(null)` on an unnamed `sensors`/`hazards` object; a `DesktopRunner` line over 120 characters;
  the step-1 TMX re-serialization (noise, kept).
- Fixes (subagent): first link only near the feet (2 `PathBrainTest` cases); shapes only on the level screen;
  unnamed objects skipped (1 builder case); line wrapped. New room `path_flyers` (x 308-339, spawn `11`, 2 `Bat`,
  `FloatingCan`, `SubmarineJoe` in a `Water` in a new `specials` layer) replaces the 3 `TEST_1` checks; `path_high`
  check text drops the warp; gate check is `REFACTOR_TEST_047 --room coop_gate`; death check is `path_pit`. Contract
  updated (check commands only). `core:test` 3048/0, `core:smokeTest` 521/0, both jars. The 3 new cases had no
  mutation run. The main session read the code fixes.
- Play scripts: `temp/play/play-1.sh` to `play-11.sh`.

## 2026-11-24 (review of the strategy seam)

- Owner questioned `R : Any` on `PathfindingComponent` and the debug draw on the result types. Research by 5 agents
  (data model, readers, engine seam and threads, debug drawing, other engines), in
  `temp/178b-path-contract/findings.md`. Owner accepted the recommendations: D5 to D9 in `docs/NOTES.md`.
- The double buffer of the first recommendation had a race: a search that the async system cancels or times out can
  still write after the next search starts. D6 (a writer that the main thread runs) replaces it.
- Owner asked whether the game uses the sync system: no, `async` is the default (`DesktopRunner.kt:56`), since
  `55930c2a6` (FloatingCan slowdown). D7 keeps it.
- Contract: new manual check `path_flyers --debugPathfinding`. `PLAN.md` step 10.
- Step 10 by one subagent (no commit, no Gradle); the main session dropped `PathResult.complete` (no production
  reader). Review by one Sonnet agent: no severe finding. Fixed: `PathBrain` read the live graph, not the graph of
  the last search (now `GroundPathStrategy.resultGraph`); a closure per frame in `PathDebugShapes`; README named
  `complete`; 2 new async tests (search on a worker, writer on the updating thread; a timed-out search never writes).
  Not fixed: a writer that throws leaves a cleared result (no writer can throw today); `PathfinderResult` keeps the
  `master` double blank line. No mutation run for the new tests.
- `engine:test` 791/0, `core:test` 3050/0, `core:smokeTest` 521/0, `detektMain core:verifyRandomRule` pass. No jar
  (owner, 2026-11-24: tests only during the play test).
- Play scripts: new `play-9.sh` (`path_flyers --debugPathfinding`); the 3 control checks are now `play-10.sh` to
  `play-12.sh`.
- Owner: set aside optimization and DRY, make the code easy to follow; call out bottlenecks and DRY with `TODO`s.
  Flyer body snapshot: one new `BodyCellsSnapshot` per search, filled in `search()` on the main thread; the
  per-frame share, the pool, the reference count and `SharedBodyCellsSnapshot` go (they were `WorldSnapshot` in
  `MegaPathfinderFactory` on `master`). `TODO` (bottleneck) in `PathServices`. New test: each search keeps its own
  snapshot. Mutation (one shared snapshot, filled on each call): only that case fails. `core:test` 3049/0, `detektMain`
  passes. Runs were slow (parallel tests of another session, swap in use): one run hit a 400 s limit.
- Open, not changed: the worker reads live body bounds and types through the snapshot (`BlockCells`); was on `master`.
- Step 11 (D10, D11; owner "go for it" after the review of `runsInline`): `runsInline` removed; ground search copies
  its inputs in `search()` and runs as one `GroundSearch` per search, on a worker under async; `IPathSearchTarget`.
  New test: the ground search uses the positions and the graph read in `search()`; mutation (read them in `call()`):
  only that case fails. `engine:test` 790/0 (the "async with an inline strategy" case went), `core:test` 3049/0,
  `core:smokeTest` 521/0, `detektMain core:verifyRandomRule` pass. No review agent on step 11 yet.
- `O5-R1`: conflict, accepted gap (owner set optimization aside); write it in the objective at the merge.
