# Scope: mega-refactor-078h-moon-man-art

What this branch changes and why, and its contract. This is Claude's record. The owner approves the brief, not this
file. If the scope changes later, update this file and the brief, and ask the owner again.

- Status: draft
- Approved: no (the owner directed the first art pass on 2026-11-25; this scope is written from that request and the
  result, and is not yet approved as a brief)

## Goal

Fix three problems that the owner named in Moon Man's look: the rock textures repeat too much, there is too much
blue, and the background is too simple (no moons, no comets). New art in the NES style of `docs/ways-of-working/art.md`,
with no change to the block geometry or the gameplay.

## Item

Item `078` (Stage redesigns, epic), the Moon Man section, part 3: "Art make-over: the tileset and a layered space
background". Owner's text, 2026-11-25 (verbatim): "There are some issues with his tileset/background: overly
repetitive rock textures, too much blue, an overly simplistic background lacking moons, comets, etc. The background
can be built in multiple layers for different effects."

## Current state

- Live map: `MoonMan_16x14_v5.tmx` (`LevelDefinition.kt`, `MOON_MAN`). One tileset: `assets/tiled_maps/tsx/MoonManTiles.tsx`,
  image `assets/tiled_maps/png/MoonManTiles.png` (256x256, 32 px tiles, 8 columns; 64 tiles, though the `.tsx` says
  `tilecount="196"`).
- Most rock is painted with 4 tiles (ids 34, 35, 42, 43) in a 2x2 repeat, so large walls show a 64 px rhythm.
- One background object, `Space`, in the `backgrounds` layer (`BackgroundLayerBuilder.kt:38`, `Space.kt`). `Moon.kt`
  looks dead: the `Backgrounds6.txt` atlas has no `Moon` region and no map names it.
- First pass result (this branch, uncommitted at the time of writing): rock tiles 25-28, 33-36, 41-44, 49-52 are new
  pixels that join in any order; metal, tech, ladder and hazard tiles keep their shapes, snapped to the 2 px grid and
  recolored to NES colors; 5 background layers exist as PNGs with proposed parallax values. Details: `NOTES.md`.

## In scope

- The tileset image `MoonManTiles.png` (same size, same tile ids and roles).
- A map pass on `MoonMan_16x14_v5.tmx` that scatters the interchangeable rock tiles (no change to block objects).
- The 5 background layers: pack the PNGs, add one `Background` subclass for each new layer, register them in
  `BackgroundLayerBuilder`, and add the objects to the `backgrounds` layer of the map. `Space` gets the new far star
  field and its proposed parallax and animation values.
- README `CREDITS` lines (see `NOTES.md`).
- Added 2026-11-29 (owner, look pass): recolors of the shared sprites `MoonCrate`, `RocketPlatform_v2`, `BunbyTank`,
  `BunbyRedRocket` and `Eyee`, and new DEFAULT frames for `GravitySwitcharoo`. They change the look in every level that
  uses them (Wily Stage 3, Glacier Man, Gauntlet 2, test maps). No change to their behavior. See `NOTES.md`.
- Added 2026-11-29 (owner, entity pass): redraws of `SpaceSatellite`, `MoonHead`, `Asteroid` and `AsteroidExplosion`
  (same draw sizes, now on the NES grid), recolors of the misfits, and NES snaps of near-miss colors of every entity
  that spawns in the stage. Shared art changes in every level that uses it. Grid fixes that change draw sizes in code
  are out of scope (`TODO.md`).
- Added 2026-11-30 (owner, rounds 5-7): the `MoonHead` art traced again from the original sheet; tumbling `Asteroid`
  variants that form in the head's mouth; the `MoonHead` breaks into 8 drifting `FallingPiece`s on defeat with an
  explosion burst; a fight rework (attack choice by position, 3-way spread, floor slam with shake, stun and falling
  asteroids from `FallSpawn` map objects, phase 2 below 15 HP with a palette swap and 2 attacks per wake, hit circles
  fitted to the disc). This is a gameplay change of the mini boss. Decisions: `NOTES.md`.

## Out of scope

- Gravity puzzles and `Starkner` sections (other parts of the `078` Moon Man section).
- Any change to block geometry, enemies, rooms, camera sections or collision, except the `MoonHead` fight above (its
  hit circles, its attacks, and the 6 `FallSpawn` objects in the `children` layer).
- New entities or decor (a flying comet sprite, animated tiles). Backlog candidates go in `TODO.md`.
- Other levels' tilesets (`MoonManTiles.tsx` is used by Moon Man only; confirm in the scan before the map pass).

## Affected areas and risks

- `assets/tiled_maps/png/MoonManTiles.png`, `MoonMan_16x14_v5.tmx`, `assets/sprites/frames/Backgrounds6/` (or a new
  atlas) and its packed atlas, `BackgroundLayerBuilder.kt`, `drawables/backgrounds/`, `README.md`.
- Risk: a tile whose shape changed meets its neighbors badly. The first pass kept every tile slot and checked 9 real
  screens, but not every room.
- Risk: the near ridge layer (`parallaxY = 0`) sits at the bottom of tall shafts (`room3`, `room12`).
- Risk: a layer drawn as a large texture costs fill rate on weak hardware (`O5`). Layers are 256x224 to 512x224 art px.
- The NES palette rule is checked per texture; where two parallax layers overlap, one screen area can hold colors of
  two palettes.

## Overlap with other branches

