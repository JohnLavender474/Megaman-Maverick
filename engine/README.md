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

## Tests

- `./gradlew engine:test` runs the Kotest specs in `src/test/` and the `allocationTest` suite.
- Random values come only from `common/random/` (see its `README.md`); detekt checks the rule.
