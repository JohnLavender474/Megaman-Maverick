# 078: Stage redesigns (epic)

- Ticket: #118
- Type: feature
- Objectives: `O4`, `O9`
- Depends on: none
- Related: `077`, `079`, `089`, `051`, `067`
- Branches: `mega-refactor-078a-wily-stage-1-art` (merged, 2026-11-18, squash `d7cd4b9ae`); `mega-refactor-078b-wily-stage-3-art` (merged, 2026-11-19, squash `e346c558d`); `mega-refactor-078c-wily-stage-3-enemy-skins` (merged, 2026-11-19, squash `464775afc`); `mega-refactor-078d-reactor-man-art` (merged, 2026-11-20, squash `e4f083bb6`); `mega-refactor-078e-precious-woman-art` (active, 2026-11-20); `mega-refactor-078f-timber-woman-art` (active, 2026-11-20); `mega-refactor-078g-timber-walker` (merged, 2026-11-23, squash `c17c1df88`); `mega-refactor-078h-moon-man-art` (active, 2026-11-25)

## Goal

One item for the redesign of every stage: the 8 robot master stages, the Wily stages and the other levels. All this
work changes the same TMX maps and loosely depends on each other, so one item owns it. A stage redesign can change the
layout, add sections and alt paths, change an enemy that the stage shows off, use camera sections, and give the stage
new tileset art and backgrounds.

The boss fights are not in this item. They stay in `077`. So the stages and the boss fights stay separate items.

Widened on 2026-11-17 (owner) from "Alt paths in the robot master stages". It took in these items, which are dropped
with a pointer here: `073`, `074`, `080`, `099`, `166` (with `075` and `165`, merged into `166` earlier the same day).
`076` (tileset art) also merged in; see "Tileset art and backgrounds" for how its active branch finishes.

This item changes gameplay on purpose. It is level content, not a refactor.

## Proposed scope

Not approved. The branch `SCOPE.md` of each branch decides its final scope.

The scope has one section for each stage, and some sections for work across stages. Each branch is `078<letter>`
and works on one stage or on one part of a stage. A stage with no section has no agreed work yet.

### All stages: alt paths

Each robot master stage is fully linear. That is not bad, but alt paths can make the stages better.

- A list of alt path ideas, one or more for each stage. The owner chooses which ones to make.
- Alt paths must not be dead ends (memory rule for level drafts).

### All stages: use the smarter `Met` (from `079a`)

Branch `mega-refactor-079a-smarter-met` (item `079`) gives the `Met` new behavior, but no stage is laid out for it
yet. Today the live `Met`s stand on plain floors: 7 in Desert Man (`room9`, `room10`) and 24 in `Gauntlet1_v2` waves.
The new behavior shows only where the layout gives it room:

- It stops at a pit (a `Death` area, or no ground within 4 tiles) and may drop onto safe ground lower down.
- It jumps a gap toward the player, a step it can clear, or up to the player's platform.
- A charged shot knocks its helmet off. The helmet flies about 2 to 5 tiles in the shot direction and rests on
  blocks. The `Met` runs to fetch it (with jumps), or cries and runs helmetless when it cannot reach it (pit, wall,
  helmet off screen). A helmetless `Met` puts on any free helmet that it touches.
- The 3rd charged hit breaks the helmet. Hard mode: the `Met` chases the player and dodges some shots.

Layout ideas: `Met`s near ledges, pits and low platforms, where a knocked-off helmet can land on a platform or fall
into a pit, and groups of `Met`s whose helmets can be swapped. Each behavior has a test room in `RefactorTest079.tmx`
(`--level REFACTOR_TEST_079`), listed in the `079a` `docs/CONTRACT.md`. Do this work after `079a` merges.

### All stages: camera sections (from `099`)

Camera zones, scrolls and crush surfaces (`051`) exist, but only `RefactorTest051.tmx` uses them. Put them in real
stages, so that the variety that `051` adds reaches players.

- Choose the stages and sections with the owner. A stage section below can use them.

### All stages: tileset art and backgrounds (from `076`)

