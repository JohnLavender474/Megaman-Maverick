# structures_v2: StructureKit v2, made for the level designer

Drafts in `temp/` (#512, branch 078p). No repo asset and no TMX changed. Made by Claude Fable 5.2 (an AI model by
Anthropic), directed by the developer. Follows `art/structures/` (v1, the first result the lead judged designed) and
the owner's note of 2026-12-12: "The new artwork should be designed with that in mind: the current level design is
only temporary".

## Files

| File | What |
|---|---|
| `kit_rules.md` + `legend_sheet.png` | The read rules: solid, one-way, climb, hazard, background, foreground, trim |
| `StructureKit_v2.png` + `.tsx` | 187 tiles, 32 px, 10 columns. Ids 0-98 = v1 (same ids). Each tile: `piece`, `role` (also its Tiled class), `kind` (v1's word), and where it applies `warning`, `deprecated`. Six terrain sets. `StructureKit_v2_1x.png` = 1 px per NES px |
| `StructureKit_v2_sheet_4x.png`, `tiles.md` | Every tile, labeled by role |
| `modules_sheet.png` | The modules stretched: platform widths, catwalk spans, wall heights, stairs, doorways, gates, piers in mud, hanging masses, the arena frame, facades, foreground frame, lines, checkpoint |
| `autotile.md` | The terrain sets and the hand-placed pieces, for Tiled |
| `seam_matrix.png`, `scripts/joins.py` | Every legal join (75 runs, 254 seams) + a 30 x 30 stress matrix |
| `mockups/`, `grids/`, `mockup_notes.md` | room14 S1-S3, room14 S6, mother_room, room15: 2x, 4x, role tint, id grid; notes and proposals |
| `check_output.txt` | Output of `scripts/check.py` (ALL OK) |
| `passes/` | `README.md` (8 critique passes) and their pictures |
| `scripts/` | `kit2.py` (tiles and roles; loads v1's `kit.py`), `joins.py`, `scene.py` (room engine, autotiler, role map), `rooms.py` (the four rooms), `build.py`, `check.py`, `rebuild.sh` |

The scripts read `../structures/scripts/kit.py`, `../theme_bridge/scripts/` (palette, bayou pieces, pod, sky), the
drafts of bayou_r1, vine_r4, trees_r2, mother_r2, the game's frames and the live map (canopy only). They write only
into this folder (no bytecode elsewhere).

## Changes from v1

1. **A role on every tile** and rules that give each role one sign (`kit_rules.md`). v1 had solid / decor / climb.
2. **One-way catwalks** (new): lip with green pass lights over an open truss; ends for air and for walls; clamp for
   supports; ladder top in a catwalk.
3. **Background is its own palette subset** (44 tiles): facades in three sizes, sawtooth roof, doors, dim emblem,
   silo, log rack, far walkway, dark railing, stilts, struts, hanger rods, checkpoint beacons. Three v1 tiles were
   redrawn to obey it (`back_win`, `back_rail`, `back_post`: no mid wood, no mid green).
4. **Foreground** (new, 5 tiles): 4 px posts and a top beam.
5. **The hazard stripe now means "it hurts"**. v1 used it as decoration. The v1 tiles that carry it stay (ids must
   not move) but are marked `warning`: use them only beside a hazard. Replacements: `soffit_*` and `soffit_lamp` for
   door headers, `door2_bl` / `door2_br` for the hatch. New hazard tiles: `saw_up`, `saw_dn`.
6. **v1's bright railing and awning are marked `deprecated`** (wide bright shapes without a body). Railing: `bgrail_*`.
7. **Stretch modules**: `block1`, `step_l` / `step_r`, inner corners `in_*`, `post_mud`, way plates, `deck_check`,
   the arena frame (`ar_*`, `crest_*`), eight copies of the node for the Lines terrain set.
8. **Terrain sets and one autotiler** for both the sheets and the mockups (`Room.mass()`), instead of v1's
   `layout.py`, which read the live map's plank cells.
9. **Mockups in the new rooms**, with a role map that is checked against layout2's collision.

Unchanged: v1's look, its 16 colors, light from the top left, no flips, the grammar frame / infill / edges / heroes,
the saw-and-log emblem as the signature.

## Exceptions and open points

1. **Not the NES master palette** (1 of 16 colors is an NES color): Ansimuz's palette, as v1 and theme_bridge.
2. **Colors per tile**: 113 of 187 tiles hold more than 3 colors + black (as v1).
3. **The terrain sets were not opened in Tiled** (no Tiled on this machine). They follow the 1.10 file format and
   pass the script checks; try them once before use.
4. **Eight tiles repeat the node's pixels** (`node_*`), because a tile can hold one terrain id.
5. **room15 has 5 added block cells** for the sign gantry (`mockup_notes.md`). No other collision change.
6. **Two background layers** are needed in mother_room and room15 (`bg`, `bg2`); the map has one today.
7. **Draw order of a foreground layer against sprites and the mud is not checked** (v1 exception 5).
8. **The stage's trunks are bright and have no body** (`kit_rules.md`, open point 1).
9. **Stand-ins in the mockups, not kit pieces**: the compact nest pod (`pod_s()`), the sunset behind room15
   (theme_bridge's `sky()`), the canopy (live room1), the trunk and limb of S6, the puddle. The Gate sprite is the
   game's, drawn at its game size (its 64 px rows squeezed to 48 NES px, as the game does).
10. **trees_r2's anchors and limb tiles are in their own colors** (NES greens, blues and greys from before the theme
    change); mother_r2, the SinkingLog and the vine too. The brief allows current colors for the drafts.
11. **Lily pads read weakly on the mud at 1x**; the wading Mega Man is placed by eye (no silhouette drawable).
12. **No ladder and no hazard in the four rooms** (layout2 has none); they are shown on the sheets only.
13. **v1's `sign_*` still carries text** (TIMBER); v1's note on a text-free variant stands.
14. **Hanging post ends, roof corners** (v1 exceptions 6 and 7) are unchanged.

## Credits (when it goes into the game)

As v1: new drawings in the style and palette of Ansimuz's "pipe forest" set (Mega Bot); wood tones and the log-end
motif after the Anokolisa tiles of the stage. No pixel block is copied from their files.

```markdown
- Timber Woman
  - Original by [Ansimuz](https://ansimuz.itch.io) ([Mega Bot](https://ansimuz.itch.io/mega-bot)) and [Anokolisa](https://anokolisa.itch.io) ([Forest Tiles](https://anokolisa.itch.io/legacy-classic-vlii-swamp), [Cave Tiles](https://anokolisa.itch.io/legacy-classic-vlii-cave))
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
```
