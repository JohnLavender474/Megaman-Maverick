# StructureKit v2: the tiles

Written by `scripts/build.py`. Tile ids as in `StructureKit_v2.tsx` (10 columns, 32 px tiles). Ids 0-98 are v1.
`warning` = carries a hazard stripe: use it only on a solid beside something that hurts. `v1 only` = kept so that v1 grids stay valid; not for new rooms.

| id | piece | role | what |
|---|---|---|---|
| 0 | `post_mid` | solid | post shaft |
| 1 | `post_mid2` | solid | post shaft, second grain |
| 2 | `post_collar` | solid | shaft with a strap (a joint every 3 tiles) |
| 3 | `post_cap` | solid | free top of a post: metal cap (walkable top) |
| 4 | `post_base` | solid | post standing on ground or deck: metal shoe |
| 5 | `post_pend` | solid | hanging end of a post: metal tip with a lamp |
| 6 | `post_haz` | solid | hazard sleeve on a post **warning** |
| 7 | `node` | solid | joint box at corners, T and cross joins: plate + the end grain of the cross beam |
| 8 | `beam_l` | solid | beam, left end: metal end cap |
| 9 | `beam_m` | solid | beam, middle |
| 10 | `beam_m2` | solid | beam, middle with a splice strap (rhythm every 3 tiles) |
| 11 | `beam_r` | solid | beam, right end: metal end cap |
| 12 | `beam_m3` | solid | beam, middle, second grain |
| 13 | `beam_haz` | solid | beam with a hazard sleeve (crane rail, drop zone) **warning** |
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
| 44 | `sill_l` | solid | hanging bottom of a wall / door header: hazard lip **warning** |
| 45 | `sill_m` | solid | hanging bottom of a wall / door header: hazard lip **warning** |
| 46 | `sill_r` | solid | hanging bottom of a wall / door header: hazard lip **warning** |
| 47 | `sill_lamp` | solid | door header with a signal lamp **warning** |
| 48 | `foot_l` | solid | wall standing on the ground: metal plinth |
| 49 | `foot_m` | solid | wall standing on the ground: metal plinth |
| 50 | `foot_r` | solid | wall standing on the ground: metal plinth |
| 51 | `logs` | solid | stacked logs seen end-on (4 per tile) |
| 52 | `biglog` | solid | one big log end (retaining wall, medallion row) |
| 53 | `logs_strap` | solid | stacked logs with a strap |
| 54 | `stack` | solid | stack of sawn boards seen end-on |
| 55 | `vent` | solid | vent plate in a board wall |
| 56 | `lamp` | solid | wall lamp (crystal green) |
| 57 | `haz_band` | solid | hazard stripe across horizontal boards **warning** |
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
| 73 | `door_bl` | solid | sliding hatch in a facade (2x2) **warning** |
| 74 | `door_br` | solid | sliding hatch in a facade (2x2) **warning** |
| 75 | `crate` | solid | crate (1 tile): X brace, metal corners |
| 76 | `crate_tl` | solid | big crate (2x2) |
| 77 | `crate_tr` | solid | big crate (2x2) |
| 78 | `crate_bl` | solid | big crate (2x2) |
| 79 | `crate_br` | solid | big crate (2x2) |
| 80 | `ladder` | climb | ladder: wood rails, metal rungs (rails at x 1-3 and 12-14, as Tileset1 130) |
| 81 | `ladder_top` | climb | ladder, top cell: metal caps on the rails |
| 82 | `rail_l` | trim | railing on a deck (decor, above the solid cell) **v1 only: bright and wide, reads as a ledge; use bgrail_l** |
| 83 | `rail_m` | trim | railing on a deck (decor, above the solid cell) **v1 only: bright and wide, reads as a ledge; use bgrail_m** |
| 84 | `rail_r` | trim | railing on a deck (decor, above the solid cell) **v1 only: bright and wide, reads as a ledge; use bgrail_r** |
| 85 | `brace_l` | trim | knee brace under a beam, beside a post (decor): brace_r stands right of the post |
| 86 | `brace_r` | trim | knee brace under a beam, beside a post (decor): brace_r stands right of the post |
| 87 | `lamp_hang` | trim | pendant lamp under a beam (decor) |
| 88 | `pulley` | trim | pulley under a beam (decor); the ropes go on in rope / hook |
| 89 | `rope` | trim | the two ropes of the pulley (decor) |
| 90 | `hook` | trim | spreader bar and hook at the end of the ropes (decor) |
| 91 | `awn_l` | trim | awning hanging under a beam or wall (decor): his coil reds **v1 only: bright and wide, reads as a ledge** |
| 92 | `awn_m` | trim | awning hanging under a beam or wall (decor): his coil reds **v1 only: bright and wide, reads as a ledge** |
| 93 | `awn_r` | trim | awning hanging under a beam or wall (decor): his coil reds **v1 only: bright and wide, reads as a ledge** |
| 94 | `back` | background | back wall: dark boards (decor, behind the play layer) |
| 95 | `back_win` | background | back wall with a dim window (decor) |
| 96 | `back_h` | background | back wall, lower part: dark horizontal boards (decor) |
| 97 | `back_rail` | background | back wall: the dado rail between the upper and the lower boards (decor) |
| 98 | `back_post` | background | back post: a dark post behind the play layer (decor) |
| 99 | `ow_l` | oneway | one-way catwalk (jump up through it): lip with green pass lights over an open truss; left end |
| 100 | `ow_m` | oneway | one-way catwalk (jump up through it): lip with green pass lights over an open truss; middle |
| 101 | `ow_r` | oneway | one-way catwalk (jump up through it): lip with green pass lights over an open truss; right end |
| 102 | `ow_1` | oneway | one-way catwalk (jump up through it): lip with green pass lights over an open truss; one tile wide |
| 103 | `ow_sup` | oneway | one-way catwalk (jump up through it): lip with green pass lights over an open truss; middle with the clamp of a support (every 3 or 4 tiles) |
| 104 | `ow_wall_l` | oneway | one-way catwalk (jump up through it): lip with green pass lights over an open truss; end on a wall to its left (perch) |
| 105 | `ow_wall_r` | oneway | one-way catwalk (jump up through it): lip with green pass lights over an open truss; end on a wall to its right (perch) |
| 106 | `ladder_ow` | climb | ladder top in a catwalk: the lip runs on between the rails |
| 107 | `strut` | background | thin support of a catwalk: dark, never a body |
| 108 | `strut_base` | background | strut on ground or deck |
| 109 | `strut_mud` | background | strut that stands in mud: put it in the cell above the mud surface |
| 110 | `strut_x` | background | strut with a cross tie |
| 111 | `hang` | background | hanger rod of a catwalk (from a beam, a branch or the canopy) |
| 112 | `hang_top` | background | hanger rod, top: anchor plate under a solid |
| 113 | `stilt` | background | stilt pier (dark log, 8 px): carries a walkway, you walk and wade in front of it |
| 114 | `stilt_cap` | background | stilt under a deck: clamp |
| 115 | `stilt_band` | background | stilt with a strap (every 3 tiles) |
| 116 | `stilt_mud` | background | stilt that meets mud: boot and a ring; the cell above the mud surface |
| 117 | `stilt_base` | background | stilt on dry ground: shoe |
| 118 | `post_mud` | solid | solid pier that meets mud: metal boot, mud laps at it; the cell above the mud surface |
| 119 | `soffit_l` | solid | hanging bottom of a wall, door header: metal lip with slots (v2: no hazard stripe) |
| 120 | `soffit_m` | solid | hanging bottom of a wall, door header: metal lip with slots (v2: no hazard stripe) |
| 121 | `soffit_r` | solid | hanging bottom of a wall, door header: metal lip with slots (v2: no hazard stripe) |
| 122 | `soffit_lamp` | solid | door header with a lamp |
| 123 | `way_r` | solid | wall plate: the way on is to the right (beside or over a gate) |
| 124 | `way_l` | solid | wall plate: the way on is to the left |
| 125 | `step_r` | solid | stair tread: the rail ends in a clamp at the riser (step_r = the stair climbs to the right) |
| 126 | `step_l` | solid | stair tread: the rail ends in a clamp at the riser (step_l = the stair climbs to the left) |
| 127 | `block1` | solid | one-tile block (bollard): rail, stiles, plinth |
| 128 | `in_tl` | solid | inner corner of a wall mass (the open cell lies diagonally at the tl): gusset |
| 129 | `in_tr` | solid | inner corner of a wall mass (the open cell lies diagonally at the tr): gusset |
| 130 | `in_bl` | solid | inner corner of a wall mass (the open cell lies diagonally at the bl): gusset |
| 131 | `in_br` | solid | inner corner of a wall mass (the open cell lies diagonally at the br): gusset |
| 132 | `deck_check` | solid | checkpoint plate in a floor deck: a green lamp in the rail |
| 133 | `door2_bl` | solid | sliding hatch, bottom row with a kick plate (v2: no hazard stripe); under door_tl |
| 134 | `door2_br` | solid | sliding hatch, bottom row; under door_tr |
| 135 | `ar_wall_l` | solid | arena wall, left side of the room: timber with a light channel on the inner face |
| 136 | `ar_wall_r` | solid | arena wall, right side of the room |
| 137 | `ar_top` | solid | arena ceiling: timber with a light channel on the under side |
| 138 | `ar_corner_tl` | solid | arena frame corner: joint plate, the light channel turns |
| 139 | `ar_corner_tr` | solid | arena frame corner: joint plate, the light channel turns |
| 140 | `ar_gate_l` | solid | arena wall end over a gate: header with a lamp |
| 141 | `ar_gate_r` | solid | arena wall end over a gate: header with a lamp |
| 142 | `crest_l` | solid | arena crest in the ceiling (2 wide): the half saw of the emblem |
| 143 | `crest_r` | solid | arena crest, right half |
| 144 | `saw_up` | hazard | saw teeth (up) on a hazard-striped base: it hurts |
| 145 | `saw_dn` | hazard | saw teeth (down) on a hazard-striped base: it hurts |
| 146 | `bg_wall_l` | background | facade wall, left edge (the middle is `back`) |
| 147 | `bg_wall_r` | background | facade wall, right edge |
| 148 | `bg_roof_l` | background | facade roof: dark red sheet, eave |
| 149 | `bg_roof_m` | background | facade roof: dark red sheet, eave |
| 150 | `bg_roof_r` | background | facade roof: dark red sheet, eave |
| 151 | `bg_saw_a` | background | sawtooth mill roof, low half (a + b = one tooth, repeat) |
| 152 | `bg_saw_b` | background | sawtooth mill roof, high half with the glazed drop |
| 153 | `bg_base_l` | background | facade wall on the ground: dark plinth |
| 154 | `bg_base` | background | facade wall on the ground: dark plinth |
| 155 | `bg_base_r` | background | facade wall on the ground: dark plinth |
| 156 | `bg_door_t` | background | facade door, top (1 wide, 2 high) |
| 157 | `bg_door_b` | background | facade door, bottom |
| 158 | `bg_emblem_tl` | background | the emblem on a back wall, dim (2x2) |
| 159 | `bg_emblem_tr` | background | the emblem on a back wall, dim (2x2) |
| 160 | `bg_emblem_bl` | background | the emblem on a back wall, dim (2x2) |
| 161 | `bg_emblem_br` | background | the emblem on a back wall, dim (2x2) |
| 162 | `bg_tank_t` | background | silo behind the play layer (1 wide): top / middle / legs |
| 163 | `bg_tank_m` | background | silo behind the play layer (1 wide): top / middle / legs |
| 164 | `bg_tank_b` | background | silo behind the play layer (1 wide): top / middle / legs |
| 165 | `bg_logs` | background | log rack behind the play layer: dim log ends |
| 166 | `bg_deck_l` | background | far walkway behind the play layer (on stilts) |
| 167 | `bg_deck_m` | background | far walkway behind the play layer (on stilts) |
| 168 | `bg_deck_r` | background | far walkway behind the play layer (on stilts) |
| 169 | `bgrail_l` | background | railing, dark (replaces v1 rail_*): stands behind the player |
| 170 | `bgrail_m` | background | railing, dark (replaces v1 rail_*): stands behind the player |
| 171 | `bgrail_r` | background | railing, dark (replaces v1 rail_*): stands behind the player |
| 172 | `check_t` | background | checkpoint beacon, head (behind the player; the bright part is deck_check) |
| 173 | `check_b` | background | checkpoint beacon, pole and foot |
| 174 | `fg_post` | foreground | foreground post: 4 px, in front of the player, hides at most 2 px of anything |
| 175 | `fg_post_band` | foreground | foreground post with a band (every 3 or 4 tiles) |
| 176 | `fg_beam` | foreground | foreground beam: 4 px, along the top of the view only |
| 177 | `fg_node` | foreground | foreground post under the foreground beam: joint |
| 178 | `fg_post_base` | foreground | foreground post, foot |
| 179 | `node_rb` | solid | the node again, for the Lines terrain set (corner: right + down); same pixels as `node` |
| 180 | `node_lb` | solid | the node again, for the Lines terrain set (corner: left + down); same pixels as `node` |
| 181 | `node_tr` | solid | the node again, for the Lines terrain set (corner: up + right); same pixels as `node` |
| 182 | `node_tl` | solid | the node again, for the Lines terrain set (corner: up + left); same pixels as `node` |
| 183 | `node_t_d` | solid | the node again, for the Lines terrain set (T: left + right + down); same pixels as `node` |
| 184 | `node_t_u` | solid | the node again, for the Lines terrain set (T: left + right + up); same pixels as `node` |
| 185 | `node_t_r` | solid | the node again, for the Lines terrain set (T: up + down + right); same pixels as `node` |
| 186 | `node_t_l` | solid | the node again, for the Lines terrain set (T: up + down + left); same pixels as `node` |
