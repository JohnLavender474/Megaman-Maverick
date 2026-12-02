# Scope: mega-refactor-185c-games-layout

- Status: approved
- Approved: 2026-11-24 (owner request plus `/go-with-recs`; no HTML brief, as `185a`)

## Goal

Reach the layout `engine/`, `core/`, `games/mega-man-maverick/`, `games/mega-man-x-lost-memories/`, and make
"Mega Man X: Lost Memories" a fully playable mock game: splash screen, title menu, level picker, 3 levels (the X6
intro unchanged, plus 2 mock levels with temporary enemies, hazards, gimmicks and bosses). Mega Man Maverick keeps
all its behavior. The docs agree with the code, and a doc says how to add a third game.

## Item

Item `185`, `ITEM.md` "Order" steps 2 to 4, the parts of step 5 that the mock game needs, and step 6 (decisions of
2026-11-24 in `ITEM.md`).

## Current state

Research of 2026-11-24 in the item `NOTES.md` ("Research of 2026-11-24"). In short:

- Screens: keys are `String`; `IGameTitle.registerScreens` runs after the 17 Maverick `screens.put` lines
  (`MegamanMaverickGame.kt:500-520`).
- Levels: closed `enum LevelDefinition`, typed into `startLevel`, `LevelState`, `GameState`, launch options and the
  asset queue. Level exits return `ScreenEnum` or hard-code Maverick screens; LM patches them with `redirectScreen`.
- Spawn names: one package prefix (`EntityType.kt:19-24`), 5 resolve sites.
- Fight plans: closed `when` that throws (`FightPlans.kt:31-41`).
- Audio: maps keyed by `SoundAsset`/`MusicAsset` (`MegaAudioManager.kt:17`).
- Tests: smoke and constructor tests scan only the `core` entities package.
- X6 intro: a Maverick extra level (`LevelDefinition.kt:294`, listed by `ExtrasScreen`), so its content is shared.

## In scope

1. Level registry per title (`ILevelDef`, `IGameTitle.levels`); `LevelDefinition` implements it.
2. Level exits as screen keys (`String`) with title hooks; Maverick screens registered by `MaverickTitle`.
3. Launch options resolve `--level` and `--screen` against the title.
4. Spawn names resolve against package roots per title.
5. Fight plans: a title can add plans for its bosses.
6. Audio keyed by `IAsset`; a title can add assets to the startup queue.
7. Smoke and constructor tests scan each game module.
8. Lost Memories: title menu, level picker, 2 mock levels and their mock entities, 3 levels in its registry.
9. Step 6: Maverick-only code moves to `games/mega-man-maverick/` (`core` and `desktop` modules); `lwjgl3` becomes
   `games/mega-man-maverick/desktop`. What shared code still references stays in `core`, with a list in `NOTES.md`.
10. Docs: root `CLAUDE.md`, `README.md`, a `games/README.md` that explains the multi-game setup and how to add a game.

## Out of scope

- New art. The mock content reuses existing sprites and tilesets (`art.md`: art has its own items).
- The host contract `001b` (the game class stays `MegamanMaverickGame` for both titles).
- Moving X content out of `core` (Maverick lists `X6_INTRO`).
- A re-pack of the mixed atlases.

## Affected areas and risks

- `MegamanMaverickGame`, `MegaLevelScreen`, `GameState`, `LevelState`, launch options, the audio manager, the
  layer builders, the entity factory, the Gradle build, CI, run and build scripts.
- Risk: a Maverick screen flow changes (next screen after a level, game over, pause exit).
- Risk: a class moved to the Maverick module stops resolving from TMX, or loses smoke coverage.
- Risk: merges of other active branches after the move (renamed paths).

## Overlap with other branches

See `NOTES.md`.

## Objective check

| Rule | Effect | Note |
|------|--------|------|
| `O1-R5` a new API has a production caller | helps | Each new title hook has the LM or Maverick title as caller |
| `O7-R1` content from data / names | helps | Spawn names per title |
| `O8` characters and modes | helps | A title chooses its levels and characters |
| `O2-R2` random calls through the engine | no effect | Mock entities use the engine random |

## Open questions

None. Decisions in `NOTES.md`.

# Contract

## Automated checks

- [ ] `./gradlew engine:test core:test core:smokeTest maverick-core:test maverick-core:smokeTest lost-memories-core:test lost-memories-core:smokeTest maverick-desktop:jar lost-memories-desktop:jar detektMain core:verifyRandomRule` passes.
- [ ] The smoke and constructor tests cover the entities of each game module.
- [ ] The review before the play test finds that every manual check compiles, launches and runs as written. No game
  launch.

## Manual playthrough

Run from the worktree. Experimental checks (Lost Memories) first, then control checks (Maverick).

1. `./run-mega-man-x-lost-memories-alpha.sh`: splash, then the title menu (START, KEYBOARD SETTINGS, CONTROLLER
   SETTINGS, EXIT), then START opens the level picker with INTRO STAGE, RUINED HIGHWAY, FACTORY. Settings BACK
   returns to the title menu.
2. `./run-mega-man-x-lost-memories-alpha.sh --level LM_MOCK_1 --room collapse`: X in the Ruined Highway: a walker,
   flyers, a flame jet, falling platforms over the pit.
3. `./run-mega-man-x-lost-memories-alpha.sh --level LM_MOCK_1 --room gate_hall --heartTanks all --healthTanks all`:
   boss gate, `MockBossA` intro and fight with music; after the defeat, the level picker shows RUINED HIGHWAY as
   CLEAR.
4. `./run-mega-man-x-lost-memories-alpha.sh --level LM_MOCK_2 --room shaft`: Factory: bounce pads up the shaft, a
   turret; the next room `gates` holds hoppers, electric gates and turrets.
5. `./run-mega-man-x-lost-memories-alpha.sh --level LM_MOCK_2 --room pre_boss --heartTanks all --healthTanks all`:
   `MockBossB` fight; after the defeat, back to the level picker.
6. `./run-mega-man-x-lost-memories-alpha.sh --level X6_INTRO --room room2`: the X6 intro and the D-1000 fight as
   today; at the end, back to the level picker.
7. `./run-mega-man-x-lost-memories-alpha.sh --level LM_MOCK_1 --room start`: pause, EXIT: back to the level picker. Die until
   game over: the level picker, never a Maverick screen.
8. `./run-mega-man-maverick-alpha.sh`: logo, main menu, save, difficulty, level select, a robot master stage
   intro, as today.
9. `./run-mega-man-maverick-alpha.sh --level DESERT_MAN --room room6`: sand, enemies, decorations and
   backgrounds as today.
10. `./run-mega-man-maverick-alpha.sh --level REACTOR_MAN --room room14 --heartTanks all --healthTanks all`: the boss gate;
    the boss takes damage from the buster and from weapons as today; after the defeat, the get-weapon screen.
11. `./run-mega-man-maverick-alpha.sh --screen EXTRAS_SCREEN`: the X6 intro from the extras screen; pause, EXIT:
    the save screen, then EXTRAS MENU, as today.

## Behaviors to check

- Pause menu exit, game over and the ending in each title go to that title's screens.
- The save file of each title holds only its own levels.

## Intended changes

- Lost Memories gets a title menu, a level picker and 2 mock levels; the X6 intro ends at its level picker.
- No intended change to Maverick.
