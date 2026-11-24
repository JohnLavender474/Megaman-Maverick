# Scope: mega-refactor-178b-ground-pathfinding

What this branch changes and why, and its contract. Claude's record; the owner approves the brief.

- Status: approved
- Approved: 2026-11-24 (brief D1 to D4, all as recommended)

## Goal

`PathfindingComponent` holds a search strategy that the entity chooses. Today's grid search becomes the flyer
strategy, and the 4 flyers play the same. A ground strategy searches a walk-and-fall graph that is built from the TMX
layers at level load. A new bot brain follows the WALK and FALL links of that path with button presses, so the bot
walks to P1 by path in place of the input copy.

## Item

`178` (`O8`, `O2`, `O4`). From `ITEM.md`, "Proposed scope", phase 1, step 2:

> **`178b` pathfinding strategies, and a ground path for walking.**
> - **What:** `PathfindingComponent` holds a strategy that the entity chooses. Today's grid search becomes the
>   flyer strategy under a new name, and the 4 flyers play the same. A ground strategy reads a graph built from the
>   TMX layers at level load, with walk and fall links. A follower on the main thread turns the links into button
>   presses, and the bot walks to P1 by path in place of the input copy.
> - **Also (smart-bot scan, 2026-11-23):** the first perception layer (`BotView`, `WorldQuery` with an area query
>   by fixture type and a line-of-sight test, `RoomStaticMap` from the TMX for the area past the view edge), the
>   skill layer for the WALK and FALL links (timed button scripts that put the released frame before each press),
>   brain resets on lock, warp, room transition and respawn, and a `--debugBot` overlay and trace (goal, path,
>   skill).
> - **Why here:** the owner decided on separate implementations behind one abstraction (see "Decisions"). The
>   ground strategy is the second caller that makes the abstraction real; with only the flyers it would be a
>   speculative API. Walk and fall links come first because they need no jump simulation.

Item decisions that bind this branch: separate implementations behind one abstraction, the component or entity
chooses (2026-11-22); flyers keep today's implementation under a new name (2026-11-22); squash into `master`
(2026-11-22); harness `178i` comes before `178c` (2026-11-23).

## Current state

Scan notes: `temp/mega-refactor-178b-ground-pathfinding/scan-tmx-and-hooks.md` (in the worktree).

### Pathfinding

- Engine: `IPathfinder : Callable<PathfinderResult>` (`engine/.../pathfinding/IPathfinder.kt`),
  `PathfinderResult(path: Array<IntPair>?)`, `PathfinderParams` (start/target cell suppliers, diagonal, cell filter,
  property bag), `IPathfinderFactory.getPathfinder(params)`.
- `PathfindingComponent(params, consumer: (PathfinderResult) -> Unit, doUpdate, intervalTimer)`; `currentPath` is
  internal (`PathfindingComponent.kt`).
- `AbstractPathfindingSystem(factory, diagnostics, pathDebugConsumer)`: each frame gives the last result to the
  consumer, then on the interval asks the one system-wide factory for a pathfinder
  (`AbstractPathfindingSystem.kt:24-55`). `SimplePathfindingSystem` runs it at once; `AsyncPathfindingSystem` runs it on
  a cached thread pool, applies on `isDone`, wall-clock timeout 500 ms (`AsyncPathfindingSystem.kt:54-77`, `TODO` for
  `010`).
- The grid search: `WorldPathfinder` (`engine/.../world/pathfinding/`) over `Pathfinder` (sorts by cost; not A*;
  `NOTES.md` of the item), with `BodyCellsSnapshot` of the live world.
- `MegaPathfinderFactory(levelState, worldBodies)` (`core/.../pathfinding/`): fills one body snapshot per frame and
  shares it between searches (ref count), reads the param properties (`HEURISTIC`, `ALLOW_OUT_OF_BOUNDS`,
  `ITERATIONS`, `DISTANCE`, `DEFAULT`), and builds a `WorldPathfinder`.
