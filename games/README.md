# Games

This repo builds more than one game on one shared module, `engine`. Each game is a folder in `games/` with a `core`
module (its content) and a `desktop` module (its launcher). One host class, `MegamanMaverickGame`, runs every game. A
game title object (`IGameTitle`) gives the host the parts that differ between the games.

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
| `engine` | Low level: genre mechanisms with no game services (ECS, physics, camera parts, events, pathfinding). Genre layer: the host game `MegamanMaverickGame`, `MegaServices`, the level screen, the core screens, the base classes, the shared entities and players, `IGameTitle` | New content that only one game uses |
| `games/<game>/core` | The `IGameTitle` object, the levels, the screens, the entities, the assets enums and the tests of one game | Code that another game needs |
| `games/<game>/desktop` | The launcher `main`, which calls `desktop-common` | Game logic |
| `desktop-common` | Launch code: the window, the JVM flags, the launch options | Game logic |

Where new code goes:

```mermaid
flowchart TD
    Start["new code"] --> Q1{"Do 2 or more games use it?"}
    Q1 -- no --> Game["games/&lt;game&gt;/core"]
    Q1 -- yes --> Q2{"Does it need MegaServices,<br/>the title or the asset enums?"}
    Q2 -- no --> Low["engine, low level"]
    Q2 -- yes --> Genre["engine, genre layer"]
```

Rules:

- Content of one game goes in its module.
- Code that 2 games use goes in `engine`. In `engine`, low-level code never reads `MegaServices`, the title or the
  session state. One module holds both layers, so no compile check keeps them apart: code review keeps the rules of
  `engine/README.md`, "Layers in `engine`".
- Promote by need, not in advance. Code moves down a layer when a second user needs it. A shared abstraction waits
  for the third user (the rule of three). A new title hook has a real caller in a title.
- A game module never depends on another game module.
- The package root shows the layer: shared code is in `com.maverick.game.engine.*`, Maverick code in
  `com.megaman.maverick.game.*`, Lost Memories code in `com.megaman.lostmemories.*`. A class that moves between
  `engine` and a game module changes its package. The TMX names still resolve, because each title lists its own root
  and the shared root in `entityPackageRoots`.
- Content of one game stays in `engine` while shared code refers to it: a TMX object name in a shared map, a contact
  rule, a collision, the host, the level screen or `AbstractBoss`. It moves to its game module when the last such
  reference is gone. Content that another game also uses (for example `GutsTank`) stays too. Genre parts that two titles use (for example `Block`, `Gate`) stay in `engine`.
- A shared class that a new game needs and that is in a game module moves to `engine`, into the same package under
  `com.maverick.game.engine`.

## What a title supplies

A game supplies one object that implements `IGameTitle` (`engine/.../titles/IGameTitle.kt`). The interface file is the
real list of members. `engine/.../titles/README.md` says when the host reads each one.

