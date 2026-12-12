# room13: the yard gate (fort)

Window: tiles x 458..473, y 35..48 of `TimberWoman_16x14_v4.tmx`. Numbers are StructureKit tile ids (`StructureKit.tsx`); the gid in the map is id + firstgid (1204 if the tileset is added after the four that the map lists). `.` = leave the cell as it is. No kit tile is flipped or turned: clear the flip flags of the cell.

## Layer `tiles1` (the solid layer: every number replaces a plank tile (Tileset1 122-124) in the same cell)

```text
  y |458 459 460 461 462 463 464 465 466 467 468 469 470 471 472 473   <- x
 35 |  .   .   .   .   7  10   9  12  14  15  16  10   9  12  12   9
 36 |  .   .   .   .   0   .   .   .   .   .   .   .   .   .  60  61
 37 |  .   .   .   .   2   .   .   .   .   .   .   .   .   .  62  63
 38 |  .   .   .   .  59   .   .   .   .   .   .   .   .   .  32  31
 39 |  .   .   .   .   6   .   .   .   .   .   .   .   .   .  20  70
 40 |  .   .   .   .   5   .   .   .   .   .   .   .   .   .  20  19
 41 |  .   .   .   .   .   .   .   .   .  37  39   .   .   .  32  31
 42 |  .   .   .   .   .   .   .   .   .  64  65   .   .   .  26  28
 43 |  .   .   .   .   .   .   .   .   .  68  69   .   .   .  44  47
 44 |  .   .   .   .   .   .   .   .   .  26  30   .   .   .   .   .
 45 |  .   .   .   .   .   .   .   .   .  29  27   .   .   .   .   .
 46 |  .   .   .   .   .   .   .   .   .  48  50   .   .   .   .   .
 47 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 48 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
```

## Layer `tiles0` (decor and ladders in front: ladder cells replace Tileset1 130; the rest are empty cells today)

```text
  y |458 459 460 461 462 463 464 465 466 467 468 469 470 471 472 473   <- x
 35 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 36 |  .   .   .   .   .  86   .  87   .   .   .  87   .  85   .   .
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
| 0 | `post_mid` | solid |
| 2 | `post_collar` | solid |
| 5 | `post_pend` | solid |
| 6 | `post_haz` | solid |
| 7 | `node` | solid |
| 9 | `beam_m` | solid |
| 10 | `beam_m2` | solid |
| 12 | `beam_m3` | solid |
| 14 | `sign_l` | solid |
| 15 | `sign_m` | solid |
| 16 | `sign_r` | solid |
| 19 | `pv` | solid |
| 20 | `pv_l` | solid |
| 26 | `cha_l` | solid |
| 27 | `cha_r` | solid |
| 28 | `chb` | solid |
| 29 | `chb_l` | solid |
| 30 | `chb_r` | solid |
| 31 | `pvb` | solid |
| 32 | `pvb_l` | solid |
| 37 | `roof_l` | solid |
| 39 | `roof_r` | solid |
| 44 | `sill_l` | solid |
| 47 | `sill_lamp` | solid |
| 48 | `foot_l` | solid |
| 50 | `foot_r` | solid |
| 59 | `post_emblem` | solid |
| 60 | `emblem_tl` | solid |
| 61 | `emblem_tr` | solid |
| 62 | `emblem_bl` | solid |
| 63 | `emblem_br` | solid |
| 64 | `win_tl` | solid |
| 65 | `win_tr` | solid |
| 68 | `win_bl` | solid |
| 69 | `win_br` | solid |
| 70 | `win_s` | solid |
| 85 | `brace_l` | decor |
| 86 | `brace_r` | decor |
| 87 | `lamp_hang` | decor |
