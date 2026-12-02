# Games

This repo builds more than one game on the same engine and the same shared code. Each game is a folder in `games/`
with a `core` module (its content) and a `desktop` module (its launcher).

The research and the decisions are in ticket #225 (item `185`).

## Layers

```mermaid
flowchart TD
    subgraph games["games/"]
        MC["maverick-core<br/>games/mega-man-maverick/core"]
        MD["maverick-desktop<br/>games/mega-man-maverick/desktop"]
        LC["lost-memories-core<br/>games/mega-man-x-lost-memories/core"]
        LD["lost-memories-desktop<br/>games/mega-man-x-lost-memories/desktop"]
    end
    DC["desktop-common<br/>DesktopRunner, launch flags"]
    Engine["engine<br/>Maverick Engine and shared code:<br/>ECS, world, camera, host game, IGameTitle"]
    MD --> MC
    MD --> DC
    LD --> LC
    LD --> DC
    MC --> Engine
    LC --> Engine
    DC --> Engine
```

`settings.gradle` holds the real list of Gradle projects and the folder of each one.

| Layer | Holds | Must not hold |
|---|---|---|
| `engine` | Low level: genre mechanisms with no game services (ECS, physics, camera parts, events, pathfinding). Genre layer: the host game `MegamanMaverickGame`, `MegaServices`, the level screen, the core screens, the base classes, the shared entities (blocks, gates, ladders, the X6 content, `MegaPlayer`, `MegamanX`), `IGameTitle` | Content that only one game uses (new code; see "Status") |
| `games/<game>/core` | The `IGameTitle` object, the levels, the screens, the entities and the tests of one game | Code that another game needs |
| `games/<game>/desktop` | The launcher `main`, which calls `desktop-common` | Game logic |

Rules:

- Content of one game goes in its module.
- Code that 2 games use goes in `engine`. In `engine`, a genre mechanism with no game services is low level: it
  never reads `MegaServices`, the title or the session state (`engine/README.md`, "Layers in `engine`").
- Promote by need, not in advance. Code moves down a layer when a second user needs it (the second game is user
  number 2). A shared abstraction waits for the third user (the rule of three). A new title hook has a real caller
  in a title.
- A game module never depends on another game module.

Where new code goes:

```mermaid
flowchart TD
    Start["new code"] --> Q1{"Do 2 or more games use it?"}
    Q1 -- no --> Game["games/&lt;game&gt;/core"]
    Q1 -- yes --> Q2{"Does it need MegaServices,<br/>the title or the asset enums?"}
    Q2 -- no --> Low["engine, low level"]
    Q2 -- yes --> Genre["engine, genre layer"]
```

Launch code (window, JVM flags, launch options) goes in `desktop-common`. A game's `desktop` module holds only its
`main`.

Item `194` (#449) merged `core` into `engine` (owner decision of 2026-12-02, which replaces the decision of
2026-11-24 to keep the 2 modules). No module split guards the low level any more: docs and code review keep the
layer rules of `engine/README.md`.

## Status

- Shared code is in `com.maverick.game.engine.*`, Maverick code in `com.megaman.maverick.game.*`, Lost Memories code
  in `com.megaman.lostmemories.*`. The package root of an import shows the layer. A class that moves between
  `engine` and a game module changes its package; the TMX names still resolve when the title lists both roots in
  `entityPackageRoots`.
