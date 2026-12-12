# room5, right part: the west face of the mill

Window: tiles x 164..179, y 19..32 of `TimberWoman_16x14_v4.tmx`. Numbers are StructureKit tile ids (`StructureKit.tsx`); the gid in the map is id + firstgid (1204 if the tileset is added after the four that the map lists). `.` = leave the cell as it is. No kit tile is flipped or turned: clear the flip flags of the cell.

## Layer `tiles1` (the solid layer: every number replaces a plank tile (Tileset1 122-124) in the same cell)

```text
  y |164 165 166 167 168 169 170 171 172 173 174 175 176 177 178 179   <- x
 19 |  .   .   .   .   .   .   .   0  19  19  19   0  25  28  25  28
 20 |  .   .   .   .   .   .   .   7   9  12  10   7  12  10   9  12
 21 |  .   .   .   .   .   .   .   0  51  53  51   0  54  54  54  54
 22 |  .   .   .   .   .   .   .   1  51  53  51   1  54  54  54  54
 23 |  .   .   .   .   .   .   .   0  51  53  51   0  54  54  54  54
 24 |  .   .   .   .   .   .   .   7   9  12  10   7  12  10   9  12
 25 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 26 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 27 |  .   .   .   .   .   .   .   .   .   .   .   .   .   .   .   .
 28 |  .   .   .   .   .   .   .  40  41  41  41  43  41  41  41  41
 29 |  .   .   .   .   .   .   .  52  52  52  52   0  52  52  52  52
 30 |  .   .   .   .   .   .   .  52  52  52  52   1  52  52  52  52
 31 |  .   .   .   .   .   .   .  23  22  22  22   0  22  22  22  22
 32 |  .   .   .   .   .   .   .  23  22  22  22   1  22  22  22  22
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
