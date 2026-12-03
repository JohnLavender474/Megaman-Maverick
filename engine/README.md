# engine

The "Maverick Engine" and the shared code of all games in this repo: a Kotlin and LibGDX engine for Mega Man-like
games, the host game and the genre parts that 2 or more games use. Gradle project `:engine`, package
`com.maverick.game.engine`. It depends only on LibGDX and Kotlin, never on another module of this repo.
`desktop-common` and each game core module (`games/<game>/core`) depend on it.

```mermaid
flowchart TD
    Games["games/&lt;game&gt;/core"] --> Engine["engine"]
    DC["desktop-common"] --> Engine
    subgraph Engine["engine"]
        Genre["genre layer<br/>host game, MegaServices, title seams,<br/>level screen, base classes, shared entities"]
        Low["low level<br/>ECS, world, camera parts, events,<br/>pathfinding, animations, audio, input, common"]
        Genre --> Low
    end
```

One module holds both layers below, and no compile check keeps them apart: docs and code review keep the layer rules.

## Layers in `engine`

| Layer | Holds | Can read |
|---|---|---|
| Low level | The ECS (`GameEngine`, `GameSystem`, components), the custom physics (`world/`: `Body`, `Fixture`, `WorldSystem`), the camera parts (`camera/`), events (`EventsManager`), pathfinding, animations, the audio and input contracts, and the utilities (`common/`) | LibGDX, Kotlin and other low-level code |
| Genre layer | The host game `MegamanMaverickGame`, `MegaServices` and the session state (`state/`, `levels/LevelState`); the title seams (`IGameTitle`, `ITitleEntityRules`, `ILevelRegistry`); the level screen, the Tiled layer builders, the camera setup and the core screens (`CoreScreenKeys`); the base classes of entities (`entities/contracts/`), the conceptual entities (game mechanics such as `Water`, gates and blocks), the factories, the contact rules and the damage tables; the asset interfaces and containers (`IAsset`, `GameAssets`) | Everything in `engine` |

Both layers use the same package root, and some packages hold code of both (for example `entities/`, `world/`,
`players/`). The types that a class reads tell its layer, not its folder.

Rules:

- Low-level code never reads `MegaServices`, `MegamanMaverickGame`, the title (`IGameTitle`, `ILevelRegistry`,
  `ITitleEntityRules`) or the session state (`GameState`, `LevelState`, `MegaPlayers`, `SessionRules`). It takes what
  it needs as a parameter or through a small interface of its own, for example `ICameraView`.
- Low-level code names no asset enum (`TextureAsset`, `SoundAsset`, `MusicAsset`) and no entity class.
- A genre idea is allowed in low-level code when it needs no game service, for example a player marker (`IPlayer`)
  or damage contracts.
- The genre layer can use the low level. It holds no content of one game: that goes in `games/<game>/core`.
- Random values come only from `common/random/` (see its `README.md`); detekt checks the rule.

## What does not belong here

- Concrete entities: a named enemy, boss, hazard, decoration or player character. It goes in
  `games/<game>/core`; when two games use it, each game has its own copy. Only abstract entities and conceptual
  entities (game mechanics) stay here.
- Assets: no asset enum and no asset name. Each game defines its own full asset set and passes art and sounds to
  an engine part as a parameter, a def or a spawn prop.
- Other content of a game (levels, screens, music choices): it goes in `games/<game>/core`.
- Launch code and platform code (a window, a desktop backend): `desktop-common` holds it.

`games/README.md` gives the rules for the games and the steps to add a game.

## Tests

- `./gradlew engine:test` runs the Kotest specs in `src/test/` and the `allocationTest` suite.
- `./gradlew engine:smokeTest` runs `entityInitSmokeSpec` over the shared entities (`src/smokeTest/`).
- `./gradlew engine:verifyRandomRule` checks the detekt random-call rules against `src/detektFixture/`.
- `src/test/AGENTS.md` gives the rules for the test setup.
- The game modules reuse the test harness: `testServices()`, `EntityClassScan` and `entityConstructorsSpec`
  (`src/test/`), and `entityInitSmokeSpec` (`src/smokeTest/`).
