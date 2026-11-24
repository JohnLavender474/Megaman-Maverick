# Plan: mega-refactor-178b-ground-pathfinding

How to do the work in `SCOPE.md` (approved 2026-11-24). No approval needed. When the plan changes, write the reason
in the process log.

Rules for every step: `docs/CODE_STYLE.md`; no game launch; Gradle only with enough free memory and only in this
worktree; each new API has a production caller in this branch (list below).

New API and its first caller:

| API | First caller |
|---|---|
| `IPathStrategy<R>` | `AbstractPathfindingSystem` (2 strategies) |
| `FlyerPathStrategy` | `Bat`, `DeathBat`, `FloatingCan`, `SubmarineJoe` |
| `PathServices` (snapshot source, ground graph) in `MegaServices` | `FlyerPathStrategy`, the bot setup |
| `GroundGraph`, `GroundLink` (WALK, FALL) | `GroundPathStrategy`, `PathBrain`, `--debugBot` |
| `GroundGraphBuilder` | `MegaLevelScreen.start` |
| `GroundPathStrategy` | the bot's `PathfindingComponent` |
| `BotBrain` | `MegamanMaverickGame` input step (`FollowBrain`, `PathBrain`) |
| `BotKind.PATH` / `--bot path` | `LaunchOptionsResolver`, `MegamanMaverickGame` |
| `--debugBot` | `MegamanMaverickGame` draw and log |

## Steps

### 1. Test map rooms

- Changes: add rooms `path_drop`, `path_ledges`, `path_pit` (a `Death` sensor in the pit), `path_high` to
  `RefactorTest178.tmx`, right of `follow_enemies` (x >= 214), with a `player` spawn in each and painted `tiles`.
  Subagent with the `level-builder` skill; no Gradle.
- Check: script that each room has a spawn and only spawn `0` is near the origin; a render of tiles and blocks.
- Done: yes

### 2. Engine strategy seam

- Changes: `IPathStrategy<R : Any> { fun search(): Callable<R> }`; `PathfindingComponent<R>(strategy, consumer,
  doUpdate, intervalTimer)`; the systems drop `IPathfinderFactory` and call `strategy.search()`; a strategy can say
  that it runs inline (D4), and the async system then calls it at once. The debug hook takes the result as `Any`
  and each strategy's result draws itself (`IPathDebugLines`). `PathfinderParams`, `IPathfinder` and
  `PathfinderResult` stay as the grid types.
- Check: `./gradlew engine:test`; the asserts of the existing pathfinding tests do not change (only their setup).
- Done: yes

### 3. Flyer strategy

- Changes: `MegaPathfinderFactory` becomes `FlyerPathStrategy(paths, params)`; the per-frame body snapshot and its
  ref count move to `PathServices` (one per session, in `MegaServices`). The 4 flyers build it; their consumers do
  not change. `MegamanMaverickGame` builds the systems with no factory. `MegaPathfinderFactoryTest` becomes
  `FlyerPathStrategyTest` with the same asserts.
- Check: `./gradlew engine:test core:test lwjgl3:jar`.
- Done: yes

### 4. Ground graph

- Changes: `GroundGraph` (nodes = standing cells sorted by cell, links WALK and FALL in arrays) and
  `GroundGraphBuilder` from `tiledMapLoadResult.layers`: solids = `Block`, `IceBlock`; one-way floors = `LadderTop`,
  `CollideDownOnlyBlock`, `body_labels=collide_down_only`; head room from the move profile (Megaman values, not a
  class check); FALL with the drift a run-off reaches; no node in or over `Death`, `InstantDeath`, `PlayerDeath`,
  `InfernoDeath`, `Spike`, `Lava*`, `PreciousSpike`. `TODO (178k)` for the left-out block classes. Built in
  `MegaLevelScreen.start` after the map load into `LevelState.groundGraph`; cleared on level end.
- Check: `GroundGraphBuilderTest` on small in-memory layers (flat, ledge, pit with death, one-way, wall, low
  ceiling); `core:test`.
- Done: yes

### 5. Ground strategy

- Changes: `GroundPathStrategy(graph, from, to)`: A* over the links (ties by node index); goal = standing cell under
  P1, else the reachable node nearest to it; result `Array<GroundLink>` reused. Runs inline (D4). A `--diagnostics`
  entry.
- Check: `GroundPathStrategyTest` (straight walk, drop, route round a pit, unreachable goal); `core:test`.
- Done: yes

### 6. Path brain and launch option

- Changes: `BotBrain` interface (`held`, `reset`) for `FollowBrain` and `PathBrain`; `BotKind.PATH`, `--bot path`
  (same rules as `--bot follow`); the bot entity gets a `PathfindingComponent` with the ground strategy at bot
  setup. `PathBrain` follows WALK (hold the side) and FALL (walk off, steer to the landing column), gives up a link
  after a time limit, stands still with no path. Resets on `PLAYER_JUST_DIED` for either slot, controller lock,
  `END_ROOM_TRANS`, warp (position jump) and respawn. `TODO (178d)` at the places that will read `WorldQuery`,
  `BotView` and line of sight (D2).
- Check: `PathBrainTest` with a fake context (walk, fall, give-up, each reset, pause); `LaunchOptionsResolverTest`
  cases for `--bot path`; `core:test`.
- Done: yes

### 7. `--debugBot`

- Changes: flag in `DesktopRunner`; draws the graph near the bot, the path by link kind and the current link; logs
  goal, path and link changes under the `PathBrain` tag.
- Check: `lwjgl3:jar lost-memories-desktop:jar`.
- Done: yes

### 8. README and full checks

- Changes: `README.md` in `core/.../pathfinding/` (strategy seam, ground graph, the life cycle at level load);
  the graph build time and node count in a test on the live maps; the `--diagnostics` numbers of the search come
  from the owner's play test (no launch here).
- Check: all automated checks of the contract.
- Done: yes

### 9. Review before the play test

- Changes: one Sonnet review agent on the diff and every manual check; fixes.
- Check: as in `docs/mega-refactor/CLAUDE.md`, "Review before the play test".
- Done: yes

### 10. One path result type, debug drawing out of the engine (D5 to D9)

- Changes: engine `PathResult`, `PathStep`, `PathMove`, `IPathWriter`; `IPathStrategy` and `PathfindingComponent`
  not generic; `PathSearch` applies a writer on the main thread; `IPathDebugLines` and `pathDebugConsumer` go;
  `PathfinderResult` back to its `master` shape. Flyer strategy and `MegaPathfinderResultConsumer` read steps;
  `GroundPathStrategy` writes steps, `GroundPath` goes; `PathBrain` and `PathBrainDebugShapes` read steps and the
  context graph; core `PathDebugShapes` for `--debugPathfinding`, which skips the `--debugBot` bot. README.
- Check: `engine:test`, `core:test`, `core:smokeTest`, `detektMain core:verifyRandomRule` (no jar during the play
  test, owner 2026-11-24); new tests for `PathResult`, the component apply and both systems; one review agent on the
  step diff.
- Done: yes

### 11. Every strategy can run on a worker; search target interface (D10, D11)

- Changes: flyer snapshot per search (no shared pool); `runsInline` goes; `GroundPathStrategy.search()` copies the
  graph and the positions, `GroundSearch` per search, the writer sets `resultGraph`; diagnostics entry goes;
  `IPathSearchTarget`; README; SCOPE objective rows.
- Check: `engine:test`, `core:test`, `core:smokeTest`, `detektMain core:verifyRandomRule`; mutation of each new test.
- Done: yes
