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

## Tests

- `./gradlew core:test` and `./gradlew core:smokeTest`. `src/test/CLAUDE.md` gives the rules for the test setup.
