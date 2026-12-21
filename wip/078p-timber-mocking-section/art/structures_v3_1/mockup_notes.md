# Mockups of the new rooms with kit v3: notes for the level designer

Pictures in `mockups/`: `<room>_2x.png`, `_4x.png`, `_debug_2x.png` (roles tinted), `_grid_4x.png` (tile ids),
`_before_after.png` (v2 over v3), and `grids/<room>.md` (tile ids per layer). GIFs in `gifs/`. Geometry:
`layout2/layout.txt`; `scripts/check.py` proves for each room that the solid art covers exactly the layout's block
cells, the one-way art its `-` cells and the vine art its `V` cells. Mockups only: no TMX and no repo asset changed.

Collision: **one change, as in v2** (room15: 5 block cells for the sign gantry, cols 10-13 row 2 and col 10 row 3).
The perch fix in mother_room needs no collision change.

## All four rooms

- **Woods only.** The forest background everywhere; the canopy is kit tiles (`can_*`): in front in room14, behind the
  back wall (seen through the bays) in mother_room and room15. No sunset, no hills.
- **Trunks are kit tiles** (`trunk_*`), one tone darker than the stage's trunks: scenery.
- **Mud** is `Mud/` (the Water_v2 layout), opaque, in its three NES colors; waders show as a dark silhouette under
  the surface. Lily pads are `LilyPad/still.png` (light body).
- **Stand-ins that remain** (entity drafts, not tiles): Mega Man, MockingByte, Bat, HealthBulb and the Gate (game
  sprites); the SinkingLog (bayou_r1), the cable vine (vine_r4), trees_r2's wall anchor `anchor_r` for S5's vine,
  the Mother, her nest and the puddle (mother_r2), theme_bridge's 2-wide nest pod and collar on the S6 tree.

## room14, S1-S3 (cols 0-55)

| # | What the mockup does |
|---|---|
| 1 | **Generator tree at cols 3-4** beside the gatehouse: the meter at rows 6-7, collars at rows 4 and 9. One cable-vine leaves down and plugs into the gatehouse wall (`plug_dl` at (3, 8), `wsock_r` on (1, 8)): it feeds the lamp over the gate. One goes up the trunk into the canopy |
| 2 | **The canopy is the cable loft**: vines drop out of it to the booth (col 16), the mill (col 26) and the workshop (col 35) and plug into a socket on each (`plug_dr` + `sock_l`); three lamps hang on theirs (cols 9, 22, 51). Every building with a plug has lit windows |
| 3 | **Far walkway** (background, row 7): a peak-roof booth, the **mill** (a gabled tower with the emblem and a shut glass door, two wings under front roofs), a gabled workshop with a glass door, a silo. v2's sawtooth roof and 1-wide dark doors are gone |
| 4 | The roofed gate over the first bank, the crib banks of the log pond, the secret one-way catwalk on hanger rods: as v2, in the v3 tiles |
| 5 | Foreground posts at cols 8 and 21 (both stand in mud) |

## room14, S6 (cols 82-117)

| # | What the mockup does |
|---|---|
| 1 | **The pump house** (solid, cols 84-90): window, chevron bay, a shut glass door (cols 87-88, rows 8-9), vent, small emblem |
| 2 | **Generator tree at cols 91-92**: meter at rows 5-6. Its plug feeds the pump house (`plug_dl` at (91, 7) into `wsock_r` on (90, 7)); the gland on top feeds the nest pod on the tree |
| 3 | **S5's vine** (col 83) hangs on the pump house wall; an **empty socket** `wsock_off` is on the wall at (84, 8), one tile from its dangling plug |
| 4 | **S6's vine** (col 104) hangs under `limb_vine` (limb `limb_end_l limb_vine limb_root_r` at row 2 of the trunk at cols 106-107); an **empty socket** `sock_off` is on that trunk at (106, 8) |
| 5 | The hard-mode nest is the kit pod `pod_on` on the catwalk at (112, 2), with `plug_dn` over it and a vine from the canopy |
| 6 | A gabled stilt house with a glass door and a silo in the pond (background), plugged in from the canopy |

## mother_room

| # | What the mockup does |
|---|---|
| 1 | **Perch fix.** The nest pods are `pod_l_on` (1, 8) and `pod_r_off` (14, 8), bolted to the wall cells over the gates ((0, 8) and (15, 8), `ar_gate_*`). The perch ends below them are `ow_pod_l` / `ow_pod_r`: two clamps hold the lip to the pod's feet, and the lip stops 1 px short of the gate. So each perch hangs on a wall cell (through the pod) and on its strut, not on a gate cell. No collision change |
| 2 | **Framed bays** (cols 2-4 and 11-13, rows 2-6): lintel, jambs, a proud sill, a shadowed reveal, a glint. Left: the forest and the canopy. Right: a **generator tree** (its meter at rows 4-5) |
| 3 | **Cable-vines come down both side walls** (cols 1 and 14, rows 1-6) from the ceiling's light channel and plug into the pods (`plug_dn` at row 7). Two lamps hang on theirs beside the nest |
| 4 | **A shut glass door** 4 wide and 3 high (cols 6-9, rows 9-11) under the dim emblem. **Reflection mock**: Mega Man stands in front of it; his flat grey silhouette lies on the glass, 6 px to his left, under the sheen |
| 5 | Back wall with depth: shadow under the ceiling, pilasters at cols 5 and 10, a dado rail, horizontal boards below |

## room15

| # | What the mockup does |
|---|---|
| 1 | **Under the canopy**: two framed bays (cols 3-6 and 8-11, rows 4-7) show the forest and the canopy fringe; the left one shows a generator tree. No sunset |
| 2 | **A shut glass door** 3 wide and 3 high (cols 8-10, rows 9-11) behind the checkpoint, with the **reflection mock** of Mega Man; beacons at cols 7 and 11 |
| 3 | A cable-vine runs up the wall over the left bay (col 5, rows 1-3) to the ceiling; two lamps hang on theirs |
| 4 | The sign gantry, the exit tower with the emblem, the entry tower, the log racks: as v2, in the v3 tiles |

## Proposals (not drawn)

- room14 S1: a second generator tree before S3 (cols 43-44) if the level designer wants the story repeated per screen.
- mother_room: if the fight needs the back wall calmer, drop the two lamps or the pilasters first.