The game uses a mix of tilesets. Some are high-quality art from commissioned artists. Others come from free asset
packs: they are not bad, but they do not have the detail or the art style that the game needs. Give each level
tileset art of the same high quality, so that the game has one consistent look. This also covers the level
backgrounds where they do not match the new tiles.

- Sort the tilesets of the live levels: keep (high-quality art) or replace. The owner decides each tileset.
  `076` `NOTES.md` lists the tilesets of each live level.
- For each tileset to replace: choose or make new art, and paint the level tiles with it.
- Art-only work keeps the block objects as they are, so that the level plays the same, unless the scope says so.
- A tileset can be in more than one level (for example `Tileset1.tsx`).
- The final stage: its generic brick-like tileset needs new art.

### Desert Man (`DESERT_MAN`, `DesertMan_16x14_v4.tmx`) (from `166`)

Done in `076`: the new tileset (`076a`, merged). In progress in `076`: the new backgrounds (`076b`).

1. **A larger oasis** (from `075`). After Megaman leaves the darkness cave, there is an "oasis" section with water
   and palm tree enemies. The section is very short, so the palm trees get little use. Make it much larger, with more
   water areas and more palm tree encounters. It can include subtle callbacks to *Sonic and the Secret Rings* (Wii)
   and to the desert stages of *Super Mario Bros. 3* (NES): in the level design and mood only, with no copied levels
   or assets. A short list of callback ideas; the owner chooses.
2. **A branch in the stage.** A sandstorm starts, and Megaman has two options: (a) go into the darkness cave (it is
   already in the stage), or (b) go through the sandstorm in an outdoor section. The sandstorm is like the lava in
   *Mega Man X5*: it comes at intervals, and Megaman must stand behind blocks so that it does not push or kill him.
   The sandstorm section also has sand tornadoes. Two new hazards: the sandstorm and the sand tornado.
3. **A hatch on `Jetto`.** The aeroplane enemy `Jetto` gets a hatch that is open while it drops bombs (`DeathBomb`).
   New art in the `Jetto` atlas regions for each color. This changes `Jetto` in every level that uses it.
4. **Tiled automapping rules for `desert_man_tileset`** (from `165`). The tileset chooses some tiles by position and
   by neighbor: the rock and soil fill use a 2x2 block by the cell's x/y parity, the edge and corner tiles also by
   parity, and the rope and fence ends by the tile next to them. A hand edit of the map must follow these rules, or a
   seam or a wrong edge shows. Rule maps and `rules.txt` for the rock, the soil, the ropes and the fence. Check: a rule
   run on the current map changes no cell. It helps the map edits of parts 1 and 2, so it can go first.

### Moon Man (`MOON_MAN`, `MoonMan_16x14_v5.tmx`) (from `073` and `074`)

The owner calls it "Gravity Man's stage".

1. **More gravity-block puzzles** (from `073`). The stage has sections with `GravityBlock`s. One larger section has a
   simple puzzle: Megaman uses the gravity switcher to move a block out of his way. Add new areas that expand on the
   puzzle idea, with `GravityBlock` and `GravitySwitcharoo`. Each new puzzle adds one new idea on top of the existing
   one, for example more than one block, a block that must land on a switch or a hazard, or a timed gravity change.
2. **More `Starkner` sections** (from `074`). The stage introduces `Starkner` late, so the enemy gets little use. Add
   new sections with more `Starkner` encounters: introduce him earlier, in a safe room, and then use him in harder
   layouts, for example together with the gravity changes of the stage.
