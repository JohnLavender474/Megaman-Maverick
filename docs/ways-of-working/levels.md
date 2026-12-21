# Levels

Read this file before you draft or edit a level or a test map (TMX), or an entity that reads places from its room.

- **A level draft is a playable skeleton.** Before you draft a TMX level, read `assets/tiled_maps/tmx/Test8.tmx`,
  `IntroStage_v3.tmx`, `ReactorMan_v3.tmx` and `InfernoMan_16x14_v2.tmx` from start to end.
  - Put real block geometry in the `blocks` layer (floors, walls, ceilings, platforms), not only spawn points. Copy
    the block patterns of `Test8.tmx`.
  - Give each spawn object the entity's real size: copy it from a reference level, or read the entity's `onSpawn`.
  - Every alternative path joins the main path again; no dead ends.
  - Tile layers in a level draft: ask the owner whether to paint them to match the blocks or to leave them out
    (default: leave them out; no empty placeholder layers). A test map is different: it always has a painted `tiles`
    layer (see "Test maps").
- **Test maps.** A play check is faster and easier to repeat in a small room made for it than in a full stage.
  - One test map per item: `assets/tiled_maps/tmx/RefactorTest<id>.tmx`, with a `LevelDefinition`
    `val REFACTOR_TEST_<id>` in `MaverickLevels` (and in `MaverickLevels.all`), type `LevelType.TEST_LEVEL`.
    Each check gets its own room with a short descriptive name, so that `--level REFACTOR_TEST_<id> --room <name>`
    goes straight to it. Several branches of the item add rooms to the same map.
  - A subagent builds or edits the map with the `level-builder` skill, in the first plan steps, before the code
    changes. The map is rough by design; the owner can fix it by hand.
  - Every room has a painted `tiles` layer (see "The tiles agree with the goal"); block objects alone are invisible
    in the game. Look at a render of the tiles with the blocks before the handover.
  - A test room holds only what a real level would hold. Leave out objects that exist only to override or show a
    rule (for example a hand-placed square that changes what the code computes), so that each odd result in play is
    a bug. A unit test covers such an override.
  - Only spawn `0` near the world origin (see below); check it with a script before the handover.
  - Do not launch the game to check that a room loads: the review before the play test checks it (`gameplay.md`).
  - Test-only entities: when no existing entity can trigger a behavior in a small room (for example a boss attack),
    add a small entity whose name starts with `Test` (for example `TestStunPulser`), in the package of its
    `EntityType`, with a line in `core/src/smokeTest/resources/entity-tags.txt`. Only test maps use it; it must not
    change a real level.
  - Test maps, their rooms and test entities stay on `master` after the merge, for later branches. A later branch
    may add rooms, but changes a room that another branch's checks use only with the owner's consent.
- **Split a layer by purpose.** When objects of one builder serve different purposes, put each group in its own
  layer with the builder's prefix (`blocks_*`, `specials_*`), so that the owner can hide or show one group in Tiled.
  For example, the `EventTrigger` objects that show or hide backgrounds go in `specials_backgrounds`, not in
  `specials` (owner, 2026-11-29, branch `077i`, `ReactorMan_v3.tmx`). Only a builder in `MULTI_LAYER_KEYS` of
  `MegaMapLayerBuilders.kt` reads prefixed layers; add a builder there before you split its layer.
- **Hide each background change.** A background change (the `show_backgrounds` and `hide_backgrounds`
  `EventTrigger` objects) switches the whole background layer at once, when the room event fires (by default
  `BEGIN_ROOM_TRANS`, the start of the pan). So the player must never see it: put the change at a room transition
  where opaque tiles cover the whole view before, during and after the pan, for example a pan through a solid wall or
  a closed shaft. Room 3 to room 4 of `ReactorMan_v3.tmx` does this. When no transition hides the change, paint
  covering tiles there, or move the change to another transition. Check by script that no view cell of the pan is
  free of tiles (owner, 2026-11-29, branch `077i`: room 7 to 8, 10 to 11 and room 14 of Reactor Man showed the switch).
