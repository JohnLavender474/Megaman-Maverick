# core

All game logic of Megaman Maverick. Gradle project `:core`, package `com.megaman.maverick.game`. It depends on
`:engine`. The desktop launcher `lwjgl3` depends on it.

```mermaid
flowchart LR
    Lwjgl3["lwjgl3<br/>launcher"] --> Core["core<br/>game logic"]
    Core --> Engine["engine<br/>genre ECS"]
```

## What belongs here

- The host game `MegamanMaverickGame`, `MegaServices` and the session state (`state/`, `levels/LevelState`).
- The screens (`ScreenEnum`), the level screen, the Tiled layer builders and the camera setup.
- The levels (`MaverickLevels`).
- The entities: the base classes (`entities/contracts/`), the factories, the players and all game entities.
- The contact rules and the damage tables.
- The asset enums (`TextureAsset`, `SoundAsset`, `MusicAsset`).

## What does not belong here

- Mechanisms that need no game services: they go in `engine`.
- Launch code (the window, the launch flags): it goes in `lwjgl3`.

## How the parts connect

`MegamanMaverickGame` owns the session objects. In `postCreate()` it builds `MegaServices`, one holder of them, before
the entity pools and the players. Entities and entity utilities take `MegaServices` (named `services`), never the game.
Screens, layer builders, backgrounds, `ScreenController` and the launcher keep the game.

```mermaid
sequenceDiagram
    participant G as MegamanMaverickGame.render
    participant S as current screen
    participant E as GameEngine
    participant V as EventsManager
    G->>G: drain runQueue
    G->>S: render(delta)
    S->>E: update(delta), in the level screen
    G->>V: run(): the listeners get this frame's events
```

## Rules a change must keep

- **One home per session value.** Each value lives in one typed object (`GameState`, `LevelState`, `GameSettings`,
  `GameClock`, `SessionRules`, `MegaPlayers`). Read it there at the use. The game has no general property bag and
  no forwarding functions. Prefer a typed field in the home to a string key. A string-keyed map is acceptable where it
  fits, for example `LevelState.objectData`: per-map-object data that lasts for one level (keys
  `"$TAG/$mapObjectId"`; the level screen clears it at level start and at reset; not saved). Each feature owns its
  key prefix and one typed accessor that holds the cast.
- **Players through `players`.** Code reaches a player through `services.players` (`targetPlayer`, `forEach`,
  `asPlayer`), never through a global. A player is slot-owned (`players/README.md`).
- **Entities from `MegaEntityFactory`.** It keeps one pool per class and calls the constructor `(services:
  MegaServices)`. `EntityFactories` is deprecated.
- **The camera through the services.** An entity reads `services.gameCamera` and asks for a smooth camera move with
  `services.cameraController.startSmoothFollow()` and `stopSmoothFollow()`.
- **Level exits through events.** An entity submits `END_LEVEL` or `GAME_COMPLETE`, and the level screen changes the
  screen. An entity never calls `setCurrentScreen`.

The entity conventions are in `docs/CODE_STYLE.md` ("Entities").

## Tests

- `./gradlew core:test` and `./gradlew core:smokeTest`. `src/test/AGENTS.md` gives the rules for the test setup.
- The smoke test builds every concrete entity class and runs `init()` headless with the real atlases. Its resource
  files list the classes that fail today and the tags of every class.
