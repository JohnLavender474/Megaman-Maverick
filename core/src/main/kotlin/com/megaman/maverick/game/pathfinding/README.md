# Pathfinding

This package holds the path searches of the game. Each kind of search is a strategy behind the engine interface `IPathStrategy`. The entity chooses its strategy and puts it on its `PathfindingComponent`. The engine systems do not know how a strategy searches.

A flyer and a walker need different searches. A flyer can go to each free cell, so a grid search over the live bodies is correct for it. A walker can only stand on a floor, walk along it and fall from its ledge, so a grid search gives it paths through the air. One search with flags for each case would grow a branch for each new move. So each kind of search is a separate implementation, and the shared parts (the interval, sync or async, the timeout) stay in the engine systems.

All strategies write one result type, the engine class `PathResult`: a list of cells, each with the move to the next cell (`PathMove`: `FLY`, `WALK`, `FALL`, and `NONE` on the last cell). A consumer and the debug draw read one shape for every strategy, so they need no type parameter and no cast. A search does not return the result. It returns an `IPathWriter`, and the system calls `writeTo(result)` on the main thread. So no buffer is shared with a worker thread, and a search that the async system cancels or times out cannot write into the next result.

The work is ticket #218 (item `178`, branch `178b`).

The examples in this file are hypothetical. They show the design, not the current users. Search for `PathfindingComponent(` to find the entities that use each strategy.

## Status

- The flyer strategy is the grid search of the old system-wide factory, under a new name. Its search did not change.
- The ground graph has only WALK and FALL links. Jump, wall-jump, air-dash and ladder links come in item `178c`.
- The ground graph is built only from permanent solids and one-way floors. Moving, toggled, breakable and sinking blocks, and timed hazards, are not in the graph. Item `178k` adds them. The `TODO`s in `GroundGraphBuilder` mark the place.
- The only user of the ground strategy is the `--bot path` bot.

## The parts

```mermaid
flowchart TD
    subgraph engine["engine (pathfinding/)"]
        Component["PathfindingComponent<br/>strategy, consumer, interval, result"]
        Strategy["IPathStrategy<br/>search()"]
        Writer["IPathWriter<br/>writeTo(result)"]
        Result["PathResult<br/>PathSteps, goal cell, searchCount"]
        Systems["SimplePathfindingSystem<br/>AsyncPathfindingSystem"]
    end
    subgraph core["core (pathfinding/)"]
        PathServices["PathServices<br/>body snapshot per search"]
        Flyer["FlyerPathStrategy<br/>grid search"]
        Builder["GroundGraphBuilder"]
        Graph["GroundGraph<br/>nodes, WALK and FALL links"]
        Ground["GroundPathStrategy<br/>A* over the graph"]
        Debug["PathDebugShapes<br/>--debugPathfinding"]
    end
    Brain["PathBrain (players/bots/)<br/>steps to button presses"]

    Systems -- "on the interval" --> Component
    Component --> Strategy
    Strategy -- "search gives" --> Writer
    Writer -- "main thread" --> Result
    Component -- "holds" --> Result
    Flyer -. "implements" .-> Strategy
    Ground -. "implements" .-> Strategy
    Flyer --> PathServices
    Builder -- "at level start" --> Graph
    Ground -- "reads" --> Graph
    Component -- "consumer" --> Brain
    Brain -- "reads" --> Graph
    Debug -- "reads each frame" --> Result
```

