# Trees of the Timber Woman stage: inventory

Map: `assets/tiled_maps/tmx/TimberWoman_16x14_v4.tmx` (550x100 tiles, layers `tiles2`, `tiles1`, `tiles0`).
Counts are gids in the TMX over all three layers (flip flags masked). Tile id = gid - firstgid.

## Tree tiles: all in `Anokolisa_Swamp_Tileset` (firstgid 1, `assets/tiled_maps/png/Anokolisa_Swamp_Tileset.png`, 5 columns)

| tile id | gid | what | uses (tiles2 + tiles1 + tiles0) | this round |
|---|---|---|---|---|
| 8 | 9 | trunk top, left half (bark fades up into the dark) | 10 + 11 + 0 = 21 | edited |
| 9 | 10 | trunk top, right half | 10 + 11 + 0 = 21 | edited |
| 13 | 14 | trunk middle, left half (repeats up the trunk) | 68 + 59 + 0 = 127 | edited |
| 14 | 15 | trunk middle, right half | 68 + 63 + 0 = 131 | edited |
| 18 | 19 | trunk base with roots, left half | 11 + 9 + 0 = 20 | edited |
| 19 | 20 | trunk base with roots, right half | 11 + 10 + 0 = 21 | edited |
| 27 | 28 | leaf cluster, dense (canopy decor, transparent) | 0 + 49 + 57 = 106 | unchanged |
| 28 | 29 | leaf cluster, medium | 0 + 65 + 111 = 176 | unchanged |
| 29 | 30 | leaf cluster, sparse | 0 + 152 + 167 = 319 | unchanged |
| 47 | 48 | black canopy mask with leaf-shaped holes (hides the background) | 81 + 31 + 0 = 112 | unchanged |
| 48 | 49 | canopy mask, second half | 9 + 27 + 0 = 36 | unchanged |
| 52, 53 | 53, 54 | canopy mask, lower row | 4 + 9 = 13, 3 + 7 = 10 | unchanged |
| 57 | 58 | canopy mask fringe (top edge) | 22 + 47 + 0 = 69 | unchanged |
| 58 | 59 | canopy mask fringe (side edge) | 30 + 29 + 0 = 59 | unchanged |

A trunk is always 2 tiles wide: 8|9 on top, 13|14 repeated, 18|19 at the ground. No trunk tile is flipped in the map.
Trunks per room (pairs of 13|14): room1 38-42, room8 34, room13 28, room5 12, room2 7, boss_room 6, room7 2.
Rooms 3, 4, 6, 9-12, 14 and heart_room have no trunk.

There are **no branch, limb or stump tiles** in the stage, and no root tile besides the base pair. The green trunk
(ids 45, 46, 50, 51, 55, 56) and the log tiles (34, 37-43) of the tileset are not used as trees in this map.

Related, not trees: ids 22-24 (gids 23-25; 50, 49 and 49 uses) are the yellow grass arcs on the ground in room1 and
room8; id 44 (gid 45, 655 uses) is the thin rope/pole; ids 0-7, 10, 12, 15, 20, 25 are ground and mud.

## Other tilesets

- `Tileset1` (firstgid 71): gids 193-195, 170, 201, 941: wooden planks and the ladder. No trees.
- `pipe_forest` (firstgid 1095): no tile of it is used in the map.
- `Anokolisa_Cave_Tileset` (firstgid 1116): cave rock and scaffolds. No trees.

## Background

`assets/sprites/frames/Backgrounds3/ForestBKG_v2.png` (672x224, drawn at 2x, repeated; object `ForestBKG_v2` in the
`backgrounds` layer) holds the far trees: three canopies, six thin trunks (each with a strap of 3 rows; one long
trunk at x 620-640 has two straps), the brown pipes that run into the trunks, the teal plants and the ferns. Most of
the canopy and all thin trunks seen in the room renders come from this image, not from tiles.
