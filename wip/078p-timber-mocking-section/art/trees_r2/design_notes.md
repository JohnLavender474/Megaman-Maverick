# Robotic trees, round 2: overgrowth (design notes)

Owner's notes on round 1: the top of the vines should look more integrated into the trees; the tree and branch
sprites should carry bits of the wire vines too (an overgrown look); the non-climbable vines should be subtly
distinct, "maybe slightly more shadowy". Draft in `temp/`; nothing in the repo changed, the TMX was only read.
Round 1 (`../trees_r1/`, its `design_notes.md` and `trees_inventory.md`) stays valid: every round 1 tile is kept
with the same id, and round 2 only adds tiles.

## What changed

1. **Overgrowth as new variant tiles.** Thin dark cords wrap the trunk, tuck under peeled bark, sit plugged in the
   junction box, run along a limb, and end frayed. The plain tiles stay, so the map can mix; the repeated trunk
   pair 13|14 gets two overgrown variants (`wrap1`, `wrap2`) beside the plain pair.
2. **The vine top grows out of the tree.** `branch_vine` replaces the round 1 comb (`branch_cable`, still there): the
   limb's bark is split open (pale rim, a strip of steel skin), the limb's dark cords run into the split from both
   sides, and the four cords of the climbable vine come out of it bright, cross once on the limb and leave the tile
   exactly where vine_r4's `top` begins. `stub_vine_r` is the same on a 1-tile stub beside a trunk; `anchor_l`,
   `anchor_r`, `anchor_r_trunk` do it for `top_wall_l` / `top_wall_r` (two steel clamps at the wall's edge, dark
   cords behind them). vine_r4's art is unchanged; `top_grip` is not used on `branch_vine` (the tile has the wrap).
3. **Decorative vs climbable rule** (below), checked on the dark forest at 1x and 2x.
4. **One more light:** `plug` = the round 1 hatch with a plug in its socket; the plug carries a cyan link light.

## The rule: climbable vs decorative wire vine (for all later art)

| | climbable (vine_r4, an entity) | decorative (tiles, never climbable) |
|---|---|---|
| green cord | body `00A800`, shadow `005800` | body `007800`, shadow `005800` |
| blue cord | body `0058F8`, shadow `0000BC` | body `0000BC`, shadow `004058` |
| shine `B8F8B8` | yes, one px per turn | **never** |
| build | 5 px twisted pair with a black outline | single strands, 1 px body + 1 px shadow, no outline, never twisted |
| leaves | full leaves (3-6 px wide, 2 greens) | slivers of 2-3 px |
| lower end | the grey plug with copper prongs | frayed: one copper px `E45C10`, or tucked under bark |
| length in the open | any | at most 1 tile below a limb (`deco_hang`, `deco_loop`) |

- The decorative cords are one step down the same ramps: the green body is one NES step darker, the blue body is
  the climbable cord's shadow color, and the blue shadow is the cool `004058`. Same wiring, in the shade.
