# StructureKit v2: the read rules

Draft in `temp/` (#512, branch 078p). Made by Claude Fable 5.2 (an AI model by Anthropic), directed by the developer.
Picture: `legend_sheet.png` (each rule, with the same picture tinted by role). Tiles: `tiles.md`. Every tile of
`StructureKit_v2.tsx` has a `role` property (and the same word as its Tiled class); `scripts/check.py` tests the rules.

The player must tell five things apart at a glance. Each has one sign that nothing else may wear.

| Role (`role`) | The sign | The rule | Never |
|---|---|---|---|
| **SOLID** (`solid`) | Bright frame: yellow metal, light wood, black gaps between parts. A full tile. | Every top you can stand on carries the **yellow rail** (8 rows on a mass: `cap_*`, `deck_*`; 4 rows on a beam) or a metal plate (`node`, `post_cap`). A wall ends in a stile (side), a plinth (`foot_*`, on ground) or a soffit (`soffit_*`, hanging). | Raw board ends; a solid drawn in the dark tones |
| **ONE-WAY** (`oneway`) | A thin lip with **green pass lights** over an **open truss**: you see the background through it. | See-through = jump-through. Ends: `ow_l` / `ow_r` in the air, `ow_wall_l` / `ow_wall_r` on a wall or a solid. A support every 3 or 4 tiles (`ow_sup` over a `strut`, or `hang` rods); supports are background pieces. | Boards or plates under the lip; green lights in a solid's rail |
| **CLIMB** (`climb`) | Ladder: two wood rails, bright metal rungs, open between them. Cable vine: the bright twisted cords of `vine_r4`. | A ladder ends in `ladder_top` (solid top) or `ladder_ow` (in a catwalk). The bright cords appear only on a vine you can climb, and it hangs from an anchor of `trees_r2` (`branch_vine`, `anchor_*`); decorative cables are dark and pinned flat (the rule of `trees_r2/design_notes.md`). | Rungs as decoration; bright cords on scenery |
| **HAZARD** (`hazard`) | Grey saw teeth on a yellow-black striped base (`saw_up`, `saw_dn`). | **The stripe means "this hurts".** It appears on a hazard tile, and on the solid right beside one (tiles with `warning` = true: `haz_band`, `post_haz`, `beam_haz`, `sill_*`, v1's `door_b*`). | Stripes as decoration (v1 did this: door headers are now `soffit_*`, the hatch bottom is `door2_b*`) |
| **BACKGROUND** (`background`) | Shade tones only: dark brown `794100`, olive `8A8A00`, dark red `A23000`, dark green `306141`, dark grey `3C3C3C`, black. | No yellow, no light or mid wood, no white, no light edge: a building behind the play layer is a dark shape with dark detail. You walk in front of it. | A light line on top (it would read as a ledge) |
| **FOREGROUND** (`foreground`) | Black-edged, 4 px, dark brown core. | Posts and one beam along the top of the view. A post hides at most 2 px of color of anything behind it. | Anything wider; anything in front of a landing spot's edge |
| **TRIM** (`trim`) | A thin bright fitting on a solid: pendant lamp, knee brace, pulley, rope, hook. | It touches a solid, it has no flat top, and it sits in a cell without a block. | A wide or flat bright shape without a body (v1's `rail_*` and `awn_*` are marked `deprecated`; the railing is now `bgrail_*`) |

## What follows from the rules

- **You stand only on yellow rail or on grass.** The kit's tops are rail; the bayou's ground keeps its grass cap
  (Anokolisa's tiles). Trunks, canopy and the forest background have neither, so they are scenery.
- **Bright = body, dark = no body** (for built things). The darkest solid tile is brighter than the brightest
  background tile (`check_output.txt`).
- **Green means "go through":** pass lights on a one-way lip, the lamp of a door header (`soffit_lamp`), the way
  plates (`way_r`, `way_l`), the checkpoint plate (`deck_check`). Windows are green too, but framed and inside a wall.
- **Mud** (bayou_r1) is not a kit piece: brown with a wave crest, no rail, no grass. A pier that stands in mud uses
  `post_mud` (solid) or `stilt_mud` / `strut_mud` (background) in the cell above the mud surface.
- **Layers** (as `docs/ways-of-working/levels.md` and v1): `background` tiles go in a tile layer behind the play
  layer, `solid` / `oneway` / `climb` / `hazard` / `trim` in the play layer (`tiles1`), `foreground` in a layer in
  front of the sprites. A block object covers every `solid` cell, a one-way platform object every run of `oneway`
  cells, a ladder object every run of `climb` cells; `background`, `foreground` and `trim` cells get no object.

## Open points

1. The stage's trunks (Anokolisa) are as bright as a wall and have no body. They read as scenery by shape (round
   bark, no rail), not by brightness. If playtests show players trying to stand on limbs, darken the trunks one step.
2. The olive of background lines is about as bright as the mid wood of solid boards; the difference is carried by
   the yellow, the light wood and the black gaps of the solids.
3. Whether the game draws `tiles0` in front of the sprites is not checked here (v1 exception 5).
