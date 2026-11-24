# Pathfinding

This package holds the path searches of the game. Each kind of search is a strategy behind the engine interface `IPathStrategy`. The entity chooses its strategy and puts it on its `PathfindingComponent`. The engine systems do not know how a strategy searches.

A flyer and a walker need different searches. A flyer can go to each free cell, so a grid search over the live bodies is correct for it. A walker can only stand on a floor, walk along it and fall from its ledge, so a grid search gives it paths through the air. One search with flags for each case would grow a branch for each new move. So each kind of search is a separate implementation, and the shared parts (the interval, sync or async, the timeout, the debug draw) stay in the engine systems.

The research and the decisions are in `docs/mega-refactor/items/178-npc-allies/`.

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
        Component["PathfindingComponent&lt;R&gt;<br/>strategy, consumer, interval"]
        Strategy["IPathStrategy&lt;R&gt;<br/>search(), runsInline"]
        Systems["SimplePathfindingSystem<br/>AsyncPathfindingSystem"]
        Debug["IPathDebugLines"]
    end
    subgraph core["core (pathfinding/)"]
        PathServices["PathServices<br/>body snapshot per frame"]
        Flyer["FlyerPathStrategy<br/>grid search"]
        Builder["GroundGraphBuilder"]
        Graph["GroundGraph<br/>nodes, WALK and FALL links"]
        Ground["GroundPathStrategy<br/>A* over the graph"]
        Path["GroundPath<br/>list of links"]
    end
    Brain["PathBrain (players/bots/)<br/>links to button presses"]

    Systems -- "on the interval" --> Component
    Component --> Strategy
    Flyer -. "implements" .-> Strategy
    Ground -. "implements" .-> Strategy
    Flyer --> PathServices
    Builder -- "at level start" --> Graph
    Ground -- "reads" --> Graph
    Ground -- "result" --> Path
    Path -. "implements" .-> Debug
    Component -- "consumer" --> Brain
```

| Type | Job |
|---|---|
| `IPathStrategy<R>` (engine) | One kind of search. `search()` gives a `Callable` that returns the result `R`. `runsInline` says that the search must run on the main thread |
| `PathfindingComponent<R>` (engine) | Holds the strategy that the entity chose, the consumer of the result, the `doUpdate` gate and the interval timer |
| `SimplePathfindingSystem`, `AsyncPathfindingSystem` (engine) | Start the searches on the interval, and give the last result to the consumer. The async system runs a search on a thread pool, except when the strategy runs inline |
| `IPathDebugLines` (engine) | A result that draws itself for `--debugPathfinding` |
| `PathServices` | The session object of the searches. It shares one body snapshot per frame between the flyer searches |
| `FlyerPathStrategy` | The grid search over the live bodies. Its result is `PathfinderResult` |
| `GroundGraphBuilder` | Builds the ground graph from the TMX layers and a move profile |
| `GroundGraph` | The standing cells and their links. Read-only after the build |
| `GroundMoveProfile` | The move values of a walker: body height, run speed, fall acceleration, max fall drift |
| `GroundPathStrategy` | A* over the ground graph, from the standing cell of the walker to the standing cell of the goal, or to the reachable node nearest to it |
| `GroundPath` | The result: the list of links, and the goal cell |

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

`MegaLevelScreen.start` builds the graph once, after it stores the map load result in `LevelState`, and puts it in `LevelState.groundGraph`. `reset()` sets it to `null`. A ground strategy reads the graph through a supplier at each search, so it sees the graph of the current level. With no graph, the search gives an empty path.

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
        alt runsInline, or the sync system
            Strategy-->>System: result now
        else async
            Strategy-->>System: result on a later frame (isDone)
        end
    end
    Note over Game,Strategy: frame F+1
    Game->>Brain: held(delta) with the new path
```

The system gives the last result to the consumer each frame, also when no new search ran. The consumer must accept the same result again.

The game builds the bot's input before `screen.render`, so the brain reads the path of the last frame. The ground search runs inline in the async system too, so its result is ready in the frame of the search. The flyer search on the async system can apply on a later frame (wall clock, item `010`).

## How to change this package

**Add a strategy.** Write a class that implements `IPathStrategy<R>`, with a result type `R` that implements `IPathDebugLines`. Set `runsInline` to `true` when the search reads state that only the main thread may read. Give the strategy to the `PathfindingComponent` of the entity that uses it. The engine systems need no change. A strategy must have a production caller when you add it.

**Add a link kind.** Add a value to `GroundLinkKind`, make the links in `GroundGraphBuilder` with a cost, and teach the consumer (`PathBrain`) to follow it. Add a colour for it in `GroundPath`.

**Add a block class to the graph.** Add its tag to the solid or the one-way set in `GroundGraphBuilder`. A block that moves, toggles or breaks needs a graph that changes, which is item `178k`.

**Add a walker.** Give it its own `GroundMoveProfile`. If its profile differs from the profile of the built graph, it needs a graph of its own.

## Rules

- Node order and link order are stable: nodes sorted by cell, links in arrays. The A* breaks ties by node index. So the same map and the same positions give the same path on each machine (rule `O2-R4`).
- A search makes no new objects. A strategy keeps its arrays and its result, and makes them again only when the graph changes (rule `O5-R1`). The graph is made once per level start.
- No node in or over a death area, and no FALL link through one.
- The graph is read-only after the build. A search, a consumer or the debug draw must not change it.
- The move values come from a `GroundMoveProfile`, not from a class check (rule `O8-R2`). The graph builder does not know the character.
- The ground search runs inline (`runsInline = true`), also with `--pathfinding async` (decision D4 of `178b`). So its result does not depend on the speed of a thread.
