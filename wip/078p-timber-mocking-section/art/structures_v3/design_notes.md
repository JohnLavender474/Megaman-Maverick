# structures_v3: StructureKit v3, the mud, the mockups

Drafts in `temp/` (#512, branch 078p). No repo asset and no TMX changed; nothing written outside this folder. Made by
Claude Fable 5.2 (an AI model by Anthropic), directed by the developer. Follows `art/structures_v2/` and the owner's
notes on it (2026-12-12), `THEME.md` ("Why the vines are wires", "The whole stage is in the woods") and the owner's
door direction of 19:00.

## Files

| File | What |
|---|---|
| `StructureKit_v3.png` + `.tsx` | 285 tiles, 32 px, 10 columns. Ids 0-186 = v2's ids (4 renamed, see `tiles.md`), 187-284 new. Roles, six terrain sets, three tile animations. `StructureKit_v3_1x.png` = 1 px per NES px |
| `StructureKit_v3_sheet_4x.png`, `tiles.md` | Every tile, labeled by role |
| `kit_rules.md` | Roles, the depth rules, buildings (roofs, glass doors, windows, bays), woods only, **the tree-power story**, layers |
| `autotile.md`, `tsx_validation.txt` | Terrain sets and stamps for Tiled; the result of `scripts/validate_tsx.py` |
| `legend_sheet.png`, `modules_sheet.png`, `seam_matrix.png` | As v2, with the v3 tiles (169 runs of legal joins + a stress matrix) |
| `depth_compare_sheet.png` | Ansimuz, v2, v3 at one scale |
| `power_story_sheet.png` | The tree-power story in one picture, and its pieces |
| `glass_door_sheet.png` | The glass doors, each without and with the static reflection mock |
| `Mud/` | `surface_waves_outline.png`, `surface_background.png`, `surface_foreground.png` (32 x 32: 2 x 2 frames of 16 px), `under.png` (16 x 16): the layout of `Specials1/Water_v2` |
| `LilyPad/` | `still.png`, `bounce.png`: bayou_r1's pad with a light body |
| `mud_vs_water_sheet.png`, `gifs/mud_vs_water.gif` | The mud beside the game's water: frames, composed, in a room |
| `mockups/`, `grids/`, `mockup_notes.md` | room14 S1-S3, room14 S6, mother_room, room15: 2x, 4x, role tints, id grids, before(v2)/after(v3) |
| `gifs/` | `room14_s1-3.gif`, `room14_s6.gif`, `mother_room.gif`, `room15.gif`, `mud_vs_water.gif`: 2.4 s loops, one global palette each |
| `check_output.txt` | Output of `scripts/check.py` (ALL OK): 2 px grid, palette, roles, glass, seams, terrain sets, mockups against the layout, mud layout, GIFs |
| `passes/` | `README.md` (8 critique passes) and their pictures |
| `scripts/` | `kit1.py` (v1's generator with the depth changes), `kit2.py` (v2's), `kit3.py` (v3: redraws and new tiles), `mud.py`, `scene.py`, `rooms.py`, `joins.py`, `build.py`, `sheets.py`, `gifs.py`, `passes.py`, `validate_tsx.py`, `check.py`, `demo.py`, `preview.py`, `rebuild.sh` |

The scripts read `../theme_bridge/scripts/` (palette helpers, the 2-wide pod), the drafts of bayou_r1, vine_r4,
trees_r2, mother_r2, `../structures_v2` (for before/after), the game's frames and tilesets, and `layout2/layout.txt`.

## Each owner issue -> what changed

| Owner (verbatim) | Change |
|---|---|
| "The mud needs to look closer to the existing water" | `Mud/` has the water's construction: the same four files, sizes, 2 x 2 frame layout and 0.1 s timing, so `Mud` can reuse `Water.kt`'s sprite code with another region prefix (and alpha 1 instead of 0.2 for the body, per `specs/bayou_terrain.md`). The wave line is the water's wave line, pixel for pixel; the fleck layer behind is the water's too. Mud-only: the three mud colors of THEME.md, a dark lip under the wave line, an opaque body, a few dark flecks. bayou_r1's own surface shapes and side tiles are not used |
| "The buildings are too flat" | Background walls have 8 px boards with a shade edge and seam, corner posts and pilasters that stand proud, plinths, cast shadows under eaves and ceilings, a darker back plane (`503000`). See `depth_compare_sheet.png` |
| "the roofs look weird" | Three real roofs with thickness, a metal edge, an underside and an eave that overhangs: peak (2 wide), gable (4 wide), front view (any width). The sawtooth roof and the clipped slab are gone |
| "the doors are too narrow and shouldn't look like the player can enter" + the 19:00 direction | Shut **glass doors**, 2 or more tiles wide, 2 or 3 high: frame with depth, slide rail, red lock lamp, pull bars, threshold, black-tinted glass (one flat `00262D`) with two or three thin sheen streaks. Pieces for background walls (`bg_gdoor_*`) and solid walls (`door_*`). The mockups of mother_room and room15 show the static reflection mock; `glass_door_sheet.png` shows each door with and without it. v2's 1-wide door ids are a closed roller shutter now |
| "some of the PNGs ... have the sunset hills background" | No sunset anywhere. room15's bays show the forest under the canopy; the canopy is in every room |
| "The windows in the mini-boss room look like mere cutouts without borders" | Framed bays (9-slice: lintel, jambs, proud sill, shadowed reveal, glint, mullions). Every window in the kit has a frame, a sill and a reveal |
| "a lot of the new tiles appear very flat compared to Ansimuz's" | The depth rules of `kit_rules.md`: beveled boards and plates, cast shadows, reveals, a darker back plane, overlap. 98 of v2's 187 tiles changed their pixels; the others (timber posts and beams, nodes, emblems, crates, ladder, lamps) already had the three-tone bevel and got a cast shadow where a rail sits on them |
| "no core theme or explanation for why the vines appear to be wires with plugs" | The tree-power story, drawn: generator meter in a trunk, cable-vines in trays, plugs and sockets with LEDs on machines, pods, lamps and buildings, empty sockets by the dangling plugs of the climbable vines. `kit_rules.md`, `power_story_sheet.png`, all four mockups |

## The lead's weak spots

| Weak spot | Change |
|---|---|
| Trunks as bright as solid walls | Kit trunks `trunk_*` (Anokolisa's trunk one tone down) and dark limbs without a lit top. Checked: the brightest trunk tile (56.6) is darker than the darkest solid (87.5) |
| Lily pads weak on the mud at 1x | `LilyPad/`: light green body `58D854`, veins `00A800`, on the mud's `AC7C00` |
| mother_room: perch ends meet gate cells | Wall-mounted pods on the wall cells over the gates; the perch ends hang on the pods' feet (`ow_pod_*`). No collision change (`mockup_notes.md`) |
| Stand-ins that are not kit pieces | Kit tiles now: nest pod (`pod_*`), canopy (`can_*`), trunk (`trunk_*`), limb (`limb_*`). The puddle and the 2-wide pod of S6 stay entity drafts |
| Terrain sets never tested in Tiled | `validate_tsx.py` (still no Tiled here). It found the Floor set's missing bottom row; fixed with `phf_*` |

## GIFs

Loops of 2.4 s, 24 frames at 0.1 s, one global palette. Nothing moves through space (Mega Man, the enemies and the
Mother keep their place), so no physics is simulated and `utils/gameplay_gif` is not used. Animated, from real
data: mud and water (4 frames x 0.1 s, `Water.kt`), the generator meter (the .tsx animation, 0.6 s steps), the vine's
idle breeze (vine_r4), the Mother's perch idle (mother_r2, 0.3 s). Approximations: the vine's idle hold is 1.7 s
instead of 1.5 s so that the loop closes; mother_r2 has no nest bob, so the nest stands still; Pillow drops
repeated frames, so `room15.gif` stores 4 frames and `mother_room.gif` 8.

## Exceptions and open points

1. **Palette**: Ansimuz's 16 colors of v1 + 8 added: `503000` (THEME's dark wood: the back plane's shade), the
   decorative cord colors of trees_r2 `007800` `005800` `0000BC` `004058`, the glass `00262D` and its sheen `105C68`
   (both already on screen in the stage's tiles), and Ansimuz's leaf dark `495900` in the canopy. Not the NES master
   palette (as v1, v2). The mud and the lily pad are NES colors.
2. **Colors per tile**: 188 of 285 tiles hold more than 3 colors + black (as v1, v2).
3. **Not opened in Tiled.** Validated by script only (`tsx_validation.txt`).
4. **Pixels from other artists** (v2 copied none): the 10 canopy tiles are cut from the stage's `ForestBKG_v2`
   (Ansimuz's leaf crown, period 32 x 48 px); the 6 trunk tiles are Anokolisa's trunk tiles recolored one tone down.
   Both artists are already credited for the stage; see the credit lines below.
5. **Board bevel is 1 px**, Ansimuz's metal bevel is 2 px. The 2 px bevel is kept for metal frames, so that wood and
   metal stay apart.
6. **The mud's body `AC7C00` is a large bright area** in S1-S3 (THEME.md's color). A darker body is a one-line
   change in `scripts/mud.py`; NES has no brown between `503000` and `AC7C00`.
7. **Reflection mock**: static, drawn by the mockup script (flat `3C3C3C`, shifted 6 px, clipped to `00262D`). The
   real effect is the engineer's study; the art only guarantees a clean flat glass region.
8. **The meter's link to the wall trays indoors is implied**: in mother_room and room15 the generator tree is seen
   through a bay and the trays run on the inside wall.
9. **room15 keeps v2's 5 added block cells** for the sign gantry. `sign_*` still carries text (TIMBER).
10. **Entity drafts in their own colors** (vine_r4, trees_r2's `anchor_r`, mother_r2, the SinkingLog, the 2-wide pod).
11. **Ansimuz's thin background trunks are brighter than the kit trunks** (`kit_rules.md`, open point 1).
12. Draw order of `tiles0` against sprites and the mud, and whether the game plays the tile animations in that
    layer, are not checked in the game.
13. Module 6 of `modules_sheet.png` still shows walk-through doorways (a passage in a solid wall): those are real
    passages, not building doors.

## Credits (when it goes into the game)

```markdown
- Timber Woman
  - Original by [Ansimuz](https://ansimuz.itch.io) ([Mega Bot](https://ansimuz.itch.io/mega-bot)) and [Anokolisa](https://anokolisa.itch.io) ([Forest Tiles](https://anokolisa.itch.io/legacy-classic-vlii-swamp), [Cave Tiles](https://anokolisa.itch.io/legacy-classic-vlii-cave))
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Mud (Timber Woman)
  - Made by Claude Fable 5.2, an AI model by Anthropic, directed by the developer
  - Inspired by the game's water (`Water_v2`): the wave line
```

The links are v2's; check them and the artist of `Water_v2` against the README before use.
