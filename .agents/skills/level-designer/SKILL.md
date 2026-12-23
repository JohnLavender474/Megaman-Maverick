---
name: level-designer
description: Use when you need to design, draft, scaffold, create, or edit a new or existing level.
---

# Level Designer

## Overview

Produces or edits plain-text scaffold grids for every room in a new stage. These grids are 
design documents — they capture structure and intent before building/editing in Tiled.

## Character Legend

| Char            | Meaning                                                            |
|-----------------|--------------------------------------------------------------------|
| `\`             | Gate or opening from one room to the next                          |
| `>` `<` `^` `v` | Player enter/exit direction: inward for entrance, outward for exit |
| `X`             | Block / platform (maps to `blocks` layer)                          |
| `E`             | Enemy (maps to `enemies` layer)                                    |
| `I`             | Item (maps to `items` layer)                                       |
| `D`             | Death hazard — spikes, lava, or anything that kills on contact     |
| `L`             | Ladder (for the player to climb up/down)                           |
| ` `             | Empty space / air                                                  |
| `0`             | Player spawn at stage start (only one per level)                   |
| `n`             | Player re-spawn point (n ≥ 1)                                      |

## Room Grid Format

Each room is a rectangular grid of the characters above, wrapped in a labeled fence.

## Example

```
=== Room 1 (16×14) ===
XXXXXXXXXXXXXXXX
X              X
X 0            X
XXXX           X
X              X
X              X
XXXXXXXX       X
X              X
X        E     X
X    XXXXXXXXXXX
X              \
X             >\
X        E     \
XXXXXXXXXXXXXXXX

- Player spawns at top-left of the room on a platform ledge hanging off the wall
- Player descends and moves along platforms in a Z, facing 2 enemies along the way
- Player exits the room rightward via an opening at the bottom-right of the screen

=== Room 2 (16×14) → right of Room 1 ===
XXXXXXXXXXXXXXXX
X              \
X             >\
X      E       \
X          XXXXX
XXXXX          X
X    E      E  X
X   XXX   XXXXXX
X              X
X       XX     X
\    XXXXX     X
\>             X
\        E   v X
XXXXXXXXXXXX\\\X

- Player enters the room from the bottom-left of the screen and immediately faces an enemy stationed on the ground
- Player has two routes to choose from: ascend up along platforms, or descend at bottom-right

=== Room 3 Path 1 (16×14) → right of Room 2 ===
XXXXXXXXXXXXXXXX
\              X
\>    E        X
\              X
XXXXX   XXXXX  X
X   XDDDX      X
X   XXXXX      X
X              X
X   XXXXXXXXXXXX
X         E    X
XXXXXXXXXXXXX  X
X              X
X v     E      X
X\\\XXXXXXXXXXXX

- Player enters from top-left of the screen and immediately faces a floating enemy and a small pit of spikes
- Player descends the room in a Z pattern, encountering 2 enemies along the way
- Player exits the room downward at the bottom-left of the room

=== Room 3 Path 2 (16x14) → below Room 2 ===
XXXXXXXXXXXX\\\X
X            v X
X              X
X           XXXX
X              X
X        E     X
X       XXX    X
X              X
X    E         X
X   XXX        X
X              \
X             >\
X              \
XXXXXXXXXXXXXXXX

- Player descends into room from top-right of the screen and lands on a platform protruding from the wall
- Player descends down the room, encountering two enemies each stationed on floating platforms
- Player exits the room rightward at the bottom-right corner of the room

=== Room 4 (16×14) → beneath Room 3 Path 1, right of Room 3 Path 2 ===
X\\\XXXXXXXXXXXX
X v            X
X              X
X              X
X              X
X              X
X              X
X              X
X              X
X              X
\              \
\>            >\
\      1       \
XXXXXXXXXXXXXXXX

- Player enters either via bottom-left or top-left depending on which path he chose in room 2
- Player checkpoint located at the bottom-middle of the room
- Player exists the room rightward via a gate at the bottom-right of the room

