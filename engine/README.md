# engine

The "Maverick Engine": a Kotlin and LibGDX ECS engine for Mega Man-like games. Gradle project `:engine`, package
`com.maverick.game.engine`. It depends only on LibGDX and Kotlin, never on another module of this repo.

```mermaid
flowchart LR
    Lwjgl3["lwjgl3"] --> Core["core"]
    Core --> Engine["engine"]
```

## What belongs here

- Mechanisms of the genre that need no game services: the ECS (`GameEngine`, `GameSystem`, components), the custom
  physics (`world/`), the camera parts, events, pathfinding, animations, audio and input contracts, and the shared
  utilities (`common/`).
- Genre ideas are allowed, for example a player marker (`IPlayer`) or damage contracts.

## What does not belong here

- `MegaServices`, the host game and anything that reads them.
- Megaman Maverick content: entities, levels, screens, maps, and the asset enums (`TextureAsset`, `SoundAsset`,
  `MusicAsset`). They go in `core`.
- Platform code (a window, a desktop backend). It goes in `lwjgl3`.

Code moves from `core` into `engine` when it no longer needs the game services.

## Entity life cycle

`GameEngine` queues each `spawn()` and `destroy()`, and applies the queue at the start of the next `update()`. Then it
updates each `GameSystem` in order. An entity joins a system when it has every component of the system's mask.

```mermaid
stateDiagram-v2
    [*] --> UNSPAWNED
    UNSPAWNED --> SPAWN_QUEUED: spawn() (init() once, then canSpawn())
    SPAWN_QUEUED --> LIVE: update() runs onSpawn(), joins the systems
    LIVE --> DESTROY_QUEUED: destroy()
    DESTROY_QUEUED --> UNSPAWNED: update() leaves the systems, reset() of each component, onDestroy()
    DESTROY_QUEUED --> RESPAWN_QUEUED: spawn()
    RESPAWN_QUEUED --> LIVE: update() destroys, then spawns again
```

`EntityExistenceState` holds the state; its `liveNow` and `liveAfterUpdate` say whether the entity is in the engine now
and after the next update. `GameSystem.onEntityJoined` and `onEntityLeft` fire when the entity really joins or leaves.

## Entity hold

A `GameSystem` can hold some entities while it stays on: set `isEntityHeld` to a rule, and `null` to end the hold. The
host game decides which entities a rule holds; the engine only applies it. `on = false` still stops the whole system.

```mermaid
flowchart LR
    Rule["isEntityHeld"] --> Plain["most systems:<br/>process() skips held entities"]
    Rule --> Updatables["UpdatablesSystem:<br/>held entities run only visualUpdatables"]
    Rule --> World["WorldSystem:<br/>held bodies do not step,<br/>but stay colliders"]
```

- `UpdatablesComponent.visualUpdatables` run after the other updatables of the entity, also while it is held. A visual
  updatable changes only values that the draw reads, or that logic reads only at its own step. It plays no sound and
  changes no fixture; a user that needs an exception documents it.
- `WorldSystem` keeps a held body in the world container, so a free body collides with it and gets its contacts. A
  contact of two held fixtures gets no listener call during the hold, and continues after it.

The first user is the boss health-bar fill (item 203, #543).

## Tests

- `./gradlew engine:test` runs the Kotest specs in `src/test/` and the `allocationTest` suite.
- Random values come only from `common/random/` (see its `README.md`); detekt checks the rule.