- The game builds one system from `--pathfinding async|sync` (`MegamanMaverickGame.kt:1003-1016`) and draws paths
  with `--debugPathfinding` (`:949-966`). Gates switch the two system classes off and on
  (`MegaLevelScreen.kt:733-753`).
- 4 users, all flyers or swimmers: `Bat.kt:399`, `DeathBat.kt:251`, `FloatingCan.kt:230`, `SubmarineJoe.kt:247`.
  Each uses `MegaPathfinderResultConsumer.consume` (velocity at the next cell). `DeathBat` spawns from code only.
- Tests: `PathfinderTest`, `WorldPathfinderTest`, `BodyCellsSnapshotTest`, `PathfindingRespawnTest`,
  `PathfinderInterruptTest`, `PathfindingSystemDebugConsumerTest` (engine); `MegaPathfinderFactoryTest`,
  `BlockCellsTest` (core).

### Map data

- `TiledMapLoadResult.layers` holds every layer by raw name, also hidden ones; stored in
  `levelState.tiledMapLoadResult` at `MegaLevelScreen.kt:463`, on the main thread. A one-time build fits after it.
- Solids: unnamed rectangles in `blocks` / `blocks_*` are `Block` (10965 of 12751 block objects in 110 maps).
  `IceBlock` is a solid with ice. One-way floors: `LadderTop`, `CollideDownOnlyBlock`, `body_labels=collide_down_only`.
  `GroundSlope` is a stepped slope. About 30 other block classes move, break, toggle or sink (list in the scan notes).
- Deaths: `Death`, `InstantDeath`, `PlayerDeath`, `InfernoDeath` in `sensors` (spawned at load); `Spike`, `Lava`,
  `LavaRiver`, `RisingLavaRiver`, `PreciousSpike` in `hazards` (spawn in camera).
- Blocks with `spawn_room` or `cull_room` exist only while their room is current.

### Bot

- `FollowBrain(players, clock).held(leaderFrame, delta): Long` (`players/bots/FollowBrain.kt`); a `TODO` says to add a
  `BotBrain` interface when a second brain exists. `BotKind { FOLLOW }`, `--bot follow`
  (`LaunchOptionsResolver.kt:121`). The game builds slot 1's frame from the brain before `screen.render`
  (`MegamanMaverickGame.kt:602-605`).
- Megaman: body 1 x 1.5 tiles, run 6 tiles/s, no step-up, fall clamp 40 tiles/s (`MegamanValues.kt`).
- Reset signals: `PLAYER_JUST_DIED` with slot (`MegaPlayer.kt:314`); `TURN_CONTROLLER_OFF`/`ON`
  (`MegamanMaverickGame.kt:717-733`); `BEGIN_ROOM_TRANS`/`END_ROOM_TRANS` (`LevelRoomHandler.kt`); the view-edge
  warp has no event (`CameraViewEdges.kt:262-264`); `SlotRespawn` has no event (`SlotRespawn.kt:145-157`).
- Test map `RefactorTest178.tmx`: 214 x 32 tiles, 7 `follow_*` rooms, unnamed blocks only.

## In scope

1. **Strategy seam (engine).** A strategy interface for one kind of search; `PathfindingComponent` holds the
   strategy that its entity chooses, and one result type for every strategy (`PathResult`, D5; a search returns an
   `IPathWriter` that the main thread runs, D6). The systems keep only the shared parts: the interval, sync or
   async, the timeout. Debug drawing has no hook in the engine (D8): a core drawer reads the component's result.
   `IPathfinderFactory` and the system-wide factory go.
2. **Flyer strategy.** `MegaPathfinderFactory` becomes the flyer (grid) strategy under a new name, with the same
   body snapshot, the same parameters and the same search. The 4 flyers choose it; their consumers do not change.
3. **Ground graph (built at level load).** From the TMX: standing cells on the tops of permanent solids
   (`Block`, `IceBlock`, one-way floors) with head room for the move profile; WALK links between neighbour standing
   cells; FALL links from a ledge to the first standing cell below, in the drift that a run-off can reach. No node in
   or over a death area. Blocks of the other classes are left out (`TODO`s for `178k`). Built once per level
   start, read-only after it.
