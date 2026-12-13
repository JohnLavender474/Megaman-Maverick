# StructureKit v3: the tiles

Written by `scripts/build.py`. Tile ids as in `StructureKit_v3.tsx` (10 columns, 32 px tiles). Ids 0-98 are v1, 99-186 v2 (all redrawn or re-shaded in v3), 187 and up are new in v3. Renamed in v3 (same id): `bg_saw_a` -> `bg_up_a`, `bg_saw_b` -> `bg_up_b`, `bg_door_t` -> `bg_shutter_t`, `bg_door_b` -> `bg_shutter_b`.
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
| 37 | `roof_l` | solid | booth roof (walkable): metal ridge cap, beveled planks, a metal-edged eave with its underside; put a wall row under it |
| 38 | `roof_m` | solid | booth roof (walkable): metal ridge cap, beveled planks, a metal-edged eave with its underside; put a wall row under it |
| 39 | `roof_r` | solid | booth roof (walkable): metal ridge cap, beveled planks, a metal-edged eave with its underside; put a wall row under it |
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
| 64 | `win_tl` | solid | lit window, 2 wide (top / middle: repeat or leave out / bottom): frame with a 2 px bevel, mullion, shadowed reveal, glints, a sill that stands proud |
| 65 | `win_tr` | solid | lit window, 2 wide (top / middle: repeat or leave out / bottom): frame with a 2 px bevel, mullion, shadowed reveal, glints, a sill that stands proud |
| 66 | `win_ml` | solid | lit window, 2 wide (top / middle: repeat or leave out / bottom): frame with a 2 px bevel, mullion, shadowed reveal, glints, a sill that stands proud |
| 67 | `win_mr` | solid | lit window, 2 wide (top / middle: repeat or leave out / bottom): frame with a 2 px bevel, mullion, shadowed reveal, glints, a sill that stands proud |
| 68 | `win_bl` | solid | lit window, 2 wide (top / middle: repeat or leave out / bottom): frame with a 2 px bevel, mullion, shadowed reveal, glints, a sill that stands proud |
| 69 | `win_br` | solid | lit window, 2 wide (top / middle: repeat or leave out / bottom): frame with a 2 px bevel, mullion, shadowed reveal, glints, a sill that stands proud |
| 70 | `win_s` | solid | small window (1 tile): black-tinted glass with a sheen, frame, sill, reveal |
| 71 | `door_tl` | solid | shut sliding glass door in a wall (2 x 2): frame with a 2 px bevel, slide rail with a red lock lamp, pull bars, black-tinted glass (flat 00262D) with a sheen, threshold. Not an entrance |
| 72 | `door_tr` | solid | shut sliding glass door in a wall (2 x 2): frame with a 2 px bevel, slide rail with a red lock lamp, pull bars, black-tinted glass (flat 00262D) with a sheen, threshold. Not an entrance |
| 73 | `door_bl` | solid | glass door, bottom row with a warning threshold: only beside a hazard **warning** |
| 74 | `door_br` | solid | glass door, bottom row with a warning threshold: only beside a hazard **warning** |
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
| 94 | `back` | background | facade / back wall: 8 px boards with a shade edge and a seam (the back plane: 794100, 503000, black) |
| 95 | `back_win` | background | window in a back wall (1 tile): frame with lintel, a sill that stands proud, reveal, black-tinted glass with a sheen |
| 96 | `back_h` | background | back wall, horizontal boards with staggered joints (lower wall, wainscot) |
| 97 | `back_rail` | background | back wall with a dado rail that stands proud (lit top, cast shadow) |
| 98 | `back_post` | background | back wall pilaster (10 px): lit edge, cast shadow, bolts |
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
| 133 | `door2_bl` | solid | shut sliding glass door in a wall (2 x 2): frame with a 2 px bevel, slide rail with a red lock lamp, pull bars, black-tinted glass (flat 00262D) with a sheen, threshold. Not an entrance |
| 134 | `door2_br` | solid | shut sliding glass door in a wall (2 x 2): frame with a 2 px bevel, slide rail with a red lock lamp, pull bars, black-tinted glass (flat 00262D) with a sheen, threshold. Not an entrance |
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
| 146 | `bg_wall_l` | background | facade wall, left edge: corner post, the wall is inset 3 px under the eave |
| 147 | `bg_wall_r` | background | facade wall, right edge |
| 148 | `bg_roof_l` | background | roof seen from the front (any width; sheds, walkway covers): ridge cap, plank roof plane, metal-edged eave and its underside. The wall row under it is back_sh / bg_wall_sh_* |
| 149 | `bg_roof_m` | background | roof seen from the front (any width; sheds, walkway covers): ridge cap, plank roof plane, metal-edged eave and its underside. The wall row under it is back_sh / bg_wall_sh_* |
| 150 | `bg_roof_r` | background | roof seen from the front (any width; sheds, walkway covers): ridge cap, plank roof plane, metal-edged eave and its underside. The wall row under it is back_sh / bg_wall_sh_* |
| 151 | `bg_up_a` | background | gable roof, slope 1:2, 4 tiles: bg_up_a bg_up_b bg_dn_a bg_dn_b. Metal edge, plank thickness, underside, the gable wall in its shadow; the eave overhangs the wall |
| 152 | `bg_up_b` | background | gable roof, second tile (up to the ridge) |
| 153 | `bg_base_l` | background | facade wall on the ground or on a deck: plinth that stands proud |
| 154 | `bg_base` | background | facade wall on the ground or on a deck: plinth that stands proud |
| 155 | `bg_base_r` | background | facade wall on the ground or on a deck: plinth that stands proud |
| 156 | `bg_shutter_t` | background | roller shutter panel, top (1 wide, 2 high): a closed service panel, not a door |
| 157 | `bg_shutter_b` | background | roller shutter panel, bottom |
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
| 187 | `bg_gdoor_tl` | background | background glass door, shut, 2 high: _tl _tr over _bl _br (2 wide), or with the fixed pane _tm / _bm between them (3 or more wide). Dark frame, slide rail, red lock lamp, black-tinted glass (flat 00262D) with a sheen. Not an entrance |
| 188 | `bg_gdoor_tm` | background | background glass door, shut, 2 high: _tl _tr over _bl _br (2 wide), or with the fixed pane _tm / _bm between them (3 or more wide). Dark frame, slide rail, red lock lamp, black-tinted glass (flat 00262D) with a sheen. Not an entrance |
| 189 | `bg_gdoor_tr` | background | background glass door, shut, 2 high: _tl _tr over _bl _br (2 wide), or with the fixed pane _tm / _bm between them (3 or more wide). Dark frame, slide rail, red lock lamp, black-tinted glass (flat 00262D) with a sheen. Not an entrance |
| 190 | `bg_gdoor_bl` | background | background glass door, shut, 2 high: _tl _tr over _bl _br (2 wide), or with the fixed pane _tm / _bm between them (3 or more wide). Dark frame, slide rail, red lock lamp, black-tinted glass (flat 00262D) with a sheen. Not an entrance |
| 191 | `bg_gdoor_bm` | background | background glass door, shut, 2 high: _tl _tr over _bl _br (2 wide), or with the fixed pane _tm / _bm between them (3 or more wide). Dark frame, slide rail, red lock lamp, black-tinted glass (flat 00262D) with a sheen. Not an entrance |
| 192 | `bg_gdoor_br` | background | background glass door, shut, 2 high: _tl _tr over _bl _br (2 wide), or with the fixed pane _tm / _bm between them (3 or more wide). Dark frame, slide rail, red lock lamp, black-tinted glass (flat 00262D) with a sheen. Not an entrance |
| 193 | `back_sh` | background | back wall right under a ceiling, a beam or an eave: the cast shadow |
| 194 | `back_win_lit` | background | the same window, lit from inside (green): a building that is plugged in |
| 195 | `bg_wall_sh_l` | background | facade wall, left edge, right under an eave (cast shadow) |
| 196 | `bg_wall_sh_r` | background | facade wall, right edge, right under an eave |
| 197 | `bg_dn_a` | background | gable roof, third tile (down from the ridge) |
| 198 | `bg_dn_b` | background | gable roof, fourth tile (the right eave) |
| 199 | `bg_pk_l` | background | peaked roof, slope 1:1, 2 tiles: bg_pk_l bg_pk_r (booths, silos, pods) |
| 200 | `bg_pk_r` | background | peaked roof, right half |
| 201 | `bg_gvent` | background | louvre in a gable or a wall (where a door would read worse) |
| 202 | `bay_tl` | background | framed bay, a window onto the forest (9-slice, any size from 2 x 2): frame with a lit face, lintel, a proud sill, shadowed reveal; the inside is see-through |
| 203 | `bay_t` | background | framed bay, a window onto the forest (9-slice, any size from 2 x 2): frame with a lit face, lintel, a proud sill, shadowed reveal; the inside is see-through |
| 204 | `bay_tr` | background | framed bay, a window onto the forest (9-slice, any size from 2 x 2): frame with a lit face, lintel, a proud sill, shadowed reveal; the inside is see-through |
| 205 | `bay_l` | background | framed bay, a window onto the forest (9-slice, any size from 2 x 2): frame with a lit face, lintel, a proud sill, shadowed reveal; the inside is see-through |
| 206 | `bay_c` | background | framed bay, a window onto the forest (9-slice, any size from 2 x 2): frame with a lit face, lintel, a proud sill, shadowed reveal; the inside is see-through; bay_c = pane with a glint |
| 207 | `bay_r` | background | framed bay, a window onto the forest (9-slice, any size from 2 x 2): frame with a lit face, lintel, a proud sill, shadowed reveal; the inside is see-through |
| 208 | `bay_bl` | background | framed bay, a window onto the forest (9-slice, any size from 2 x 2): frame with a lit face, lintel, a proud sill, shadowed reveal; the inside is see-through |
| 209 | `bay_b` | background | framed bay, a window onto the forest (9-slice, any size from 2 x 2): frame with a lit face, lintel, a proud sill, shadowed reveal; the inside is see-through |
| 210 | `bay_br` | background | framed bay, a window onto the forest (9-slice, any size from 2 x 2): frame with a lit face, lintel, a proud sill, shadowed reveal; the inside is see-through |
| 211 | `bay_mv` | background | bay mullion, vertical (in place of bay_c or over it) |
| 212 | `bay_mh` | background | bay transom, horizontal |
| 213 | `bay_mx` | background | bay mullion crossing a transom |
| 214 | `trunk_top_l` | background | tree trunk, 2 tiles wide (scenery, no body): Anokolisa's trunk one tone down (794100 / 503000), so that it is darker than every solid; top (under the canopy) |
| 215 | `trunk_top_r` | background | tree trunk, 2 tiles wide (scenery, no body): Anokolisa's trunk one tone down (794100 / 503000), so that it is darker than every solid; top (under the canopy) |
| 216 | `trunk_l` | background | tree trunk, 2 tiles wide (scenery, no body): Anokolisa's trunk one tone down (794100 / 503000), so that it is darker than every solid |
| 217 | `trunk_r` | background | tree trunk, 2 tiles wide (scenery, no body): Anokolisa's trunk one tone down (794100 / 503000), so that it is darker than every solid |
| 218 | `trunk_base_l` | background | tree trunk, 2 tiles wide (scenery, no body): Anokolisa's trunk one tone down (794100 / 503000), so that it is darker than every solid; base with roots |
| 219 | `trunk_base_r` | background | tree trunk, 2 tiles wide (scenery, no body): Anokolisa's trunk one tone down (794100 / 503000), so that it is darker than every solid; base with roots |
| 220 | `trunk_strap_l` | background | trunk with a metal collar (his strap: a line, a slotted band, a line); above and below a generator panel, or every 4 tiles |
| 221 | `trunk_strap_r` | background | trunk with a metal collar (his strap: a line, a slotted band, a line); above and below a generator panel, or every 4 tiles |
| 222 | `gen_tl` | background | generator meter bolted to a trunk (2 x 2, on trunk_l / trunk_r; redrawn in v3.1): a steel box on four bracket ears, a big white dial, three lamps (green, green, amber), a bolt plate, a bar meter, the socket strip; the left plug is in and its cable-vine leaves down (continue with tray_v, tray_u* or plug_*) |
| 223 | `gen_tr` | background | generator meter bolted to a trunk (2 x 2, on trunk_l / trunk_r; redrawn in v3.1): a steel box on four bracket ears, a big white dial, three lamps (green, green, amber), a bolt plate, a bar meter, the socket strip; the left plug is in and its cable-vine leaves down (continue with tray_v, tray_u* or plug_*) |
| 224 | `gen_bl` | background | generator meter bolted to a trunk (2 x 2, on trunk_l / trunk_r; redrawn in v3.1): a steel box on four bracket ears, a big white dial, three lamps (green, green, amber), a bolt plate, a bar meter, the socket strip; the left plug is in and its cable-vine leaves down (continue with tray_v, tray_u* or plug_*) |
| 225 | `gen_br` | background | generator meter bolted to a trunk (2 x 2, on trunk_l / trunk_r; redrawn in v3.1): a steel box on four bracket ears, a big white dial, three lamps (green, green, amber), a bolt plate, a bar meter, the socket strip; the left plug is in and its cable-vine leaves down (continue with tray_v, tray_u* or plug_*) |
| 226 | `gen_br_on` | background | generator meter, bottom right with a second plug in: its cable-vine leaves down |
| 227 | `gen_tr_up` | background | generator meter, top right with a gland: a cable-vine leaves up |
| 228 | `gen_tl_f1` | background | generator meter, top left, animation frame 1 (the needle) |
| 229 | `gen_tr_f1` | background | generator meter, top right, animation frame 1 (the amber lamp blinks) |
| 230 | `gen_tr_up_f1` | background | generator meter, top right with the gland, animation frame 1 |
| 231 | `gen_tl_f2` | background | generator meter, top left, animation frame 2 (the needle) |
| 232 | `gen_tr_f2` | background | generator meter, top right, animation frame 2 (the amber lamp blinks) |
| 233 | `gen_tr_up_f2` | background | generator meter, top right with the gland, animation frame 2 |
| 234 | `tray_v` | background | cable tray with the decorative cable-vine (dark single strands, no shine: never climbable), pinned flat; background; vertical |
| 235 | `tray_h` | background | cable tray with the decorative cable-vine (dark single strands, no shine: never climbable), pinned flat; background; horizontal |
| 236 | `tray_dr` | background | cable tray with the decorative cable-vine (dark single strands, no shine: never climbable), pinned flat; background; corner: down and right |
| 237 | `tray_dl` | background | cable tray with the decorative cable-vine (dark single strands, no shine: never climbable), pinned flat; background; corner: down and left (the strands cross: a twist) |
| 238 | `tray_ur` | background | cable tray with the decorative cable-vine (dark single strands, no shine: never climbable), pinned flat; background; corner: up and right (the strands cross) |
| 239 | `tray_ul` | background | cable tray with the decorative cable-vine (dark single strands, no shine: never climbable), pinned flat; background; corner: up and left |
| 240 | `plug_dn` | background | a plugged cable-vine: it comes from above and ends in a grey plug whose prongs go into what stands below (pod, machine, lamp) |
| 241 | `plug_r` | background | a plugged cable-vine from the left; the prongs go into the thing at the right (give that tile a sock_l / wsock_l overlay) |
| 242 | `plug_l` | background | a plugged cable-vine from the right; the thing is at the left (sock_r / wsock_r on it) |
| 243 | `plug_dr` | background | a plugged cable-vine from above that turns to the thing at the right |
| 244 | `plug_dl` | background | a plugged cable-vine from above that turns to the thing at the left |
| 245 | `sock_off` | background | an EMPTY socket (two slots, dark LED), overlay on a trunk, a post or a back wall: put one near the dangling plug of a climbable vine |
| 246 | `sock_l` | background | a live socket plate (LED green) on the left edge of a background tile: a plug_r / plug_dr in the cell to its left goes into it |
| 247 | `sock_r` | background | a live socket plate on the right edge of a background tile (plug_l / plug_dl at its right) |
| 248 | `wsock_off` | trim | an EMPTY socket on a solid wall (overlay, trim layer): near the dangling plug of a climbable vine |
| 249 | `wsock_l` | trim | a live socket plate on the left edge of a solid wall tile (overlay); a plug_r / plug_dr in the cell to its left goes into it |
| 250 | `wsock_r` | trim | a live socket plate on the right edge of a solid wall tile (overlay); plug_l / plug_dl at its right |
| 251 | `lamp_cord` | trim | pendant lamp plugged into its cable-vine (the vine comes down from a tray_h or a ceiling); replaces lamp_hang where the power story should show |
| 252 | `limb_run` | background | tree limb, horizontal (scenery, no body): dark, no lit top edge |
| 253 | `limb_end_l` | background | tree limb, free end |
| 254 | `limb_end_r` | background | tree limb, free end |
| 255 | `limb_root_l` | background | tree limb where it leaves the trunk (limb_root_l = the trunk is on its left) |
| 256 | `limb_root_r` | background | tree limb where it leaves the trunk (limb_root_r = the trunk is on its right) |
| 257 | `limb_vine` | background | limb with a collar and a trellis bar: the anchor of a climbable vine (vine_r4 `top` hangs in the cell below) |
| 258 | `trellis` | background | trellis bar on two rods (under a ceiling, a catwalk or the canopy): the anchor of a climbable vine where there is no limb |
| 259 | `pod_on` | trim | nest pod of a MockingByte (1 tile, the art of the MockingByteNest): metal peak roof, light strip (lit = a byte is in), the nest hole, a base on two feet. Stands on a catwalk or a deck; put plug_dn over it |
| 260 | `pod_off` | trim | nest pod of a MockingByte (1 tile, the art of the MockingByteNest): metal peak roof, light strip (lit = a byte is in), the nest hole, a base on two feet. Empty: strip dark |
| 261 | `pod_l_on` | trim | nest pod of a MockingByte (1 tile, the art of the MockingByteNest): metal peak roof, light strip (lit = a byte is in), the nest hole, a base on two feet. Bolted to the wall on its left; the perch below hangs on its feet (ow_pod_l) |
| 262 | `pod_l_off` | trim | nest pod of a MockingByte (1 tile, the art of the MockingByteNest): metal peak roof, light strip (lit = a byte is in), the nest hole, a base on two feet. Wall on its left, empty |
| 263 | `pod_r_on` | trim | nest pod of a MockingByte (1 tile, the art of the MockingByteNest): metal peak roof, light strip (lit = a byte is in), the nest hole, a base on two feet. Bolted to the wall on its right (ow_pod_r below) |
| 264 | `pod_r_off` | trim | nest pod of a MockingByte (1 tile, the art of the MockingByteNest): metal peak roof, light strip (lit = a byte is in), the nest hole, a base on two feet. Wall on its right, empty |
| 265 | `ow_pod_l` | oneway | one-way perch end under a wall-mounted pod (pod_l_*): two clamps hold the lip to the pod's feet, so the perch hangs on the wall above the gate, not on the gate |
| 266 | `ow_pod_r` | oneway | one-way perch end under a wall-mounted pod (pod_r_*): two clamps hold the lip to the pod's feet, so the perch hangs on the wall above the gate, not on the gate |
| 267 | `can_0a` | background | canopy mass (2 x 3 block, repeats every 2 tiles across and 3 down): the leaf crown of the stage's forest background (Ansimuz), opaque |
| 268 | `can_0b` | background | canopy mass (2 x 3 block, repeats every 2 tiles across and 3 down): the leaf crown of the stage's forest background (Ansimuz), opaque |
| 269 | `can_1a` | background | canopy mass (2 x 3 block, repeats every 2 tiles across and 3 down): the leaf crown of the stage's forest background (Ansimuz), opaque |
| 270 | `can_1b` | background | canopy mass (2 x 3 block, repeats every 2 tiles across and 3 down): the leaf crown of the stage's forest background (Ansimuz), opaque |
| 271 | `can_2a` | background | canopy mass (2 x 3 block, repeats every 2 tiles across and 3 down): the leaf crown of the stage's forest background (Ansimuz), opaque |
| 272 | `can_2b` | background | canopy mass (2 x 3 block, repeats every 2 tiles across and 3 down): the leaf crown of the stage's forest background (Ansimuz), opaque |
| 273 | `can_f0a` | background | canopy fringe, row 1 of 2 under the mass (see-through between the leaf tips) |
| 274 | `can_f0b` | background | canopy fringe, row 1 of 2 under the mass (see-through between the leaf tips) |
| 275 | `can_f1a` | background | canopy fringe, row 2 of 2 under the mass (see-through between the leaf tips) |
| 276 | `can_f1b` | background | canopy fringe, row 2 of 2 under the mass (see-through between the leaf tips) |
| 277 | `phf_l` | solid | bottom of a floor mass or crib that stands on ground (horizontal boards over a metal plinth); the bottom row of the Floor terrain set |
| 278 | `phf_m` | solid | bottom of a floor mass or crib that stands on ground (horizontal boards over a metal plinth); the bottom row of the Floor terrain set |
| 279 | `phf_r` | solid | bottom of a floor mass or crib that stands on ground (horizontal boards over a metal plinth); the bottom row of the Floor terrain set |
| 280 | `bg_gdoor_ml` | background | background glass door, middle ROW (all glass): between the top and the bottom row for a door 3 tiles high (the best size for the reflection) |
| 281 | `bg_gdoor_mm` | background | background glass door, middle ROW (all glass): between the top and the bottom row for a door 3 tiles high (the best size for the reflection) |
| 282 | `bg_gdoor_mr` | background | background glass door, middle ROW (all glass): between the top and the bottom row for a door 3 tiles high (the best size for the reflection) |
| 283 | `door_ml` | solid | glass door in a solid wall, middle row: between door_t* and door2_b* for a door 3 tiles high |
| 284 | `door_mr` | solid | glass door in a solid wall, middle row: between door_t* and door2_b* for a door 3 tiles high |