| Group | Member | What it gives |
|---|---|---|
| Files | `saveFileName` | The prefs file of the save, when the launch gives no `--saveFile` |
| Files | `playerSettingsFileName` | The prefix of the settings file of each player slot |
| Levels (`ILevelRegistry`) | `levels` | The `LevelDefinition`s by name, in order (asset queue, save order) |
| Levels (`ILevelRegistry`) | `isExtraLevel`, `isTestLevel`, `usesMarioRules`, `canAlwaysExit` | The title's reading of the `type` string of a level |
| Levels | `presetBackgrounds` | The background builders by object name (a background object with another name builds a plain `Background` or `AnimatedBackground` from its props) |
| Screens | `screenFactories` | The title's screens by key, built after the core screens |
| Screens | `launchScreensThatNeedALevel` | The `--screen` keys that need `--level` |
| Screens | `openDefaultStart` | The first screen when the launch gives no `--level` and no `--screen` |
| Screen exits | `screenOnGameComplete` | The screen after `GAME_COMPLETE` |
| Screen exits | `screenAfterGameOver` | The screen after the game over screen |
| Screen exits | `screenOnLevelExit` | The screen after the pause menu exit |
| Screen exits | `screenOnSettingsBack` | The screen after BACK in the keyboard and controller settings |
| Players | `playerCharacters` | The characters of the game (`IPlayerCharacter`: name, loadout, factory); the first one sits in slot 0 before the first level start |
| Players | `coopCharacter` | The character of slot 1 with `--players 2` or `--bot`; `null` for a game with 1 player only (the launch check refuses more players) |
| Entities | `entityPackageRoots` | The package roots, in order, where a map object name resolves (`EntityClassResolver`) |
| Entities | `itemDefs` | The `ItemDef`s of the game: an `items` layer object name is the `name` of one of them |
| Entities | `registerEntityFactories` | The entries of the deprecated `EntityFactories` (`Unit` for a new game) |
| Entities (`ITitleEntityRules`) | `addPlayerDamage` | The damage that the title's entities do to a player |
| Entities (`ITitleEntityRules`) | `addBossDamage` | The damage that the title's damagers do to a boss (the boss damage table of `AbstractBoss`) |
| Entities (`ITitleEntityRules`) | `addEnemyDamage` | The damage that the title's damagers do to one shared enemy with its own damage table (for example `Junkroid`) |
| Entities (`ITitleEntityRules`) | `addSizeDamage` | The damage that the title's damagers do to each target size |
| Entities (`ITitleEntityRules`) | `addEnemyItemDrops` | The item defs that an `AbstractEnemy` can drop at death, each with its chance |
| Entities (`ITitleEntityRules`) | `addEnemyItemDropVetoes` | The rules that stop the item drop of a dead `AbstractEnemy` (for example Maverick: a death in sand, a cart kill) |
| Assets | `assets` | The game's asset enums (`TitleAssets`: textures, sounds, music), loaded at start next to the shared enums |
| Fights | `stageBossFightMusic` | The fight music of each stage boss tag (`null`: keep the level music) |
| Fights | `finalBossFightMusic` | The music of each final boss tag |

The launcher gives the title to `DesktopRunner` in a `DesktopGame` (`desktop-common/.../DesktopRunner.kt`), with the
window title, the window icon and an optional `testRunLevel` for `--runType test`.

## Assets

- All games use the one root `assets/` folder today; an asset folder per game is planned. Each bundle holds the whole root
  `assets/`. Some atlases mix the content of more than one game (for example `Enemies1` and `Projectiles1`).
- The shared enums `TextureAsset`, `SoundAsset` and `MusicAsset` (`engine`) hold only the entries that shared code
  names. Each game has its own enums with a prefix (`MaverickTextureAsset`, `LostMemoriesMusicAsset`, ...) and lists
  them in `IGameTitle.assets`. At start, the host loads the shared entries and the running title's entries
  (`GameAssets`, `MegamanMaverickGame.queueAssets()`). A game does not load the other game's entries.
- A new atlas, sound or music goes in the enum of the game that uses it. It goes in a shared enum only when shared
  code names it. When both games use it and shared code does not, each game's enum gets its own entry for the file.
- `LevelDefinition.music` and the fight music are an `IMusicAsset`. A name in a string (TMX `music`, `sound`, `atlas`,
  `mugshotAtlas`) must name an entry of the shared list or the title's list. `TmxEntityNamesSpec` checks it.

`engine/.../assets/README.md` gives the details.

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

Each run script calls `./gradlew <game>-desktop:run` with its own flags. Extra arguments go through to the game. The
game runs with the root `assets/` as its working folder.

Each bundle script calls `./build-game.sh <game> <linux64|windows64|mac>`. It builds the jar, bundles it with packr
and a JRE, and writes `game-builds/<game>/<name>-<version>-<platform>/` and its `.zip`.

Each game core module has its own `test` and `smokeTest` suites. They reuse the harness of `engine`:
`EntityClassScan`, `entityConstructorsSpec` (`engine/src/test/`) and `entityInitSmokeSpec` (`engine/src/smokeTest/`).
Each `smokeTest` suite reads its own `src/smokeTest/resources/entity-tags.txt` and `known-entity-failures.txt`. A line
in these files names a class relative to the package root of the scan (for example `bosses.MockBossA`).

CI (`.github/workflows/ci.yml`) runs the tests, the smoke tests and the jar task of every module in one Gradle job.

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

