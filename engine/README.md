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

## Tests

- `./gradlew engine:test` runs the Kotest specs in `src/test/` and the `allocationTest` suite.
- Random values come only from `common/random/` (see its `README.md`); detekt checks the rule.
