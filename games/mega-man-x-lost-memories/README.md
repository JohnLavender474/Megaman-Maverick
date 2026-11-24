# Mega Man X: Lost Memories

A second game in this repository, played as X. It has 3 levels, a title menu and a level picker.

```mermaid
flowchart LR
    Splash["splash<br/>LOST_MEMORIES_SPLASH"] -- START --> Menu["title menu<br/>LOST_MEMORIES_TITLE_MENU"]
    Menu -- BACK --> Splash
    Menu -- START --> Picker["level picker<br/>LOST_MEMORIES_LEVEL_PICKER"]
    Menu -- "KEYBOARD / CONTROLLER SETTINGS" --> Settings["core settings screens"]
    Settings -- BACK --> Menu
    Menu -- EXIT --> Quit["app exits"]
    Picker -- BACK --> Menu
    Picker -- "select a level" --> Level["level screen"]
    Level -- "level end, game complete, game over, pause exit" --> Picker
```

- `LostMemoriesLevels` holds the levels in picker order: `X6_INTRO` (built from the shared `SharedLevels.x6Intro`),
  `LM_MOCK_1` ("Ruined Highway") and `LM_MOCK_2` ("Factory"). The 2 mock levels are temporary content with reused
  art (item `185`). All levels have the type `STAGE`; no level is an extra, test or Mario level.
- The level screen records a completed level in memory. Each time the level picker shows, it loads the save, adds the
  levels completed in memory, and writes the save (`Mega Man X Lost Memories - Save File`). The picker marks a
  completed level with `CLEAR`. Only the completed levels go from a level into the save: other progress made in a level
  (for example the tanks of the `X6_INTRO` level override) is not kept.
- A level with a `levelOverride` gets it when the picker starts the level.

It reuses the Maverick host game and the shared engine. An `IGameTitle` (`LostMemoriesTitle`)
gives the parts that differ: the save file names, the levels, the screens, the start screen and the screen
exits.
See `core/src/main/kotlin/com/megaman/maverick/game/titles/README.md`.

## Modules

| Gradle project | Folder | Purpose |
|---|---|---|
| `lost-memories-core` | `core/` | The title and its screens. Depends on `:engine` and `:core`. |
| `lost-memories-desktop` | `desktop/` | The desktop launcher `LostMemoriesLauncher`. Depends on `:desktop-common`. |

## Run

- `./run-mega-man-x-lost-memories-debug.sh` or `./run-mega-man-x-lost-memories-alpha.sh` (from the repo root)
- `./gradlew lost-memories-desktop:jar` writes `Mega-Man-X-Lost-Memories-<lostMemoriesVersion>.jar`.
- `./build-mega-man-x-lost-memories-linux.sh` (or `-mac.sh`, `-windows.sh`) writes a platform bundle and its zip to
  `game-builds/mega-man-x-lost-memories/`.

The game runs from the root `assets/` folder for now. It has no assets of its own.
