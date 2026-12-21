# StructureKit v3 in Tiled: terrain sets and stamps

`StructureKit_v3.tsx` holds six terrain sets (`<wangsets>`, Tiled 1.10 format) and three tile animations (the
generator meter). **It was written and validated by script, not opened in Tiled (no Tiled on this machine).**
`scripts/validate_tsx.py` -> `tsx_validation.txt` checks the XML, every tile, every wangid (8 values, corner sets on the
corner positions, edge sets on the edge positions), compares the elements and attributes with a .tsx that Tiled saved
in this repo (`RumblecadeFactory.tsx`), lists the shapes each set lacks and simulates the terrain brush on 300 random
areas per corner set. Open the file once and try each set before use.

What the validation found and fixed: **the "Floor (deck)" set had no bottom row** (a floor that did not run to the
map bottom found no tile for 23% of its cells). v3 adds `phf_l phf_m phf_r`; the brush now resolves 97% (the rest are
inner corners and two masses that touch at a corner).

## Setup

1. Copy `StructureKit_v3.png` and `.tsx` to `assets/tiled_maps/png` and `tsx`, fix the image path, add the tileset
   to the map (the grids name tile ids, gid = id + first gid).
2. Layers as `kit_rules.md` "Layers". Then draw the block, one-way and ladder objects.

## Terrain sets

| Set | Type | Use | Tiles | Shapes missing |
|---|---|---|---|---|
| **Mass, standing (plinth)** | corner | Walls, thick platforms, towers, stairs | `cap_*` / `pv_l pv pv_r` / `foot_*` + `in_*` | two masses that touch only at a corner |
| **Mass, hanging (soffit)** | corner | Ceilings, door headers, hanging blocks | as above with `soffit_*` below | same |
| **Floor (deck)** | corner | Floors, cribs | `deck_*` / `ph_l ph ph_r` / **`phf_*`** | inner corners (use "Mass, standing" for a stepped floor) |
| **Background facade** | corner | The wall box of a background building | `bg_roof_*` / `bg_wall_l back bg_wall_r` / `bg_base_*` | inner corners (buildings are boxes; join two boxes for an L) |
| **Lines (beams and posts)** | edge | 1-thick platforms, posts, frames | `beam_*`, `post_*`, `node`, `node_*` | none |
| **Catwalk (one-way)** | edge | One-way spans | `ow_l ow_m ow_r` | vertical shapes (a catwalk is a row) |

Paint corner sets over the *corners* of the area (smallest shape 2 x 2), edge sets along the *edges between tiles*.
The mockups were laid by `Room.mass()` (`scripts/scene.py`), which uses the same table; `check.py` compares the two on
400 random masses.

## After the brush: pieces placed by hand

| Want | Do |
|---|---|
| Rhythm on long runs | every 3rd or 4th tile: `beam_m2`, `post_collar`, `deck_clamp`, `ow_sup` (on a `strut` or `hang` rods) |
| Heroes, one or two per screen | `emblem_*`, `sign_*`, `win_*`, a glass door, `vent`, `lamp` |
| **A background building** | wall box by the facade set; then the roof: replace the roof row by `bg_pk_l bg_pk_r` (2 wide) or `bg_up_a bg_up_b bg_dn_a bg_dn_b` (4 wide), or keep `bg_roof_*` (any width); the wall row under a `bg_roof_*` becomes `bg_wall_sh_l back_sh.. bg_wall_sh_r`; windows `back_win` / `back_win_lit`; a door `bg_gdoor_*` (2 x 2 or larger); `bg_shutter_*` or `bg_gvent` where a door reads worse |
| **A glass door** | background: `bg_gdoor_tl [tm] tr` / `[ml mm mr]` / `bl [bm] br`. Solid: `door_tl door_tr` / `[door_ml door_mr]` / `door2_bl door2_br`. Nothing on the glass |
| **A bay (a window onto the forest)** | cut the wall, frame the hole with the 9 `bay_*` tiles, put canopy and trunks in a layer behind the wall |
| **A generator tree** | `trunk_*` column pair; `gen_tl gen_tr` over `gen_bl gen_br`; `trunk_strap_*` above and below; continue each exit with `tray_*` to a `plug_*` (`kit_rules.md`) |
| **A plug** | `plug_dn` over a pod, a lamp or a machine; `plug_r` / `plug_dr` left of a thing with `sock_l` (background) or `wsock_l` (overlay on a solid); mirrored `plug_l` / `plug_dl` with `sock_r` / `wsock_r` |
| **A climbable vine** | vine_r4 under `limb_vine` (limb: `limb_end_l limb_vine limb_run.. limb_root_r` at a trunk) or under `trellis`; an empty socket `sock_off` / `wsock_off` within 2 tiles of its plug |
| **A nest pod** | `pod_on` / `pod_off` on a catwalk or deck with `plug_dn` over it; at a wall: `pod_l_*` (wall on its left) over `ow_pod_l`, `pod_r_*` over `ow_pod_r` |
| **The canopy** | `can_0a can_0b` / `can_1a can_1b` / `can_2a can_2b` repeat (2 across, 3 down); end the mass with row 2, then `can_f0*`, `can_f1*` (fringe). Columns alternate a, b by map column |
| A doorway to walk through, a room gate, stairs, a ladder, a pier in mud, a checkpoint, an arena, a foreground frame, a hazard | as v2 (`modules_sheet.png`) |

## Limits

- The corner sets have no tile for two masses that touch only at a corner.
- `block1`, `ow_1`, `crate` are single stamps.
- Roofs, doors, bays, the generator and the canopy are stamps of fixed shape, not terrain sets.
- The three animations (`gen_tl`, `gen_tr`, `gen_tr_up`: 4 steps of 600 ms) need the game to play Tiled tile
  animations in that layer; if it does not, the meter stands still (it still reads).
