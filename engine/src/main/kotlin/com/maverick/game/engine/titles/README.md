# Titles

This package lets more than one game run on the same host class, `MegamanMaverickGame`. A game title is an object
that supplies what differs between the games. The host reads it from `MegamanMaverickGameParams.title`, and each
launcher sets it. Each title lives in its game module (for example `MaverickTitle` in `games/mega-man-maverick/core`).
`games/README.md` says how to add a title.

A title owns its levels, its screens, its screen exits and its player characters, so a new title changes no code of
another title. The host builds no player by name: it builds the characters that the title lists. Shared code reads a
level's traits from `LevelDefinition` fields (for example `hasLowGravity`), never by a comparison with a level of one
title.

## The parts

```mermaid
flowchart TD
    Launcher["a launcher"] -- "sets params.title" --> Game["MegamanMaverickGame"]
    Runner["DesktopRunner"] -- "checks --level and --screen" --> Title
    Game -- "file names, levels, screen factories, screen exits" --> Title["IGameTitle"]
    Title -- "extends" --> Registry["ILevelRegistry<br/>levels by name, level type hooks"]
    LevelState["LevelState"] -- "isInExtraLevel, isInTestLevel, isInMarioLevel" --> Registry
    GameState["GameState"] -- "save order, load by name" --> Registry
    Registry --> Def["LevelDefinition<br/>data: name, type, map, exit screen, level traits"]
    Title -- "playerCharacters, coopCharacter" --> Characters["IPlayerCharacter<br/>name, loadout, factory"]
    Title --> Maverick["MaverickTitle<br/>MaverickLevels, ScreenEnum keys"]
    Title --> Other["another title<br/>its own levels and screens"]
```

| Member | When the host reads it |
|---|---|
| `saveFileName` | `create()`, when the launch gives no `--saveFile` |
| `playerSettingsFileName` | `create()`, as the prefix of each slot's settings file |
| `levels` | the launch check (`--level`), the asset queue, the save load and the save order |
| `isExtraLevel`, `isTestLevel`, `usesMarioRules` | through `LevelState` and `GameState`, each time a reader asks |
| `canAlwaysExit` | the pause screen, on EXIT: a level that is not completed can be exited only when this is true |
| `playerCharacters` | `postCreate()`: slot 0 gets `playerCharacters[0]`; after the slot players, the bot and the weapon reward listener, the host builds each other character in list order. Also the `--weapons` check, `GameState.addWeaponToEachLoadout`, and the HUD, pause, get-weapon and beam-out screens, which load the art of each loadout |
| `coopCharacter` | `postCreate()`, for slot 1 with `--players 2` or `--bot`; the launch check refuses more than 1 player when it is `null`, and a level whose `characters` lack it; `PlayerRoster.putInSlot0` throws for another character with more than 1 player |
| `entityPackageRoots` | `postCreate()`, for the `EntityClassResolver` of `MegaServices`: a map object name resolves to the first root that has `<root>.<packageSuffix>.<name>` |
| `itemDefs` | `postCreate()`, for the same `EntityClassResolver`: an `items` layer object name resolves to the `ItemDef` of that `name` (two defs of one name throw) |
| `assets` | the construction of the game (`GameAssets`): the asset queue at `create()`, the audio maps at `postCreate()`, and the name lookups of `services.gameAssets` |
| `registerEntityFactories` | `postCreate()`, after `MegaEntityFactory.init`: the entries of the deprecated `EntityFactories` |
| `stageBossFightMusic`, `finalBossFightMusic` | the level screen, on `ENTER_BOSS_ROOM`: `FightPlans.find` gives a tag in `finalBossFightMusic` the final boss plan, and a tag in `stageBossFightMusic` a stage plan with that music; a tag in neither map, and not named in `FightPlans`, throws `MissingFightPlanException` |
| `presetBackgrounds` | the background layer builder, at each level load: a background object whose name is a key builds the title's preset; any other object builds a plain `Background` or `AnimatedBackground` from its props |
| `addPlayerDamage` | each player (`PlayerDamageNegotiator`), at construction: the title adds its damage entries to the shared table |
| `addBossDamage` | each `AbstractBoss`, at construction: the title adds its damagers to the shared table (the damagers of X); a damager in no table does 0 |
| `addEnemyDamage` | each shared enemy with its own damage table (`Junkroid`, `HoverGunner`), at construction: the title adds its damagers to that table |
| `addSizeDamage` | `MegaServices`, once per session (`sizeDamage`, a `SizeDamageTable`): the title adds its damagers to the shared table of each target size, which `SelfSizeDamageNegotiator` and `StandardDamageNegotiator` read; a damager in no table does 0 |
| `addEnemyItemDrops` | `MegaServices`, once per session (`enemyItemDrops`): the item defs that an `AbstractEnemy` can drop at death, each with its chance; the list is shuffled in place before each drop |
| `addEnemyItemDropVetoes` | `MegaServices`, once per session (`enemyItemDropVetoes`): the rules that stop the item drop of a dead `AbstractEnemy` (the death still disintegrates it); each rule gets the enemy and its killer (`null` unless the killer recorded itself); the enemy asks them when its destroy is queued and again at its destroy, and one `true` stops the drop |
| `screenFactories` | `postCreate()`, after the core screens: one screen per key, in map order |
| `launchScreensThatNeedALevel` | the launch check: `--screen` with one of these keys needs `--level` |
| `screenOnGameComplete` | the level screen, on `GAME_COMPLETE` |
| `screenAfterGameOver` | the game over screen, on START |
| `screenOnLevelExit` | the pause screen, after the exit fade |
| `screenOnSettingsBack` | the keyboard and controller settings screens, on BACK (not over a pause) |
| `openDefaultStart` | `postCreate()`, when the launch gives no `--level` and no `--screen` |

