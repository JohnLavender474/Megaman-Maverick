# StructureKit v3.1: the read rules

v3.1 = v3 with the generator meter redrawn (owner, 2026-12-12: through the mother_room window it was brown as the
tree and read as a bomb). Nothing else changed; file names and tile ids are v3's.

Draft in `temp/` (#512, branch 078p). Made by Claude Fable 5.2 (an AI model by Anthropic), directed by the developer.
Pictures: `legend_sheet.png` (each role, tinted), `power_story_sheet.png`, `glass_door_sheet.png`,
`depth_compare_sheet.png`. Tiles: `tiles.md`. Every tile of `StructureKit_v3.tsx` has a `role` property (also its
Tiled class); `scripts/check.py` tests the rules (`check_output.txt`).

## Roles (as v2; changes in bold)

| Role (`role`) | The sign | The rule | Never |
|---|---|---|---|
| **SOLID** (`solid`) | Bright frame: yellow metal, light wood, black gaps. A full tile. | Every top you stand on carries the **yellow rail** or a metal plate. A wall ends in a stile, a plinth (`foot_*`, `phf_*`) or a soffit. | Raw board ends; a solid in the dark tones |
| **ONE-WAY** (`oneway`) | A thin lip with **green pass lights** over an **open truss**. | See-through = jump-through. Ends: `ow_l` / `ow_r` in the air, `ow_wall_*` on a wall, **`ow_pod_*` under a wall-mounted pod**. | Boards under the lip |
| **CLIMB** (`climb`) | Ladder; the bright twisted cable vine (vine_r4). | A climbable vine hangs from an anchor: **`limb_vine`** (a limb with a trellis bar), **`trellis`** (under a ceiling or the canopy), or trees_r2's wall anchors. | Bright cords on scenery |
| **HAZARD** (`hazard`) | Grey saw teeth on a striped base. | The stripe means "this hurts". | Stripes as decoration |
| **BACKGROUND** (`background`) | **The back plane: `794100` boards with `503000` seams and shade, olive `8A8A00` only as the lit edge of a part that stands proud, black for gaps and cast shadows.** Dark red roofs, black-tinted glass. | No yellow metal, no light or mid wood. **Small green lights, LEDs and instrument faces are allowed (at most 56 px of a tile; the generator meter's top row: 128, v3.1).** You walk in front of it. | A lit line along a flat top (it would read as a ledge) |
| **FOREGROUND** (`foreground`) | Black-edged, 4 px, dark brown. | Posts and one beam along the top of the view. | Anything wider |
| **TRIM** (`trim`) | A small bright fitting on a solid, or an overlay: lamp, brace, pulley, **nest pod, socket plate (`wsock_*`)**. | It has no flat top. A socket plate is an overlay on a wall tile; the others sit in a cell without a block. | A wide flat bright shape |

Nature (`can_*`, `trunk_*`, `limb_*`, role `background`): the canopy keeps Ansimuz's leaf tones; **trunks and limbs
are one tone darker than the stage's trunks** (`794100` / `503000`), so that the brightest trunk tile is darker than
the darkest solid (v2's weak spot; `check_output.txt`). A limb has no lit top edge. You stand only on yellow rail or
on grass.

## Depth (v3; after Ansimuz's pipe_forest tiles)

Light comes from the top left. Compare `depth_compare_sheet.png`.

1. **Every board and plate is beveled**: a lit left / top edge, the body, a shade right / bottom edge, then a black
   gap. Boards are 8 px (v2: 4 px lines). Big frames (windows, doors) have a 2 px bevel, as his big blocks.
2. **A part that stands proud casts a shadow**: the 2 px below a rail, a sill, a lintel, a strap or an eave, and the
   2 px right of a stile or a post, go one tone down (`shade()` in `scripts/kit1.py`).
3. **Openings have a reveal**: a black line, then a shadowed band on the top and left inside (glass: dark green;
   bays: black).
4. **The back plane is darker and softer**: background boards use `503000` seams, black only where a shadow falls.
   Right under a ceiling, a beam or an eave use `back_sh`, `bg_wall_sh_l`, `bg_wall_sh_r`.
5. **Overlap**: an eave overhangs its wall (facade walls are inset 3 px), a sill is wider than its window, a
   threshold is wider than its door.

## Buildings

- **Roofs** (background). Three kinds, all with thickness (metal edge, two rows of plank, the underside in black) and
  a cast shadow on the wall: `bg_pk_l bg_pk_r` (peak, 2 wide), `bg_up_a bg_up_b bg_dn_a bg_dn_b` (gable, slope 1:2,
  4 wide), `bg_roof_l bg_roof_m.. bg_roof_r` (seen from the front, any width: sheds, wings, walkway covers).
  The booth roof of the play layer is `roof_*` (walkable). v2's sawtooth roof is gone (its ids are the gable now).
- **Doors are shut glass doors** (owner, 2026-12-12): 2 tiles wide or more, a frame with a slide rail and a **red
  lock lamp**, pull bars, a kick rail, a threshold, and **black-tinted glass: one flat color `00262D` with thin sheen
  streaks `105C68`**. No dark opening, so nothing reads as an entrance. Background: `bg_gdoor_tl [tm..] tr` /
  `[ml mm.. mr]` / `bl [bm..] br` (2 or 3 high, 2 or more wide). Solid wall: `door_tl door_tr` / `[door_ml door_mr]` /
  `door2_bl door2_br`. Keep the glass clean: nothing may be drawn on it in a map, so that the game can draw grey
  reflections over the `00262D` area (the mockups show a static mock; `glass_door_sheet.png`).
- Where a door would read worse, use a wall panel: `bg_shutter_t` / `bg_shutter_b` (a closed roller shutter, 1 wide),
  `bg_gvent` (a louvre).
- **Windows have frames**: lintel, jambs, a sill that stands proud, a shadowed reveal, glass with a glint.
  `win_*` (2 wide, lit green), `win_s` and `back_win` (1 tile, black-tinted), `back_win_lit` (lit: the building is
  plugged in). A window onto the forest is a **bay**: `bay_tl bay_t bay_tr / bay_l (bay_c) bay_r / bay_bl bay_b
  bay_br`, any size from 2 x 2, with `bay_c` (a pane with a glint) and the mullions `bay_mv`, `bay_mh`, `bay_mx`.
  Never leave a hole in a wall without a bay frame.
- A doorway the player really walks through is still an opening in a solid wall under `soffit_lamp` (module 6).

## The whole stage is in the woods

Every room has the forest background and the canopy: `can_*` in a layer in front (outdoor rooms), or behind the back
wall, seen through bays (indoor rooms). No sky, no hills. Sky may show only through a gap where trees were felled, and
only if the owner asks for a clearing.

## The tree-power story (why the vines are wires)

The facility runs on tree power (THEME.md). The art tells it without text, with five pieces. Picture:
`power_story_sheet.png`.

| # | Piece | Tiles | Rule |
|---|---|---|---|
| 1 | **Generator tree** | `gen_tl gen_tr` / `gen_bl gen_br` on `trunk_l trunk_r`, `trunk_strap_*` above and below | A meter **bolted to** the trunk (v3.1): a steel box (`3C3C3C` body, `A0A0A0` lit bevel) on four olive bracket ears; a big white fan dial with a red and a green zone and a red needle (it trembles), three lamps (green, green, amber: it blinks), a bolt plate, a bar meter, a socket strip. The dial is the brightest thing on the tree; the box is grey, never brown (bark) and never yellow (a solid). One or two per screen at most. Through a bay, place the trunk so that the dial (the left 2/3 of the box) is inside the opening |
| 2 | **Grown wiring** | `tray_v tray_h tray_dr tray_dl tray_ur tray_ul`; exits of the meter: `gen_bl` (down, always), `gen_br_on` (second plug, down), `gen_tr_up` (up) | The cable-vine in a tray: a blue and a green strand (the cords of the climbable vine, in trees_r2's decorative colors: dark, thin, no shine, never climbable). Every tray starts at a meter or comes out of the canopy, and ends in a plug. Pin trays to bark, boards or posts; free spans go through the canopy |
| 3 | **Plugged in** | `plug_dn plug_r plug_l plug_dr plug_dl` + the socket on the thing: `sock_l sock_r` (background), `wsock_l wsock_r` (overlay on a solid wall); `lamp_cord`; pods under `plug_dn` | Every machine, nest pod, lamp and lit building shows where its vine plugs in: a grey plug, a socket plate, a **green LED = live**. A building with `back_win_lit` has a plug |
| 4 | **Unplugged slack = climbable** | vine_r4 under `limb_vine` or `trellis` | The bright, leafy vine that hangs free, plug dangling, is the one you climb |
| 5 | **Empty socket** | `sock_off` (on a trunk, a post, a back wall), `wsock_off` (on a solid wall) | Two slots and a **dark LED**, within 2 tiles of the dangling plug of each climbable vine: that is where the vine would go |

Color code of the story: blue + green = the vine (bright on the climbable one, dark in trays); green light = power
is on (meter lights, LEDs, lit windows, lamps, pass lights); red lamp = locked (doors); grey = plugs.

## Layers

`far` (what shows through a bay: canopy, trunks) -> `bg` -> `bg2` (trays, plugs, sockets, beacons over `bg`) ->
play (`tiles1`) -> `trim` (overlays over `tiles1`) -> sprites -> the mud -> `fg` and the front canopy (`tiles0`).
A block object covers every `solid` cell, a one-way platform object every run of `oneway` cells, a ladder object
every run of `climb` cells; nothing else gets an object.

## Open points

1. Ansimuz's own thin trunks in the forest background are brighter than the kit's trunks. They read as far away by
   their size (1 tile wide, behind everything); if they confuse, the background needs a darker copy (not done:
   it is a repo asset).
2. The generator meter is the brightest background piece (white dial, grey steel box; v3.1). `check.py` holds its top
   row (`gen_tl`, `gen_tr`, `gen_tr_up` and their frames) to a limit of its own (128 px of white, grey and green per
   tile; the other background tiles: 56) and leaves it out of the background's mean luminance. It has no yellow and
   no lit ledge; watch in play whether anyone tries to stand on it.
3. Draw order of `tiles0` against sprites and the mud is not checked in the game (v1 exception 5).
