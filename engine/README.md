# engine

The "Maverick Engine": a Kotlin and LibGDX engine for Mega Man-like games. Gradle project `:engine`, package
`com.maverick.game.engine`. It depends only on LibGDX and Kotlin, never on another module of this repo.

```mermaid
flowchart LR
    Games["games/&lt;game&gt;/core"] --> Core["core"]
    Games --> Engine["engine"]
    Core --> Engine
```

## What belongs here

- Mechanisms of the genre that need no game services: the ECS (`GameEngine`, `GameSystem`, components), the custom
  physics (`world/`), the camera parts, events, pathfinding, animations, audio and input contracts, and the shared
  utilities (`common/`).
- Genre ideas are allowed, for example a player marker (`IPlayer`) or damage contracts.

## What does not belong here

- `MegaServices`, the host game and anything that reads them.
- Game content: entities, levels, screens, maps, and the asset enums (`TextureAsset`, `SoundAsset`, `MusicAsset`).
- Platform code (a window, a desktop backend): `desktop-common` holds it.

Code moves from `core` into `engine` piece by piece, when it no longer needs the game services. `games/README.md`
gives the full layer rules and the reasons for the split.

## Tests

- `./gradlew engine:test` runs the Kotest specs in `src/test/` and the `allocationTest` suite.
- Random values come only from `common/random/` (see its `README.md`); detekt checks the rule.
