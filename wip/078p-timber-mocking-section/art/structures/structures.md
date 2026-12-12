# The structures of Timber Woman's lumber facility: design language

Draft in `temp/` (#512, branch 078p). Nothing in the repo changed; no TMX edit. Made by Claude Fable 5.2 (an AI model
by Anthropic), directed by the developer. Answers the owner's note of 2026-12-12 16:25: "the fortress and structures
still look like repetitive planks just thrown haphazardly together with no real design or pizazz".

Pictures: `concept_sheet_4x.png` (the language, nine example structures), `renders/` (the live rooms before and
after). Tiles: `StructureKit.png` + `.tsx`, listed in `tiles.md`.

## Why the last round failed, and what changes

The map builds every wall, floor and post from one 3-tile plank beam (980 cells, flat or turned). A better beam is
still a pile of beams. So this round does not draw a beam. It draws **parts of buildings**, and gives each cell of
the map the part that its place in the structure needs. The solid cells stay the same cells.

What the study of the references gave (`study/`, style only):

| Reference | What it does | Taken over |
|---|---|---|
| Ansimuz, `pipe forest preview.png` | A yellow frame (posts, rail) with rock as infill; red coil columns set into the infill at a rhythm; machine blocks as single heroes | Frame + infill + heroes is the whole grammar here; the infill is wood instead of rock |
| `PlantManTileset.png` | Framed glass panels in a metal grid; one logo block | The lit window in a metal frame; one emblem plate |
| `mm10blade.png`, `mm9plug.png` | A crest in a frame on the wall (crossed swords, the "L" medallion) | The big emblem medallion, 2x2 |
| `Mega Man 7 Backgrounds.png` | Walls as plates with ribs at a fixed rhythm; windows in rows | Posts at a rhythm, floor lines, bays |
| `MM2wood_01.png` | One strong idea (the bamboo fence line) carries the stage | One signature: the saw-and-log emblem |

## The grammar

Every structure is **frame, infill, edges, heroes**, in this order of brightness:

1. **Frame = heavy sawn timber in metal joints.** Posts and beams are one tile thick, light wood (`C8913E`), with
   a black gap on each side. Where members meet there is a **node**: a yellow joint box that shows the end grain of
   the cross beam (a small log end). Posts get a strap every third tile, a metal shoe on the ground, a metal cap
   on a free top, and a lamp under a hanging end. Beams have metal end caps, a splice strap every third tile, and a
   thin rail strip as the walking surface.
2. **Infill = boards, darker than the frame** (`C37100` with `794100` seams), in four patterns: vertical, horizontal,
   chevron (two halves that make a herringbone or a diamond), and log ends (small, big, or a stack of sawn boards).
   A bay holds one pattern. A wall edge has a thin timber stile; a wall never ends in raw boards.
3. **Edges say what a surface is.** A top that is walked on is his rail (floor deck, booth cap) or the thin rail
   strip (beam). A bottom that hangs in the air is a hazard lip (over a door, with a signal lamp). A wall on the
   ground stands on a metal plinth. A booth has a red corrugated roof.
4. **Heroes, few and placed.** The emblem (big 2x2, small plate on a post or a beam), the TIMBER sign (3 tiles on a
   beam), lit windows (2 wide, 2 or 3 high; small 1 tile), the sliding hatch (2x2), vents, wall lamps, hazard
   sleeves. One or two per screen.
5. **Decor, never solid.** Pendant lamps, knee braces, railings, pulley with ropes and hook, awning, and the dark
   back wall of an interior (boards, posts, dado rail, dim windows). Decor is thin or dark, so it does not read as
   a block. It sits in cells that are empty today.

Repetition is broken by rhythm (a strap or node every 3 to 5 tiles, bays between posts) and by heroes, not by
noise: no random knots, no scattered variants.

**The signature: the saw-and-log emblem.** A circular saw blade (the cave greys) around a log end, on a red plate
(his coil reds) in his yellow frame. It is the facility's logo: big on the gate tower, in the hall and on the mill;
small on posts and on the crane beam. The node repeats it in small: every joint of the facility shows a log end.

## The structures of the facility

| Kind | Built from | In the live map |
|---|---|---|
| **Gatehouse** | Gantry beam with the sign; tower: emblem, floor line, small window, chevron bay, hazard lip with lamp over the door | The fort of room13 (the tower stands over the boss door) |
| **Pylon** | A post that hangs from the gantry: node, strap, emblem plate, hazard sleeve, lamp | Room13 (left of the gate), boss room (over the door) |
| **Control booth / stilt hut** | Red roof, window, chevron panel, plinth; on a deck on posts as a hut | Room13 (the 2 x 6 block on the ground) |
| **Hall** | Window walls, beam with nodes, pendant lamps; inside: dark back wall with posts, dado, emblem | Room14 |
| **Mill** | Storeys: floor lines with nodes, posts at a rhythm, one pattern per bay; windows, emblem, herringbone, hatch; lumber racks in the lower bays | Room6 left wall and the block west of it (rooms 5 and 6) |
| **Truss roof** | A beam two tiles deep: timber chord, metal web, lamps | Room6 ceiling and its double platform |
| **Log retaining wall** | Deck on his rail with clamps over the posts; a course of big log ends; boards with vents | The floor of rooms 5 and 6 |
| **Catwalk on stilts** | Beam with end caps, nodes over the posts, knee braces, railing, lamp | Room5 (left: only the railing, the cells under that deck are solid), every platform of room6 |
| **Crane beam** | Hazard sleeves, nodes with pulleys and hooks, the sign between two small emblems | Boss room ceiling |
| **Lookout tower, lumber yard (crates, stacks)** | See the concept sheet; tiles are in the kit | Not placed (the map has no such block today) |

## How the map gets the tiles

`scripts/layout.py` reads the map. A turned plank cell is part of a vertical member, a flat one of a horizontal
member; from the neighbours it picks post / wall / beam / truss / deck tiles and their ends (this alone already
gives clean frames: `seam_matrix.png` part C, `renders/auto/`). `scripts/structures.py` then stamps the designed
parts per structure. `grids/*.md` hold the result as tile-id grids for Tiled, per structure and layer.