4. **Ground strategy.** A* over the ground graph, from the bot's standing cell to the standing cell under P1 (or the
   nearest reachable one). The result is the typed list of links.
5. **Path brain.** A second brain that follows the path: WALK holds the side; FALL walks off the ledge and steers to
   the landing column. No path: stand still; the view-edge warp catches up. A `BotBrain` interface for the two
   brains (the `TODO` in `FollowBrain`).
6. **Resets.** The path brain drops its link and plan on death, respawn, input lock, room transition and warp.
7. **`--debugBot`.** Draws the graph near the bot, the current path by link kind and the current link; logs the
   goal, path and link changes under a tag.
8. **Test map rooms.** New `path_*` rooms in `RefactorTest178.tmx` for the checks.

## Out of scope

- Jump, wall-jump, air-dash and ladder links, and their skills (`178c`).
- Moving platforms, gates, toggled, breakable and sinking blocks, timed hazards (`178k`).
- The room graph, goals other than "go to P1", and the bot as the camera focus (`178j`, open question in the item).
- Combat, threats and target choice (`178d`).
- `WorldQuery`, `BotView`, line of sight (`178d`, D2); `TODO`s at the places in the path brain that will use them.
- A deterministic tick for the brain or the async results (`010`).
- Changes to `FollowBrain` other than the `BotBrain` interface.

## Affected areas and risks

- `engine/.../pathfinding/` (component, systems, factory interface), `engine/.../world/pathfinding/`, the engine
  pathfinding tests, `core/.../pathfinding/`, the 4 flyers, `MegamanMaverickGame.kt` (system build, debug, bot
  build), `MegaLevelScreen.kt` (graph build hook), `LaunchOptionsResolver.kt`, `DesktopRunner.kt` (`--debugBot`),
  `players/bots/`, `RefactorTest178.tmx`.
- Risk: a flyer moves differently after the seam (a changed snapshot share, interval or debug draw). Check: the
  engine and core pathfinding tests stay green unchanged in their asserts; flyer control checks in `TEST_1`.
- Risk: the graph has holes where the map uses a class the builder leaves out, or puts a node where the body cannot
  stand (a slope, a ceiling polygon). Check: graph builder tests on small maps; `--debugBot` shows the graph.
- Risk: a FALL link that the body cannot do (a drift too wide, a head hit). Check: conservative drift; the brain
  drops a link that does not finish in a time limit.

## Overlap with other branches

- `fix/auto-perf-freeze` changes `MegamanMaverickGame.kt` (auto performance, not the pathfinding or bot lines).
  Merge order matters only for text conflicts.
- No other active branch touches pathfinding, bots or `RefactorTest178.tmx`.

## Objective check

| Rule | Effect | Note |
|------|--------|------|
| `O1-R1` No global session state | no effect | The graph lives in `LevelState` (session object) |
| `O1-R2` Components, not inheritance | helps | The strategy is a value on the component |
| `O1-R3` No new fragile order | no effect | Graph built after the map load, before the respawn |
| `O1-R4` Typed state, not new property keys | helps | Ground strategy has typed params; flyer keeps its 5 existing keys |
| `O1-R5` Code only with a production caller | helps | Seam has 2 strategies; `BotBrain` has 2 brains; D2 drops perception with no caller |
| `O2-R1` Input only through `InputFrame` | no effect | The brain gives a held mask to slot 1's builder, as `178a` |
| `O2-R2` Random only from the seeded source | no effect | No random |
| `O2-R3` One fixed tick | waiting | Brain counts render frames; async results (flyer and ground, D10) stay wall-clock (`010`) |
| `O2-R4` Stable iteration order | helps | Graph nodes and links in arrays, sorted by cell; A* ties by node index |
| `O2-R5` No logic assumes one player | no effect | Goal is slot 0, as `178a` (`TODO` for `178j`) |
| `O2-R7` Gameplay does not depend on rendering | no effect | `--debugBot` only draws |
| `O4-R1` Mechanics from data | helps | Graph from TMX data, no per-level code |
| `O4-R2` Test maps for checks | helps | `path_*` rooms |
| `O4-R3` Common state machine (after `015`) | waiting | Path brain has 2 small modes (follow link, idle); no hand-made machine beyond that |
| `O5-R1` No per-frame allocation | conflict (accepted gap, owner 2026-11-24) | Each search owns new data: a flyer body snapshot, a ground `GroundSearch` with its arrays (D10, simple form first); `TODO`s at `PathServices` and `GroundPathStrategy`. `PathResult` steps reused; the graph is built once |
| `O5-R2` Measure hot paths | helps | `--diagnostics` entry for the ground search and the brain |
| `O6-R1`, `O6-R2` CI, named checks | helps | Graph and brain tests; contract checks |
| `O8-R2` Capabilities, not character checks | helps | Move profile values, not `is Megaman` |