- The bright bodies `00A800`, `0058F8` and the shine appear in a tree tile only at an anchor (`branch_vine`,
  `stub_vine_r`, `anchor_*`, round 1's `branch_cable`), where the cords belong to a climbable vine. `check.py` holds
  this rule.
- A player's test: bright + shine + leaves + a thick twist = grab it. Dark and thin = scenery.
- Candidates compared in the scene (`passes/pass3_xcmp.png`, `scripts/xcmp.py`): all-shadow colors
  (`005800`/`0000BC` bodies) vanish on the dark forest and turn the trunk wraps into black belts; `0000FC` as blue
  body is as loud as the climbable blue; purple `4428BC` is a new hue. The choice is a one-line change (`DECO` in
  `scripts/trees.py`).

## Files (all in this folder)

| file | what |
|---|---|
| `TimberRoboTrees_new.png` + `.tsx` | 8 columns x 12 rows of 32 px. Rows 0-4 = round 1, unchanged (ids 0-39). Rows 5-8 = the 4 animation steps of the round 2 animated tiles; rows 9-11 = round 2 static tiles |
| `Anokolisa_Swamp_Tileset.png`, `ForestBKG_v2.png` | the round 1 copies, unchanged (kept here so the folder is complete) |
| `frames/` | every animated step (`<name>_f0..3.png`) and every round 2 static tile (`<name>.png`), 32 px |
| `trees_r1_vs_r2_4x.png` | the sheet: round 1 tile beside its round 2 variants, the anchors joined to the vine tops, climbable vs decorative on the dark forest at 1x / 2x / 4x, the `plug` light steps, the scene with round 1 vs round 2 tiles |
| `trees_scene_mock.png`, `trees_scene_preview.gif` | mock scene at 2x; the GIF (4.8 s loop) has the lights and Mega Man climbing the wire vine with the real `Climb` / `StillClimb` frames |
| `renders/room13_before.png`, `room13_r1.png`, `room13_after.png`, `room13_after_edits_only.png` | room13 at game scale: original art, round 1 stand-in, round 2 stand-in, 1:1 tileset swap only |
| `trees_room13_preview.gif` | room13 with the round 2 stand-in, 4.8 s loop |
| `check_output.txt` | the output of `scripts/check.py` (ALL OK) |
| `scripts/` | `trees.py` (all pixels; the round 2 part starts at "ROUND 2"), `scene.py`, `render_room.py`, `preview.py`, `sheet.py`, `check.py`, `xcmp.py`, `zoom.py`, `zoom2.py`; `passes/` = critique renders |

Rebuild: `cd scripts && python3 trees.py && python3 sheet.py && python3 preview.py && python3 check.py`.

## Round 2 tiles

Animated (rows 5-8; the tile in row 5 + k starts its loop at step k, as in round 1):

| ids | tile | stands in for | what |
|---|---|---|---|
| 40, 41 (+8, +16, +24) | `peel_vine_l`, `peel_vine_r` | `peel` or 13, 14 | the big peel with three strands: one tucks under the bark at the plate's edge, one hangs out of the seam between the plates, one leaves round the shadow side. Lights as `peel` (1200 ms) |
| 42, 43 (+8, +16, +24) | `plug_l`, `plug_r` | `hatch` or 13, 14 | a plug sits in the socket, its cord leaves round the trunk. Red light on 600, off 1000; cyan link light on 400, off 100, on 100, dim 1000 (loop 1600 ms) |

Static (rows 9-11):

| id | tile | stands in for | what |
|---|---|---|---|
| 72, 73 | `wrap1_l`, `wrap1_r` | 13, 14 | two cords wound round the trunk in a slanted band, sliver leaves |
| 74, 75 | `wrap2_l`, `wrap2_r` | 13, 14 | one sagging cord round the trunk; a strand hangs from it and ends frayed |
| 76 | `join_l_over` | `join_l` | limb root, left; the limb's cord tucks into a bark crack of the trunk |
| 77 | `join_r_over` | `join_r` | limb root, right; the same |
| 78 | `branch_over` | `branch_mid` | the limb's cord + a second cord wound round the limb twice, with a frayed end |
| 79 | `branch_vine` | `branch_cable` | **anchor**: put vine_r4 `top` directly below |
| 80 | `branch_tuck` | `branch_mid` | the limb's cord ends under a flap of bark (cord at the right edge; flip for the left) |
| 81 | `branch_end_over` | `branch_end` | sawn end; the cord crosses the limb and hangs off it, frayed (left end; flip for a right end) |
| 82 | `stub_vine_r` | new | **anchor** on a 1-tile stub to the right of `join_r` / `join_r_over`; `top` below it. Do not flip |
| 83 | `deco_hang` | new, transparent | under a limb: two short frayed strands (flip freely) |
| 84 | `deco_loop` | new, transparent | under a limb: a sagging loop (flip freely) |
| 85 | `anchor_l` | new, overlay | on the wall tile left of `top_wall_l`: a flush wall, or a trunk's right half (tile 14 or a variant) |
| 86 | `anchor_r` | new, overlay | on a flush wall tile right of `top_wall_r` |
| 87 | `anchor_r_trunk` | new, overlay | on a trunk's left half (tile 13 or a variant) right of `top_wall_r`: the bark starts 4 px in, so the clamp sits 2 px further in |
| 88 | `branch_run` | `branch_mid` | only the limb's cord (spaces out `branch_over` on a long limb) |

Placement rules:

- **The limb's cord** (body row 4, shadow row 5 of the tile, NES px) runs through `join_*_over`, `branch_over`,
  `branch_run`, `branch_vine` and ends in `branch_tuck`, `branch_end_over` or `stub_vine_r`. Do not put a plain
  `branch_mid` / `branch_end` / `join_*` directly beside a tile that carries the cord: the cord would stop at the
  seam. A limb is either plain (round 1 tiles) or carries the cord from the trunk to a `tuck` / `end_over` / stub.
- **Anchors are not flipped** (the vine has a direction; its cords alternate green, blue).
- `anchor_*` are overlays: they go on a tile layer above the wall or trunk tile.
- Trunk variants: one feature per 3-4 trunk tiles, as in round 1; do not stack `wrap1` on `wrap1`.
- A decorative strand should not hang in the column of a climbable vine or right beside its top.

## Renders: what is swapped

`room13_after.png` and the GIF use the round 1 edited tileset and background, the variant rule of
`scripts/render_room.py` (`place_variants`, now with `wrap1`, `wrap2`, `peel_vine`, `plug` in its cycle) and a
hand-set stand-in list (`EXTRA`): a limb with `branch_vine` and a 6-tile vine left of the first big trunk, a stub
with a 3-tile vine on the second, and a wall vine with `anchor_l` on a trunk further right. None of this is a map
edit; the map has no limb and no vine yet.

Scene GIF: Mega Man's motion is choreographed in `scripts/preview.py` (no simulated input), with the numbers of
vine_r4's preview (climb speed 5 tiles/s, the 2 `climb` frames at 0.125 s, body 1 x 1.5 tiles) and vine_r4's own
frames and state code for `rustled` / `settle` / `idle`. Approximations (also in the script): sampled at 50 ms, he
starts and ends on the vine, fixed camera, no spark.

## Exceptions to the NES rules (round 2; round 1's list still holds)

1. **More than 3 colors + backdrop per tile.** The cords add a 4-color decorative palette (`007800`, `005800`,
   `0000BC`, `004058`) and a copper px on top of the bark (2 browns) and, on some tiles, steel. Counts with black:
   `wrap1` 8, `wrap2` 8-9, `join_*_over` 7-8, `branch_over` 8, `branch_run` 5, `branch_tuck` 6,
   `branch_end_over` 10, `peel_vine` 12, `plug_l` 7, `plug_r` 15 over its 4 steps (hatch + plug + two lights +
   cords). On hardware the cords would be sprites or a second layer over the bark.
2. **Anchors: `branch_vine` and `stub_vine_r` 12 colors, `anchor_*` 10.** They must show the climbable vine's own
   colors (incl. the shine) next to the bark, the steel and the dark cords, or the vine would not join them.
3. **`deco_hang` 5 colors, `deco_loop` 4** (rule 3): both cord colors with their shadows, and the copper tip.
4. **Palettes per screen:** the decorative palette is one more background palette on screens that round 1 already
   overfilled.
5. **Leaves and strands without a black outline** (the vine and the trunks have one). On purpose: it is part of
   the "in the shade" read. Not an NES rule, but a break with the stage's style.

Kept: the 2 px grid, no detail under one NES px, every new color from the NES palette (the two original bark browns
stay), no rotation, tile size, Tiled format, and the ids of round 1.

## Critique passes (renders in `passes/`)

1. Tiles at 6x (`pass1_*`): first palette (cord shadow colors as bodies, black edge under each cord) made black
   belts on the trunk; the anchor's dark windings did not show on the bark; the limb loops read as two letters U.
2. Tiles at 6x (`pass2_*`): cords lighter and without the black edge; `branch_vine` redrawn as a split in the bark
   with steel under it; limb loops became a wound cord; wall clamps in two parts; a third anchor for the trunk's
   left side (its bark starts 4 px in).
3. Scene at 2x + palette candidates (`pass3_*`): blue `0000FC` competed with the climbable vine -> blue body
   `0000BC`, shadow `004058`. Decorative strands moved away from the vine's top.
4. Scene at 4x (`pass4_*`): "does the top grow out of the tree?" The cords now start inside the limb and the
   limb's own cord runs into the same split; the cord contract moved up one row so that it meets the split.
5. Room13 at game scale + GIF stills with Mega Man (`room13_v_*`, `pass5_stills.png`): at 1x the wraps read as
   quiet bands, the three vines read as the only bright cords; he reaches the limb's underside.
6. Check script + 6x (`pass6_c.png`): found and fixed a wrong row in `join_l_over`, a strand of `branch_over` that
   touched the tile edge, and noted the 1 px gap of vine_r4's wall tops (below).
7. Sheet + final stills (`pass7_stills.png`): three `branch_over` in a row made a slash pattern -> `branch_run`
   added; sheet layout fixed. "Can I tell at a glance which vines are climbable?" Yes at 1x and 2x: the bright
   twisted ones with a plug.

## Open points for the owner

- **vine_r4 `top_wall_l` / `top_wall_r`:** in 5 moving frames (brushed, rustled, settle) the vine shifts its lowest
  cord 1 px off the wall (rows 11-12). It is in vine_r4 itself, with or without the anchor; a fix belongs to the
  vine's script (start the shear below row 12). Not changed here.
- `branch_vine` is static. A light in the split (as `small_l`) is possible; it would make the tile animated.
- The trunk top (8|9) and base (18|19) have no overgrown variant yet; cords hanging out of the canopy over the
  collar would be the next cheap step.
- Credit when this goes into the game: unchanged from round 1 (builds on Anokolisa's Swamp tileset; update by
  Claude Fable 5.2, directed by the developer).
