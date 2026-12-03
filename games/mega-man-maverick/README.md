# Mega Man Maverick

The first game of this repository. It runs on the shared `engine` module. `MaverickTitle` (an `IGameTitle`) gives the
parts that are Maverick's own: the save and settings file names, the levels, the screens, the screen exits, the player
characters, the items, the assets, the preset backgrounds, the boss fight music and the entity rules.

## Modules

| Gradle project | Folder | Purpose |
|---|---|---|
| `maverick-core` | `core/` | `MaverickTitle`, `MaverickLevels`, `ScreenEnum` and the Maverick screens (`screens/menus/`, `screens/other/`), the player characters (`MaverickCharacter`: `Megaman`, `Protoman`) and their weapons, the items (`entities/items/MaverickItems.kt`), the Maverick-only entities and their factories, and the Maverick tests (`test` and `smokeTest` suites). Depends on `:engine`. |
| `maverick-desktop` | `desktop/` | The desktop launcher `DesktopLauncher` and the app icons. Depends on `:desktop-common` and `:maverick-core`. |

`maverick-core` uses the package root `com.megaman.maverick.game.*`. The shared code in `engine` uses
`com.maverick.game.engine.*`. The TMX object names of the Maverick maps resolve through 2 entity package roots
(`MaverickTitle.entityPackageRoots`): `MaverickTitle.ENTITY_PACKAGE_ROOT` first, then the shared root
`EntityClassResolver.ENGINE_PACKAGE_ROOT`.

Some Maverick-only content stays in `engine`, because shared code refers to it (for example the content that the
shared maps name). It moves to this module when the last reference from shared code is gone. `games/README.md` gives
the rule.

## Run, build, test

- `./run-mega-man-maverick-alpha.sh`, `./run-mega-man-maverick-debug.sh`, `./run-mega-man-maverick-test.sh` and
  `./run-mega-man-maverick-test-coop.sh` (from the repo root)
- `./gradlew maverick-core:test maverick-core:smokeTest`
- `./gradlew maverick-desktop:jar` writes `desktop/build/libs/Megaman-Maverick-<projectVersion>.jar`.
- `./build-mega-man-maverick-linux.sh` (or `-mac.sh`, `-windows.sh`) writes a platform bundle and its zip to
  `game-builds/mega-man-maverick/`.

The game runs from the root `assets/` folder. `games/README.md` explains the multi-game setup.
