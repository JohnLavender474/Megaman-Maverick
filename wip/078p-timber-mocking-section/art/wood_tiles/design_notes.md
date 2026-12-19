# wood_tiles: TimberWood, custom replacements for the Tileset1 tiles of Timber Woman's stage

Drafts in `temp/` (#512, branch 078p); nothing in the repo changed, no TMX edit, no repo asset touched. Made by Claude
Fable 5.2 (an AI model by Anthropic), directed by the developer. Answers the owner's note of 2026-12-12 15:59: "The
wood tiles (the ones for the wooden fortress) are not by Ansimuz ... They look kind of cheap and could use custom
tiles made by Fable. Fable already made some replacement tiles; refine them to better integrate into the Ansimuz
tileset".

## Files

| File | What |
|---|---|
| `wood_inventory.md` | Step 1: the six Tileset1 tiles the live map places, counts per room, neighbours |
| `TimberWood.png` + `TimberWood.tsx` | The replacements, compact sheet (8 columns, 32 px tiles, ids 0-5) |
| `TimberWood_Tileset1Layout.png` + `.tsx` | The same six tiles at Tileset1's own ids (drop-in: only the map's tileset source changes) |
| `mapping.md` | Old tileset / id -> new id, both ways to swap, the extras |
| `TimberWood_extras.png` + `.tsx` | 10 extras (variants and transitions), not placed by the map |
| `before_after_4x.png` | Each original next to its replacement at 4x, the beam flat / turned / stacked, the extras |
| `renders/` | Before (top) / after (bottom) of every room that places a Tileset1 tile, game scale; `00_room13_fort` first |
| `before/`, `after/` | The single room renders |
| `passes/` | `p1` .. `p8` (see below) |
| `check_output.txt` | Output of `scripts/check.py` (ALL OK) |
| `scripts/` | `wood.py` (all tiles), `build.py` (sheets, .tsx, 4x sheet), `render_room_wood.py` (copy of `render_room.py`: `--wood` swap, `--extras` mockup, honors the D flip flag), `renders.py`, `passes.py`, `check.py`, `rebuild.sh` (everything) |

Rebuild: `scripts/rebuild.sh [pass tag]`. The scripts import `../theme_bridge/scripts/px.py` (palette and loaders).

## What the tiles are

The map builds every wooden structure from one piece, a beam of three tiles that it also turns 90 degrees
(`wood_inventory.md`). So the replacement is one beam, drawn to work in both directions:

**The beam = a wood panel in his metal frame** (48x16 NES px). Top to bottom: his rail, thin (light line, body line)
/ black gap / two sawn boards (face, face, face, mid tone, shade line each; the shade line of the upper board on
the face of the lower one is the plank seam) / black gap / the frame's bottom lip in shade metal / black gap to the
next beam. Each end has a 3 px strap with two rivets, joined to the rail and the lip, and a black gap toward the
wood. Stacked beams read as paneling in a rack; a single beam is a framed plank; a turned beam is a framed post.

- **Built by the lumber facility, not a fort**: no nailed loose planks. The wood is sawn boards set in a metal frame
  with gaps around them, as the flume lining and the plank wall of the bridge's mill; the frame is his rail and his
  strap. THEME.md: "metal frameworks ... with wood as the panels, decks and inlays between them".
- **Sawn wood is lighter than bark.** The boards use the log-end light `C8913E` as the face and the two bark tones as
  grain and shade. The living trunks beside them are bark `C37100` with dark strokes, so built wood and trees stay
  apart, and the boards match the log deck of the bridge (pass 2).
- **Grain**: the bark's short stroke laid along the board, one tone under the face, sparse.
- **Rotation**: the map turns the tile counter-clockwise (top -> left). Everything is shaded across the beam only
  (rail = light on top, lip = shade at the bottom) and nothing along it, so the same pixels are lit from the top left
  in both directions: a turned beam has the light rail on its left and the shade lip on its right. Tileset1's turned
  planks carried their top highlight to the bottom end.
- **The floor surface** is the rail's light line in the tile's top row (art.md: the top art row is the top of the
  block), the same surface as the bridge's rail and his frame.

