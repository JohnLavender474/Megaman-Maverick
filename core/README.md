# core

The shared game layer of all games in this repo. Gradle project `:core`, package `com.megaman.maverick.game`. It
depends on `:engine`. `desktop-common` and each game core module (`games/<game>/core`) depend on it.

```mermaid
flowchart TD
    Host["MegamanMaverickGame<br/>host game"] -- "reads" --> Title["IGameTitle<br/>given by the launcher"]
    Host -- "builds" --> Services["MegaServices"]
    Host -- "registers" --> CoreScreens["core screens<br/>CoreScreenKeys"]
    Host -- "registers" --> TitleScreens["title screens<br/>screenFactories"]
    Services --> Entities["entities<br/>core and title packages"]
    Title -- "implemented in" --> GameModule["games/&lt;game&gt;/core"]
```

## What belongs here

- The host game `MegamanMaverickGame`, `MegaServices` and the session state (`state/`, `levels/LevelState`).
- The game title seams: `IGameTitle`, `ITitleEntityRules`, `ILevelRegistry` (`titles/README.md` says when the host
  reads each member).
- The level screen, the Tiled layer builders, the camera setup, and the core screens (`CoreScreenKeys`).
- The base classes of entities (`entities/contracts/`), the factories, the contact rules and the damage tables.
- The entities, players and levels that 2 or more games use (`MegaPlayer`, `MegamanX` and `MegamanXCharacter`,
  blocks, gates, the X6 content, `SharedLevels`).
- The shared asset enums (`TextureAsset`, `SoundAsset`, `MusicAsset`: only the entries that shared code names), the
  asset interfaces, `TitleAssets` and `GameAssets`; each title adds its own assets (`IGameTitle.assets`, see
  `assets/README.md`).
- The test harness that the game modules reuse: `testServices()`, `EntityClassScan` and `entityConstructorsSpec`
  (`src/test/`), and `entityInitSmokeSpec` (`src/smokeTest/`).

## What does not belong here

- New content that only one game uses: it goes in `games/<game>/core`.
- Launch code: `desktop-common` holds it.
- Mechanisms that need no game services: they go in `engine`.

Some Maverick-only content is still here, because shared code refers to it. `games/README.md`, "Status", lists
the groups. `games/README.md` also gives the layer rules and the steps to add a game.

## Tests

- `./gradlew core:test` and `./gradlew core:smokeTest`. `src/test/CLAUDE.md` gives the rules for the test setup.
