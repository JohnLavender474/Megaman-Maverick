# Mega Man Maverick

The first game of this repository. It runs on the shared `engine` and `core` modules. `MaverickTitle` (an
`IGameTitle`) gives the parts that are Maverick's own: the save and settings file names, the levels, the screens,
the screen exits, the preset backgrounds, the boss fight music and the damage entries.

## Modules

| Gradle project | Folder | Purpose |
|---|---|---|
| `maverick-core` | `core/` | `MaverickTitle`, the Maverick screens (`screens/menus/`, `screens/other/`), the Maverick-only entities and their factories, and the Maverick tests (`test` and `smokeTest` suites). Depends on `:engine` and `:core`. |
| `maverick-desktop` | `desktop/` | The desktop launcher `DesktopLauncher` and the app icons. Depends on `:desktop-common` and `:maverick-core`. Was the `lwjgl3` module. |

`maverick-core` uses the same packages as `core` (`com.megaman.maverick.game.*`). A class that moves between the two
modules keeps its package. So the TMX object names of the Maverick maps resolve through the one entity package root
`EntityClassResolver.CORE_PACKAGE_ROOT`, in either module.

## Maverick content that is still in `core`

Some Maverick-only code stays in `core`, because shared code refers to it. Examples are `MaverickLevels` (entities
compare the current level with a Maverick level), `ScreenEnum`, and the content that `Megaman`, its weapons and the
shared maps reach. The real list,
with the shared code that keeps each group in `core` and a recommendation for each group, is in
`docs/mega-refactor/items/185-second-title/branches/mega-refactor-185c-games-layout/docs/NOTES.md`, "Maverick content
left in core". A group moves to this module when its last edge from shared code is gone.

## Run, build, test

- `./run-mega-man-maverick-alpha.sh`, `./run-mega-man-maverick-debug.sh`, `./run-mega-man-maverick-test.sh` and
  `./run-mega-man-maverick-test-coop.sh` (from the repo root)
- `./gradlew maverick-core:test maverick-core:smokeTest`
- `./gradlew maverick-desktop:jar` writes `desktop/build/libs/Megaman-Maverick-<projectVersion>.jar`.
- `./build-mega-man-maverick-linux.sh` (or `-mac.sh`, `-windows.sh`) writes a platform bundle and its zip to
  `game-builds/mega-man-maverick/`.

The game runs from the root `assets/` folder. The multi-game setup is in `games/README.md`.