| Type | Job |
|---|---|
| `IPathStrategy` (engine) | One kind of search. `search()` runs on the main thread and gives a `Callable`; its `call()` can run on a worker and returns an `IPathWriter`. `search()` copies the live state that the search needs; `call()` reads only those copies |
| `IPathWriter` (engine) | Writes the found path into a `PathResult`. The system calls it on the main thread |
| `IPathSearchTarget` (engine) | What a running search gives its writer to: one `apply(writer)`. `PathfindingComponent` implements it, so a search depends only on that step (decision D11 of `178b`) |
| `PathResult`, `PathStep`, `PathMove` (engine) | The one result type: reused steps (cell column, cell row, move to the next step), the goal cell, `searchCount` and `stepAnchor` (the point of a step in its cell: the center, or 0 for the lower left corner) |
| `PathfindingComponent` (engine) | Holds the strategy that the entity chose, the consumer of the result, the `doUpdate` gate, the interval timer and the `PathResult` (`result` is `null` until the first search after a reset) |
| `SimplePathfindingSystem`, `AsyncPathfindingSystem` (engine) | Start the searches on the interval, apply each writer, and give the last result to the consumer. The async system runs each search on a thread pool |
| `PathServices` | The session object of the searches. It gives each flyer search its own body snapshot, filled on the main thread when the search starts, so a worker reads a grid that nothing changes |
| `FlyerPathStrategy` | The grid search over the live bodies. Its worker keeps its own `PathfinderResult` per search, and the writer copies it as `FLY` steps |
| `TwoTileBodyPathStrategy` | The search of a flyer or swimmer with a body of 2 x 2 tiles (`SubmarineJoe`). It covers only the view that the entity gives (the camera view; `SubmarineJoe` adds his patrol area when he swims back to it), and the whole body must fit at each step, so a path keeps off the walls where there is room and never cuts a corner. Its steps are cell corners (`PathResult.stepAnchor` is 0), and its first step is the next point to go to. With no way to the goal, the path ends at the nearest reachable point. A body that starts in a block can only move out of it. It takes no body snapshot |
| `SwimCells` | Not a search: the cells of the camera view that a swimmer can be in (water, with no block, hazard or death area). The swimmer refreshes them on the main thread and asks if a straight line or its next move stays in them |
| `GroundGraphBuilder` | Builds the ground graph from the TMX layers and a move profile |
| `GroundGraph` | The standing cells and their links. Read-only after the build |
| `GroundMoveProfile` | The move values of a walker: body height, run speed, fall acceleration, max fall drift |
| `GroundPathStrategy` | A* over the ground graph, from the standing cell of the walker to the standing cell of the goal, or to the reachable node nearest to it. It writes the cells of the links as `WALK` and `FALL` steps |
| `PathDebugShapes` | The debug draw of `--debugPathfinding`: one line per step of each entity's `PathfindingComponent.result`, coloured by move. It is not a `GameSystem`, so the engine has no debug hook. It skips the `--debugBot` bot, which `PathBrainDebugShapes` draws |

### The ground graph

A node is a standing cell: a cell over a solid or a one-way floor, with free head room for the body height of the profile. A WALK link goes to the standing cell next to it. A FALL link goes from a standing cell off its ledge to the first standing cell below, in the drift that a run-off at run speed can reach.

```mermaid
flowchart LR
    A["standing cell"] -- "WALK" --> B["standing cell"]
    B -- "WALK" --> A
    B -- "FALL<br/>off the ledge, drift 0 to max" --> C["standing cell below"]
```

The builder puts no node in or over a death area (a death sensor or a death hazard), and no FALL link passes through one. So a search cannot give a path into a pit with death.

## The life of the ground graph

```mermaid
stateDiagram-v2
    [*] --> NONE
    NONE --> BUILT: MegaLevelScreen.start, after the map load
    BUILT --> NONE: MegaLevelScreen.reset()
    note right of BUILT: LevelState.groundGraph, read-only
```

`MegaLevelScreen.start` builds the graph once, after it stores the map load result in `LevelState`, and puts it in `LevelState.groundGraph`. `reset()` sets it to `null`. A ground strategy reads the graph through a supplier at each search, so it sees the graph of the current level. With no graph, the search gives an empty path. `PathBrain` reads the graph from its context, which reads `LevelState.groundGraph`.