3. **Art make-over: the tileset and a layered space background** (owner, 2026-11-25, verbatim: "There are some issues
   with his tileset/background: overly repetitive rock textures, too much blue, an overly simplistic background lacking
   moons, comets, etc. The background can be built in multiple layers for different effects."). Branch
   `mega-refactor-078h-moon-man-art`. A new rock set with no repeating pattern and a lunar grey palette (blue only as
   an accent), and a parallax background of several layers (stars, nebula, moons and a planet, comets and debris, a near
   ridge). The block geometry and the gameplay do not change.
4. **Art follow-ups** (backlog candidates of `078h`, after its merge on 2026-11-30, `f196622ea`). Not started.
   - A real flying-comet sprite. Today `MoonComets` is one background layer: a 16-frame animation of the whole layer
     (7 frames of 0.06 s per comet, then 1.4 s and 2.3 s of clear sky) that drifts with parallax 0.12/0.08. A comet
     cannot fly on its own path.
   - Animated tiles for the lunar surface (dust, lights) in `MoonManTiles.png`. Tiled tile animations run on wall
     time today (item `176`).

### Timber Woman (`TIMBER_WOMAN`, `TimberWoman_16x14_v4.tmx`) (from `080`)

1. **A larger `MockingBit` and `MockingByte` section.** The last section of the stage has these enemies. It is short
   and too simple, so the enemies and their behaviors get little use and give no special gameplay. Make it larger,
   and design each new room around one behavior of the enemies (for example the eggs from `MockingByteEgg` or the
   nest from `MockingByteNest`).
   Widened on 2026-11-20 (owner): the redesign covers the full stage, not only this section. It includes, but is
   not limited to, a mini boss and larger rooms and areas.
   - **Mini boss: a giant felling walker.** A logging machine on legs, in the Mega Man style. Intro: the walker
     shows in the background, walks toward the play space, jumps out of the background and lands on the floor of the
     play space. Concept mockup (a few poses): `temp/078-timber-walker-miniboss/` in the main checkout.
2. **Art make-over: a logging camp in a bayou.** Today the stage repeats one Anokolisa tree and canopy, a plain
   `Tileset1` plank fort with ropes, a static Anokolisa cave with blue water blobs, and one background
   (`ForestBKG_v2`). Concept: Timber Woman's logging camp eats an old bayou, and the damage grows along the route.
   Four areas, each with its own tiles, one moving motif and its own background:

   | Area | Rooms | Content |
   |---|---|---|
   | Old bayou | `room1`, `room8`, `room13` | cypress, hollow trunk and dead snag; swaying moss; stumps that grow in number along the route; bramble pit floors |
   | Sawmill fort | `room2` to `room7`, `room14` | log palisade, stacked log ends, beams, chains and pulleys; a water wheel and log conveyors in the back layer |
   | Root caves | `room9` to `room12`, `heart_room` | roots through the ceiling, pulsing glow fungus, drips, light shafts, teal to brown water; a glowing-root grotto in `heart_room` |
   | Felling yard | `boss_room` | a clear-cut yard at sunset around one last giant tree |

   First art branch: art only (tiles, tile animations, backgrounds, leaf looks per area); the blocks stay.
3. **`FallingLeaf` fall kinds** (decor code, after the art branch): spin fall, pendulum, and land and rest, picked per
   spawn area by a Tiled property. The leaf looks per area belong to the art branch.
4. **Bayou set pieces** (stage redesign, later): mud water (slower run, about half the jump height, no swim boost;
   `QuickSand` stays the hazard that sinks), lily pads that sink and come back up, and a log flume ride. They fit the
   larger `MockingBit` section of part 1.

Idea page: https://claude.ai/artifact/7XQ7cVBsLbcLNo2hUk9jWQ (source `temp/078-timber-art/ideas.src.html` in the
main checkout, not in git).

### Wily Stage 1 (`WILY_STAGE_1`, `WilyStage1_v2.tmx`): art make-over (from `076`)

The stage is a mix of Capcom rips and free assets (`MM10Endless`, `Reactor_Man_1`, `Reactor_Man_3`, `Tileset1`;
`MegamanWanted_WilyStage1` is linked but paints no cell). New original tiles and backgrounds for its 5 areas:

| Area | Rooms | Theme |
|---|---|---|
| Cliffside | `room1` | Red-night canyon, Wily scaffolding bolted into the cliff |
| Pit | `room2` | A quarry shaft cut into the cliff, crossed on propeller platforms |
| Fortress corridors | `room3` to `room6`, `reactor_man_room` | Violet-lit Wily steel; Reactor Man coolant in the refight room |
| Sand | `room7` | The back of the fortress, half buried in dunes |
| Dark cave | `room8` to `room10`, `desert_man_room`, `boss_room` | Basalt cavern; live power cables that end at the `ElecDevil` generator |

