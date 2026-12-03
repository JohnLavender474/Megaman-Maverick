# AGENTS.md

Megaman Maverick is a non-commercial Mega Man fan game. It uses Kotlin and LibGDX. The game is playable from start to end, and work continues on its design and its features. The repo also holds a second game, "Mega Man X: Lost Memories" (work in progress), on the same engine and shared code (`games/README.md`). A change keeps all behavior that its task does not name as a change.

## Mega refactor

A multi-branch effort on `engine/` and the game modules, with refactors and new behavior. A branch keeps all behavior that its ticket does not name as a change.

- GitHub is the single source of truth: all work is a ticket on one project board, and each change is a pull request linked to its ticket. The ticket holds the problem and the goal; the pull request holds what changed, why, and the tests. Read `docs/ways-of-working/tickets.md`.
- Each item has a ticket `Item <id>: ...`. Its branches are named `mega-refactor-<id><letter>-<slug>`, for example `mega-refactor-001a-package-rename` (`docs/ways-of-working/git.md`).
- Bugs and behavior questions are tickets with the label `bug`: read `docs/ways-of-working/bugs.md`.
- Working notes and plans go in `temp/<task>/`, never in git (`docs/ways-of-working/temp-files.md`).

## Branches

- The main checkout stays on `master`. Never switch branches in it (`git switch`, `git checkout <branch>`).
- Every other branch goes in its own worktree in `.worktrees/<branch>/` (git-ignored), whatever its type: `git worktree add -b <branch> .worktrees/<branch> master`.
- `master` itself never goes in a worktree. Work that belongs on `master`, such as a merge or an ad-hoc change, is done in the main checkout.

## Temporary files

Put temporary work files in `temp/` at the repo root (git-ignored by `**/temp/`), one subfolder per task, for example `temp/x-sabre-gifs/`. This includes working notes, plans, review notes, GIFs, sprite drafts, contact sheets, previews, level drafts and one-off helper scripts. Use it in place of a session scratchpad under `/tmp`, so that the files stay easy to find after the session. Subagents write there too. Never commit files from `temp/`.

One-time scripts (generators, remaps) also go in `temp/`: see `docs/ways-of-working/temp-files.md`.

## Modules

`settings.gradle` includes these Gradle modules:

| Module | Source root | Purpose |
|---|---|---|
| `engine` | `engine/src/main/kotlin/com/maverick/game/engine/` | The "Maverick Engine" and all shared code, package `com.maverick.game.engine`. Low level: the ECS, physics, camera parts, events, pathfinding. Genre layer: the host game `MegamanMaverickGame`, `MegaServices`, the level screen, the core screens, the base classes, the shared entities (blocks, gates, the X6 content, `MegaPlayer`, `MegamanX`) and `IGameTitle`. No content of one game. `engine/README.md` gives the layer rules. |
| `desktop-common` | `desktop-common/` | Shared desktop launcher: JVM restart, flags (`DesktopRunner.DesktopAppArgs`), window. Depends on `engine`. |
| `maverick-core` | `games/mega-man-maverick/core/` | Maverick-only content: `MaverickTitle`, `MaverickLevels`, `ScreenEnum`, the Maverick screens, entities (also `Megaman` and `Protoman`) and tests. Package root `com.megaman.maverick.game.*`. Depends on `:engine`. |
| `maverick-desktop` | `games/mega-man-maverick/desktop/` | Maverick desktop launcher (`DesktopLauncher.kt`, package `com.megaman.maverick.game.lwjgl3`), a thin caller of `desktop-common`. |
| `lost-memories-core` | `games/mega-man-x-lost-memories/core/` | Game logic of the second title, "Mega Man X: Lost Memories" (package `com.megaman.lostmemories`): splash, title menu, level picker, 3 levels (the X6 intro and 2 mock levels) and the mock entities. |
| `lost-memories-desktop` | `games/mega-man-x-lost-memories/desktop/` | Desktop launcher of Lost Memories (`LostMemoriesLauncher.kt`). |

`games/README.md` explains the multi-game setup: what goes in which layer, what a title supplies, and the steps to add a game. `engine/README.md` gives the purpose of the shared module and the rules of its 2 layers (low level and genre layer). All games run from the root `assets/`.

Where new code goes: code that 2 or more games use goes in `engine` (a mechanism with no game services is low level, and must not read `MegaServices`, the title or the session state; see `engine/README.md`); content of one game goes in its `games/<game>/core`; launch code goes in `desktop-common`. A game module never depends on another game module.

Entities in `engine` are only abstract entities (base classes such as `AbstractBoss`, `AbstractEnemy`, `AbstractProjectile`) or conceptual entities (a game mechanic, for example `Water`, a force push, a gate, a block). A concrete entity (a named enemy, boss, hazard, decoration or player character) goes in the game that uses it; when two games use it, each game has its own copy. `engine` defines no assets and names no asset: each game defines its own full asset set, and a game passes art and sounds to an engine part as a parameter, a def or a spawn prop.

A game title (`IGameTitle`, `engine/.../titles/`) gives a game its save and settings files, its levels (a map of `LevelDefinition` data by name, and hooks that read each level `type`), its screens (`screenFactories`), its screen exits (game complete, after game over, pause exit, settings back), its default start, its entity package roots, its item defs (`itemDefs`), its asset lists (`assets`), its preset backgrounds, its boss fight music, its player characters (`playerCharacters`, `coopCharacter`), its damage entries (`addPlayerDamage`, `addBossDamage`, `addEnemyDamage`, `addSizeDamage`) its enemy item drops (`addEnemyItemDrops`) and the rules that stop an enemy item drop (`addEnemyItemDropVetoes`). See `engine/.../titles/README.md`. `MaverickTitle` is in `maverick-core`, `LostMemoriesTitle` in `lost-memories-core`.

