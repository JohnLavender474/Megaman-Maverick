# Notes: mega-refactor-178b-ground-pathfinding

## Decisions

- 2026-11-24, owner (brief): D1 strategy on the component; D2 perception to `178d`, with `TODO`s in the code;
  D3 new `--bot path`; D4 ground search on the main thread always.
- 2026-11-24, owner accepted the recommendation (review of the strategy seam; research in
  `temp/178b-path-contract/findings.md`):
  - D5: one result type for every strategy, no type parameter: the engine class `PathResult` (a reused list of
    `PathStep`s: cell column, cell row, `PathMove` to the next step; `NONE` on the last step), with `searchCount`,
    `complete` and the goal cell. `IPathStrategy` and `PathfindingComponent` are not generic. `PathStep` has `var`s
    and a `set` (no object per step per search).
  - D6: a search returns an `IPathWriter`; the system calls `writeTo(result)` on the main thread. No buffer is shared
    with a worker, so a search that the async system cancels or times out cannot write into the next result. The
    flyer worker keeps its own `PathfinderResult` per search (as on `master`). `runsInline` stays (D4).
  - D7: the async system stays the default (it came in for the FloatingCan slowdown, `55930c2a6`).
  - D8: debug drawing has no hook in the engine: `IPathDebugLines` and `pathDebugConsumer` go. A core drawer reads
    `PathfindingComponent.result` of each entity once per frame with `--debugPathfinding`, and skips the `--debugBot`
    bot (`PathBrainDebugShapes` draws it). It is not a `GameSystem`, because `GameSystem.process` is `internal` to
    the engine; it runs where `PathBrainDebugShapes` runs.
  - D9: `PathBrain` reads cells from `PathResult` and the graph from its context (`levelState.groundGraph`);
    `GroundPath` goes.

## Overlap with other branches

- 2026-11-24: `fix/auto-perf-freeze` changes `MegamanMaverickGame.kt` (auto performance only). No other active
  branch touches pathfinding, bots or `RefactorTest178.tmx`.