Art only: the block geometry stays. Drafts: `temp/078-wily1-art/` in the main checkout (`STYLE.md` is the shared
style guide).

### Wily Stage 3 (`WILY_STAGE_3`, `WilyStage3_v4.tmx`): art make-over

The final stage. Its art is the generic brick tileset that the owner flagged in `076`: `tiles1` paints 11 distinct
tiles and `tiles2` 4 (`Tileset1`, a few `mm9endless`), with one background (`BKG18`). New original tiles and
backgrounds in the mood of the X6 Gate stages, whose music the stage plays. Areas (draft):

| Area | Rooms | Content |
|---|---|---|
| Entrance | `intro_room`, `intro_room_2` | the start |
| Furnace run | `room1` to `room3`, `room5` | `InfernoOven`, `FireballBar`, `RisingLavaRiver`, `Wanaan`, gravity switches |
| Refight hall | `room4`, `room6` to `room8`, the 4 refight rooms | short rooms between the refights |
| Core | `room9`, `wily_room` | the climb to `WilyFinalBoss` |

Art only: the block geometry stays. Drafts: `temp/078-wily3-art/` in the main checkout. Done in `078b` (merged
2026-11-19): the tileset, the `decor` layer, `Backgrounds10` and the `lab` conveyor belt.

### Reactor Man (`REACTOR_MAN`, `ReactorMan_v3.tmx`): art touch-up

The owner keeps the Reactor Man tiles, but the stage has no motion in its tiles and its areas look alike (green-grey
steel and magenta pipes in every room). Branch `078d`: one merged tileset with an accent palette and a moving motif
per area, decor entities with no gameplay effect, and backgrounds per area. Art only: blocks and hazards stay.

### Precious Woman (`PRECIOUS_WOMAN`, `PreciousWoman_v2.tmx`): art make-over

The decor crystals are rips from Mega Man 5 (`CrystalManTileset`), and the purple rock tiles are simple and
repetitive. A dark back-wall layer (`tiles2`) fills every room. Branch `078e`: a "deep cave of jewels" look, a jewel
mine in a crystal abyss: one new original tileset, no back-wall tiles, and a new parallax background that shows
where the back wall was. Art only: blocks and spawns stay.

## Decisions

- 2026-11-17 (owner): `078` is the stage redesign epic for all stages. It took in `073`, `074`, `080`, `099`, `166`
  and `076`. The boss fights stay in `077`, so stages and boss fights stay separate items. The scope has one section
  per stage, and the branches are `078a`, `078b`, ..., one or more per stage.
- 2026-11-17 (owner): the aeroplane enemy of the Desert Man stage is `Jetto`.
- 2026-11-17 (owner): `076b` (Desert Man backgrounds) finishes under its own name and ID, and then `076` is `done`.
  All later tileset and background work is a branch of `078`. The merged branch folders of `076` stay in `076` as
  history. Done: `076b` merged on 2026-11-17 (squash `6bb2606da`), and `076` is `done`.

- 2026-11-18 (owner): Wily Stage 1 art make-over. Concept "the power line": one power cable motif runs through all
  5 areas and ends at the generator of the `ElecDevil` boss room; each area also echoes its refight boss. Palette:
  keep the current identity, redrawn (red-cloud night sky outside, violet-lit gunmetal inside, amber sand, a black
  cave with electric blue-white cable light). Round 1: Claude Fable 5.2 agents draw draft tiles and backgrounds for
  each area in parallel, from one shared style guide.
- 2026-11-18 (owner): the cliffside and pit backgrounds become one scene: the fortress stands on the pit hills, with
  mist/haze at their foot.
- 2026-11-18 (owner accepted the recommendations of the round-1 review): one irregular-slab rock for the cliffside
  and the pit; the cliffside crate and the cave cable set for the whole stage; brighter cable cores (art only, no
  light code); the skull only on the cliffside keep; repaint by gid mapping plus position rules plus a decor tile
  layer; a brighter corridor floor and green coolant goop pipes; steel-over-sand in the sand area with its own
  background object; a smaller, dimmer generator core; `parallax_y` 0. Full list: `temp/078-wily1-art/STYLE.md`.
