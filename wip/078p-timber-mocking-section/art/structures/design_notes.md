# structures: StructureKit, real architecture for the wooden structures of Timber Woman's stage

Drafts in `temp/` (#512, branch 078p). No repo asset and no TMX changed. Made by Claude Fable 5.2 (an AI model by
Anthropic), directed by the developer. Follows `art/wood_tiles/` (the 1:1 beam swap that the owner turned down) and
`art/theme_bridge/` (the direction he liked: Ansimuz's palette and style as the base).

## Files

| File | What |
|---|---|
| `structures.md` | The design language: grammar, the kinds of structures, the signature |
| `concept_sheet_4x.png` | Nine example structures at 4x, built only from kit tiles |
| `StructureKit.png` + `StructureKit.tsx` | The tileset: 99 tiles, 32 px, 10 columns; each tile has a `piece` and a `kind` (solid / decor / climb). `StructureKit_1x.png` = 1 px per NES px. `StructureKit_sheet_4x.png` = labeled |
| `tiles.md` | Every tile: id, piece, kind, use |
| `seam_matrix.png` | A: 25 core tiles, each beside each. B: each above each. C: shapes laid by the autotiler alone |
| `renders/` | Before / after at game scale (32 px per tile) of each designed structure; `renders/auto/` = rooms that only the autotiler touched |
| `proofs/` | The same views with the block objects outlined (cyan = plain block, magenta = entity block), before and after; decor cells tinted magenta |
| `grids/` | Per structure: the tile-id grid of each layer, for the edit in Tiled |
| `check_output.txt` | Output of `scripts/check.py` (ALL OK) |
| `passes/` | `README.md` (8 passes: finding, change) and their pictures |
| `study/` | Upscaled references |
| `scripts/` | `kit.py` (all tiles), `layout.py` (the autotiler over the live map), `structures.py` (the stamps per structure), `render_room_struct.py` (copy of `render_room.py`; honors Tiled's D flip flag; `--kit`, `--blocks`, `--marks`), `build.py`, `renders.py`, `check.py`, `rebuild.sh` (all of it) |

The scripts import `../theme_bridge/scripts/px.py` (palette, pixel helpers) and read the TMX; they write only here.

## Choices

- **Roles, not planks.** The map's turned beam cells become vertical members (post, wall), the flat ones horizontal
  members (beam, truss, deck). Ends, joints and edges get their own tiles. Then each structure gets a design on top:
  what it is, where its bays and heroes are. See `structures.md`.
- **Frame lighter than infill.** Timber frame `C8913E`, boards `C37100` / `794100`, metal joints in his yellow.
  At game scale the frame and the joints draw the building; the boards stay quiet.
- **One pattern per bay**, changed between bays: vertical boards (default), chevron (feature bays), log ends
  (lumber racks, the retaining course), horizontal boards (foundations).
- **Edges carry meaning**: his rail = you can stand here; hazard lip = this hangs, mind the door; plinth = this
  stands; red roof = a booth.
- **The signature is the saw-and-log emblem**, big on the gate tower, in the hall and on the mill, small on posts and
  the crane beam; the node shows a small log end at every joint.
- **Text.** The sign reads TIMBER (5x7 letters). If the owner wants no text in the stage, replace `sign_l/m/r` with
  `emblem_s` + two `beam_m`; nothing else depends on it.
- **No flips, no turns.** Every tile is drawn upright with the light from the top left. The turned beam of today
  carried its highlight to the wrong side; here a post is its own drawing.
- **Decor is thin or dark** and sits only in cells that are empty today and outside every block object (checked).

## The designed structures (order of the brief)

1. **Room13 fort** -> the yard gate: gantry beam with the sign, hanging pylon (emblem, hazard sleeve, lamp), the
   red-roofed control booth (the 2 x 6 block), the gate tower over the boss door (medallion, small window, chevron
   bay, hazard lip with a signal lamp). `renders/00_*`, `grids/00_*`.
2. **Room14** -> the hall: window walls, beam with nodes and pendant lamps, and (decor layer) a dark back wall with
   posts, a dado rail and the medallion. `01_*`.
3. **Room6 + the block west of it** -> the mill: a facade of storeys (window, medallion with vents, herringbone,
   hatch with lamps; lumber racks on the west face that room5 shows), truss roof, catwalks with trusses, a log
   retaining wall under the floor deck, emblem and hazard accents on the long posts. `03_*`, `04_*`, `06_*`.
4. **Room5 left** -> the deck over the shaft: beam, nodes, shoes, a railing. `05_*`.
5. **Boss room** -> the crane beam (hazard sleeves, pulleys with hooks, the sign between two emblems) and the pylon
   over the door. `02_*`.

Rooms 1, 2, 3, 4, 7 and 8 get the autotiler only (`renders/auto/`): clean frames and walls, no heroes yet.

## Gameplay is unchanged (proof)

- `check.py`: the solid kit tiles sit on exactly the 980 cells that hold a plank tile today; the ladder tiles on
  exactly the 106 ladder cells; all 980 cells lie inside plain block objects; 162 decor cells, none on a plank cell,
  none in a used cell of its layer, none inside a block object; outside those cells no pixel of the views changes.
- `proofs/`: the block outlines over the before and the after picture.
- The ladder keeps Tileset1's rail columns (x 1-3 and 12-14 NES px).

## How to apply it in Tiled

1. Add `StructureKit.tsx` to the map as a fifth tileset (first gid 1204, after the cave tiles; the grids name ids,
   gid = id + first gid). Copy the PNG and the .tsx to `assets/tiled_maps/png` / `tsx` and fix the image path.
2. For each `grids/*.md`: paint layer `tiles1` cell by cell from the grid (no flip flags), then the decor grids
   into `tiles2` (behind) and `tiles0` (in front).
3. The rest of the map: `scripts/layout.py` gives the autotile for every plank cell (`structures.plan().all()` is
   the full dictionary `(layer, x, y) -> piece`); a script can write it into a copy of the TMX. Not done here.

## Palette (16 colors, all already in the stage)

| Group | Colors | Where |
|---|---|---|
| Black | `000000` | gaps between parts |
| Ansimuz metal | `8A8A00` / `EBD320` / `FFF392` | joints, rails, plates, frames, rungs |
| Ansimuz coil reds | `A23000` / `E35100` / `FF7930` | roof, emblem plate, sign, awning |
| Ansimuz crystal greens | `306141` / `49A269` / `71E392` | windows, lamps |
| Wood | `794100` / `C37100` (Ansimuz bark) / `C8913E` (Anokolisa log-end light, as recolored in the stage) | timber, boards, log ends |
| Anokolisa cave greys | `3C3C3C` / `A0A0A0` / `FEFFFF` | saw blade of the emblem, pulley sheave |

## Exceptions and open points

1. **Not the NES master palette** (1 of 16 colors is an exact NES color). The brief asks for Ansimuz's palette; same
   exception as the bridge and wood_tiles. It breaks the palette rule of `art.md`.
2. **Colors per tile**: 68 of 99 tiles hold more than 3 colors + black (metal 3 + wood 3; the emblem up to 12).
   `art.md` allows 3 + backdrop. Same exception as before, larger for the emblem.
3. **Decor cells are new tiles in empty cells** (162): lamps, braces, pulleys, a railing, and the back wall of
   room14 (138 of them). They change no block, but they are more than a swap. The room14 back wall hides the forest
   background in that room; drop the `tiles2` grid of `01_room14_hall` to keep the forest.
4. **Four decor cells use a bright tile**: the medallion on the hall's back wall (481-482, 38-39). It sits in open
   air where the player can jump; it is a wall sign, not a block. Leave it out if it reads as a platform in play.
5. **Draw order of `tiles0` against sprites is not checked here.** Pendant lamps, braces and pulleys are planned in
   `tiles0` because `tiles2` holds the canopy there. If `tiles0` draws over the player, move them to a decor layer
   behind the sprites.
6. **Roof corners**: `roof_l` / `roof_r` cut 3 NES px off the top corners of the booth; the block is still the full
   cell (the player stands 3 px past the drawn ridge at each end).
7. **Hanging post ends** (`post_pend`) leave the lowest 1 to 9 rows of their cell partly empty (tip and lamp); the
   block is the full cell, as with the plank today.
8. **The boss room has little wood**: a ceiling and one post. The redesign there is the crane beam and the pylon. A
   boss arena with walls of its own needs new cells, which is a map change (proposal, not done).
9. **Room5, left deck**: the cells under the deck are empty in the map but lie inside block objects (124,29 11x5 and
   135,29 5x14), so today it looks open and is solid. Not changed. Proposal: show a log crib there (kit: `biglog`,
   `post_mid`), which is a map edit with new cells.
10. **Rooms 1, 2, 3, 4, 7, 8** are autotile only. The 8 cut beams of `wood_inventory.md` now end in whatever
    tile the rule gives (mostly a beam end cap); most are on room borders.
11. **Spikes (Tileset1 99) and the black fill (870) are not part of the kit**; `art/wood_tiles/` has their
    replacements. The ladder here replaces Tileset1 130 (rungs between the rails, as in wood_tiles).
12. **WoodCrate entities** keep their own sprite; the kit's crates are tiles for future map blocks.
13. **`render_room.py` ignores the D flip flag**; the copy here honors it (the before pictures show the turned
    planks as the game does).

## Credits (when it goes into the game)

New drawings in the style and palette of Ansimuz's "pipe forest" set (Mega Bot): his rail (the 8-row profile is
redrawn after his), his plate, strap, slot and rivet language, his metal, coil reds and crystal greens. No pixel
block is copied from his files. The wood tones and the log-end motif follow the Anokolisa tiles of the stage; the
saw blade uses the cave greys. README lines as in the bridge:

```markdown
- Timber Woman
  - Original by [Ansimuz](https://ansimuz.itch.io) ([Mega Bot](https://ansimuz.itch.io/mega-bot)) and [Anokolisa](https://anokolisa.itch.io) ([Forest Tiles](https://anokolisa.itch.io/legacy-classic-vlii-swamp), [Cave Tiles](https://anokolisa.itch.io/legacy-classic-vlii-cave))
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
```

Once the map uses StructureKit for the planks and the ladder, the stage needs Tileset1 only for the spikes and the
black fill.