**Ladder** (same rails as Tileset1: x 1-3 and 12-14, rungs every 8 px): rails are sawn wood posts, rungs are his
metal (light, body, shade) with a bolt px on each rail. Yellow rails merged with the frame of a wall beside the
ladder (pass 5); bright rungs read as "climb" on the forest, the cave wall and black.

**Spikes**: Tileset1's silhouette, pixel for pixel (the hazard keeps its shape); the teal outline and NES greys
become the cave's own greys `3C3C3C` / `A0A0A0` / `FEFFFF`. They stand only in the cave (room10).

**Black fill**: plain `000000` (Tileset1's tile was already that).

**Extras** (`mapping.md`): knot, butt joint, bolted plate with his slot, vent plate with his vent bars, a
crystal-green light in a slot, a mid-span strap, the transition `mid_rail` (his full 8 px rail, his pixels, over one
board: where a beam meets the bridge deck or his frames), a dark recessed plank wall for a background layer (with
and without a strap), a ladder top. The seven `mid_*` tiles replace one middle tile and turn with it.

## What I started from

- theme_bridge: the flume (wood lining between his rail lip and ribs), the log deck on his rail, `plank_cap`
  (a Tileset1 plank wall ending in his post edge), the strap and collar, the light strip, his slot / rivet / vent.
  The beam is the flume's cross-section turned into a wall panel, and `plank_cap` grown into a full frame.
- theme_poc_r2: "02 wall tile" (wood panels in a steel frame with a light strip) and "16 lumber rack": the idea of
  framed panels, redrawn in his yellow metal with black gaps instead of grey steel and outlines.
- Ansimuz: 8 px of `mid_rail` are his pixels (the top rail of `pipe_forest.png`, tile 2). Every other pixel is new.

## Palette (13 colors, all already on screen in the stage)

| Group | Colors | Where |
|---|---|---|
| Black | `000000` | gaps between parts, fill |
| Ansimuz metal | `8A8A00` / `EBD320` / `FFF392` | rail, lip, straps, plates, ladder rungs |
| Wood | `794100` / `C37100` (Ansimuz bark) / `C8913E` (Anokolisa log-end light, as recolored in the stage) | boards, ladder rails |
| Ansimuz crystal greens | `306141` / `49A269` / `71E392` | the light (extra `mid_light` only) |
| Anokolisa cave greys | `3C3C3C` / `A0A0A0` / `FEFFFF` | spikes only |

Tileset1's `E45C10` / `FCA044` / `FCE0A8` / `080808` / `503000` / `AC7C00` / `004058` / `BCBCBC` / `FCFCFC` are gone
from the swapped rooms.

## Passes

Each pass was looked at next to the live rooms (Ansimuz's background) and the bridge screens `4_mill` / `3_village`
at the same scale (`*_cmp_bridge`, `*_cmp_live`, `*_close_4x`, `*_sheet`).

| Pass | Finding | Change |
|---|---|---|
| p1 | First draft: rail, two boards with a black seam, end straps, bark `C37100` as the board body. Already his palette, but the boards had the color and stroke of the trunks beside them, and a butt joint in every beam made a brick pattern | (next) |
| p2 | Tried the log-end light as the board face, with the shade line in mid (top) or dark (bottom) tone. Light face + dark shade: reads as sawn lumber, apart from the trunks, same wood as the bridge deck | Board face `C8913E`; butt joint moved to the extras |
| p3 | Whole rooms next to the bridge: one artist. But the frame was open at the bottom (rail and straps only), a free platform looked unfinished, and a black seam in every beam made big walls stripy | Bottom lip in shade metal closes the frame; the seam became shade-on-face, without black |
| p4 | Closed frame: calmer, panels read as built. Extras adjusted to it. Yellow ladder rails merged with the frame of the wall beside them | (next) |
| p5 | Ladder: wooden rails, metal rungs. First try: rungs over the rails hid the rails (`p5_ladder_wood_rails...`); then rungs between the rails (`p5b`) | Ladder as in p5b; ladder top extra redrawn |
| p6 | Check by script: grain strokes ended exactly on a tile edge (edge columns of neighbours differed) | Strokes cross an edge or stay clear of it; seams of all 87 pair kinds pass |
| p7 | Extras scattered by the render script in room6, room3 and the fort (`p7_extras_mock`): lights and vents add the "facility" read; nothing fights the frame | none |
| p8 | Final build, all rooms, check. Answers below | none |

Answers at p8. **One artist?** Yes: the fort, the bridge deck, flume and mill wall share the rail, strap, rivet, the
tan boards and the black gaps. **Ansimuz's world?** Yes: only his metal, his bark browns and the stage's log-end
tone; the play layer is bright metal and light wood over his darker background (his rule 10). **Lumber facility, not a cheap fantasy fort?** The nailed orange planks are gone; the structures are racks
of framed panels. Without the extras the walls are plain; with a few lights, vents and plates (`p7`) they read as
a plant. **Seamless?** `check_output.txt`: every pair of neighbours the map uses is closed|closed (a joint between
parts) or continues pixel for pixel.

## Check and exceptions

`scripts/check.py` -> `check_output.txt`: ALL OK (2 px grid of the three sheets; palette list; the drop-in sheet
equals the compact one; footprints; 87 kinds of neighbouring pairs; the swapped rooms hold no plank orange and stay
on the 2 px grid). Exceptions for the owner:

1. **Not the NES master palette.** All 13 colors are Ansimuz's / Anokolisa's (close to NES colors, not equal). This
   is the brief ("in Ansimuz's palette") and the bridge's exception 1; it breaks the palette rule of `art.md`.
2. **Colors per 16x16 NES-px tile**: the beam tiles and the ladder hold 6 colors + black (metal 3 + wood 3), the
   light extra 9; `art.md` allows 3 + backdrop. Same as the bridge's exception 2 and his own frame + rock tiles.
3. **The fort gets darker and less orange.** Tileset1's planks were the most saturated tiles of the stage; the new
   wood is the stage's tan and brown, and the yellow frame carries the brightness. The boards and the log platforms
   (Anokolisa) now share one wood.
4. **More regular than before.** One beam with no random variation repeats 326 times; variety comes only from the
   extras, which the map does not place yet (placing them is a TMX edit, not done here).
5. **The map cuts a beam in 8 places** (listed in `wood_inventory.md` and the check): the open cross-section shows
   there, as the open plank did with Tileset1. Most are at room edges. A fix is a map edit.
6. **Ladder footprint**: rails at Tileset1's columns; the rungs lie between the rails (x 4-11) and are 3 px high,
   so 16 of 256 px differ in opacity from Tileset1's ladder. The ladder is now bright yellow and wood in the cave
   rooms too (9 to 12), where it is the only TimberWood piece besides the spikes.
7. **Spikes are a recolor**, not a new drawing: same silhouette, cave greys. They lose the teal glow line.
8. **Compact sheet needs a gid rewrite**; the drop-in sheet does not (`mapping.md`). The drop-in sheet is a new
   1024x1024 file with six tiles; `Tileset1` itself is shared by other stages and was not touched.
9. **`render_room.py` ignores the D flip flag** (turned tiles are drawn only flipped); the copy here fixes it for
   these renders only. The earlier renders of this task (bridge `room13_before/after`) draw the turned planks
   unturned (grain across the post), which is not what the game shows.
10. **No block or gameplay change**: every tile keeps its size and cell; the mockup with extras is a render option.

## Credits (when it goes into the game)

The tiles are new drawings in the style and palette of Ansimuz's "pipe forest" set; `mid_rail` contains his rail
pixels, and the wood tones are those of the stage's Anokolisa tiles. Once the map uses TimberWood, **Tileset1 is no
longer used by this stage** (the open question of its credit, bridge exception 10, goes away for Timber Woman; other
stages still use Tileset1). README lines, extending the bridge's:

```markdown
- Timber Woman
  - Original by [Ansimuz](https://ansimuz.itch.io) ([Mega Bot](https://ansimuz.itch.io/mega-bot)) and [Anokolisa](https://anokolisa.itch.io) ([Forest Tiles](https://anokolisa.itch.io/legacy-classic-vlii-swamp), [Cave Tiles](https://anokolisa.itch.io/legacy-classic-vlii-cave))
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
```

If the owner wants the wood tiles named apart: "Wood tiles made by Claude Fable 5.2, an AI model by Anthropic,
directed by the developer; inspired by Ansimuz (Mega Bot): the metal frames and the palette".
