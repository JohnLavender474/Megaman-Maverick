# boss room: the felling yard under the crane

Window: tiles x 490..505, y 35..48 of `TimberWoman_16x14_v4.tmx`. Numbers are StructureKit tile ids (`StructureKit.tsx`); the gid in the map is id + firstgid (1204 if the tileset is added after the four that the map lists). `.` = leave the cell as it is. No kit tile is flipped or turned: clear the flip flags of the cell.

## Layer `tiles1` (the solid layer: every number replaces a plank tile (Tileset1 122-124) in the same cell)

```text
  y |490 491 492 493 494 495 496 497 498 499 500 501 502 503 504 505   <- x
 35 |  7   9  13   7  13  58  14  15  16  58  13   7  13   9  10  12
 36 |  0   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 37 |  2   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 38 | 59   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 39 |  1   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 40 |  2   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 41 |  0   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 42 |  6   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 43 |  5   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 44 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 45 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 46 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 47 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 48 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
```

## Layer `tiles0` (decor and ladders in front: ladder cells replace Tileset1 130; the rest are empty cells today)

```text
  y |490 491 492 493 494 495 496 497 498 499 500 501 502 503 504 505   <- x
 35 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 36 |  .  86   .  88   .   .   .   .   .   .   .  88   .   .   .   .
 37 |  .   .   .  89   .   .   .   .   .   .   .  90   .   .   .   .
 38 |  .   .   .  90   .   .   .   .   .   .   .   .   .   .   .   .
 39 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 40 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 41 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 42 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 43 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 44 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 45 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 46 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 47 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 48 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
```

## Legend

| id | piece | kind |
|---|---|---|
| 0 | `post_mid` | solid |
| 1 | `post_mid2` | solid |
| 2 | `post_collar` | solid |
| 5 | `post_pend` | solid |
| 6 | `post_haz` | solid |
| 7 | `node` | solid |
| 9 | `beam_m` | solid |
| 10 | `beam_m2` | solid |
| 12 | `beam_m3` | solid |
| 13 | `beam_haz` | solid |
| 14 | `sign_l` | solid |
| 15 | `sign_m` | solid |
| 16 | `sign_r` | solid |
| 58 | `emblem_s` | solid |
| 59 | `post_emblem` | solid |
| 86 | `brace_r` | decor |
| 88 | `pulley` | decor |
| 89 | `rope` | decor |
| 90 | `hook` | decor |
