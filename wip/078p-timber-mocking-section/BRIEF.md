# Brief: redesign of the MockingBit / MockingByte section of Timber Woman's stage (branch 078p, ticket #512)

Repo: `/home/claude/megaman-maverick` (Megaman Maverick, a Mega Man fan game in Kotlin/LibGDX, NES look).
Working folder for this branch: `/home/claude/megaman-maverick/temp/mega-refactor-078p-timber-mocking-section/` (call it `$T`).
The live map: `assets/tiled_maps/tmx/TimberWoman_16x14_v4.tmx` (do NOT edit it in this phase).

## The owner's ask (verbatim, 2026-12-10)

> I want to give you the reins on creating this branch and presenting options on fully redesigned and refined
> versions of the room. [...] Present at least three different redesigns of the room. Include gifs/images as
> appropriate to share with me. Expand to multiple rooms if you see fit. I want you and the agents to have full
> creativity on this.

Original complaint (2026-10-29): "the last section has MockingBit and MockingByte enemies, but alas the section is
short and overly simplistic, so the enemy and its behaviors have no real time to shine and result in unique gameplay".

## The current section

- `room13` (76x14 tiles) is the section. Flow: `room12` (a cave shaft) -> ladder up at the far left of `room13` ->
  walk right through a canopy forest -> gate right to `room14` (16x14 checkpoint/pre-boss hall, player spawn `6`) ->
  `boss_room`. `heart_room` hangs below `room11`. Renders: `$T/before/room12.png`, `room13.png` (also
  `room13_blocks.png` with block outlines), `room14.png`. Text grid: `$T/before.txt`.
- Room13 today: flat ground with 2-tile steps, 8 `MockingByteNest`s up in the canopy (rows 0-2), only 3 of them with a
  `MockingByte`; plus 1 `CanonHopper`, 1 `LumberJoe`, 1 `CannoHoney` (+ its `Scanner`) in a little wooden fort at the
  end, and hard-mode-only `Bat`s and a `LumberJoe`. Player spawn `5` at the start. The bytes swoop at you from above
  while you walk under them; that is all.

## How the enemies work today (read the code to confirm; quote real numbers)

Code: `core/src/main/kotlin/com/megaman/maverick/game/entities/enemies/MockingByte.kt`, `MockingBit.kt`,
`entities/projectiles/MockingByteEgg.kt`, `entities/decorations/MockingByteNest.kt`.

- **MockingByteNest** (decoration, 1.5-tile sprite): placed in Tiled with `rise` (float, tiles) and one or more
  `return_position_N` object refs (points where a byte re-enters the screen when it flies home); `spawn_room` culls it
  when the player leaves its room.
- **MockingByte** (enemy, spawn object has `nest` = nest object id): states SLEEP -> AWAKEN (when any player is within
  8 tiles of it) -> LEAVE_NEST -> RISE (moves up by the nest's `rise`) -> HOVER x3 (each hover: 0.5 s still, then
  glides to where the player WAS, speed 4-12 eased; on the 1st hover it DROPS AN EGG) -> DIVE (0.5 s aim, then a
  straight line at 12 tiles/s at the player's position, keeps going off screen) -> after 1 s off camera it picks the
  nest that is free and nearest to the player (any nest in the room, not only its own!) -> RETURN_TO_NEST: it
  teleports to that nest's return position nearest the player and flies into the nest -> FALL_ASLEEP -> SLEEP (and
  can wake again). Max 2 MockingBytes alive at once (`MAX_SPAWNED = 2`). It is not culled out of bounds. Its `canBeDamagedBy` returns true for ANY `Axe`,
  which skips the owner check of `AbstractEnemy.canBeDamagedBy`: so the axes that `LumberJoe` throws (`LumberJoe.kt`
  spawns `Axe`) should hurt MockingBytes and MockingBits (infighting; confirm in the code), and so does Mega Man's axe
  weapon (`MegamanWeaponFire.kt`).
- **MockingByteEgg** (projectile, gravity -22.5): falls, and on hitting a block or the player it shatters and
  **hatches a MockingBit**.
- **MockingBit** (small enemy): spawns and flies in a straight line at the player's position at 8 tiles/s; same `Axe` override.
- Unused art: `assets/sprites/frames/Enemies1/BabyMockingByte.png`, `Enemies1/MockingByte/nest.png`.

## Stage context and art direction

- Item 078 (stage redesign epic) plans an art make-over of Timber Woman (branch 078f, not built yet): "a logging camp
  eats an old bayou". Room13 is in the **Old bayou** area: cypress, hollow trunk and dead snag; swaying moss; stumps
  that grow in number along the route; bramble pit floors. Morning mist at the start, sunset in the boss room.
- 078 also lists **bayou set pieces** planned for this stage's redesign and said to "fit the larger MockingBit
  section": mud water (slower run, about half the jump height, no swim boost; `QuickSand` stays the hazard that
  sinks), lily pads that sink and come back up, and a log flume ride.
- A **Timber Walker** mini boss (a giant logging machine on legs that jumps out of the background) exists in a test
  map (078g) but is not yet in the stage (ticket #220). You may use or reference it, but it is not the focus.
- Other enemies of the stage: `LumberJoe`, `AxeJoe` (throws axes), `CanonHopper`, `CannoHoney`, `Bat`, `SpringHead`.
- Mega Man: a full jump clears about 4 tiles; slide; air dash exists. Read
  `core/src/main/kotlin/com/megaman/maverick/game/entities/megaman/constants/MegamanValues.kt` if you need numbers.
  The screen is 16x14 tiles.

## Rules to follow

- Read `docs/ways-of-working/levels.md` and `.claude/skills/level-designer/SKILL.md` (scaffold format) before you
  draft. Read `docs/ways-of-working/art.md` (NES palette, 2 px grid) if you propose new art.
- Every alternative path rejoins the main path; no dead ends. Rooms connect with gates (`\`) as in the live map.
  The section must start where `room12` ends (ladder up from below, at the left) and end into `room14`.
- Write ONLY inside your own design folder. No git commands, no Gradle, no edits to the TMX or the code.
- Ground your design in the real code. Where you change a behavior, say exactly what changes and estimate the size
  (small: a property or a few lines; medium: a new state or entity; large: several new entities or systems).

## Tools

- `python3 $T/render_schematic.py <layout.txt> <out_dir> [--grid]` renders an ASCII layout with real stage tiles and
  sprites (Mega Man, nests, bytes, eggs, bits, LumberJoe, ...). Read its docstring for the characters (you may add
  `legend: <char>=<label>` lines for custom chars). Look at every render you make (Read the PNG) and fix what is off.
- `python3 $T/render_room.py` renders a room of a real TMX.
- Sprite frames for animations: `assets/sprites/frames/Enemies1/MockingByte/*.png` (vertical strips of 24x24 frames:
  rise, hover, dive1, dive2, ...), `Enemies1/MockingBit/spin.png`, `Projectiles1/MockingByteEgg/whole.png` and
  `pieces/`, `Decorations1/MockingByteNest.png`, `Megaman/*.png` (horizontal strips of 48x48 frames, e.g. `Run.png`,
  `Jump.png`). Game sprites draw 24 px art at 48 game px (2x).
- PIL (Pillow) is installed. Make GIFs with `Image.save(..., save_all=True, append_images=..., duration=..., loop=0)`.
