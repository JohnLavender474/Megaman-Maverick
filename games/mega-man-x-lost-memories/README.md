# Mega Man X: Lost Memories

A second game in this repository. Today it is a splash screen (`MEGA MAN X`, `LOST MEMORIES`,
blinking `PRESS START`). START begins the X6 intro level (`LostMemoriesTitle.X6_INTRO`, built from the shared
`SharedLevels.x6Intro`), played as X. At its end, and on game over or a pause exit, the game goes back to the splash screen.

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
