# Inventory: the Tileset1 tiles of Timber Woman's stage

Map: `assets/tiled_maps/tmx/TimberWoman_16x14_v4.tmx` (branch 078p worktree). Tileset: `Tileset1`
(`assets/tiled_maps/tsx/Tileset1.tsx`, image `assets/tiled_maps/png/Tileset1_Full_32x32.png`, 32 columns, 1024 tiles,
first gid 71). Its source is not credited per stage in the README. Counted over the three tile layers (`tiles2`,
`tiles1`, `tiles0`); renders in `before/` (game scale, made with `scripts/render_room_wood.py`).

## Finding

The map places **six** Tileset1 tiles, 1138 cells in all. Every wooden structure of the stage (the fort at the end of
room13, the pre-boss hall room14, the boss room, the tower of rooms 2 to 7) is built from **one piece**: a plank
beam of three tiles (122 left, 123 middle, 124 right; 96x32 game px), placed flat or turned 90 degrees. There are no
separate wall, floor, corner, post or background tiles: a floor is a row of beams, a wall is a stack of flat beams or a
row of turned ones, a post is one turned beam. All beams are in `tiles1` (the solid layer); none is a background.

| Tileset1 id (col, row) | What | Layer | Cells | Flags |
|---|---|---|---|---|
| 122 (26, 3) | plank beam, left end: light edge on top and left, two nails | tiles1 | 328 | 181 flat, 147 turned |
| 123 (27, 3) | plank beam, middle: grain only | tiles1 | 326 | 181 flat, 145 turned |
| 124 (28, 3) | plank beam, right end: two nails, dark right edge | tiles1 | 326 | 181 flat, 145 turned |
| 130 (2, 4) | ladder (transparent; rails at x 1-3 and 12-14 NES px, rungs every 8 NES px) | tiles0 | 106 | none |
| 99 (3, 3) | spikes (transparent; a tall and a short spike) | tiles0 | 48 | none |
| 870 (6, 27) | plain black fill | tiles1 | 4 | none |

"Turned" is Tiled's flag pair V + D (`0x60000000`): 90 degrees counter-clockwise. A turned beam has 124 on top, 123
in the middle and 122 at the bottom; the tile's top edge becomes its left edge. `render_room.py` ignored the D flag
(it drew turned planks only flipped); the copy `scripts/render_room_wood.py` honors it, as the game does.

## Where (cells per room)

| Room | 122 | 123 | 124 | 130 ladder | 99 spikes | 870 black | beam cells flat | beam cells turned |
|---|---|---|---|---|---|---|---|---|
| room1 | 2 | 1 | 1 |  |  |  | 0 | 4 |
| room2 | 11 | 9 | 9 | 10 |  |  | 12 | 17 |
| room3 | 34 | 36 | 34 | 13 |  | 4 | 51 | 53 |
| room4 | 32 | 32 | 32 | 7 |  |  | 47 | 49 |
| room5 | 51 | 41 | 42 | 4 |  |  | 78 | 56 |
| room6 | 120 | 122 | 120 | 4 |  |  | 250 | 112 |
| room7 | 10 | 9 | 9 | 7 |  |  | 18 | 10 |
| room8 | 11 | 11 | 10 | 10 |  |  | 24 | 8 |
| room9 |  |  |  | 14 |  |  | 0 | 0 |
| room10 |  |  |  | 12 | 48 |  | 0 | 0 |
| room11 |  |  |  | 7 |  |  | 0 | 0 |
| room12 |  |  |  | 14 |  |  | 0 | 0 |
| room13 | 15 | 15 | 15 | 4 |  |  | 9 | 36 |
| room14 | 16 | 16 | 16 |  |  |  | 12 | 36 |
| boss_room | 8 | 8 | 8 |  |  |  | 15 | 9 |
| outside | 18 | 26 | 30 |  |  |  | 27 | 47 |
| **total** | **328** | **326** | **326** | **106** | **48** | **4** | 543 | 437 |

"outside" = cells in no room rectangle: the plank block left of room6 (tiles x 171-179, y 12-18, `before/annex_room5_6.png`)
and single cells on room borders (x 138 / 194-195 / 212-215, y 33-34).

| Room | What the tiles build |
|---|---|
| room13 (the fort, tiles 60-75 of the room) | a gate: two turned beams hanging on the left, a 3-beam lintel, a post of 2 x 2 turned beams on the ground, a double wall (2 x 3 turned beams) on the right edge; the ladder cells are at the room's left end |
| room14 (pre-boss hall) | ceiling of 4 beams, double walls of turned beams left and right (3 beams high) |
| boss_room | ceiling of 5 beams, one turned beam column on the left |
| room6 | the largest structure: ceiling (2 rows), a wall of turned beams between flat ones (left), a floor block 5 beams deep, 4 platforms, 2 posts, the right wall; one ladder |
| room5 | long floor and ceiling runs, posts, the entry of the tower |
| rooms 2, 3, 4, 7 | the shaft: side walls of turned beams, floors and ledges of flat beams, ladders; room3 has the 4 black fill cells behind its top ledge |
| room1, room8 | a few beams where the shaft meets the forest; ladders |
| rooms 9, 10, 11, 12 (cave) | ladders only; room10 also has the 48 spikes (two runs on the stepped cave floor, tile rows y 81 and 82) |

## Neighbours (how the tiles meet)

Counted in `check_output.txt` (section 4: all 87 kinds of neighbouring pairs, both directions, with flags).

- Along a beam: 122 | 123 | 124 always in this order (181 flat triples, 145 turned). The middle never repeats.
- Beam end to beam end: 124 | 122 (137), and every mix of flat and turned ends.
- Stacked: any tile over any tile (122 over 122 / 123 / 124, turned over flat and flat over turned).
- **The map cuts a beam in 8 places** (a middle or an end is missing): (211,8), (211,9) and (192,32) in room6 at the
  room edge, (194,33), (194,34), (122,18), (215,32), (121,60) on room borders. Tileset1 shows an open plank there; the
  replacement shows an open cross-section in the same way.
- Ladder: 98 vertical pairs; 72 of the 106 cells lie over cave / swamp tiles of `tiles1`, the rest over the backdrop.
- Spikes: two runs, 48 cells, 46 side-by-side pairs, over cave tiles of `tiles1`.

## Colors of the six tiles

Planks `E45C10` / `FCA044` / `FCE0A8` + `080808`; ladder `503000` / `AC7C00` / `FCA044`; spikes `004058` / `BCBCBC` /
`FCFCFC`. None is a color of Ansimuz's set; the three plank oranges appear nowhere else in the stage.