A side exit that holds the players (`CameraRoomExits`) starts the pan only when every live player is at it, the bot too. The goal node ends half a tile short of the edge, so when the bot stands on the goal node with no link and P1 waits at a side exit (`LevelState.roomExitSideSupplier`), `PathBrain` holds the side button toward that exit until the pan starts. The push is only the last step: an exit that needs a jump or a ladder needs the exit as the goal (`178j`) and the links that reach it (`178c`).

## How it runs in a frame

```mermaid
sequenceDiagram
    participant Game as game input step
    participant Brain as PathBrain
    participant System as pathfinding system
    participant Strategy as IPathStrategy
    Note over Game,Strategy: frame F
    Game->>Brain: held(delta)
    Brain->>Brain: reads the last path, and follows its current link
    Note over System: engine.update
    System->>Brain: consumer(last result)
    System->>System: interval timer update
    alt interval done and doUpdate() is true
        System->>Strategy: search()
        alt the sync system
            Strategy-->>System: writer now
        else async
            Strategy-->>System: writer on a later frame (isDone)
        end
        System->>System: result.clear(), writer.writeTo(result), searchCount + 1
    end
    Note over Game,Strategy: frame F+1
    Game->>Brain: held(delta) with the new path
```

The system gives the last result to the consumer each frame, also when no new search ran. The consumer must accept the same result again. The result object stays the same, and each search writes it again in place, so a consumer that keeps a step past the frame copies its fields (`PathBrain` keeps its current link as two owned `PathStep`s, and compares cells, not step indexes). `searchCount` tells a consumer that a new search applied.

The game builds the bot's input before `screen.render`, so the brain reads the path of the last frame. On the async system, every search (flyer and ground) can apply on a later frame (wall clock, item `010`).

## How to change this package

**Add a strategy.** Write a class that implements `IPathStrategy`. Its `Callable` returns an `IPathWriter` that writes the path as `PathResult` steps. `search()` runs on the main thread: copy there every live value the search needs (positions, the graph, a body snapshot). `call()` can run on a worker: it reads only those copies, keeps its own buffers, and gives its data to the writer; it never writes into the `PathResult` or into a field that the main thread reads. Give the strategy to the `PathfindingComponent` of the entity that uses it. The engine systems need no change. A strategy must have a production caller when you add it.

**Add a link kind.** Add a value to `GroundLinkKind` and to `PathMove`, make the links in `GroundGraphBuilder` with a cost, write the move in `GroundPathStrategy`, and teach the consumer (`PathBrain`) to follow it. Add a colour for it in `PathDebugShapes` and `PathBrainDebugShapes`.

**Add a block class to the graph.** Add its tag to the matching set in `GroundGraphBuilder`: solid blocks, one-way blocks, death sensors or death hazards. A block that moves, toggles or breaks needs a graph that changes, which is item `178k`.

**Add a walker.** Give it its own `GroundMoveProfile`. If its profile differs from the profile of the built graph, it needs a graph of its own.

## Rules

- Node order and link order are stable: nodes sorted by cell, links in arrays. The A* breaks ties by node index. So the same map and the same positions give the same path on each machine (rule `O2-R4`).
- Each search owns its data: a flyer search its body snapshot, a ground search its `GroundSearch` with its A* arrays and links (decision D10 of `178b`). This costs new objects per search (`TODO`s in `PathServices` and `GroundPathStrategy`, an accepted gap of rule `O5-R1`). The `PathResult` reuses its step objects. The graph is made once per level start.
- Only the main thread writes a `PathResult`, through `IPathWriter.writeTo` (decision D6 of `178b`).
- The engine pathfinding types have no debug draw. The debug draw is in `core` (decision D8 of `178b`).
- No node in or over a death area, and no FALL link through one.
- The graph is read-only after the build. A search, a consumer or the debug draw must not change it.
- The move values come from a `GroundMoveProfile`, not from a class check (rule `O8-R2`). The graph builder does not know the character.
- Every strategy can run on a worker (decision D10 of `178b`, which replaces D4). A worker reads no live game state.
