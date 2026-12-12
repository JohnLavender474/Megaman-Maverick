# Robotic trees, round 1: design notes

Owner's ask: trees with "a bit more of a robotic look (e.g. peeled bark revealing flashing lights and metal skin
underneath)", a small lift: edits of existing sprites plus some new ones for variety. Draft in `temp/`; nothing in
the repo changed, the TMX was only read.

## Idea

The trees are machines that grew bark. From far away the stage is still the bayou forest; near a trunk you see steel
in the cracks, a collar under the canopy, a bolted foot at the ground, and here and there a patch where the bark
peeled off a riveted plate with lights. The wire vines (vine_r4) are the trees' wiring: `branch_cable` lets four
cords (the vine's green and blue) out of a limb at the x positions of the vine's `top` piece, and the hatch has a
socket of the size of the vine's plug.

## Files (all in this folder)

| file | what |
|---|---|
| `trees_inventory.md` | which tiles and which background draw the trees, with counts |
| `Anokolisa_Swamp_Tileset.png` | edited copy of the tileset, same size and layout; only ids 8, 9, 13, 14, 18, 19 differ |
| `TimberRoboTrees_new.png` + `.tsx` | new tiles, 8 columns x 5 rows of 32 px; the TSX holds the animations |
| `frames/<name>_f0..3.png` | the same light frames as single 32 px tiles |
| `ForestBKG_v2.png` | optional edited copy of the background (same size) |
| `trees_before_after_4x.png` | every edited tile before/after, the new tiles, the light steps, the mock scene, the background |
| `renders/room13_before.png`, `room13_after.png`, `room1_before.png`, `room1_after.png` | game scale; `*_after_edits_only.png` = only the 1:1 tileset swap, no variants |
| `trees_room13_preview.gif` | room13, game scale, 4.8 s loop, one shared palette |
| `trees_scene_mock.png`, `trees_scene_preview.gif` | mock scene with a limb, a vine_r4 vine, a hatch and a stump (not a map edit) |
| `scripts/` | `trees.py` (all pixels; builds every art file), `render_room.py` (copy of the room renderer that loads the edited images), `scene.py`, `sheet.py`, `preview.py`, `check.py`, `zoom.py`; `passes/` = critique renders |

Rebuild: `cd scripts && python3 trees.py && python3 check.py && python3 sheet.py && python3 preview.py`.

## Edits of the existing tiles (replace 1:1)

- **13|14 trunk middle** (about 130 uses each): 7 NES px of steel in three bark cracks. Kept this small on purpose:
  the pair repeats up every trunk, and anything bigger turns into a stripe pattern.
- **8|9 trunk top:** a riveted steel collar between strips of bark (rows 10-13). It echoes the straps of the
  background trunks.
- **18|19 trunk base:** a bolted steel foot under peeled bark, and the right root is a short ribbed conduit.
- Outer edges and the top row of every pair are unchanged, so the tiles join as before (`check.py`). The bottom row
  of 18|19 changes where the foot and the conduit meet the ground.

## New tiles (`TimberRoboTrees_new.png`)

Rows 0-3 are the 4 animation steps of the tile in that column; row 4 is static.

| col | tile | stands in for | what |
|---|---|---|---|
| 0, 1 | `peel_l`, `peel_r` | 13, 14 | big peeled patch: two riveted plates, panel seams, a column of 3 lights, bark splinters, a hanging strip of bark |
| 2, 3 | `hatch_l`, `hatch_r` | 13, 14 | junction box: hinged door, red warning light, a socket for a vine plug |
| 4 | `small_l` | 13 | small peel with one light |
| 5 | `small_r` | 14 | slit with one light, on the shadow side |
| 6, 7 | `stump_l`, `stump_r` | 18, 19 | sawn stump: pale wood rings around a steel core with a light (transparent above the cut) |
| row 4: 0, 1 | `join_l`, `join_r` | 13, 14 | a limb grows out of the trunk to the left / right |
| row 4: 2 | `branch_mid` | new | limb, repeats sideways (transparent around it) |
| row 4: 3 | `branch_cable` | new | limb with a steel strip where 4 cords come out; put vine `top` directly below it |
| row 4: 4 | `branch_end` | new | sawn end of a limb with a steel core (left end; flip for a right end) |
| row 4: 5 | `conduit_r` | 14 | long split with a ribbed conduit (static) |

A limb to the left of a trunk: `branch_end`, any number of `branch_mid`/`branch_cable`, then `join_l` in place of
tile 13. To the right: `join_r` in place of tile 14, then the limb tiles (flip `branch_end`).

## Lights

On / dim / off: cyan `00E8D8` / `008888` / `004058`; the hatch light is red `F83800` / `A81000`.

| tile | steps (ms) | loop |
|---|---|---|
| `peel` | chase down the 3 lights 200, 200, 200, then all dim 600 | 1200 |
| `hatch` | on 700, off 200, on 200, off 500 | 1600 |
| `small_l` | on 500, dim 150, off 800, dim 150 | 1600 |
| `small_r` | on 100, off 100, on 100, off 500 (a flicker) | 800 |
| `stump` | on 300, dim 300, off 700, dim 300 | 1600 |

**Stagger:** the loops have different lengths, and each animated tile exists 4 times in the TSX: the tile in row k
starts its loop at step k. Two trees with the same feature get different rows and blink out of step, with no extra
art. All loops fit into 4800 ms (the GIF). The edited original tiles and the background have no animation.

## Renders: what is swapped

`*_after.png` and the GIF use the edited tileset and background, plus variant tiles drawn over some 13|14 tiles by a
fixed rule in `scripts/render_room.py` (`place_variants`: 1-2 features per trunk from a cycle, height and phase from
the trunk's x). That rule only stands in for placing the variants by hand in Tiled; the map has no limb, stump or
vine yet, so those show only in the mock scene.

## Exceptions to the NES rules

1. **More than 3 colors + backdrop in a tile where the bark is open.** Bark (2 browns) and steel (2 greys + white
   glint) meet in one 16x16 area, plus the pale inner bark `FCE0A8` and the light. Counts with black: edited tiles
   4-7 (13|14: 5 and 4), `peel` 7-9, `hatch` 7, `small` 7-8, `stump` 7-8, `conduit_r` 7, `branch_end` 7. Without
   a second palette the steel cannot differ from the bark. On hardware the patches would be sprites over the tile.
2. **`branch_cable`: 11 colors** (bark, steel, pale edge, the 4 cord colors of vine_r4). It must show the vine's own
   cord colors to join the vine.
3. **Old colors kept.** The bark browns `794100` and `C37100` are the original tileset's and not exact NES values;
   the edit keeps them so the tiles match the rest of the tileset. Every added color is from the NES palette.
4. **Palettes per screen.** The patches add a steel palette, cyan and red to a screen that the old art already
   filled; not counted per screen.
5. **Background:** the 6 areas with a clamp go from 3 to 4-5 colors (grey `7C7C7C`, dim cyan `008888`).

Kept: the 2 px grid everywhere, no detail under one NES px, tile sizes, Tiled tileset format.

## Critique passes (renders in `passes/`)

1. Tiles at 6x: the socket read as a face; the stump face was a slot; plates flat.
2. Room13: forest still reads; socket turned (light above, three slots), stump face widened with a growth ring,
   seams and splinters added to the peel.
3. Mock scene with the vine: the cords of `branch_cable` meet the vine's top; background clamps added.
4. Scene + room1: stump without the steel foot (too much on one tile); highlight streak and bark tongues on the peel.
5. Sheet + checks: light times moved to 50 ms steps and a common 4800 ms loop; the clamp lost its highlight px.
6. Room13 after + a GIF frame: bayou at a glance, steel and lights on a second look; the hatch shows often in the
   stand-in placement (a placement matter, not art).

## Open points for the owner

- The steel in the cracks of 13|14 is faint at game scale. Stronger is possible but shows as a repeat.
- Cyan lights and one red: other colors are a one-line change (`CYAN`, `RED` in `trees.py`).
- Credit when this goes into the game: the tiles build on Anokolisa's Swamp tileset (README credits Anokolisa).
