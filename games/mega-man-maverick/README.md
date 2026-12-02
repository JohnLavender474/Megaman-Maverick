# Mega Man Maverick

The first game of this repository. It runs on the shared `engine` module. `MaverickTitle` (an
`IGameTitle`) gives the parts that are Maverick's own: the save and settings file names, the levels, the screens,
the screen exits, the preset backgrounds, the boss fight music and the damage entries.

## Modules

| Gradle project | Folder | Purpose |
|---|---|---|
| `maverick-core` | `core/` | `MaverickTitle`, the Maverick screens (`screens/menus/`, `screens/other/`), the Maverick-only entities and their factories, and the Maverick tests (`test` and `smokeTest` suites). Depends on `:engine`. |
| `maverick-desktop` | `desktop/` | The desktop launcher `DesktopLauncher` and the app icons. Depends on `:desktop-common` and `:maverick-core`. Was the `lwjgl3` module. |

`maverick-core` uses the package root `com.megaman.maverick.game.*`; the shared code in `engine` uses
`com.maverick.game.engine.*`. The TMX object names of the Maverick maps resolve through 2 entity package roots
(`MaverickTitle.entityPackageRoots`): `MaverickTitle.ENTITY_PACKAGE_ROOT` first, then the shared root
`EntityClassResolver.ENGINE_PACKAGE_ROOT`.

## Maverick content that is still in `engine`

Some Maverick-only code stays in `engine`, because shared code refers to it. Examples are the content that the shared
maps reach. The Maverick items are `ItemDef`s in `entities/items/MaverickItems.kt` (item `194e`). `Megaman`, `Protoman`, their weapons,
`MaverickCharacter`, `MaverickLevels` and `ScreenEnum` are in this module (item `194b`). The list of groups,
with the shared code that keeps each group in `engine` and a recommendation for each group, is in
`games/README.md`, "Status". A group moves to this module when its last edge from shared code is gone.

## Run, build, test

- `./run-mega-man-maverick-alpha.sh`, `./run-mega-man-maverick-debug.sh`, `./run-mega-man-maverick-test.sh` and
  `./run-mega-man-maverick-test-coop.sh` (from the repo root)
- `./gradlew maverick-core:test maverick-core:smokeTest`
- `./gradlew maverick-desktop:jar` writes `desktop/build/libs/Megaman-Maverick-<projectVersion>.jar`.
- `./build-mega-man-maverick-linux.sh` (or `-mac.sh`, `-windows.sh`) writes a platform bundle and its zip to
  `game-builds/mega-man-maverick/`.

The game runs from the root `assets/` folder. The multi-game setup is in `games/README.md`.