- 2026-11-18 (owner): the `ElecDevil` boss-room generator is an object (an entity with its own sprite), not tiles or
  background. Its core light and its intermittent coil-tip sparks send light events to `DarknessV2`. A "no lights, no
  sparks" variant serves the boss's 2nd phase, which needs complete darkness. Overlap: `077c` (2 phases; its notes
  say "no Blackout attack").
- 2026-11-18 (owner accepted the recommendation): `078` adds the generator entity with an on/off state; `077c` adds
  the phase-2 darkness and turns the generator off. Whichever branch merges second wires the call. `077c`
  `docs/NOTES.md` and `docs/TODO.md` hold the matching note and task.
- 2026-11-18 (owner accepted the recommendations of the round-2 review): cliff/pit background `parallax_y` 0.25;
  tile animations for the cable sparks and sand pours; area candidates join the shared set; a static dunes object
  with its own name and a hide trigger at `room8`; the skull crest at the corridor gates; a thick-junction corner
  tile. New tile layer `decor` after `tiles1` for all new decor (`tiles2` already paints the corridors and draws
  under `tiles1`). Full list: `temp/078-wily1-art/STYLE.md`.

- 2026-11-19 (owner): Wily Stage 3 art make-over as branch `078b`. The mood follows the X6 Gate stages, whose
  music the stage plays. The owner asked for a first draft from Claude's best guess (owner accepted the
  recommendation): a new tileset, not an edit of `Tileset1` (11 live levels use it).

- 2026-11-19 (owner, after the `078b` play test): the Wily Stage 3 enemies get a stage skin, drawn by Claude Fable
  5.2. Branch `078c`.

- 2026-11-19 (owner): Reactor Man art touch-up as branch `078d` (merge target `master`): tile animations plus decor
  entities, an accent palette and a motif per area, one merged tileset. Details in the branch `docs/NOTES.md`.

- 2026-11-20 (owner): Precious Woman art make-over as branch `078e` (merge target `master`). Background concept
  "crystal abyss"; the stage reads as a jewel mine (the girders stay as mine scaffolds); the `tiles2` back wall goes.
  Art by Claude Fable 5.2 (confirmed). Details in the branch `docs/NOTES.md`.

- 2026-11-20 (owner): Timber Woman art concept "logging camp in a bayou" (ideation only; no stage redesign now).
- 2026-11-20 (owner accepted the recommendations of the idea page): the first Timber Woman art branch is art only
  (the blocks stay); bramble pit floors so the pits still read as death; morning mist at the start and sunset in the
  boss room; leaf fall kinds spin fall, pendulum, and land and rest (decor code, after the art branch); mud water,
  lily pads and the log flume ride go on the redesign list.
- 2026-11-20 (owner, after the `078f` round-2 review): the Timber Woman redesign (part 1, from `080`) covers the full
  stage, with a mini boss (a giant felling walker, with an intro from the background into the play space) and larger
  rooms and areas. The walker is not in the `078f` boss-room background. A Claude Fable 5.2 agent draws a concept
  mockup of the walker (a few poses). Note: the mini boss is stage content, so it is in `078`, not in `077`.

