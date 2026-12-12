# room5, left part: the deck over the shaft

Window: tiles x 122..139, y 19..32 of `TimberWoman_16x14_v4.tmx`. Numbers are StructureKit tile ids (`StructureKit.tsx`); the gid in the map is id + firstgid (1204 if the tileset is added after the four that the map lists). `.` = leave the cell as it is. No kit tile is flipped or turned: clear the flip flags of the cell.

## Layer `tiles1` (the solid layer: every number replaces a plank tile (Tileset1 122-124) in the same cell)

```text
  y |122 123 124 125 126 127 128 129 130 131 132 133 134 135 136 137 138 139   <- x
 19 |  1   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 20 |  2   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 21 |  0   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 22 |  1   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 23 |  2   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 24 |  0   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 25 |  1   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 26 |  2   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 27 |  0   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 28 |  1   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 29 |  2   .   7   9  12  10   9  12  10   9  12  10   9  12  10   9   7   .
 30 |  0   .   2   .   .   .   .   .   .   .   .   .   .   .   .   .   2   .
 31 |  1   .   0   .   .   .   .   .   .   .   .   .   .   .   .   .   0   .
 32 |  2   .   1   .   .   .   .   .   .   .   .   .   .   .   .   .   1   .
```

## Layer `tiles2` (decor behind the play layer: cells that are empty in this layer today; nothing here is solid)

```text
  y |122 123 124 125 126 127 128 129 130 131 132 133 134 135 136 137 138 139   <- x
 19 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 20 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 21 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 22 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 23 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 24 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 25 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 26 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 27 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 28 |  .   .   .   .  82  83  83  83  83  83  83  83  84   .   .   .   .   .
 29 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 30 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 31 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 32 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
```

## Layer `tiles0` (decor and ladders in front: ladder cells replace Tileset1 130; the rest are empty cells today)

```text
  y |122 123 124 125 126 127 128 129 130 131 132 133 134 135 136 137 138 139   <- x
 19 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 20 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 21 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 22 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 23 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 24 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 25 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 26 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 27 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 28 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 29 |  .  81   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 30 |  .  80   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 31 |  .  80   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 32 |  .  80   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
```

## Legend

| id | piece | kind |
|---|---|---|
| 0 | `post_mid` | solid |
| 1 | `post_mid2` | solid |
| 2 | `post_collar` | solid |
| 7 | `node` | solid |
| 9 | `beam_m` | solid |
| 10 | `beam_m2` | solid |
| 12 | `beam_m3` | solid |
| 80 | `ladder` | climb |
| 81 | `ladder_top` | climb |
| 82 | `rail_l` | decor |
| 83 | `rail_m` | decor |
| 84 | `rail_r` | decor |
