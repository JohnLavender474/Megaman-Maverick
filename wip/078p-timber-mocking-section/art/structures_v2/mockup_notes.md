# Mockups of the new rooms: notes for the level designer

Pictures in `mockups/`: `<room>_2x.png`, `_4x.png`, `_debug_2x.png` (roles tinted), `_grid_4x.png` (tile ids over the
picture), and `grids/<room>.md` (tile ids per layer). Geometry: `layout2/layout.txt`. `scripts/check.py` proves for
each room that the solid art covers exactly the layout's block cells, the one-way art its `-` cells and the vine art
its `V` cells (`check_output.txt`). Mockups only: no TMX and no repo asset changed.

Real sprites: Mega Man (`Megaman_v3`), MockingByte, Bat, HealthBulb, the `Gate` (drawn at its game size 2 x 3 tiles).
Drafts in their current colors: bayou_r1 (mud and lily pad recolored to the stage's browns as theme_bridge did), the
SinkingLog, vine_r4, trees_r2's anchors, the Mother and her nest (mother_r2), theme_bridge's nest pod. The canopy is
the live canopy of room1; the forest background is the stage's.

## One collision change in all four rooms

| Room | Change | Why |
|---|---|---|
| room15 | **5 block cells added**: cols 10-13 row 2 and col 10 row 3 | A gantry for the TIMBER sign beside the exit gate. A bright sign must be a solid (read rule), and the 2-wide gate tower cannot hold a 3-tile sign. The cells are 8 tiles above the floor: no jump reaches them. If you want no new block, put `sign_l sign_m sign_r` in the ceiling row 0 at cols 11-13 instead |

Everything else keeps layout2's cells. The notes below are art choices on top of them, and proposals.

## room14, S1-S3 (cols 0-55)

| # | What the mockup does | Why |
|---|---|---|
| 1 | **Three grounds.** Cols 0-22 natural banks (grass cap). Cols 23-41, the pit of the sinking logs, is the mill's **log pond**: banks and floor are timber cribs with a deck top (`deck_*`, `ph`, `biglog`). Cols 42-55 natural again | The yellow rail marks the two landing banks between three pools; the place becomes "the mud and the stilts" of THEME.md's tour; nature and town side by side |
| 2 | The pond's floor (row 13, cols 27-36) and its two 1-deep steps (cols 26 and 37, row 12) show their rail under the mud | layout2 wants a visible floor under 2-deep mud |
| 3 | **Gatehouse** over the room13 gate (cols 0-1, rows 0-8: emblem, window, way plate, lamp) and a 2-tile deck sill under it | The entry is the first gate frame; the way plate points on |
| 4 | **The second gate frame is background**: a roofed lych gate over the first bank (cols 11-14, rows 4-11) | A gate you walk through cannot have solid posts, and a non-solid piece must be dark (read rule). Proposal if you want a bright gate here: make its header a block at row 5 or higher (5 tiles above the bank, above every jump) and keep the posts background |
| 5 | **Far walkway** (background) at row 7, cols 16-41, on stilts that stand in the mud, with a booth, the mill (emblem, sawtooth roof), a workshop and a silo | "Plank walkways on stilts" without a second route over the lessons: a real walkway over the 8-wide wade or the log pit would let players skip S1 and S2. If playtests show players jumping for it, move it up one row |
| 6 | **The secret platform** (cols 46-48, row 7) is a one-way catwalk on two hanger rods from the canopy | It hangs clear of pad 2 below it, and it shows the one-way look before S6 needs it |
| 7 | Two foreground posts (cols 5 and 21, the second stands in the mud) | Depth; 4 px wide, and neither stands in front of a landing bank |
| 8 | SinkingLogs at cols 27-29 and 32-34 with their top 4 NES px above the mud; LilyPads at cols 43, 46, 49, 52 on the surface | As `bayou_terrain.md`; layout.txt draws them one row up |

Proposals (not drawn, collision changes):

- **Make the crib banks 4 tiles wide** instead of 3: a deck reads best with its clamp between two plain tiles on
  each side of the end caps. It moves the logs or the pool edges by one tile, so check it against `layout2/jumps.md`.
- **A solid pier in the wade** (col 19, rows 9-10, `post_mid` over `post_mud`) would give S1 a wall to wade round
  and show the pier-in-mud piece in play. Only if the lesson "mud is slow" wants an obstacle.

Open read points: the lily pads (olive on brown) are the weakest read of the section at 1x; a lighter pad belongs to
the bayou art round.

## room14, S6 (cols 82-117: the end of S5, S6, the start of S7)

| # | What the mockup does | Why |
|---|---|---|
| 1 | **The cliff (cols 84-90, rows 5-9) is a building**: the pump house, with a rail top, a window, a chevron bay, a floor line, a vent and a small emblem | A 7 x 5 solid is the best place in the room for a designed structure; its faces stay flat for wall slides and for the gator's wheel (rule 19) |
| 2 | S5's vine (col 83, rows 5-9) hangs on the pump house wall: `top_wall_r` + trees_r2's `anchor_r` on the wall tile (84, 5) | The climbable-vine rule: a vine needs an anchor |
| 3 | S6's vine (col 104, rows 3-8) hangs under a **limb** (`branch_end_over`, `branch_vine`, `branch_run`, `join_l_over`, row 2) of a trunk on cols 106-107 that stands on the middle bank | The branch anchor. The trunk and the limb are new decoration (no body); the bank under it stays natural ground |
| 4 | **The canopy path** (cols 105-113, row 3) is a one-way catwalk on hanger rods at cols 105, 109, 113 | Same look as the S3 secret: the player knows it is jump-through. The vine's top (row 3) is level with the lip, so you step off the vine onto it |
| 5 | Nest `N` (col 92, row 2) is theme_bridge's pod on a collar at the top of a cypress (trunk cols 91-92, base in the mud); the hard-mode nest `Q` (col 112) is a compact pod on the catwalk | The trunk is 2 tiles wide, so it takes col 91 too (scenery, no body) |
| 6 | The stump (col 116, rows 8-9) is a solid post: `post_cap` over `post_base` | A wall column of height 2; the gator's wall |
| 7 | A stilt house and a silo stand in the pond (background, cols 94-101) | The village goes on behind the fight; the MockingByte flies in front of it |

Proposal: the catwalk's left end (col 105) could be `ow_wall_l` on the trunk if the trunk moves to cols 103-104;
today the vine hangs there.

## mother_room

| # | What the mockup does | Why |
|---|---|---|
| 1 | **Arena frame**: `ar_corner_*`, `ar_top` with the crest (half saw) over the nest, `ar_wall_*` with a light channel, `ar_gate_*` over both gates; floor deck with clamps over a course of log ends | "Solid canopy ceiling" becomes the nesting station of THEME.md: a built room |
| 2 | **Perches**: `ow_wall_l ow_m ow_r` (cols 1-3) and `ow_l ow_m ow_wall_r` (cols 12-14), row 9, each on one strut (cols 3 and 12, background) | Jump-through must read at once; same catwalk as room14 |
| 3 | **Nests at the wall ends**: a compact pod (16 x 20 px, a mock sprite, `pod_s()` in `rooms.py`) on cols 1 and 14, standing on the perch | theme_bridge's pod is 2 tiles wide and would take col 2, where `mother.md` wants the player to stand |
| 4 | **The great nest** (mother_r2's art, cols 6-9) sits in a background cradle (`bg_deck_*`, cols 5-10, row 4) on two hanger rods | `mother.md`: the nest branch is decor, not a block |
| 5 | Back wall (`back`, posts under the clamps, dado, lower boards) with two open bays on the forest (cols 2-3 and 12-13, rows 3-6) and the dim emblem (cols 7-8, rows 6-7) | Her light body pops on the dark wall; the bays keep the bayou in view |
| 6 | The puddle is `poop_puddle_full` as an example; the right perch shows an empty pod | The arena starts with no bytes |

Point for you: **the perches' wall ends are gate cells, not wall cells** (the gates fill rows 9-11 at cols 0 and 15).
The bracket of `ow_wall_*` meets the closed gate. It reads well in the mockup; if the gate's open state shows during
the fight's exit, the left bracket hangs on nothing for a moment. A wall 1 tile thicker (arena 14 wide inside) would
cure it, at the cost of floor width that `mother.md` counts on (14 tiles), so it is not drawn.

## room15

| # | What the mockup does | Why |
|---|---|---|
| 1 | **The gate with the TIMBER sign**: a gantry (node, sign, node, pendant) beside the exit tower; the tower carries the big emblem, a way plate and a lamp over the gate | See the collision change above |
| 2 | **Checkpoint**: `deck_check` on cols 8 and 9 (spawn `9` and player 2), two background beacons at cols 7 and 10 | The plate is solid, so it may be bright; the beacons follow the background rule |
| 3 | The back wall has two open bays (cols 5-7 and 9-11, rows 4-7) on the **sunset** of the felling yard; log racks behind the floor | THEME.md's tour stop 4. The sky is theme_bridge's `sky()` as a stand-in; in the game it needs a background that changes at the pan into room15 (levels.md "Hide each background change") |
| 4 | Entry tower with a window and a way plate; pendant lamps | The hall is a breather: calm, two heroes (sign, emblem) |

## Every room: build notes

- Layers: `grids/*.md` names `play` (`tiles1`), `bg` and `bg2` (two layers behind the play layer; `bg2` is drawn over
  `bg`), `trim` (in `tiles1`), `fg` (in front of the sprites). Rooms that use `bg2`: mother_room, room15.
- Block objects: one per mass as layout2 says; the kit adds no body anywhere else. Background, foreground and trim
  cells stay outside every block.
- Ladders and hazards: layout2 has none in these rooms, so the mockups show none; both are on `legend_sheet.png`.
