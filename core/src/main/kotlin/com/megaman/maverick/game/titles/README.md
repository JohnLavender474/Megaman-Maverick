# Titles

This package lets more than one game run on the same host class, `MegamanMaverickGame`. A game title is an object
that supplies what differs between the games. The host reads it from `MegamanMaverickGameParams.title`, and each
launcher sets it.

The research and the decisions are in `docs/mega-refactor/items/185-second-title/`.

## Status

The host contract (item `001b`) is not done: the host class is still `MegamanMaverickGame`, and `MaverickTitle`,
`MaverickLevels` and the Maverick screens are still in `core`. A title owns its levels, its screens and its screen
exits, so a second title changes no Maverick code.

## The parts

```mermaid
flowchart TD
    Launcher["a launcher"] -- "sets params.title" --> Game["MegamanMaverickGame"]
    Runner["DesktopRunner"] -- "checks --level and --screen" --> Title
    Game -- "file names, levels, screen factories, screen exits" --> Title["IGameTitle"]
    Title -- "extends" --> Registry["ILevelRegistry<br/>levels by name, level type hooks"]
    LevelState["LevelState"] -- "isInExtraLevel, isInTestLevel, isInMarioLevel" --> Registry
    GameState["GameState"] -- "save order, load by name" --> Registry
    Registry --> Def["LevelDefinition<br/>data: name, type, map, exit screen"]
    Title --> Maverick["MaverickTitle<br/>MaverickLevels, ScreenEnum keys"]
    Title --> Other["another title<br/>its own levels and screens"]
```

| Member | When the host reads it |
|---|---|
| `saveFileName` | `create()`, when the launch gives no `--saveFile` |
| `playerSettingsFileName` | `create()`, as the prefix of each slot's settings file |
| `levels` | the launch check (`--level`), the asset queue, the save load and the save order |
| `isExtraLevel`, `isTestLevel`, `usesMarioRules` | through `LevelState` and `GameState`, each time a reader asks |
| `screenFactories` | `postCreate()`, after the core screens: one screen per key, in map order |
| `launchScreensThatNeedALevel` | the launch check: `--screen` with one of these keys needs `--level` |
| `screenOnGameComplete` | the level screen, on `GAME_COMPLETE` |
| `screenAfterGameOver` | the game over screen, on START |
| `screenOnLevelExit` | the pause screen, after the exit fade |
| `screenOnSettingsBack` | the keyboard and controller settings screens, on BACK (not over a pause) |
| `openDefaultStart` | `postCreate()`, when the launch gives no `--level` and no `--screen` |

## Levels

A `LevelDefinition` is data. Its `name` is its key in the title's `levels` map and in the save file. Its `type` is a
string that only the title reads, through the hooks of `ILevelRegistry`; core code never compares a type. Its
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
that is the key of a core screen throws at `postCreate()`. Core code goes to a title screen only through a screen exit
of the title, never through a `ScreenEnum` key.

## Rules

- `MaverickTitle` keeps the Maverick behavior exactly: its file names, its level order (asset queue, extras list, save
  string) and its screen exits do not change.
- A title gives its own save and settings file names, so that two games never share a save.
- `GameState.addLevelCompleted` throws for a level that is not in the title's map, so a save holds only the levels of
  its own title. A saved name that the title does not have is logged and skipped at load.
- A launch option (`--level`, `--screen`, `--saveFile`) wins over the title's default. `--level` and `--screen` are
  checked against the current title before the window opens; a bad value exits with code 2.