- Moon Man gravity-puzzle and `Starkner` work in `078` would edit the same TMX. No such branch is active now.
- `078f` (active, Timber Woman art) and any branch that edits `BackgroundLayerBuilder.kt` or `Background*.kt`
  (`046`, `167`, `177`): check for conflicts before the wiring step.

## Objective check

| Rule | Effect | Note |
|------|--------|------|
| `O4` (variety) | helps | New look for one stage. |
| `O5-R1` | no effect | The new `Background` subclasses must allocate nothing per frame; `167` tracks the base class. |
| `O5-R2` | waiting | Measure the frame cost of the 5 layers with `--diagnostics` on a low-performance run before and after the wiring. |
| `O6-R1` | helps | CI must pass. |
| `O6-R2` | helps | The art checks (`check.py`) and the manual playthrough below are the named checks. |
| `O9-R1` | no effect | No input change. |

## Open questions

1. ~~Who made the original `MoonManTiles` tileset?~~ Answered by the owner, 2026-11-25: SamuelX4. The original
   background is by Capcom; no Capcom credit is needed, because the new background is original.
2. ~~Fill the 2 px bottom rows of tiles 10-12?~~ Yes (owner took the recommendation, 2026-11-25).
3. ~~Scatter the rock variants in the map?~~ Yes, done (owner took the recommendation, 2026-11-25).
4. Keep the near ridge layer? Kept for the play test; drop it if it reads wrong in the tall shafts.

## Steps

1. Owner answers the open questions; choose the tileset variant (gaps filled or not).
2. Commit `MoonManTiles.png`; scan which maps use `MoonManTiles.tsx`.
3. Map pass: scatter the rock tiles in `MoonMan_16x14_v5.tmx` with a script in `temp/` (output only is committed).
4. Pack the background layers; add the `Background` subclasses and register them; add the map objects.
5. Run `check.py` again on the committed art; run the automated checks below; measure with `--diagnostics`.
6. Owner play test of the whole stage; one fresh art agent per round of art feedback (`art.md`).
7. README credits, branch docs and process log; merge.

# Contract

The behavior that this branch changes on purpose, the behavior that it must not change, and how to check them. Do
the checks before the branch merges, and write the result in the branch process log.

## Automated checks

- [x] `./gradlew engine:test` passes.
- [x] `./gradlew core:test` passes.
- [x] `./gradlew core:smokeTest` passes.
- [x] `./gradlew detektMain core:verifyRandomRule` passes.
- [x] `MoonHeadTest` and `FallingPieceTest` cover every fight rule of the round 6 and 7 decisions (`TEST-DEBT.md`),
  each with a mutation check.
- [x] `./gradlew lwjgl3:jar` builds.
- [x] `temp/moon-man-redraw/check.py` (on this laptop: `temp/078h-final-pass/check_art.py`) passes on the committed tileset and layers (2 px grid, NES palette, 3 colors +
  backdrop per area, at most 4 palettes per screen).
- [x] The tileset keeps its size and transparency mask (11 half-cut blocks of tile 55 excepted).
- [ ] The review before the play test finds that every manual check compiles, launches and runs as written. No game
  launch.

## Manual playthrough

| Level | What to check |
|-------|---------------|
| `MOON_MAN` | Play the stage start to end: every platform edge, ladder, wall and ceiling joins without a seam; the player stands on the top art row of each block; ladders and the lattice columns line up; the 5 background layers scroll at different speeds, stars twinkle, nothing flickers or shows a seam on a loop. |
| `MOON_MAN` | `room3` (start in `room2`, which holds the nearest player spawn) and `room12` (tall shafts): the ridge layer does not read wrong. |
| `MOON_MAN` | Frame rate on `--performance low` is as before. |
| `MOON_MAN` | `room8` to `room10` (start in `room6`): the gravity crates and the gravity-turn devices read well; the devices animate and show the "off" frame. |
| `WILY_STAGE_3` | `room5`: the gravity crates, the gravity-turn devices and `BunbyTank` look right in this stage too. |
| `GLACIER_MAN` | `room8` (start in `room7`): `Eyee` uses the new red. |
| `MOON_MAN` | `room11` to the mini boss: the new `SpaceSatellite`; the `MoonHead` fight: wake, volley, 3-way spread, slam (shake, stun, falling asteroids that do not overlap), the red phase 2 at 15 HP with 2 attacks per wake, the break into drifting, blinking pieces with an explosion burst, the gate opens at once. |
| `MOON_MAN` | The same fight with `--difficulty hard`: phase-2 timings from the start, 4 falling asteroids. |
| `MOON_MAN` | `room14` to the boss: the new `SpaceSatellite`, Moon Man's snapped colors, orange asteroids and their new burst, the violet gravity pulse. |

## Behaviors to check

- Block geometry, enemies, rooms, camera sections and the boss fights are the same as on `master`, except the
  `MoonHead` fight.
- `MoonMan`, `MoonEyeStone` and `AsteroidsSpawner` asteroids behave as on `master` (only two `MoonHead` asteroids skip
  each other).
- `FallingPiece` debris, blocks and crates behave as on `master` (no culling; 2 s life).
- Pause, death and respawn in the stage: the backgrounds reset the same way as before.

## Intended changes

- The look of the Moon Man stage: tiles, palette and background layers, and the shared entity art.
- The `MoonHead` mini-boss fight (rounds 5-7, `NOTES.md`).