3. **`core/build.gradle`.** Copy `games/mega-man-x-lost-memories/core/build.gradle`. It gives the `api` dependency on
   `:engine`, the test dependencies on the test classes of `engine`, and the `smokeTest` suite (headless, working
   folder `assets/`, part of `check`).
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
   (model: `LostMemoriesItems`). The `items` layer of a map names a def, not a class.
9. **Levels.** Make each level a `LevelDefinition` with a unique `name`, a `type` string, a `tmxMapSource` in
   `assets/tiled_maps/tmx/` and a `screenOnCompletion` that gives a screen key of the title. Collect them with
   `levelsByName(...)` and return the map from `levels`. Give the hooks `isExtraLevel`, `isTestLevel`,
   `usesMarioRules` and `canAlwaysExit` from the `type`. For a level that another game also has, call its builder in
   `SharedLevels` (for example `SharedLevels.x6Intro(type, screenOnCompletion)`).
10. **Players.** List the characters of the game in `playerCharacters` (a shared one such as `MegamanXCharacter`, or
    an enum of the game that implements `IPlayerCharacter`), set `coopCharacter`, and set `characters` of each level
    to the character that plays it.
11. **Backgrounds and assets.** Put a builder in `presetBackgrounds` for each background object name that needs one
    (an empty map when the maps use only plain backgrounds). Put the game's atlases, sounds and music in its own enums
    (`ExampleTextureAsset`, `ExampleSoundAsset`, `ExampleMusicAsset` in `com.megaman.example.assets`) and list them in
    `assets` (model: `LostMemoriesTitle.assets`).
12. **Screens.** Put each screen in `screenFactories` with a key that is not a `CoreScreenKeys` key (a clash throws
    at start). Set the 4 screen exits and `openDefaultStart`. Core code reaches a title screen only through these
    exits.
13. **Fight music.** Put the tag of each boss of the game in `stageBossFightMusic` or `finalBossFightMusic`. When a
    player enters a boss room (`ENTER_BOSS_ROOM`), a boss tag that is in neither map, and that `FightPlans` does not
    name itself, throws `MissingFightPlanException`.
14. **Entity rules.** Add the damage of the game's entities to a player in `addPlayerDamage`, and the damage of its
    damagers to a boss in `addBossDamage`, to a shared enemy in `addEnemyDamage` and to each size in
    `addSizeDamage`. Add the game's enemy drops in `addEnemyItemDrops`, and the rules that stop a drop in
    `addEnemyItemDropVetoes`. Leave each one empty when the game has no entries.
15. **Tests.** In `example-core`, add `src/test/kotlin/.../entities/ExampleEntityClassScan.kt` with an
    `EntityClassScan` of the game root, and a constructor test that runs `entityConstructorsSpec(scan)`. Add
    `src/smokeTest/kotlin/.../smoketests/ExampleEntityInitSmokeTest.kt` that runs `entityInitSmokeSpec(scan)`, and
    the 2 resource files `src/smokeTest/resources/entity-tags.txt` and `known-entity-failures.txt` (model: the files
    of Lost Memories).
16. **Run scripts.** Add `run-mega-man-example-alpha.sh` and `run-mega-man-example-debug.sh` at the repo root. Each
    calls `./gradlew example-desktop:run --args="... $*"` with its own flags.
17. **Bundle scripts.** Add a `mega-man-example)` case to `build-game.sh` with `GAME_NAME`, `VERSION_KEY`,
    `JAR_TASK`, `JAR_DIR` and `MAIN_CLASS`, and add the game to its usage and error lines. Add
    `build-mega-man-example-linux.sh`, `-mac.sh` and `-windows.sh`, each one line:
    `./build-game.sh mega-man-example linux64` (or `mac`, `windows64`).
18. **CI.** Add `example-core:test example-core:smokeTest example-desktop:jar` to the Gradle step of
    `.github/workflows/ci.yml`, and `games/mega-man-example/core/build/reports/tests/` to the report paths.
19. **Docs.** Add `games/mega-man-example/README.md` (what the game is, its screen flow, its modules, how to run
    it), a row for each module in the "Modules" table of the root `AGENTS.md`, the run and jar commands in its
    "Build, run, test" section, and the game in "Games in this repo" of the root `README.md`.