=== Room 5 (32×14) → right of Room 4 ===
XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX
X                              \
X      E                      >\
X      X   XXX         E       \
X      XDDDXXXXXXX   XXXXX  XXXX
XLXXXXXXXXXX                   X
XL             E               X
XL   E        XXX      E       X
XL        XXXXXXXXXXXXXXXXXXXXLX
XXXXXXXXXXX                   LX
\                    E        LX
\>   XXX    XXX    XXXXX     XXX
\    XXXDDDDXXXDDDDXXXXXDDDDDXXX
XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX

- Player enters the room from the bottom-left of the room and must jump over spikes.
- Room features a gauntlet of many enemies, platforms, and ladders the player must ascend.
- Player exits the room rightward via a gate at the top-right of the screen.
```

## Rules

1. **Standard room size is 16 columns × 14 rows** (matches VIEW_WIDTH=16, VIEW_HEIGHT=14). 
   Non-standard sizes must be noted in the label (e.g. `32×14`).
2. **Spawn placement**: `0` is the start-of-level spawn; use `1`, `2`, `3`… in the order the 
   player reaches each new room for the first time.
3. **One character per object**: Add a notes block after the room to describe each object in
   more detail if needed, e.g., what kind of enemy is intended for a particular `E`.
4. **Match the openings and check the camera handoff.** Align the clear passage on both sides
   of a shared edge. For a horizontal crossing, `CameraRoomTransition` pans in X and holds the
   outgoing camera Y. After `LevelRoomHandler` ends the transition, follow resumes and
   `CameraLimitStage` takes the new room limits immediately. `CameraRoomClamp` clamps the
   new focus, which can move the view vertically in one frame.
   - For the default 14-tile view and rooms at least that tall, use Tiled rows increasing down.
     The camera center ranges from top + 7 to bottom − 7. Prefer equal ranges. Different
     heights can work if both rooms clamp each crossing focus Y to the same value. Overlap
     alone proves little. Check standing, jumping and falling in both directions, including
     the first body overlap. Account for any camera rules or view changes separately.
   - Give the player a visible landing and a clear sightline to the next turn. Sweep the full
     body through the pan to the arrival point (normally two tiles inside the new room).
     Check the floor, ceiling, wall ends and return landing. Adjust room bounds, ledges or
     the opening if the camera centers differ or the player clips a corner.
5. **Entry/exit arrows**: Mark every room transition opening/gate with a direction arrow 
   (`>` `<` `^` `v`) in the cell immediately next to the opening, pointing into the room for
   a room entrance and pointing out of the room for a room exit. Whether an opening is considered
   an entrance or an exit depends on the flow of the level. 
6. **Bottomless pits**: the player must die only after leaving the camera bounds. Put the pit's
   `Death` sensor (`instant=true`) off-screen: its top edge exactly 1.5 tiles below the bottom edge
   of the room, 0.5 tile (16 px) tall, and as wide as the pit. Never put a pit `Death` inside the room.
7. **Spikes are recessed**: there is at least one row of blocks between the spikes and the floor
   around them, i.e. the top of the spikes is at least one row below the top of the adjacent floor.
   Mega Man must never be able to walk straight onto spikes from a floor.
8. **Special floors float**: conveyor belts (and similar special platforms) are separate floating
   platforms. Never make them part of the floor line.
9. **Player spawns** (`0`, `1`, `2`…) stand only on plain solid blocks, never on conveyors, ice,
   crumbling blocks or other special floors. This also applies to the second player: with no
   `player_2` property, slot 1 spawns 1 tile to the right of the spawn, so that tile must be plain
   ground too. If it is not, give the spawn a `player_2` object property that points to a rectangle
   on plain ground, in a layer with no builder (for example `player_slot_spawns`).
10. **Enemy placement accounts for size and behaviour**: read the enemy's body size and movement
    before you place it.
    - Jumpers need clear headroom (jump rise + body height) and a clear runway in their jump
      direction. Examples: BigJumpingJoe needs about 6 tiles of headroom and jumps about 4 tiles
      sideways; Robbit needs about 4.5 tiles of headroom and jumps about 5.5 tiles sideways.
    - Chargers and walkers (BikerKibbo, DrillTankXT, running Mets) need flat floor with no pit.
    - Never place a big or jumping enemy between low platforms.
    - Keep enemies away from the places where Mega Man enters a room (gate, doorway, ladder top,
      drop). After the gate walk-in he must not run straight into an enemy; leave at least 4 tiles
      between the entrance and a ground enemy.
    - Keep enemies out of the reach of hazards (saw swing or rotation radius, spikes, crushers).
      A hazard can destroy the enemy, so the enemy is wasted.
    - An enemy that the player kills and then walks back from (for example to dodge an enemy that
      rolls toward him) spawns again as soon as its spawn rectangle leaves the view and comes back.
      To stop this, give the object a `rearm_margin` property (float, tiles, default `0`): after
      the kill, the spawner re-arms only when the spawn rectangle is that far outside the view. A
      respawn after a death re-arms it at once. This works only for an object with no `spawn_type`.
11. **Outer blocks extend off-screen**: floors, ceilings and outer walls continue past the room
    edges (for example, floors down to the bottom of the map), so no gap shows at the camera edge.
12. **Gauntlet stages** (rooms with a `GauntletMaster`): follow the `gauntlet-stages` skill. In
    short: every room with enemies is a single-screen gauntlet room with a locked horizontal exit;
    hazard-only rooms have no enemies and can be larger than 16×14.
13. **Hazards are attached to blocks and placed on the player's route.** A hazard in a part of the
    room that the player does not need to cross has no effect.
    - **Swinging and rotating saws**: put a 32×32 block on the same rectangle as the `Saw` object
      (the anchor), or put the anchor inside a ceiling or wall block. Never leave a saw hanging
      from empty air. The default pendulum `length` is 3 tiles.
    - **InfernoOven** (`spawn_room` required, one room name only; `direction` up or down): the
      object is a 64×64 marker; the flame is a column 0.5 tile wide and 3 tiles long that starts
      1 tile beyond the marker's facing edge. Either build a post (a 64×64 block on the same
      rectangle plus a 32×32 nozzle block centered on the facing side), or bury the marker 1 tile
      under the terrain so that the flame comes out flush with the surface (a vent). All ovens in
      a room fire together: 1 s cold, 1 s warning, 1 s hot. Do not paint tiles on the post blocks;
      the oven sprite draws them. Reference: `InfernoMan_16x14_v3.tmx`.
14. **Quicksand is recessed**: the top of the sand is at least 1 tile below the top of the blocks
    on each side, as in `DesertMan_16x14_v4.tmx` and `WilyStage1_v2.tmx`. Never put sand level with
    the floor around it.
15. **A `PushableBlock` must not reach a wall that the player needs to push from.** The player pushes
    or shoots the block only from the side they stand on, so a block pushed flush against a wall
    cannot come back. Put a 2×1 block bump on the floor beside the block, between it and the wall.
    The bump stops the block, and it is only 1 tile high, so Mega Man can stand on it and still
    push or shoot the block the other way. Check each direction that the block can travel.
16. **Leave clearance where the player must pass.** Mega Man's body is 1.5 tiles tall, so a 1-tile gap
    stops him, and a jump needs more room than a walk. Leave at least 3 clear tiles above a
    platform, pillar or ledge that the player jumps from or across. Check each gap along the route,
    including the gap between a new object and the objects under or beside it, also when you
    add the object after the route is laid out.
17. **Use an `AbstractBlock` where the art has no wall.** To stop the player from leaving a room
    through the sky, or through a side with no wall in the art, put an `AbstractBlock`
    (`entities/blocks/AbstractBlock.kt`) there, not a plain block. It is invisible, only the
    players collide with it, and the player cannot wall-slide or stand on it. Put it just outside
    the view edge or on the room edge, as wide as the open part. Give it `spawn_type=spawn_now` and
    `cull_out_of_bounds=false` (bool), so that it is always in the world.
18. **Use as few blocks as possible on each screen.** Every block is a body in the world system, so
    fewer blocks in the view make the world update cheaper. The `blocks` objects are invisible: they
    give only the collision shape, not the look. Do not trace the art in small pieces. Use one block
    for each solid mass that the player can touch, and fill the solid parts that the player cannot
    reach (under a floor, inside a wall, behind a closed wall) into the blocks around them or leave
    them empty. A ground column goes down to the room bottom in one block, with no thin strips
    under it. Do not keep a long, thin strip across many other blocks (for example a 16 px strip
    over a full corridor ceiling): cut it into the blocks above or below it, so that each part of
    the ceiling or floor is one block from top to bottom.
19. **A wall that the player can wall-slide on has one smooth face.** Where a vertical face is
    reachable, use one block for the full height of that face. Two blocks stacked on the same face
    make a seam, and the player can catch on it. A step in the wall (a face at a different `x`) is
    not a seam. A short face that the player must not grab (for example the edge of a ceiling
    lip) can take `fixture_labels=no_side_touchie`.
20. **Parts that must persist live by room, with their floors.** This applies when a room is larger than
    one camera view and holds crates, gravity blocks or other parts that must stay. A plain block goes
    about 1 s after it leaves the view, but a crate does not, so the crate falls out of the map. Give
    each floor, wall and platform of such a room these four properties:
    `spawn_type=spawn_room`, `spawn_room=<room>`, `cull_room=<room>` and `cull_out_of_bounds=false` (bool).
    `cull_room` takes one room name, so a block must not span two such rooms: cut it at the room
    border. An entity that culls itself by its spawn room (`GravityBlock`, `PushableBlock`) needs only
    `spawn_type` and `spawn_room`. Example: `room9` of `MoonMan_16x14_v6.tmx`.

## Notes Block Format

After each room grid, add a brief notes block describing room and any special properties.

Example:
```
Notes — Room 2:
  • E (col 5, row 4)  Sniper Joe, facing left
  • E (col 10, row 4) Bat, ceiling-mounted
  • Room property: normal scroll (left→right)