- 2026-11-28 (owner, Desert Man part 2, ideation from the phone; drafts in `temp/078-desert-fork/` in the main
  checkout, not in git: `SPEC.md`, layout renders, art rounds 1-5):
  - The stage forks at `room5`: walk on for the darkness cave (unchanged), or climb a ladder up through a ceiling hole
    that pours sand to the new outdoor sandstorm route. The routes join again at the oasis (`room15`); the sandstorm
    route drops onto the ledge where the cave route arrives. The heart tank stays in the cave (`room14`); the
    sandstorm route's reward is a Screw cache on a ledge reached only by a gust-only tornado.
  - The sandstorm only pushes (no damage): a carry speed, not a force, of 7 tiles/s on the ground and 4 in the air,
    in a cycle of calm, telegraph and gust. Standing in the lee of a block at least 2 tiles tall shields Megaman.
  - The route as drafted: `fork_rise`, `fork_ridge`, 6 storm rooms (`storm_gust` to `storm_eye`), `join_lull`,
    `join_clearing` (the agents' extra `storm_lull` is cut).
  - Look: the storm blots out the sky with a pixel-by-pixel dithered veil, with the sun shining through as a pale
    disk; dense streak layers behind Megaman and a violent front (streaks, grit, dust surges) in front, with dust caps
    that keep the actors and the block edges readable. Art by Claude Fable 5.2.
  - The veil and the sun are drawn generatively each frame into a reusable `engine` pixel buffer at NES resolution
    (the storm's density field is in `core`). `DarknessV2` does not move onto it now (a later candidate; review in
    `temp/078-desert-fork/darkness-review/REVIEW.md`).
  - Lee cues: lee plants and a windward sand drift on every cover rock, a calm pocket in the dust behind the rock,
    and a lesson in `storm_gust`: one `Met` shelters in a lee while an exposed one is carried off-screen (no pit).
  - Generic design (owner accepted the recommendations): a hazard phase event, a shelter field computed from the
    blocks (with `StormLee` / `StormExposed` overrides), carry as an opt-in component with a factor (enemies at
    5 tiles/s), and a reusable shelter-seeking AI helper (`Met` gets a `SHELTERING` state, enabled per map object).
    All in a new `core` package with a README; only the pixel buffer in `engine`.
  - Branch order: hazard code with a test map, then art, then the map. The play test is the final gate for the
    approach.

Decisions carried over from `076` (they apply to the tileset and background work):

- 2026-11-17 (owner): the Desert Man tileset is fully new and original art, based on the current Desert Man tilesets,
  drawn in phases (rock, steel, props, sand, oasis). Drafts: `temp/076-desert-tiles/` in the main checkout.
- 2026-11-17 (owner): keep the gap-0 vertical rock joins (a rock mass that stands on another keeps the sand lip
  between them).
- 2026-11-17 (owner): merge target of the tileset branches: each branch squash-merges directly into `master`.
- 2026-11-17 (owner): the Desert Man backgrounds: a simpler, Mega Man-like style; the round shapes are hills, not
  buildings; the sunset with heat haze only after the cave section.
- 2026-11-17 (owner, `076a` D3): the Desert Man remap script stays a temporary file, and automapping is a backlog
  candidate (now Desert Man part 4).

## Owner's input

2026-10-29, alt paths (verbatim):

> Each of the robot-master levels is completely linear, which isn't inherently bad, but it'd be good to come up with
> ideas for cool alt paths: for example, Desert Man's stage can be set up so that a sand storm spawns and Mega Man
> has two options: enter the darkness cave (the one that already exists in the stage) or else prevail through the
> sandstorm in an outdoors section. (The sandstorm can be kind of like the lava in MMX5 where the player must stand
> behind blocks in order to avoid being pushed or killed by the hazard that appears at intervals)

2026-10-29, Desert Man oasis, from `075` (verbatim):

> In Desert Man's stage, after Mega Man leaves the darkness cave, there is an "oasis" section with water and enemy
> palm trees. However, this section is very short, and the palm trees don't have much time to shine. I think it would
> be cool to greatly expand this oasis section. (One of my favorite games as a kid was Sonic and the Secret Rings on
> the Wii; this section can include some subtle callbacks to that game as well as to the desert stages in Mario 3 on
> the NES.)

2026-10-29, Moon Man puzzles, from `073` (verbatim):

> Gravity Man's stage has sections with GravityBlock instances in them. One larger section has a "puzzle" which has
> Mega Man use the gravity switcher in order to move a particular block out of his way. However, this "puzzle" is
> simplistic, and it seems like there should be new areas in the level that expand on the puzzle aspect.

2026-10-29, Moon Man `Starkner`, from `074` (verbatim):

> In the same Gravity Man stage, there is the Starkner enemy which is introduced late in the stage, but he doesn't
> get much use or time to shine. New sections should be created so that more Starkner interactions occur.

2026-10-29, Timber Woman, from `080` (verbatim):

> In Timber Woman's stage, the last section has MockingBit and MockingByte enemies, but alas the section is short and
> overly simplistic, so the enemy and its behaviors have no real time to shine and result in unique gameplay

2026-10-29, final stage tileset, from `076` (verbatim):

> The final level of the game uses a generic brick-like tileset that is lackluster for the final stage.

2026-11-17, tilesets, from `076` (verbatim):

> Right now, the game is a mishmash of tilesets, some of them high quality designed by commissioned/talented
> artists, while others are from free asset packs that while not bad aren't detailed or "artistic" enough for this
> game.

> Widen 076, similar to how 077 is widened to cover all bosses

2026-11-17, Desert Man (verbatim):

> I want to widen its scope to include the following:
> - Adding a "hatch" to the aeroplane enemy which is open when it drops bombs
> - Adding branching paths to the stage, including the option to either (a) go into the darkness cave or (b) face a
>   sandstorm with sand tornadoes

> Let's merge 075 and 078 together, along with any other items that pertain to reworking Desert Man's stage. The item
> can be an "epic" that covers all of Desert Man's stage. A separate item may exist for each level (or batch of
> levels)