- **The tiles agree with the goal.** The tiles show the same shape as the blocks, and the look that the task is
  about. A plain square tile on a block that is not a rectangle (a polygon, a slope) is wrong: the room looks flat,
  and a check of that shape cannot be done by eye.
  - Before you paint, find the real art. When the task names a stage or a stage look (for example "the spiked
    ceilings of Precious Woman"), read that stage's TMX, note the tileset and the tile ids at that place, and add
    that tileset to the map. Paint each cell of a shaped block with a tile whose art follows the block's edges.
  - Give each block only a shape that the art can show. If no tile fits a shape that the task needs, ask the owner
    before you build: change the shape to one the art fits, draw new tiles (`art.md`), or accept plain tiles.
  - After you paint, render the tiles with the block outlines over them to a PNG in `temp/`, look at it, and fix
    each cell where the art and the block do not agree.

  Example (owner, 2026-11-23, branch `182a`): the polygon ceilings of `RefactorTest182` were painted with the flat
  tile 175. The check was about the V-point crystal ceilings of the Precious Woman stage, so the room showed a flat
  ceiling and the owner could not see the V points.
- **Only spawn `0` near the world origin.** At level start the camera is near the world origin (the bottom-left
  corner of the map), and a player spawn that overlaps that first view takes the place of the `--room` spawn (bug
  #389). `--room` drops only the spawns whose names
  sort before its start spawn, so a spawn `0` near the origin is harmless. Until that issue is closed, a spawn whose
  bottom is less than 8 tiles above the bottom edge of the map and less than 16 tiles from its left edge must be spawn
  `0`. Otherwise leave empty rows at the bottom, or move that room. Check it with a script before you hand over the
  checks, and give the same rule to a subagent that builds the map.

  Example (owner, 2026-11-23, branch `182a`): room `rect_ceiling` was the bottom room of `RefactorTest182`, and its
  spawn was 7 tiles above the map bottom. Checks 1 to 5 all started in `rect_ceiling`, and the owner tested the wrong
  room twice.
- **Polygon ceilings (`CeilingPolygonBlock`) are for ceilings only** (owner, 2026-11-23, item `182`).
  - Draw each one as an unrotated convex polygon with each edge flat or at 45 degrees; the block throws at spawn
    otherwise. A saw-tooth is several objects.
  - Keep enough clearance under each polygon: a grounded body that walks into a face is only pushed sideways out
    of it, so a gap under a tip that is lower than the walker is a wall. Leave such a gap only where a wall is meant.
  - Do not use one in a level or room where the gravity turns: the block throws when it spawns with gravity not
    `UP`, and it gives no push-out to a body whose gravity is not `UP`.
  - Paint it with tiles whose art follows its edges (see "The tiles agree with the goal").
- **Read room geometry from map objects, not from hard-coded values.** When an entity needs a place in its room (a
  floor, a wall, a ceiling, an arena, a spawn or target point), give its map object an object property that refers
  to the map object of that place, and read it in `onSpawn` with `!!`, so that a missing reference fails fast. Do
  not compute the place from constants or from offsets to another position (for example "the floor is 2 tiles below
  the landing point"). Such values break without an error when the room changes, and the next reader cannot see
  where they come from. Refer to the block objects that are already in the map where you can, in place of new
  marker objects. A value that is not a place in the room, for example a speed, a time or a size of the entity
  itself, stays in code.

  Example: `TimberWoman` reads its `ground` and `wall_*` references. In branch `077a` (owner, 2026-11-14), the arena
  of `BigAssMaverickRobot` changed from offsets to the landing point to `ground`, `left_wall` and `right_wall`
  references to the floor and wall blocks of the boss room.
- **A gauntlet wave holds only enemies that can die.** A `GauntletMaster` wave ends only when all its enemies are
  destroyed, so an enemy that cannot take damage locks the player in the room. Before you put an enemy in a wave,
  read its class: look for `invincible` (for example `SpringHead`) and other no-damage logic such as a permanent
  shield, and check that the enemy cannot be culled or stuck out of reach. Keep drafts simple, and check each enemy's
  real behavior in its code.
- **A test room for an enemy lets the enemy respawn.** When a check kills or changes an enemy that the owner tests
  again and again, make the room wide enough to respawn it without a restart. A destroyed enemy's spawner rearms when
  its spawn rectangle is fully outside the camera view, and spawns again when the rectangle comes back into view
  (`spawns/SpawnerForBoundsEntered.kt`). So put the player spawn near one wall and the enemy more than one view width
  (16 tiles) plus a margin of about 8 tiles from that wall: the owner walks to the wall, the enemy goes off camera,
  and walking back respawns it. Say it in the check: "walk to the left wall and back to respawn the enemies".

  Example (owner, 2026-11-18, branch `079a`): `RefactorTest079` room `charged_stagger` became 40 tiles wide, with the
  `Met`s 26 and 30 tiles from the left wall, so the charged-shot stun can be tried many times.
- **A level for co-op has no `UP` or `DOWN` gate.** Use `LEFT` and `RIGHT` gates only. In co-op, vertical gates are not
  yet as the owner wants (owner, 2026-11-18, branch `047k`; `TODO` at `Gate`). This rule ends when item `170` is
  done. Existing single-player levels keep their vertical gates.
- **Only the live map counts.** `assets/tiled_maps/tmx/` holds old versions of many maps (for example
  `MoonMan_16x14_v5.tmx`). Only the file that the level's `LevelDefinition` names (`tmxMapSource`) is live.
- **Read the code that reads a map property before you set it.** The layer names and their builders are in
  `MegaMapLayerBuilders.kt`. A spawn object's `name` is the entity class name, and its package comes from the layer
  (`EntityClassResolver`). The properties of the `camera_sections` layer are on `CameraZones.kt` and `CameraScroll.kt`;
  a wrap room (`wrap=true` on a `game_rooms` object) is in `world/wrap/`; the spawn of player slot 2 (`player_2`) is
  in `PlayerSlotSpawns.kt`.