```

## Workflow

### Step 1 — Gather requirements

Ask the user for:

**Scaffold or fill in?** — Ask whether each room should be a bare scaffold (outer border only, 
no interior content) or a filled draft (platforms, enemies, and spawn points placed). A scaffold 
is useful when the user wants to place content themselves in Tiled; a filled draft is useful when 
the user wants a starting point to iterate from.

**Level name** — ask the user to provide a name; present using `temp_<unique_id>`for when the user 
does not want to provide a name.

**Theme** — Ice, fire, factory, desert, cave, underwater, or free-form (no theme). Suggest a theme 
based on the user's input for level name.

**Number of rooms** — Ask the user how many rooms should be generated. The level may be expanded 
with more rooms in later sessions.

**Level-design philosophy:**
Ask the user whether to apply philosophy rules on a room-by-room basis or if the agent should
generate rooms of various philosophies at will (with minimal guidance from the user). A room
can have one or more philosophies applied, or none - none meaning either no edits made to the
room or no content in the room besides the entrance(s)/exit(s) and borders of the room.

| Philosophy            | Description                                                        |
|-----------------------|--------------------------------------------------------------------|
| Linear                | Single horizontal or vertical path                                 |
| Branching             | Diverging paths, some optional or rejoining                        |
| Gauntlet              | Dense enemy patterns, minimal platforming                          |
| Z-pattern             | Platforms arranged so Mega Man traverses the room in a Z           |
| Hill climb/descend    | Room focused on ascending or descending                            |
| Empty                 | No enemies or objects; used as a checkpoint or breather room       |
| Spike corridor        | Narrow passage lined with spikes; tests precise movement           |
| Disappearing blocks   | Platforms appear/vanish in sequence; tests memorization and timing |
| Moving platforms      | Platforms moving over instakill pits; tests jump timing            |
| Obstacle course       | Hazard-focused (spikes, cannons, crushers); few or no enemies      |
| Precision pit         | Tight jumps over instant-death gaps; minimal enemies               |
| Hybrid                | Combines multiple philosophies                                     |

### Step 2 — Draft room grids

Output an `overview.txt` file which highlights the overall level including themes, 
philosophies, etc. Output a draft of each room grid in order from spawn to the end. 
Save each room as a file in a folder structure in the project `temp` folder, i.e.:
```
- Megaman-Maverick
    - temp
        - level_drafts
            - <level_name>
                - overview.txt
                - room1.txt
                - room2.txt
                - room3.txt                
```

### Step 3 — Revise

Prompt for user feedback and revise grids as needed. Repeat until approved.

### Step 4 — Determine Next Step

Prompt the user to answer which step should be taken next.
- Create a new TMX file with the designs
- Edit an existing TMX file with the designs
- Something else (or nothing)...