2026-11-17, the epic (verbatim):

> It seems like we should consolidate into an "epic" since all this work loosely intersects. I think redoing boss
> fights should be 077 as it already is, while 078 becomes the stage redesign epic. This way, boss fights and stages
> remain separate items

2026-11-17: the owner also chose to merge `099` and `076`, to cover all stages, and one scope section per stage.

## Open questions

All stages:

- Do the paths of a stage join again before the boss, and does each path give a different reward (for example a
  heart tank or a health tank)?
- How does a stage show the player that two paths exist?
- Merge target of the map branches: directly into `master`, or into a parent branch `mega-refactor-078-master`?
  The tileset branches go directly into `master` (decision above).
- Order of work in a stage: the art first, or the layout first? New layout needs new tiles painted, and new tiles on
  an old layout can need a repaint later.

Tileset art:


- Which tilesets are high quality (keep), and which need new art (replace)?
- Is "the final level" `WILY_STAGE_3` (it holds `WilyFinalBoss`)? The owner confirms.
- Where does the new art come from: commissioned art, new art made in the repo, or an existing tileset in
  `assets/tiled_maps/tsx/`?
- Does this wait for `067` (PPM 16 with 1x pixel art)? New art made at 2x before `067` can need a second change.
- Should later tilesets get the same kind of automapping rules as Desert Man part 4?

Desert Man:

- Which enemy is the palm tree? No class has "palm" in its name. `Cokeyro` (3 objects in the live map) is the
  probable one. The owner confirms.
- Sand tornado (proposal, not yet confirmed): lifts and flings Megaman, no damage; fixed or patrolling, and
  always, calm-only or gust-only (`temp/078-desert-fork/agents/B/storm_mechanic.md`). The owner confirms.
- Does the `Jetto` hatch need new art from the owner, or a draft by Claude first (see `docs/ways-of-working/art.md`)?
- Which callbacks to the two games does the owner want (for example a mechanic, a layout or a background)?
- The open issue `docs/issues/2026-10-27-desert-man-enemies-on-wrong-layers.md` (5 enemies on layers where they
  cannot spawn) is in the same map. Fix it in the first Desert Man map branch?

Moon Man:

- Where do the new puzzle areas go: before the existing puzzle, after it, or both? On the main path or on an alt path?
- Do the puzzles need new block types or new switch behavior, or only new layouts?
- Do the new `Starkner` sections come before or after the smarter `Starkner` behavior of `079`? A section designed
  for the current behavior can play differently after `079`.

Timber Woman:

- Do `MockingBit` and `MockingByte` also need new behaviors (`079`), or only better layouts?

## Sources

- `NOTES.md` in this folder.
- The research of the merged items stays in their folders: `073`, `074`, `075`, `076`, `080`, `099`, `165`, `166`
  `NOTES.md`. `076` `NOTES.md` lists the tilesets of each live level.
- The Desert Man automapping rules as code: `temp/076-desert-tiles/tools/make_desert_man_tileset.py` and its
  `README.md` in the main checkout (not in git).
- X6 decomp notes in `~/IdeaProjects/mmx-demake-tools/docs/` for ideas only (see `CLAUDE.md`, "Inspiration").