- Some Maverick-only content is still in `engine`, because shared code refers to it. A group moves to `maverick-core`
  when its last edge from shared code is gone. The groups (state of branches `194a`, `194b`, `194c` and `194e`, 2026-12-02):

  | Edge: the shared code that keeps it | Examples | Recommendation |
  |---|---|---|
  | TMX object names in the shared maps, and what these classes reach (`AbstractBlock`, `Bullet`, `ChargedShot`, the `D1000` parts) | `Block`, `Gate`, `D1000Core` | Keep: genre parts of two titles |
  | Lost Memories mock entities and screens | `GutsTank` | Keep: shared by design |
  | Contact rules, collisions, the host, the level screen, `AbstractBoss` | `PushableBlock`, `Cart`, `CameraEdgeBlock`, `Explosion` | Keep: genre parts |

  Item `194c` (#452) cut the damage tables, the enemy drops, `DeathRule`, `FightPlans` and the class checks in shared
  hubs: the title adds its entries (`ITitleEntityRules`) or the Maverick class has a marker interface. The
  Maverick-only entities that no shared code named any more moved to `maverick-core`.

  Item `194b` (#453) added the roster hook (`IGameTitle.playerCharacters`, `coopCharacter`) and moved `Megaman`,
  `Protoman`, their weapons and loadouts, `MaverickLevels`, `ScreenEnum` and the Maverick entities that only they
  held to `maverick-core`. `Water`, `MuzzleFlash` and `WhiteBurst` stay as genre parts.

  Item `194e` (#462) replaced the 7 item classes with one `Item` class in `engine` and an `ItemDef` per item that each
  game supplies (`MaverickItems`, `LostMemoriesItems`); see `engine/.../entities/items/README.md`. Then the Maverick
  entities that only the items held moved to `maverick-core` (`PushableBlock`, `Axe`, the Precious Gem and moon sets,
  `FeetRiseSinkBlock` and the sand floors, and others).

  Old branch notes, for history:
  [NOTES.md of `185c`](https://github.com/JohnLavender474/Megaman-Maverick/blob/f7a57753b/docs/mega-refactor/items/185-second-title/branches/mega-refactor-185c-games-layout/docs/NOTES.md).
- The host class is still `MegamanMaverickGame` for every game (item `001b`).

## What a title supplies

A game supplies one object that implements `IGameTitle` (`engine/.../titles/IGameTitle.kt`). The interface file is the
real list of members; `engine/.../titles/README.md` says when the host reads each one.

| Group | Member | What it gives |
|---|---|---|
| Files | `saveFileName` | The prefs file of the save, when the launch gives no `--saveFile` |
| Files | `playerSettingsFileName` | The prefix of the settings file of each player slot |
| Levels (`ILevelRegistry`) | `levels` | The `LevelDefinition`s by name, in order (asset queue, save order) |
| Levels (`ILevelRegistry`) | `isExtraLevel`, `isTestLevel`, `usesMarioRules`, `canAlwaysExit` | The title's reading of the `type` string of a level |
| Screens | `screenFactories` | The title's screens by key, built after the core screens |
| Screens | `launchScreensThatNeedALevel` | The `--screen` keys that need `--level` |
| Screens | `openDefaultStart` | The first screen when the launch gives no `--level` and no `--screen` |
| Screen exits | `screenOnGameComplete` | The screen after `GAME_COMPLETE` |
| Screen exits | `screenAfterGameOver` | The screen after the game over screen |
| Screen exits | `screenOnLevelExit` | The screen after the pause menu exit |
| Screen exits | `screenOnSettingsBack` | The screen after BACK in the keyboard and controller settings |
| Levels | `presetBackgrounds` | The background builders by object name (a background object with another name builds a plain `Background` or `AnimatedBackground` from its props) |
| Players | `playerCharacters` | The characters of the game (`IPlayerCharacter`: name, loadout, factory); the first one sits in slot 0 before the first level start |
| Players | `coopCharacter` | The character of slot 1 with `--players 2` or `--bot`; `null` for a game with 1 player only (the launch check refuses more players) |
| Entities | `entityPackageRoots` | The package roots, in order, where a map object name resolves (`EntityClassResolver`) |
| Entities | `itemDefs` | The `ItemDef`s of the game: an `items` layer object name is the `name` of one of them |
| Assets | `assets` | The game's asset enums (`TitleAssets`: textures, sounds, music), loaded at start next to the shared enums |
| Entities | `registerEntityFactories` | The entries of the deprecated `EntityFactories` (`Unit` for a new game) |
| Entities (`ITitleEntityRules`) | `addPlayerDamage` | The damage that the title's entities do to a player |
| Entities (`ITitleEntityRules`) | `addBossDamage` | The damage that the title's damagers do to a boss (the boss damage table of `AbstractBoss`) |
| Entities (`ITitleEntityRules`) | `addEnemyDamage` | The damage that the title's damagers do to one shared enemy with its own damage table (for example `Junkroid`) |
| Fights | `stageBossFightMusic` | The fight music of each stage boss tag (`null`: keep the level music) |
| Fights | `finalBossFightMusic` | The music of each final boss tag |

The launcher gives the title to `DesktopRunner` in a `DesktopGame` (`desktop-common/.../DesktopRunner.kt`), with the
window title, the window icon and an optional `testRunLevel` for `--runType test`.

## Run, build, test

| Game | Gradle projects | Run scripts | Jar task | Bundle scripts |
|---|---|---|---|---|
| Mega Man Maverick | `maverick-core`, `maverick-desktop` | `run-mega-man-maverick-{alpha,debug,test,test-coop}.sh` | `maverick-desktop:jar` | `build-mega-man-maverick-{linux,mac,windows}.sh` |
| Mega Man X: Lost Memories | `lost-memories-core`, `lost-memories-desktop` | `run-mega-man-x-lost-memories-{alpha,debug}.sh` | `lost-memories-desktop:jar` | `build-mega-man-x-lost-memories-{linux,mac,windows}.sh` |

Commands (from the repo root):

- `./run-mega-man-maverick-debug.sh`
- `./run-mega-man-x-lost-memories-debug.sh`
- `./gradlew maverick-desktop:jar`
- `./gradlew lost-memories-desktop:jar`
- `./gradlew engine:test engine:smokeTest`
- `./gradlew maverick-core:test maverick-core:smokeTest`
- `./gradlew lost-memories-core:test lost-memories-core:smokeTest`

Each run script calls `./gradlew <game>-desktop:run` with its own flags. Extra arguments go through to the game.
The game runs with the root `assets/` as its working folder.

Each bundle script calls `./build-game.sh <game> <linux64|windows64|mac>`. It builds the jar, bundles it with packr
and a JRE, and writes `game-builds/<game>/<name>-<version>-<platform>/` and its `.zip`.

Each game core module has its own `test` and `smokeTest` suites. They reuse the harness of `engine`:
`EntityClassScan`, `entityConstructorsSpec` (`engine/src/test/`) and `entityInitSmokeSpec` (`engine/src/smokeTest/`).
Each `smokeTest` suite reads its own `src/smokeTest/resources/entity-tags.txt` and `known-entity-failures.txt`.
A line in these files names a class relative to the package root of the scan (for example `bosses.MockBossA`).

CI (`.github/workflows/ci.yml`) runs the tests, the smoke tests and the jar task of every module in one Gradle job.

## Assets

- All games use the one root `assets/` folder. A game has no asset folder of its own yet.
- The shared enums `TextureAsset`, `SoundAsset` and `MusicAsset` (`engine`) hold only the entries that shared code
  names. Each game has its own enums with a prefix (`MaverickTextureAsset`, `LostMemoriesMusicAsset`, ...) and lists
  them in `IGameTitle.assets`. The host loads the shared entries plus the running title's entries at start
  (`GameAssets`, `MegamanMaverickGame.queueAssets()`); a game does not load the other game's entries.
- A new atlas, sound or music goes in the enum of the game that uses it. It goes in a shared enum only when shared
  code names it. When both games use it and shared code does not, each game's enum gets its own entry for the file.
- `LevelDefinition.music` and fight music are an `IMusicAsset`. A name in a string (TMX `music`, `sound`, `atlas`,
  `mugshotAtlas`) must name an entry of the shared list or the title's list; `TmxEntityNamesSpec` checks it.
- Some atlases mix the content of more than one game (for example `Enemies1` and `Projectiles1`). Each bundle holds
  the whole root `assets/`. A real asset split, and whether a game can ship the mixed atlases until a re-pack, is
  open in ticket #225 (item `185`). Branch `185d` (#435) does the split.

## Add a new game

The example game has the slug `mega-man-example` and the package `com.megaman.example`. Lost Memories is the model
for each file: copy its file and change the names.

1. **Folders.** Make `games/mega-man-example/core/` and `games/mega-man-example/desktop/`, each with
   `src/main/kotlin/com/megaman/example/`.
2. **`settings.gradle`.** Add the 2 projects to the `include` line, and give their folders:

   ```groovy
   include ..., 'example-core', 'example-desktop'

   project(':example-core').projectDir = file('games/mega-man-example/core')
   project(':example-desktop').projectDir = file('games/mega-man-example/desktop')
   ```

3. **`core/build.gradle`.** Copy `games/mega-man-x-lost-memories/core/build.gradle`. It gives `api` dependencies on
   `:engine`, the test dependencies on the test classes of `engine`, and the `smokeTest` suite (headless,
   working folder `assets/`, part of `check`).
4. **`desktop/build.gradle`.** Copy `games/mega-man-x-lost-memories/desktop/build.gradle`. Change `ext.appName`,
   `mainClassName`, the project in `implementation project(':lost-memories-core')`, and the version key in
   `archiveFileName`. Add the version key (for example `exampleVersion=0.1.0`) to `gradle.properties`.
5. **Title.** Add an `object ExampleTitle : IGameTitle` in `example-core`. Give each member of the table in "What a
   title supplies". `LostMemoriesTitle.kt` is a small complete example.
6. **Save and settings files.** Give `saveFileName` and `playerSettingsFileName` names that no other game uses, so
   that two games never share a save or a key binding file.
7. **Launcher.** Add an object with a `main` that calls
   `DesktopRunner.run(args, DesktopGame(windowTitle, windowIconPath, ExampleTitle))` (model:
   `LostMemoriesLauncher.kt`). Give `testRunLevel` only when the game has a test level.
8. **Entities.** Put the entity classes in `com.megaman.example.entities.<packageSuffix>`, where `<packageSuffix>`
   is the one of the layer's `EntityType` (`blocks`, `enemies`, `bosses`, `hazards`, `special`, and the others in
   `EntityType.kt`). Set `entityPackageRoots` to the game root first and then `EntityClassResolver.ENGINE_PACKAGE_ROOT`,
   so that the maps can also name the shared classes. The first root that has the class wins. Use
   `MegaEntityFactory`; leave `registerEntityFactories` empty. List the game's items as `ItemDef`s in `itemDefs`
   (model: `LostMemoriesItems`); the `items` layer of a map names a def, not a class.
9. **Levels.** Make each level a `LevelDefinition` with a unique `name`, a `type` string, a `tmxMapSource` in
   `assets/tiled_maps/tmx/` and a `screenOnCompletion` that gives a screen key of the title. Collect them with
   `levelsByName(...)` and return the map from `levels`. Give the hooks `isExtraLevel`, `isTestLevel`,
   `usesMarioRules` and `canAlwaysExit` from the `type`. For a level that another game also has, call its builder in
   `SharedLevels` (for example `SharedLevels.x6Intro(type, screenOnCompletion)`). List the characters of the game in
   `playerCharacters` (a shared one such as `MegamanXCharacter`, or an enum of the game that implements
   `IPlayerCharacter`), set `coopCharacter`, and set `characters` of each level to the character that plays it. Put
   a builder in `presetBackgrounds` for each background object name that needs one (an empty map when the maps use
   only plain backgrounds). Put the game's atlases, sounds and music in its own enums (`ExampleTextureAsset`,
   `ExampleSoundAsset`, `ExampleMusicAsset` in `com.megaman.example.assets`) and list them in `assets` (model:
   `LostMemoriesTitle.assets`).
10. **Screens.** Put each screen in `screenFactories` with a key that is not a `CoreScreenKeys` key (a clash throws
    at start). Set the 4 screen exits and `openDefaultStart`. Core code reaches a title screen only through these
    exits.
11. **Fight music.** Put the tag of each boss of the game in `stageBossFightMusic` or `finalBossFightMusic`. When a
    player enters a boss room (`ENTER_BOSS_ROOM`), a boss tag that is in neither map, and that `FightPlans` does not
    name itself, throws `MissingFightPlanException`.
12. **Damage tables.** Add the damage of the game's entities to a player in `addPlayerDamage`, and the damage of
    its damagers to a boss in `addBossDamage` and to a shared enemy in `addEnemyDamage`. Leave each one empty when the
    game has no entries.
13. **Tests.** In `example-core`, add `src/test/kotlin/.../entities/ExampleEntityClassScan.kt` with an
    `EntityClassScan` of the game root, and a constructor test that runs `entityConstructorsSpec(scan)`. Add
    `src/smokeTest/kotlin/.../smoketests/ExampleEntityInitSmokeTest.kt` that runs `entityInitSmokeSpec(scan)`, and
    the 2 resource files `src/smokeTest/resources/entity-tags.txt` and `known-entity-failures.txt` (model: the files
    of Lost Memories).
14. **Run scripts.** Add `run-mega-man-example-alpha.sh` and `run-mega-man-example-debug.sh` at the repo root. Each
    calls `./gradlew example-desktop:run --args="... $*"` with its own flags.
15. **Bundle scripts.** Add a `mega-man-example)` case to `build-game.sh` with `GAME_NAME`, `VERSION_KEY`,
    `JAR_TASK`, `JAR_DIR` and `MAIN_CLASS`, and add the game to its usage and error lines. Add
    `build-mega-man-example-linux.sh`, `-mac.sh` and `-windows.sh`, each one line:
    `./build-game.sh mega-man-example linux64` (or `mac`, `windows64`).
16. **CI.** Add `example-core:test example-core:smokeTest example-desktop:jar` to the Gradle step of
    `.github/workflows/ci.yml`, and `games/mega-man-example/core/build/reports/tests/` to the report paths.
17. **Docs.** Add `games/mega-man-example/README.md` (what the game is, its screen flow, its modules, how to run
    it), a row for each module in the "Modules" table of the root `CLAUDE.md`, the run and jar commands in its
    "Build, run, test" section, and the game in "Games in this repo" of the root `README.md`.

A shared class that the new game needs and that is in `maverick-core` moves to `engine` (rule: code that 2 games
use goes in `engine`), into the same package under `com.maverick.game.engine`. The TMX names of Maverick still
resolve, because `MaverickTitle.entityPackageRoots` lists the shared root after the Maverick root.
