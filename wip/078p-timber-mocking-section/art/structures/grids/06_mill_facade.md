# the whole mill facade (no single screen shows it)

Window: tiles x 169..187, y 7..33 of `TimberWoman_16x14_v4.tmx`. Numbers are StructureKit tile ids (`StructureKit.tsx`); the gid in the map is id + firstgid (1204 if the tileset is added after the four that the map lists). `.` = leave the cell as it is. No kit tile is flipped or turned: clear the flip flags of the cell.

## Layer `tiles1` (the solid layer: every number replaces a plank tile (Tileset1 122-124) in the same cell)

```text
  y |169 170 171 172 173 174 175 176 177 178 179 180 181 182 183 184 185 186 187   <- x
  7 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
  8 |  .   .   .   .   .   .   .   .   .   .   .   7   9  12  10   9   7  10   9
  9 |  .   .   .   .   .   .   .   .   .   .   .   0  19  64  65  19   0  17  18
 10 |  .   .   .   .   .   .   .   .   .   .   .   1  19  66  67  19   1   .   .
 11 |  .   .   .   .   .   .   .   .   .   .   .   0  19  68  69  19   0   .   .
 12 |  .   .   7   9  12  10   7  12  10   9  12   7   9  12  10   9   7   .   .
 13 |  .   .   0  19  19  19   0  19  19  19  19   0  19  60  61  19   0   .   .
 14 |  .   .   1  19  70  19   1  19  70  70  19   1  19  62  63  19   1   .   .
 15 |  .   .   0  19  19  19   0  19  19  19  19   0  55  19  19  55   0   .   .
 16 |  .   .   7   9  12  10   7  12  10   9  12   7   9  12  10   9   7   .   .
 17 |  .   .   0  19  19  19   0  25  28  25  28   0  25  28  25  28   0   .   .
 18 |  .   .   1  19  70  19   1  25  28  25  28   1  25  28  25  28   1   .   .
 19 |  .   .   0  19  19  19   0  25  28  25  28   0  25  28  25  28   0   .   .
 20 |  .   .   7   9  12  10   7  12  10   9  12   7   9  12  10   9   7  10   9
 21 |  .   .   0  51  53  51   0  54  54  54  54   0  19  19  19  19   0   .   .
 22 |  .   .   1  51  53  51   1  54  54  54  54   1  56  71  72  56   1   .   .
 23 |  .   .   0  51  53  51   0  54  54  54  54   0  19  73  74  19   0   .   .
 24 |  .   .   7   9  12  10   7  12  10   9  12   7   9  12  10   9   7   .   .
 25 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 26 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 27 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 28 |  .   .  40  41  41  41  43  41  41  41  41  43  41  41  41  41  41  43  41
 29 |  .   .  52  52  52  52   0  52  52  52  52   0  52  52  52  52  52   0  52
 30 |  .   .  52  52  52  52   1  52  52  52  52   1  52  52  52  52  52   1  52
 31 |  .   .  23  22  22  22   0  22  22  22  22   0  22  22  55  22  22   0  22
 32 |  .   .  23  22  22  22   1  22  22  22  22   1  22  22  22  22  22   1  22
 33 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
```

## Legend

| id | piece | kind |
|---|---|---|
| 0 | `post_mid` | solid |
| 1 | `post_mid2` | solid |
| 7 | `node` | solid |
| 9 | `beam_m` | solid |
| 10 | `beam_m2` | solid |
| 12 | `beam_m3` | solid |
| 17 | `truss_a` | solid |
| 18 | `truss_b` | solid |
| 19 | `pv` | solid |
| 22 | `ph` | solid |
| 23 | `ph_l` | solid |
| 25 | `cha` | solid |
| 28 | `chb` | solid |
| 40 | `deck_l` | solid |
| 41 | `deck_m` | solid |
| 43 | `deck_clamp` | solid |
| 51 | `logs` | solid |
| 52 | `biglog` | solid |
| 53 | `logs_strap` | solid |
| 54 | `stack` | solid |
| 55 | `vent` | solid |
| 56 | `lamp` | solid |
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
| 70 | `win_s` | solid |
| 71 | `door_tl` | solid |
| 72 | `door_tr` | solid |
| 73 | `door_bl` | solid |
| 74 | `door_br` | solid |
