# StructureKit v2 in Tiled: terrain sets and stamps

`StructureKit_v2.tsx` holds six terrain sets (Tiled 1.10 format, `<wangsets>`). **They were written by script and
checked by script (`check.py`), but not opened in Tiled: this machine has no Tiled.** Open the .tsx once and try each
set before relying on it. The picture of every shape below is `modules_sheet.png`; every legal join is in
`seam_matrix.png` and `scripts/joins.py`.

## Setup

1. Copy `StructureKit_v2.png` and `.tsx` to `assets/tiled_maps/png` and `tsx`, fix the image path, add the tileset to
   the map (after the cave tiles; the grids name tile ids, gid = id + first gid).
2. Paint `solid`, `oneway`, `climb`, `hazard` and `trim` tiles in `tiles1`, `background` tiles in a layer behind it,
   `foreground` tiles in a layer in front of the sprites. Then draw the block, one-way and ladder objects over them.

## Terrain sets

| Set | Type | Use | Tiles |
|---|---|---|---|
| **Mass, standing (plinth)** | corner | Walls, thick platforms, towers, stairs, anything 2 or more tiles thick that stands on the ground | `cap_l cap_m cap_r` / `pv_l pv pv_r` / `foot_l foot_m foot_r` + inner corners `in_tl in_tr in_bl in_br` |
| **Mass, hanging (soffit)** | corner | Ceilings, door headers, walls over a gate, hanging blocks | as above with `soffit_l soffit_m soffit_r` as the bottom row |
| **Floor (deck)** | corner | Floors that run to the map bottom, cribs | `deck_l deck_m deck_r` / `ph_l ph ph_r` |
| **Background facade** | corner | Buildings behind the play layer | `bg_roof_l bg_roof_m bg_roof_r` / `bg_wall_l back bg_wall_r` / `bg_base_l bg_base bg_base_r` |
| **Lines (beams and posts)** | edge | 1-thick platforms, 1-wide posts, frames | `beam_l beam_m beam_r`, `post_cap post_mid post_base`, `node` and `node_*` (the node for each corner and T: same pixels, one tile per shape, because a tile can hold one terrain id) |
| **Catwalk (one-way)** | edge | One-way spans | `ow_l ow_m ow_r` |

How to paint:

- **Corner sets:** pick the set, pick the Terrain Brush, drag over the *corners* of the area. The smallest shape is
  2 x 2 (one corner). The ring of edge tiles comes by itself; an L or a stair gets its inner corners.
- **Edge sets:** drag along the *edges between tiles* in the direction of the member: along a row for a beam or a
  catwalk, down a column for a post. Where a post meets a beam the node appears.
- A mass that is 1 tile thick somewhere is a line there: paint that part with "Lines".
- The mockups were laid by `Room.mass()` in `scripts/scene.py`, which uses the same table; `check.py` compares the
  two on 400 random masses.

## After the brush: pieces placed by hand

| Want | Do |
|---|---|
| Rhythm on long runs | every 3rd or 4th tile: `beam_m2`, `post_collar`, `deck_clamp`, `ow_sup` (with a `strut` under it or `hang` rods over it) |
| A floor line in a tall wall | a row of `pvb_l pvb pvb_r` |
| A bay with a pattern | `cha chb` (chevron), `ph` (foundation), `biglog` / `logs` / `stack` (lumber) |
| Heroes, one or two per screen | `emblem_*` (2x2), `emblem_s`, `sign_l sign_m sign_r` on a beam, `win_*`, `door_tl door_tr` over `door2_bl door2_br`, `vent`, `lamp` |
| A doorway (2 tiles of clearance) | cut 2 rows out of the wall; over it `soffit_lamp` (and `soffit_m` for wider doors); beside it `way_r` / `way_l`; behind it `back` / `back_h` |
| A room gate | the wall over the gate ends in `soffit_lamp`; a `way_*` plate one row up; the `Gate` object below |
| 2-tile stair treads | `step_r` (climbs to the right) or `step_l` on the tread's last tile |
| A catwalk that ends on a wall or a solid | `ow_wall_l` (wall on its left) / `ow_wall_r`, never a bare `ow_m` against boards |
| A ladder | `ladder` cells; the top cell is `ladder_top` (beside or through a solid top) or `ladder_ow` (through a catwalk) |
| A pier in mud | `post_mud` (solid) or `stilt_mud` / `strut_mud` (background), in the cell above the mud surface |
| A checkpoint | `deck_check` on the spawn's tile and on the next one (player 2); `check_t` over `check_b` beside them, behind |
| An arena | `ar_corner_tl ar_top.. crest_l crest_r ..ar_top ar_corner_tr`; walls `ar_wall_l` / `ar_wall_r`; over each gate `ar_gate_l` / `ar_gate_r`; perches `ow_wall_l ow_m ow_r` and `ow_l ow_m ow_wall_r`; back wall `back`, `back_post`, `back_rail`, `back_h`, `bg_emblem_*` |
| Background buildings | the three stamps `small` 3x3, `medium` 4x4, `large` 8x6 (`facade()` in `scripts/rooms.py`, tile rows in `grids/room14_s1-3.md`), on a `bg_deck_*` walkway with `stilt_*` legs and `bgrail_*` |
| A foreground frame | `fg_node` over `fg_post` (a `fg_post_band` every 3 or 4 tiles) over `fg_post_base`; `fg_beam` only along the top of the view |
| A hazard | `saw_up` in a floor between `deck_r` and `deck_l`, `saw_dn` under a ceiling between `soffit_r` and `soffit_l`; a warning tile only right beside it |

## Limits

- The corner sets have no tile for two masses that touch only at a corner; keep masses apart or joined by an edge.
- `block1` (one-tile block), `ow_1` (one-tile catwalk), `crate` are single stamps, not part of a set.
- The floor set has no bottom row and no inner corners: a floor runs to the map bottom; for a stepped floor use
  "Mass, standing" or place `in_*` by hand (their boards are vertical).
