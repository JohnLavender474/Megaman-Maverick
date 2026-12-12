# room14: the hall before the boss

Window: tiles x 474..489, y 35..48 of `TimberWoman_16x14_v4.tmx`. Numbers are StructureKit tile ids (`StructureKit.tsx`); the gid in the map is id + firstgid (1204 if the tileset is added after the four that the map lists). `.` = leave the cell as it is. No kit tile is flipped or turned: clear the flip flags of the cell.

## Layer `tiles1` (the solid layer: every number replaces a plank tile (Tileset1 122-124) in the same cell)

```text
  y |474 475 476 477 478 479 480 481 482 483 484 485 486 487 488 489   <- x
 35 |  9  10  10   9  12   7   9  12  10   9   7  10   9  12  10   9
 36 | 19  21   .   .   .   .   .   .   .   .   .   .   .   .  20  19
 37 | 64  65   .   .   .   .   .   .   .   .   .   .   .   .  64  65
 38 | 66  67   .   .   .   .   .   .   .   .   .   .   .   .  66  67
 39 | 68  69   .   .   .   .   .   .   .   .   .   .   .   .  68  69
 40 | 19  21   .   .   .   .   .   .   .   .   .   .   .   .  20  19
 41 | 31  33   .   .   .   .   .   .   .   .   .   .   .   .  32  31
 42 | 25  30   .   .   .   .   .   .   .   .   .   .   .   .  26  28
 43 | 47  46   .   .   .   .   .   .   .   .   .   .   .   .  44  47
 44 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 45 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 46 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 47 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 48 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
```

## Layer `tiles2` (decor behind the play layer: cells that are empty in this layer today; nothing here is solid)

```text
  y |474 475 476 477 478 479 480 481 482 483 484 485 486 487 488 489   <- x
 35 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 36 |  .   .  94  94  94  98  94  94  94  94  98  94  94  94   .   .
 37 |  .   .  94  94  94  98  94  94  94  94  98  94  94  94   .   .
 38 |  .   .  94  94  94  98  94  60  61  94  98  94  94  94   .   .
 39 |  .   .  94  94  94  98  94  62  63  94  98  94  94  94   .   .
 40 |  .   .  94  94  94  98  94  94  94  94  98  94  94  94   .   .
 41 |  .   .  94  95  94  98  94  94  94  94  98  94  95  94   .   .
 42 |  .   .  94  94  94  98  94  94  94  94  98  94  94  94   .   .
 43 |  .   .  94  94  94  98  94  94  94  94  98  94  94  94   .   .
 44 |  .  97  97  97  97  98  97  97  97  97  98  97  97  97  97   .
 45 |  .  96  96  96  96  98  96  96  96  96  98  96  96  96  96   .
 46 |  .  96  96  96  96  98  96  96  96  96  98  96  96  96  96   .
 47 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 48 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
```

## Layer `tiles0` (decor and ladders in front: ladder cells replace Tileset1 130; the rest are empty cells today)

```text
  y |474 475 476 477 478 479 480 481 482 483 484 485 486 487 488 489   <- x
 35 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 36 |  .   .   .  87   .   .   .   .   .   .   .   .  87   .   .   .
 37 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 38 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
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
| 7 | `node` | solid |
| 9 | `beam_m` | solid |
| 10 | `beam_m2` | solid |
| 12 | `beam_m3` | solid |
| 19 | `pv` | solid |
| 20 | `pv_l` | solid |
| 21 | `pv_r` | solid |
| 25 | `cha` | solid |
| 26 | `cha_l` | solid |
| 28 | `chb` | solid |
| 30 | `chb_r` | solid |
| 31 | `pvb` | solid |
| 32 | `pvb_l` | solid |
| 33 | `pvb_r` | solid |
| 44 | `sill_l` | solid |
| 46 | `sill_r` | solid |
| 47 | `sill_lamp` | solid |
| 60 | `emblem_tl` | solid |
| 61 | `emblem_tr` | solid |
| 62 | `emblem_bl` | solid |
| 63 | `emblem_br` | solid |
| 64 | `win_tl` | solid |
| 65 | `win_tr` | solid |
| 66 | `win_ml` | solid |
| 67 | `win_mr` | solid |
| 68 | `win_bl` | solid |
| 69 | `win_br` | solid |
| 87 | `lamp_hang` | decor |
| 94 | `back` | decor |
| 95 | `back_win` | decor |
| 96 | `back_h` | decor |
| 97 | `back_rail` | decor |
| 98 | `back_post` | decor |