Versions are in `gradle.properties` (`projectVersion` for Maverick, `lostMemoriesVersion`, `kotlinVersion`, `gdxVersion`). The JVM target is 17.

## Build, run, test

- Run scripts are named `run-<game>-<mode>.sh`, one set per game, and each script holds its own flags (the two games' flags can differ). The games are `mega-man-maverick` (Gradle task `maverick-desktop:run`) and `mega-man-x-lost-memories` (`lost-memories-desktop:run`).
- Debug run: `./run-mega-man-maverick-debug.sh`. It adds `--debugText`, `--debugWindow`, `--diagnostics` and a 1920x1080 window. Lost Memories: `./run-mega-man-x-lost-memories-debug.sh`.
- Alpha run: `./run-mega-man-maverick-alpha.sh`. Normal play settings with `--pixelPerfect` and `--writeLogsToFile`. Lost Memories: `./run-mega-man-x-lost-memories-alpha.sh`.
- Test run (Maverick only): `./run-mega-man-maverick-test.sh`. It uses `--runType test`, which starts `MaverickLevels.TEST_1` directly (same as `--level TEST_1`).
- Co-op test run (Maverick only): `./run-mega-man-maverick-test-coop.sh`. The test run settings with `--players 2`; it starts `REFACTOR_TEST_047` (the co-op test map) in `--mode coop` unless the arguments give `--level` or `--mode` (for example `./run-mega-man-maverick-test-coop.sh --room group_wide`).
- The run scripts pass extra arguments through to the game, for example `./run-mega-man-maverick-alpha.sh --level DESERT_MAN --room room4`.
- Build JAR: `./gradlew maverick-desktop:jar` (or `./gradlew maverick-desktop:dist`). Output name is `Megaman-Maverick-<projectVersion>.jar`, in `games/mega-man-maverick/desktop/build/libs/`. `./gradlew lost-memories-desktop:jar` builds `Mega-Man-X-Lost-Memories-<lostMemoriesVersion>.jar`.
- Platform bundles: `./build-<game>-<platform>.sh` (platform `linux`, `mac` or `windows`), for example `./build-mega-man-maverick-linux.sh` and `./build-mega-man-x-lost-memories-windows.sh`. Each calls `./build-game.sh <game> <linux64|windows64|mac>`, which builds the game jar, bundles it with packr and a JRE from `game-builds/jdk/`, and zips it. The output is `game-builds/<game>/<name>-<version>-<platform>/` and its `.zip`. `GAME_BUILDS_DIR` (default `./game-builds`) changes the folder of the JREs, packr and the output, for example to build from a worktree into the main checkout. `game-builds/` is git-ignored, except `packr-all-4.0.0.jar`. Both bundles hold the whole root `assets/`.
- Tests: one `test` suite per module (Kotest + MockK): `./gradlew engine:test`, `maverick-core:test` and `lost-memories-core:test` (the tests of a game module are in its `src/test/` and can use the test helpers of `engine`; `testServices()` in `engine/src/test/.../TestServices.kt` builds a real `MegaServices` for an entity test, with the test title `TestGameTitle` and its `TEST_LEVEL` (an `engine` test names no Maverick level; a test of Maverick level data goes in `maverick-core`), with relaxed mocks only for the engine, the assets and the audio; `MegamanHeartTankTest` in `maverick-core` shows its use). Most gameplay has no tests. To verify a gameplay change, run the game.
- Smoke tests: one `smokeTest` suite per module: `./gradlew engine:smokeTest`, `maverick-core:smokeTest` and `lost-memories-core:smokeTest` (`src/smokeTest/` of each module; part of `check`). Each suite runs `entityInitSmokeSpec` (`engine/src/smokeTest/`) over the `EntityClassScan` of its module's package root. It builds every concrete entity class of that root, and each `ItemDef` of the module's title (id `items.Item/<name>`), and calls `init()` headless, with the real atlases and no window. A missing region fails, also when `init()` does not throw; a miss through `containsRegion` does not count. Each module has its own `src/smokeTest/resources/known-entity-failures.txt`, which lists the classes of that module that fail today: do not add to it, and remove a line when you fix the class. A class that moves to another module moves its lines in these files and in `entity-tags.txt`. The `maverick-core` and `lost-memories-core` suites also run `levelStartSmokeSpec` (`engine/src/smokeTest/`, `LevelStartHarness`): one headless `MegamanMaverickGame` with a mock GL and the mock audio starts each level of the title through `startLevel`, renders frames until a player is live and then 60 more, and fails on an exception, a logged error or no live player. It ignores only the logged error of each unresolved spawner in `known-unresolved-tmx-objects.txt` (the list of `TmxEntityNamesSpec`). After a level throws, the next level gets a new harness. The suites run `entityInitSmokeSpec` first (`@Order`, `SmokeSpecOrder.kt`), because the level start fills the entity region caches from the game's atlases.
- Random-call check: `./gradlew detektMain engine:verifyRandomRule` (part of `check`). detekt (`detektVersion` in `gradle.properties`) runs only the rule `ForbiddenMethodCall` from `config/detekt/detekt.yml`, with type resolution: it fails on a direct random call outside `engine/.../common/random/` (the random rule; see the README there). `verifyRandomRule` checks the rule list against the fixture in `engine/src/detektFixture/`. The plain `detekt` task (no type resolution) is off.
- CI: `.github/workflows/ci.yml` runs on a push to any branch and on PRs to `master`: one Gradle job (`engine:test engine:smokeTest maverick-core:test maverick-core:smokeTest lost-memories-core:test lost-memories-core:smokeTest maverick-desktop:jar lost-memories-desktop:jar detektMain engine:verifyRandomRule`, with `--continue`, JDK 17) and the `utils/` tests. Kotest and MockK versions are in `gradle.properties`. Gradle 8.10.1 runs on JDK 17 or 21, not on JDK 25.

Launcher flags are in `DesktopRunner.DesktopAppArgs` (`desktop-common/`). Examples: `--performance low|medium|high`, `--pathfinding async|sync`, `--worldContainer`, `--logLevels debug,log,error`, `--debugShapes`, `--debugPathfinding` (draws the current path of each pathfinding entity as lines), `--poolChecks` (debug: sets each reclaimed `GameObjectPools` scratch to NaN and never reuses it, so code that keeps a scratch shows at once), `--fixedStepScalar`, `--loadKeyboardPrefs` (loads the saved keyboard settings at startup, the same as "LOAD SAVED SETTINGS" in the keyboard settings screen; default off), `--resetBindings` (clears the slot settings file at startup, before `--loadKeyboardPrefs` runs), `--interpolation true|false` (default `true`: draws the bodies and the camera between the last 2 physics steps; when the launch gives the flag, the `I` key toggles it live). Dev start options (checked by `resolveLaunchOptions`; a bad value exits with code 2): `--level <name>` starts a level of the current title (a `name` in the title's `levels`, for example `DESERT_MAN` or `LM_MOCK_1`); `--screen <key>` opens a core or title screen (a `CoreScreenKeys` key or a key of the title's `screenFactories`, for example `MAIN_MENU_SCREEN`; a key in the title's `launchScreensThatNeedALevel` needs `--level`), and with `--level` it stages that level for the next level start; `--room <name>` (needs `--level`) starts at the first player spawn in that room; `--logTags a,b` or `--logTags all`; `--weapons MOON_SCYTHES,RUSH_JET` or `--weapons all` gives these weapons at start to each character whose loadout lists them (the ids of the `WeaponDef`s, in any case; `all` gives every loadout weapon) (in memory only; the save file does not store weapons); `--heartTanks A,B` or `--heartTanks all` gives these `MegaHeartTank`s and `--healthTanks A,B` or `--healthTanks all` gives these `MegaHealthTank`s full at start (the save file stores tanks, so with either option `saveState()` writes nothing); `--autoPerf false`; `--players 2` adds a second tinted player of the title's `coopCharacter` (Maverick: `Megaman`) in slot 1, which uses the last connected pad, while slot 0 keeps the keyboard and the other pads (co-op is in progress); `--mode coop|pvp` chooses the `GameMode` of a 2-player session (default `coop`; either value with 1 player is an error; `--players 2` with a level whose `characters` lack the title's `coopCharacter`, for example `X6_INTRO`, is an error, and so is `--players 2` or `--bot` in a title with no `coopCharacter`, for example Lost Memories). `--bot follow` puts a bot in slot 1 next to 1 player: it copies player 1's input with a delay (`players/bots/FollowBrain.kt`), the session uses the co-op rules with `WARP` at the left and right view edges, slot 0 takes every pad, and the camera follows player 1 only; `--bot` with `--players 2` or `--mode pvp` is an error. A `player` layer spawn can set a `player_2` object property to the spawn point of slot 1, a rectangle in a layer with no builder (for example `player_slot_spawns`); with no property, slot 1 spawns 1 tile to the right, relative to the spawn's `direction`. `--saveFile <name>` reads and writes the save in the preferences file of that name (under `~/.prefs/`) in place of the game's own save file, so a play test can use its own save; a new name starts with no save. `--difficulty normal|hard` sets the `DifficultyMode` at start, after a level's `levelOverride` (a later save load or a choice in the difficulty screen replaces it; the save file stores the difficulty, so with the option `saveState()` writes nothing). `--runType test` is a deprecated alias for `--level` with the launcher's test level (`DesktopGame.testRunLevel`: `TEST_1` for Maverick; Lost Memories has none, so the option is an error there).

Python tools in `utils/` (`level_analyzer`, `level_builder`, `diagnostics`, `sprite_slicer`, `github_board`) each have a `run.sh` and a `run_tests.sh`. `utils/tiled_extensions/` holds Tiled editor extensions.

## Core architecture

### Game object

`MegamanMaverickGame.kt` is the LibGDX `Game`. It owns the shared state:

- `engine: GameEngine`, `events: EventsManager`, `assets: AssetManager`, `audio: MegaAudioManager`, `gameState: GameState`.
- `players: MegaPlayers` (the players service; capacity `MAX_PLAYERS`, which is 2) and `gravity: WorldGravity`, built with the game object (before `create()`). `postCreate()` makes one player per slot from the title's characters (`IGameTitle.playerCharacters`, `IPlayerCharacter`): slot 0 gets `playerCharacters[0]` always, and slot 1 gets the `coopCharacter` with `--players 2` or `--bot`; then it makes each other character of the list once, for the roster. A player is slot-owned, not pooled: one entity per slot, and `destroy` does not release it. A player class implements the engine marker `IPlayer` (`engine/.../players/IPlayer.kt`), and player code takes `IPlayer`, not `MegaGameEntity`. The type means "can be a player"; the `PlayerComponent` that `register` adds means "is a player now" (the roster keeps one entity per character of the title, and only one is in slot 0). So test membership with `x.asPlayer` or `isPlayer`, never with `is IPlayer`. `IPlayer.slot` throws `PlayerNotRegisteredException` on an entity that is not in a slot; the nullable `playerSlot` is for an entity that can be absent. Code reaches a player through `game.players` (for example `targetPlayer`, `players.forEach`, `players.anyLive`, `x.asPlayer`), not through a global. `players.settings(slot)` gives the `PlayerSettings` of a slot: the bindings of the 8 `MegaControllerButton`s and `selectButtonAction` (default `NEXT_WEAPON`; X does not read it, because `SELECT` is always X's dash). `PlayerSettingsStore(slot)` saves them in one prefs file per slot.
- `clock: GameClock` (`state/GameClock.kt`): `clock.paused` is the pause flag. `pause()` and `resume()` change it (and pause or resume the current screen); every reader reads `game.clock.paused`.
- `levelState: LevelState` (`levels/LevelState.kt`): the level values, typed. It lives for the session (pooled entities outlive a level); the level screen sets the values at level start and during play, and callers read them when used: `currentLevel` (read with `!!` in a level), the rooms and current-room suppliers (read with `getRooms(out)` and `currentRoom`), `isInExtraLevel`, `worldContainer`, `tiledMapLoadResult`, `roomTransition`, the beam flag and center, `coins`, `levelPoints`, the floating-points state, and `weaponsAttained` (the reward weapons of the last level that was newly completed, for the get-weapon screen, which clears it; a save load and `resetPlayerProgress()` also clear it; not saved). The game has no forwarding functions for these values; read the home (`game.levelState.currentLevel!!`).
- `gameCamera`: a plain `OrthographicCamera`, made with the game. `cameraRotation: CameraRotation` (`engine/.../camera/`): the turn of the game camera, made with the game; it holds `direction`, `rotating` and `angle`, it never touches the camera, and it is not `Resettable`, so a respawn in a turned room keeps its smooth turn. `cameraView: CameraView`: the reads of the game camera; `viewWidth` and `viewHeight` are final at once, and `blendedViewWidth` and `blendedViewHeight` move over a turn. With no rotation part, a view gives `rotating = false`, direction `UP` and the viewport sizes.
- `cameraController: CameraController` (`engine/.../camera/`): runs the camera parts in a fixed order, made with the game. Movers run first, and a mover can hold the camera for the frame: `CameraRoomBounds`, `CameraRoomTransition`, `CameraFollow`, `CameraScroll`, `CameraLimitStage`, `CameraRoomClamp`, `CameraRoomScan`. Effects always run after them: `CameraRotation`, `CameraShake`, the follow stop rule, `CameraEdgeBlocks`. The controller writes the orientation after the parts update (`applyOrientation()`). `CameraLimitStage` takes the room as the base and the outer limit of the view, and then applies each `ICameraLimitRule` (`CameraZones`, then `CameraScroll`). Each axis is a range or a pin. `controller.reset()` resets each `Resettable` part. The level screen adds the parts. The camera holds no focus, room or bounds rules. `LevelRoomHandler` (`screens/levels/`) holds the side effects of a room transition.
- `services`: the `MegaServices` holder, for the level screen's room handler.
- `settings: GameSettings` (`state/GameSettings.kt`): `settings.performance` (a `Performance`, `state/Performance.kt`), read when used. `setPerformance()` changes it (and the FPS, the world fixed step, and the `CHANGE_PERFORMANCE_MODE` event).
- `drawables` and `shapes`: the render collectors, read-only.
- Entities and the entity utilities do not take the game. They take `MegaServices` (`MegaServices.kt`): one holder of the same session objects (`engine`, `events`, `assets`, `gameAssets`, `audio`, `gameState`, `players`, `gravity`, `levelState`, `clock`, `settings`, `updatables`, `runQueue`, `groups`, `cameraController`, `rules`, and `gameCamera`, typed as the read-only engine interface `ICameraView` (`engine/.../camera/ICameraView.kt`; it also gives `rotating`; `engine` adds the pooled `getRotatedBounds()`, `toGameRectangle()` and `overlaps(bounds)` in `utils/extensions/CameraExtensions.kt`)). An entity reads the difficulty with `services.gameState.hardMode` at the use, and keeps no copy of it (`docs/CODE_STYLE.md`, "Session state and shared helpers"). `gameCamera` is for reads; an entity asks for a smooth camera move with `services.cameraController.startSmoothFollow()` and `stopSmoothFollow()`. `postCreate()` builds it once, before the entity pools and the players. Inside an entity and an entity utility it is named `services` (`MegaGameEntity.services`). Screens, layer builders, backgrounds, `ScreenController` and the launcher keep the game. `rules` is the read-only `SessionRules` of the session (`state/SessionRules.kt`): each `GameMode` (`SINGLE`, `COOP`, `PVP`) has one set, with a typed field for each toggle, and the launch chooses the mode. The contact rules take `players`, `gravity` and the rules (`megaContactRules(players, gravity, rules, debugFilter)`), and the pathfinder factory takes `levelState` (`MegaPathfinderFactory(levelState)`); `createGameEngine()` builds both.
- The game has no property bag (it is not an `IPropertizable`). Add a typed field, not a string key.
- `screens` (keyed by screen key: `CoreScreenKeys` and the title's keys), `viewports` (keys `ConstKeys.GAME` and `ConstKeys.UI`), and `runQueue`.
- `createGameEngine()` sets the system order: Controller, Behaviors, World, Cullables, Motion, Pathfinding, Points, Updatables, Fonts, Animations, Sprites, DrawableShapes, Audio, Groups.

Frame order in `render()`: drain `runQueue`, then `currentScreen.render(delta)` (the level screen calls `engine.update(delta)`), then `events.run()`.

### Engine ECS (`engine/`)

- `GameEngine` queues spawns and destroys. It processes them at the start of `update()`, then updates each `GameSystem`.
- `GameSystem` takes a component mask. An entity joins a system only if it has all components in the mask. A system can override `onEntityJoined`/`onEntityLeft`; they fire when an entity really joins or leaves (in the engine, right after `onSpawn` and before the component `reset()` at destroy).
- Entity groups: a `GroupsComponent` holds an entity's group names; `GroupsSystem` keeps the group index. An entity looks up with `services.groups.getEntitiesInGroup(name)` (the game itself uses `getSystem(GroupsSystem::class)`). `MegaGameEntity` puts the `ConstKeys.GROUP` spawn property into the component.
- `GameEntity` stores components in a map keyed by `KClass`. Add them with `addComponent(...)`.
- Components: `BodyComponent`, `SpritesComponent`, `AnimationsComponent`, `UpdatablesComponent`, `BehaviorsComponent`, `ControllerComponent`, `CullablesComponent`, `PointsComponent`, `DrawableShapesComponent`, `FontsComponent`, `PathfindingComponent`, and others. `CrusherComponent` (`entities/state/`) makes an entity a crusher: it kills a player on a set side at once, with an optional test of the opposite side.
- Physics is custom (not Box2D): `engine/.../world/` (`Body`, `Fixture`, `WorldSystem`). Game rules for contacts are in `engine/.../world/contacts/MegaContactRules.kt` (a table of fixture-type pairs, dispatched by the engine `ContactRuleDispatcher`; one rule class per pair in `world/contacts/rules/`) and `world/collisions/MegaCollisionHandler.kt`. `ContactRuleSelectionTest` checks the table against `engine/src/test/resources/contact-rule-selection.txt`.

### Entity lifecycle

`init()` runs once, on the first spawn. Then `onSpawn(spawnProps)` runs on each spawn, and `onDestroy()` runs on each destroy. On destroy, the engine calls `reset()` on every component before `onDestroy()`.

`spawn(props)` and `destroy()` only queue the change. The change happens on the next `engine.update()`.

`engine.spawn()` runs `init()` on the first spawn request of an instance, before `canSpawn(props)`; a rejected spawn is never queued. So `canSpawn` can read `init()` data (components, tags), the spawn props and the session. It must not read per-spawn state (on a pooled reuse that state is from the last life) and must not write anything: set per-spawn fields in `onSpawn`.

### Entity base classes (`engine/.../entities/contracts/`)

- `MegaGameEntity`: base for all game entities. Handles `runnablesOnSpawn`/`runnablesOnDestroy`, difficulty spawn flags (`ConstKeys.HARD_MODE_ONLY`, `ConstKeys.NORMAL_MODE_ONLY`) and registration in `MegaGameEntities` (lookup by tag, type or map object id).
- Map object id: an entity spawned with `ConstKeys.ID` (every map spawn, and code that passes an id on) has a `MapObjectComponent` (`entities/state/`); read it with `entity.mapObjectId` (`null` for a runtime entity). It is level data and not unique (successors and children can share it). `MegaGameEntities.getOfId(id)` finds the entities of a map object. Use an entity reference, not an id, to remember a runtime entity.
- `AbstractHealthEntity`: health, damage timers, damage blink, `damageNegotiator`, `onHealthDepleted()`.
- `AbstractEnemy`: adds Audio, Cullables, Body and Sprites components in `init()`. Subclasses implement `defineBodyComponent()` and `defineSpritesComponent()`. Handles item drops and spawn blink.
- `AbstractBoss`: boss intro, health fill, defeat sequence. Registers as an event listener in `onSpawn` and removes itself in `onDestroy`.
- `AbstractProjectile` and many small interfaces (`IFreezableEntity`, `IHazard`, `IOwnable`, `IFaceable`, and so on).
- `IMegaGameEntity` holds only the `EntityType`, and its removal is planned: do not add to it. `players` is a member of `MegaGameEntity`, and the extension `targetPlayer` takes a `MegaGameEntity` and gives an `IPlayer`; `overlapsGameCamera()` takes a `MegaGameEntity` that is also an `IBodyEntity`. An entity plays a sound with `services.audio.playSound(...)` and reads the camera with `services.gameCamera`.

Entity packages match the `packageSuffix` of `EntityType` (`entities/EntityType.kt`): `blocks`, `enemies`, `bosses`, `hazards`, `items`, `projectiles`, `sensors`, `special`, `decorations`, `explosions`. Each package exists in more than one module: `engine` holds the shared entities (for example `com.maverick.game.engine.entities.enemies`), `maverick-core` the Maverick-only entities (for example `com.megaman.maverick.game.entities.enemies`), and `lost-memories-core` its own under `com.megaman.lostmemories.entities`. Maverick's player, `Megaman`, is in `entities/megaman/` of `maverick-core` (behaviors, components, constants, handlers, sprites), with `Protoman` in `entities/protoman/`; `MaverickCharacter` (`players/`, `maverick-core`) lists them. The shared player class, X, is in `entities/megamanx/` of `engine`, with `MegamanXCharacter`. `LevelDefinition.characters` (required) names the character of a level, and `PlayerRoster` (`players/`) puts it in slot 0 at `startLevel`; `X6_INTRO` sets X.

### Factories

- Use `MegaEntityFactory` (`entities/MegaEntityFactory.kt`). It makes one pool per `EntityKey` (`entities/EntityKey.kt`), a key that builds its own entity. `fetch(X::class)` is a shorthand for the cached `ClassKey` of the class, which calls the primary constructor `(services: MegaServices)` through reflection (`EntityConstructorsTest` checks every entity class). Example: `MegaEntityFactory.fetch(Bullet::class)!!.spawn(props(...))`.
- Items are not classes: one `Item` class (`engine`, `entities/items/`) takes an `ItemDef` (art, sizes, values, player contact), and each `ItemDef` is the key of its own pool, so an item never changes its def. Each title supplies its defs in `IGameTitle.itemDefs` (Maverick: `MaverickItems`; Lost Memories: `LostMemoriesItems`). Example: `MegaEntityFactory.fetch(MaverickItems.HEART_TANK).spawn(props(...))`. See `engine/.../entities/items/README.md`.
- A pooled entity goes back to its pool through `runnablesOnDestroy[ConstKeys.POOL]` (see `GameEntityPoolCreator`).
- `EntityFactories` (`entities/factories/EntityFactories.kt`) is deprecated. Do not add new entries to it. Some old code still calls it.

### Events

- `EventsManager` (engine) is pub/sub. Listeners implement `IEventListener` with `eventKeyMask: ObjectSet<Any>` and `onEvent(event)`.
- An entity submits with `services.events.submitEvent(Event(EventType.X, props(...)))`. A screen uses `game.events`. Event keys are in `events/EventType.kt`.
- Events are buffered. Listeners get them only when `events.run()` runs, after the screen render. Listener order is registration order.
- Register in `onSpawn` (`services.events.addListener(this)`) and remove in `onDestroy`.
- Level exits go through the level screen's `onEvent`: `END_LEVEL` (the next screen from `screenOnCompletion`) and `GAME_COMPLETE` (the ending screen; `DrWily` submits it after the final boss). Entities do not call `setCurrentScreen`.

### Levels and Tiled pipeline

- Each level is a `LevelDefinition` (`levels/LevelDefinition.kt`, a data class) in the `levels` map of its title (`ILevelRegistry.levels`). Maverick's are the `val`s of `MaverickLevels` (`maverick-core`, `levels/MaverickLevels.kt`), in a fixed order, with the type strings in `MaverickLevelTypes`; `MaverickLevelRegistry` (`maverick-core`) holds Maverick's type hooks. Lost Memories has `LostMemoriesLevels`. Content shared by two titles is a builder in `SharedLevels`. Code names a level by its `val` (`MaverickLevels.MOON_MAN`) or by its `name` string (`--level MOON_MAN`, the save file). `tmxMapSource` is a file in `assets/tiled_maps/tmx/`. The entry also sets `name`, `type` (a string that only the title reads), `music`, `screenOnCompletion` (a function of the `LevelState` that gives the key of the next screen; `LevelCompletionScreensTest` lists the screen of each level) an optional `levelOverride`, and the level traits that shared code reads (`hasLowGravity`, `isAirless`, `heartTanksGiveLight`; shared code never compares the current level with a level of one title). `TmxEntityNamesSpec` (`engine/src/test/.../levels/`, one use per title) resolves every object name of every live map of a title; `games/mega-man-maverick/core/src/test/resources/known-unresolved-tmx-objects.txt` lists the objects that do not resolve today.
- `assets/tiled_maps/tmx/` has many old map versions (for example `MoonMan_16x14_v5.tmx`). Only the file named in `LevelDefinition` is live.
- `screens/levels/MegaLevelScreen.kt` loads the map. `screens/levels/tiled/layers/MegaMapLayerBuilders.kt` maps layer names (`ConstKeys` values such as `game_rooms`, `player`, `enemies`, `blocks`, `triggers`) to builders. It builds layers in a fixed order and skips unknown layers. Layers named `blocks_*` use the `blocks` builder, and layers named `specials_*` use the `specials` builder.
- `SpawnersLayerBuilder`: the Tiled object `name` is the entity class simple name. `services.entityClassResolver` (`EntityClassResolver`, built from the title's `entityPackageRoots`) resolves it to `<root>.<packageSuffix>.<name>`, with the `packageSuffix` of the layer's `EntityType`; the first root that has the class wins. Maverick has `MaverickTitle.ENTITY_PACKAGE_ROOT` (`com.megaman.maverick.game.entities`) and then the shared root `EntityClassResolver.ENGINE_PACKAGE_ROOT` (`com.maverick.game.engine.entities`). Lost Memories has `com.megaman.lostmemories.entities` and then the shared root. The sensor layer and boss spawns resolve the same way. The `items` layer is the exception: its object `name` (for example `HealthBulb`) is the `name` of an `ItemDef` of the title, and `EntityClassResolver.resolveKey` finds the def. Object properties become the `spawnProps`.
- Room transitions are handled by the camera parts `CameraRoomBounds` and `CameraRoomTransition`; `LevelRoomHandler` does their side effects.
- Wrap rooms: a `game_rooms` object with the bool property `wrap=true` wraps players (no limit) and shots (1 time, `WrapPolicy`) at its left and right edges; the far half of a body across an edge collides and draws. The room must be exactly one view wide (the level load throws otherwise), and it has no room transitions. Code: `engine/.../world/WorldWrap.kt`, `engine/.../world/wrap/`; test map `REFACTOR_TEST_109`.
- Camera zones: objects with `type=zone` in the `camera_sections` layer (`CameraSectionsLayerBuilder`). `min_x`, `max_x`, `min_y` and `max_y` are references to Tiled objects, and each one sets a view edge: a `min_*` property reads the low edge of its object, and a `max_*` property reads the high edge. Point `min_y` and `max_y` at one rectangle of the view height to lock the view to that rectangle. The objects can stay in the same layer, with no `type`. A zone acts while the focus point is inside it. Active zones apply in layer order, and a later zone wins per edge. A zone never changes the current room, and the view never goes past the room. `speed` sets the ease in tiles per second. `edge_blocks=left,right` puts a players-only `CameraEdgeBlock` on these edges (not at a room edge). A block covers the zone rectangle across its edge, so draw a zone over every position the block must hold.
- Camera scrolls: objects with `type=scroll` in the `camera_sections` layer, with `direction` (`left`, `right`, `up`, `down`) and `speed` in tiles per second. A section starts when the focus point enters it, and it takes control of its axis from the current camera position; the other axis keeps its follow and its limits. One section runs at a time. It stops when the trailing view edge reaches the far edge of the rectangle, or the leading edge with `stop=arrive`. Then the trailing edge stays as a limit. Both edges have a players-only `CameraEdgeBlock` by default, which covers the section rectangle across its edge. An edge in the fall direction has no block, and a player fully past it dies, except at a room edge if it is the leading edge. A player fully past the trailing edge of a running section dies. `edge_blocks` overrides the blocks. The tables are on `CameraScroll`. `next` is a one-way object reference to the section that starts when this one stops. A room edge stops the scroll, and it continues after the pan if the section still holds the focus. The scroll waits for a pan, a gate, a camera turn and a player who is not ready.
- Crush surfaces: objects with `type=crush_surface` in the `camera_sections` layer, with `section` as an object reference to a zone or a scroll section. A player dies only when an edge block moves into the view and pins them against a surface whose section is active (a scroll that runs, or a zone that holds the focus). A solid with no surface does not crush. Put a surface on each face that must kill.

### Screens

`screens/CoreScreenKeys.kt` lists the core screens (level, game over, keyboard and controller settings), which `MegamanMaverickGame.postCreate()` registers; then it builds the title's `screenFactories` (a title key that is a core key throws). A screen key is a `String`. `screens/ScreenEnum.kt` (`maverick-core`) lists the Maverick screen keys (`ScreenEnum.X.name`); `MaverickTitle` builds the Maverick screens, whose classes are in `maverick-core` (`screens/menus/`, `screens/other/`). Shared code goes to a title screen only through the title's screen exits, never through a `ScreenEnum` key. Change screens with `game.setCurrentScreen(key)`. Start a level with `game.startLevel(level)`, for example `game.startLevel(MaverickLevels.X)`.

### Assets

- The shared enums `assets/TextureAsset.kt` (atlases in `assets/sprites/sprite_sheets/`), `SoundAsset.kt` (`assets/sounds/`) and `MusicAsset.kt` (`assets/music/`) in `engine` hold only the entries that shared code (`engine`, `desktop-common`) names. The other entries are in the game enums: `MaverickTextureAsset`, `MaverickSoundAsset` and `MaverickMusicAsset` (`maverick-core`, same package), and `LostMemoriesTextureAsset` and `LostMemoriesMusicAsset` (`lost-memories-core`, `com.megaman.lostmemories.assets`). An entry that both games name (and shared code does not) is in each game's enum, with the same file. All implement `ITextureAsset`, `ISoundAsset` or `IMusicAsset` (`IAsset`: `name`, `source`, `assClass`). Shared code that a game feeds an asset (`WeaponLook`, `ItemDef`, `EnemyShot.Art`, `LevelDefinition.music`) takes the interface.
- A title lists its enums in `IGameTitle.assets` (a `TitleAssets`). `GameAssets` (`game.gameAssets`, `services.gameAssets`) joins the shared enums and the title's lists: the host loads all of it at start (`queueAssets()`, the audio maps), and its name lookups (`texture(name)`, `sound(name)`, `music(name)`) resolve the names in strings (TMX `music` and `sound`, `LevelDefinition.mugshotAtlas`) and fail fast. `TmxEntityNamesSpec` checks the asset names of each live map of a title. See `engine/.../assets/README.md`.
- Get a texture region with `services.assets.getTextureAtlas(TextureAsset.X.source).findRegion("$TAG/name")` (in a screen, `game.assets`).
- The `generateAssetList` Gradle task writes `assets/assets.txt` on each build.
- Atlases are packed with TexturePacker from `assets/sprites/frames/`; the packing rules are in `docs/ways-of-working/assets.md`.

### Constants (`Constants.kt`)

- `ConstVals`: numbers. `PPM = 32`, `VIEW_WIDTH = 16f`, `VIEW_HEIGHT = 14f` (tiles), `MAX_HEALTH = 30`.
- `ConstKeys`: string keys (about 400) for `Properties`, events and Tiled properties. Use an existing key before you add a new one.
- `ConstFuncs`: camera start positions.

## Conventions

The code style rules (LibGDX collections, named arguments, fail fast, one entry point per interface method, layout, comments, tests) are in `docs/CODE_STYLE.md`. Read it before you write or review Kotlin code, and give it to each subagent that writes or reviews code.

The ways of working (the approach to each kind of task) are in `docs/ways-of-working/`, one file per topic. Before a task, read the files that match it, and give them to each subagent that does such a task:

| Task | Read |
|---|---|
| Every task (commits, merges, Gradle, processes) | `docs/ways-of-working/git.md` |
| Every task (what a report to the owner holds) | `docs/ways-of-working/reports.md` |
| Every task (tickets, the board, pull requests, merges) | `docs/ways-of-working/tickets.md` |
| Bugs: file, fix or close | `docs/ways-of-working/bugs.md` |
| Art: sprites, tiles, backgrounds, art credits | `docs/ways-of-working/art.md` |
| Frames, atlases, other asset files | `docs/ways-of-working/assets.md` |
| Working notes, plans, helper scripts, generators, drafts | `docs/ways-of-working/temp-files.md` |
| Play checks, the review before the play test, gameplay that the owner play-tests in rounds | `docs/ways-of-working/gameplay.md` |
| Levels and test maps (TMX), entities that read places from their room | `docs/ways-of-working/levels.md` |
| Plans of an item or branch (scan, brief, plan, sessions), stopgap or real fix | `docs/ways-of-working/planning.md` |
| Any remote agent session (cloud, no laptop) | `docs/ways-of-working/remote-sessions.md` |

`docs/ways-of-working/README.md` is the index and says how to add a rule.

- Each entity has `companion object { const val TAG = "ClassName" }`. `TAG` is also the atlas region prefix.
- Tags are a genre-layer idea, held by `TagsComponent` (`entities/state/`), which `MegaGameEntity.init()` adds from `defineTagsComponent()`, so an `init()` override calls `super.init()`. The default is one tag, the runtime class name, so an entity class needs no tag code. A base class can give its subclasses its own name as a second tag (for example `Block`), and a class whose tag differs from its name overrides `defineTagsComponent()`. An entity can have several tags: match with `hasTag(x)` or `hasAnyTag(set)`, never with one "first" tag; `MegaGameEntities.getOfTag` finds an entity under each tag. A class that needs its own name (an atlas key, a lookup of its own kind) uses its `TAG`. `src/smokeTest/resources/entity-tags.txt` of each module (`engine`, `maverick-core`, `lost-memories-core`) lists the tags of every entity class of that module; update it when a class or its tags change.
- Shared texture regions go in a companion `ObjectMap` and load once in `init()`, before `super.init()`.
- Components are built in `define...Component()` methods and added in `init()`.
- Build `Properties` with `props(ConstKeys.OWNER pairTo this, ConstKeys.POSITION pairTo spawn)`. Read them with `spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!` or `getOrDefault(key, default, Type::class)`.
- Scale all sizes, speeds and gravity by `ConstVals.PPM` (for example `SWIM_SPEED * ConstVals.PPM`).
- Body fixtures use `FixtureType` (`world/body/FixtureType.kt`). Use `BodyComponentCreator.create(this, body, BodyFixtureDef.of(...))`.
- Log with `GameLogger.debug(TAG, ...)`, `GameLogger.log(TAG, ...)`, `GameLogger.error(TAG, ...)`.

## Package READMEs

A package can have a `README.md` next to its source files that explains and illustrates its design. Use `engine/.../fights/README.md` as the model.

Most packages have no README. Fill them in lazily: do not write READMEs for old packages as a task of their own.

- **Write one** when you add a new package or a new design that a reader cannot see from one file: several types that work together, a life cycle, an order that matters, or rules a change must keep.
- **Also write one** when a branch makes a large change to an old package, if the design is not clear from the code.
- **Skip it** for a package of similar classes (for example `entities/enemies/`), a single class, or a design that the code already shows.
- **Contents:** lead with what the package is and how it works (a diagram or a short code example first where it helps): the purpose and why the design is as it is, the parts and how they connect, the life cycle or the order in a frame. Then how to change the package and the rules a change must keep. Leave out what each class or function does line by line: that belongs in the code.
- **Stay generic:** show the design with a hypothetical example, and name only the core types that define it. Do not list the current steps, entries, counts or call sites, because they drift. Point to the file that holds the real list.
- **Diagrams:** Mermaid in `mermaid` code blocks: `flowchart` for parts, `stateDiagram-v2` for a life cycle, `sequenceDiagram` for an order in time.
- **No history:** keep status logs, "what moved where" and ticket numbers out of the README; the history of the design is in the tickets and pull requests. Keep in the README the design rules that the code must obey.
- **Keep it true:** a branch that changes the design of a package with a README updates the README in the same branch.

## Gotchas

- `GameLogger.filterByTag` is `true`. Debug and log messages print only if the tag is in `MegamanMaverickGame.TAGS_TO_LOG`. Errors always print.
- `runQueue` is drained with `removeLast()`, so the last runnable added runs first.
- Pooled entities are reused. Reset all per-spawn state in `onSpawn`, not in the constructor or `init()`.
- After `destroy()`, the entity stays in the engine and its systems until the next `engine.update()`. Its `existenceState` changes at once. The setter is public, but only the engine should write it: `existenceState.liveNow` = in the engine now, `existenceState.liveAfterUpdate` = in the engine after the next update.
- A player (for example `Megaman`) is slot-owned: it is created through its `IPlayerCharacter`, initialized and registered manually in `postCreate()`. Do not fetch it from a factory. A pool treats `destroy` as release, and a slot keeps its player through death.
- Tiled entity names must match the Kotlin class name and the package for the layer exactly, under one of the title's entity package roots; an `items` layer name must match the `name` of one of the title's `ItemDef`s. A wrong name logs an error and skips the spawner.

## Project skills (`.claude/skills/`)

- `level-designer`: design or edit a level.
- `level-builder`: build or structurally edit a level TMX file (rooms, blocks, spawns).
- `level-analyzer`: read and analyze an existing TMX level.
- `gauntlet-stages`: gauntlet stages that use `GauntletMaster`.
- `diagnostics-analyzer`: analyze `*-diagnostics.txt` files from `--diagnostics` runs.
- `sprite-slicer`: cut a tightly packed sprite sheet into fixed-size animation strips and an atlas.
