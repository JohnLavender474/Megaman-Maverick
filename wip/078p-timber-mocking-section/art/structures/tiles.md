# StructureKit: the tiles

Written by `scripts/build.py`. Tile ids as in `StructureKit.tsx` (10 columns, 32 px tiles).

| id | piece | kind | what |
|---|---|---|---|
| 0 | `post_mid` | solid | post shaft |
| 1 | `post_mid2` | solid | post shaft, second grain |
| 2 | `post_collar` | solid | shaft with a strap (a joint every 3 tiles) |
| 3 | `post_cap` | solid | free top of a post: metal cap (walkable top) |
| 4 | `post_base` | solid | post standing on ground or deck: metal shoe |
| 5 | `post_pend` | solid | hanging end of a post: metal tip with a lamp |
| 6 | `post_haz` | solid | hazard sleeve on a post |
| 7 | `node` | solid | joint box at corners, T and cross joins: plate + the end grain of the cross beam |
| 8 | `beam_l` | solid | beam, left end: metal end cap |
| 9 | `beam_m` | solid | beam, middle |
| 10 | `beam_m2` | solid | beam, middle with a splice strap (rhythm every 3 tiles) |
| 11 | `beam_r` | solid | beam, right end: metal end cap |
| 12 | `beam_m3` | solid | beam, middle, second grain |
| 13 | `beam_haz` | solid | beam with a hazard sleeve (crane rail, drop zone) |
| 14 | `sign_l` | solid | the TIMBER sign on a beam (3 tiles) |
| 15 | `sign_m` | solid | the TIMBER sign on a beam (3 tiles) |
| 16 | `sign_r` | solid | the TIMBER sign on a beam (3 tiles) |
| 17 | `truss_a` | solid | truss web under a beam (alternate a, b); bottom chord in metal |
| 18 | `truss_b` | solid | truss web, second half |
| 19 | `pv` | solid | infill: vertical boards |
| 20 | `pv_l` | solid | infill at the left edge of a wall (timber stile) |
| 21 | `pv_r` | solid | infill at the right edge of a wall (timber stile) |
| 22 | `ph` | solid | infill: horizontal boards |
| 23 | `ph_l` | solid | infill at the left edge of a wall (timber stile) |
| 24 | `ph_r` | solid | infill at the right edge of a wall (timber stile) |
| 25 | `cha` | solid | infill: chevron half / |
| 26 | `cha_l` | solid | infill at the left edge of a wall (timber stile) |
| 27 | `cha_r` | solid | infill at the right edge of a wall (timber stile) |
| 28 | `chb` | solid | infill: chevron half \ |
| 29 | `chb_l` | solid | infill at the left edge of a wall (timber stile) |
| 30 | `chb_r` | solid | infill at the right edge of a wall (timber stile) |
| 31 | `pvb` | solid | vertical boards under a floor line (rail strip) |
| 32 | `pvb_l` | solid | same, left edge |
| 33 | `pvb_r` | solid | same, right edge |
| 34 | `cap_l` | solid | walkable top of a wall or booth: his rail |
| 35 | `cap_m` | solid | walkable top of a wall or booth: his rail |
| 36 | `cap_r` | solid | walkable top of a wall or booth: his rail |
| 37 | `roof_l` | solid | roof of a booth or hut: corrugated sheet in his coil reds, metal ridge and eave (walkable) |
| 38 | `roof_m` | solid | roof of a booth or hut: corrugated sheet in his coil reds, metal ridge and eave (walkable) |
| 39 | `roof_r` | solid | roof of a booth or hut: corrugated sheet in his coil reds, metal ridge and eave (walkable) |
| 40 | `deck_l` | solid | floor deck: his rail over horizontal boards |
| 41 | `deck_m` | solid | floor deck: his rail over horizontal boards |
| 42 | `deck_r` | solid | floor deck: his rail over horizontal boards |
| 43 | `deck_clamp` | solid | deck over a post: his clamp on the rail |
| 44 | `sill_l` | solid | hanging bottom of a wall / door header: hazard lip |
| 45 | `sill_m` | solid | hanging bottom of a wall / door header: hazard lip |
| 46 | `sill_r` | solid | hanging bottom of a wall / door header: hazard lip |
| 47 | `sill_lamp` | solid | door header with a signal lamp |
| 48 | `foot_l` | solid | wall standing on the ground: metal plinth |
| 49 | `foot_m` | solid | wall standing on the ground: metal plinth |
| 50 | `foot_r` | solid | wall standing on the ground: metal plinth |
| 51 | `logs` | solid | stacked logs seen end-on (4 per tile) |
| 52 | `biglog` | solid | one big log end (retaining wall, medallion row) |
| 53 | `logs_strap` | solid | stacked logs with a strap |
| 54 | `stack` | solid | stack of sawn boards seen end-on |
| 55 | `vent` | solid | vent plate in a board wall |
| 56 | `lamp` | solid | wall lamp (crystal green) |
| 57 | `haz_band` | solid | hazard stripe across horizontal boards |
| 58 | `emblem_s` | solid | small facility emblem (saw blade + log end) on a red plate |
| 59 | `post_emblem` | solid | emblem plate on a post (same art as emblem_s) |
| 60 | `emblem_tl` | solid | the big emblem medallion (2x2): saw blade around a log end, red plate, his frame |
| 61 | `emblem_tr` | solid | the big emblem medallion (2x2): saw blade around a log end, red plate, his frame |
| 62 | `emblem_bl` | solid | the big emblem medallion (2x2): saw blade around a log end, red plate, his frame |
| 63 | `emblem_br` | solid | the big emblem medallion (2x2): saw blade around a log end, red plate, his frame |
| 64 | `win_tl` | solid | lit window, 2 wide: top / middle (repeat or leave out) / bottom |
| 65 | `win_tr` | solid | lit window, 2 wide: top / middle (repeat or leave out) / bottom |
| 66 | `win_ml` | solid | lit window, 2 wide: top / middle (repeat or leave out) / bottom |
| 67 | `win_mr` | solid | lit window, 2 wide: top / middle (repeat or leave out) / bottom |
| 68 | `win_bl` | solid | lit window, 2 wide: top / middle (repeat or leave out) / bottom |
| 69 | `win_br` | solid | lit window, 2 wide: top / middle (repeat or leave out) / bottom |
| 70 | `win_s` | solid | small window (1 tile) |
| 71 | `door_tl` | solid | sliding hatch in a facade (2x2) |
| 72 | `door_tr` | solid | sliding hatch in a facade (2x2) |
| 73 | `door_bl` | solid | sliding hatch in a facade (2x2) |
| 74 | `door_br` | solid | sliding hatch in a facade (2x2) |
| 75 | `crate` | solid | crate (1 tile): X brace, metal corners |
| 76 | `crate_tl` | solid | big crate (2x2) |
| 77 | `crate_tr` | solid | big crate (2x2) |
| 78 | `crate_bl` | solid | big crate (2x2) |
| 79 | `crate_br` | solid | big crate (2x2) |
| 80 | `ladder` | climb | ladder: wood rails, metal rungs (rails at x 1-3 and 12-14, as Tileset1 130) |
| 81 | `ladder_top` | climb | ladder, top cell: metal caps on the rails |
| 82 | `rail_l` | decor | railing on a deck (decor, above the solid cell) |
| 83 | `rail_m` | decor | railing on a deck (decor, above the solid cell) |
| 84 | `rail_r` | decor | railing on a deck (decor, above the solid cell) |
| 85 | `brace_l` | decor | knee brace under a beam, beside a post (decor): brace_r stands right of the post |
| 86 | `brace_r` | decor | knee brace under a beam, beside a post (decor): brace_r stands right of the post |
| 87 | `lamp_hang` | decor | pendant lamp under a beam (decor) |
| 88 | `pulley` | decor | pulley under a beam (decor); the ropes go on in rope / hook |
| 89 | `rope` | decor | the two ropes of the pulley (decor) |
| 90 | `hook` | decor | spreader bar and hook at the end of the ropes (decor) |
| 91 | `awn_l` | decor | awning hanging under a beam or wall (decor): his coil reds |
| 92 | `awn_m` | decor | awning hanging under a beam or wall (decor): his coil reds |
| 93 | `awn_r` | decor | awning hanging under a beam or wall (decor): his coil reds |
| 94 | `back` | decor | back wall: dark boards (decor, behind the play layer) |
| 95 | `back_win` | decor | back wall with a dim window (decor) |
| 96 | `back_h` | decor | back wall, lower part: dark horizontal boards (decor) |
| 97 | `back_rail` | decor | back wall: the dado rail between the upper and the lower boards (decor) |
| 98 | `back_post` | decor | back post: a dark post behind the play layer (decor) |