## Open questions

None.

## Decisions (brief, 2026-11-24)

- D1: the strategy object sits on `PathfindingComponent`; the entity builds it from session objects.
- D2: perception (`WorldQuery`, `BotView`, line of sight) moves to `178d`, its first caller. Owner: put `TODO`s in the
  code at the places that will use it.
- D3: new `--bot path`; `--bot follow` stays unchanged.
- D4: the ground search always runs on the main thread, also with `--pathfinding async`. Replaced by D10 (2026-11-24, `docs/NOTES.md`): every strategy can run on a worker.

# Contract

## Automated checks

- [ ] `./gradlew engine:test` passes. The asserts of the existing pathfinding tests do not change.
- [ ] `./gradlew core:test` passes, with new tests for the graph builder, the ground search and the path brain.
- [ ] `./gradlew core:smokeTest` passes.
- [ ] `./gradlew lwjgl3:jar lost-memories-desktop:jar` builds.
- [ ] `./gradlew detektMain core:verifyRandomRule` passes.
- [ ] The review before the play test finds that every manual check compiles, launches and runs as written. No
  game launch.

## Manual playthrough

Room names of the new rooms are set in `PLAN.md` step 1. Experimental first, simplest first.

| Level | What to check |
|-------|---------------|
| `REFACTOR_TEST_178 --room path_drop --bot path` | Bot walks to the ledge and drops down to P1 |
| `REFACTOR_TEST_178 --room path_ledges --bot path` | P1 drops down one side; bot takes the side that reaches P1 |
| `REFACTOR_TEST_178 --room path_pit --bot path` | Bot never walks into the death pit; it takes the safe route |
| `REFACTOR_TEST_178 --room path_high --bot path` | P1 jumps onto the ledge out of reach: the bot waits below it |
| `REFACTOR_TEST_178 --room follow_exit --bot path` | After the room transition, the bot plans again and walks to P1 |
| `REFACTOR_TEST_178 --room path_drop --bot path --debugBot` | Graph, path and current link drawn |
| `REFACTOR_TEST_178 --room path_flyers --debugPathfinding` | The path of each flyer is drawn as lines, as before |
| `REFACTOR_TEST_178 --room path_flyers` | Control: 2 `Bat`, `FloatingCan` and `SubmarineJoe` chase Megaman as before |
| `REFACTOR_TEST_178 --room path_flyers --pathfinding sync` | Control: the same with the sync system |
| `REFACTOR_TEST_178 --room follow_steps --bot follow` | Control: the follow brain plays as before |

## Behaviors to check

- P1 death and respawn (`REFACTOR_TEST_178 --room path_pit --bot path`, P1 falls into the pit): the bot stops, and
  walks again after the respawn.
- A gate (`REFACTOR_TEST_047 --room coop_gate --bot path`, gate 13 tiles to the right): pathfinding stops during the
  gate and starts again after it.

## Intended changes

- New: `--bot path` and `--debugBot`.
- No change for players without `--bot path`, for `--bot follow` and for the 4 flyers.