## Levels

A `LevelDefinition` is data. Its `name` is its key in the title's `levels` map and in the save file. Its `type` is a
string that only the title reads, through the hooks of `ILevelRegistry`; shared code never compares a type. Its
`screenOnCompletion` gives a screen key.

Content that two titles share is a function that builds the definition, with the parts that differ as parameters (for
example `SharedLevels.x6Intro(type, screenOnCompletion)`). Each title calls it once and lists the result.

```kotlin
object ExampleTitle : IGameTitle {
    val INTRO = SharedLevels.x6Intro(type = "EXTRA", screenOnCompletion = { MENU })
    override val levels = levelsByName(INTRO)
    override fun isExtraLevel(level: LevelDefinition) = level.type == "EXTRA"
    // ...
}
```

## Screens

The host registers the core screens (`CoreScreenKeys`: the level screen, game over, keyboard and controller settings),
because a game of the genre needs them whatever the title. Then it builds each screen of `screenFactories`. A title key
that is the key of a core screen throws at `postCreate()`. Shared code goes to a title screen only through a screen exit
of the title, never through a `ScreenEnum` key.

## Entities

A title lists its entity package roots in order. A title with its own entities puts its own root first and then
`EntityClassResolver.ENGINE_PACKAGE_ROOT`, so that its maps can also name shared classes (a gate, a block, a ladder).
The class of a map object is `<root>.<packageSuffix of the layer's EntityType>.<name>`; the first root that has the
class wins. Items have no class of their own: a title lists its `ItemDef`s in `itemDefs`, and an object of the `items`
layer names the def (`entities/items/README.md`). Each title module has its own smoke and constructor tests, which
reuse the shared harness with an `EntityClassScan` of the module's root and the title's item defs.

## Rules

- `MaverickTitle` keeps the Maverick behavior exactly: its file names, its level order (asset queue, extras list, save
  string) and its screen exits do not change.
- A title gives its own save and settings file names, so that two games never share a save.
- `GameState.addLevelCompleted` throws for a level that is not in the title's map, so a save holds only the levels of
  its own title. A saved name that the title does not have is logged and skipped at load.
- A launch option (`--level`, `--screen`, `--saveFile`) wins over the title's default. `--level` and `--screen` are
  checked against the current title before the window opens; a bad value exits with code 2.
