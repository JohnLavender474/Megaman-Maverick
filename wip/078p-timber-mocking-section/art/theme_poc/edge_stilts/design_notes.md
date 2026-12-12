# Theme proof of concept: bayou edge + the mud and the stilts

Mockups for `THEME.md` (draft 1), stops 1 and 2 of the tour. Drafts in `temp/`; nothing in the repo changed.
Made by Claude Fable 5.2 (an AI model by Anthropic), directed by the developer.

## Files

| file | what |
|---|---|
| `edge.png`, `edge_4x.png` | screen 1, the bayou edge (256x224 NES px at 2x = 512x448, and 4x) |
| `stilts.png`, `stilts_4x.png` | screen 2, the mud and the stilts (the bayou intro room) |
| `style_tiles_4x.png` | the new pieces alone, labeled, 4x |
| `pieces_1x/` | each new piece as a PNG, 1 px = 1 NES px (for later tiling) |
| `check_output.txt` | output of `scripts/check.py` (ALL OK) |
| `scripts/` | `kit.py` (all pixels: palette, wood/foliage primitives, the pieces), `screens.py` (the two screens, the gator recolor, the raft), `sheet.py`, `check.py`, `zoom.py` |
| `passes/` | the 8 critique passes (`p1`..`p8`), zooms (`z4_*`, `z5_*`), reference sheets (`ref_*`) |

Rebuild: `cd scripts && python3 screens.py && python3 sheet.py && python3 check.py`.

## What is on the screens

**1. Bayou edge** (mostly nature, a little town): Mega Man (`Megaman/Run`) walks in past a trail marker (arrow
board with a painted red arrow, a plaque with a tree). The big tended cypress carries brass tag 07 and the sap tap.
The first plank bridge (ball-top end posts, two lashed stilts) crosses a mud pool (bayou_r1 mud, lily pad, reeds,
cypress knees). On the far bank a birdhouse nest box on a braced post holds a sleeping MockingByte (the real
`sleep` frame on its nest), with tag 03, and a clean stump grows a sapling. Far layer: cool cypress silhouettes and
a bank of morning mist.

**2. The mud and the stilts**: a jetty on lashed, braced stilts leaves the bank (plank stack, lantern post); a
higher walkway is built onto tree B (stilt, knee brace, end post). The power cables run on purpose: up tree B in a
trellis batten with carved clips and creeper, along the limb in a cable tray, to a brass band and the carved yoke
with a turned wooden bobbin, and from there the climbable vine (vine_r4 `m1 m3 m2 m5 m4` + `bot`, unchanged) hangs
over the log raft. Tree A has brass tag 12 and the bark door, half open on a blue painted panel with a brass gauge
and one red light. Mega Man (`Megaman/Stand`) is waist-deep with the black silhouette of bayou_r1; the CanonHopper
skates (bayou_r1 `skate` + wake); two lily pads; the gator sleeps on the bank with its Zzz.

## Choices

- **Answer to "tacked on":** every fitting has a visible mount and a path. The tap has a carved collar, the bucket a
  mortised shelf with a knee brace; cables never lie loose: they sit on a planed batten (trunk) or tray (limb) under
  clips with brass nails, and meet the vine at a brass band + yoke. The vine no longer splits into the wood.
- **Vine top** (`vine_top_bracket`, 16x16, replaces vine_r4 `top`): yoke rows 0-4, bobbin with a brass band rows
  5-11, then 4 rows of the twisted pair that end on vine_r4's column (x 4..10), so `m1`..`m5` join without a change.
  `vine_top_pulley` is a second option (a rope-and-wood pulley block), on the sheet only.
- **Trellis is not a ladder.** Pass 1 had wide rungs over two cables and read as a climbable ladder. Now it is one
  continuous batten 7 px wide with the cables on its face; the clips are no wider than the batten. Decorative cables
  keep the trees_r2 rule: `007800` and `0000BC`, 1 px, no shine, no outline, never twisted.
- **Bark door:** 14x22 opening; closed = a raised bark panel with two brass strap hinges and a knob; open = the leaf
  swung left (pale inner face with battens, bark edge), a carved recess, the panel. One light per door.
- **Trees:** smooth 3-tone cylinders with long bark grooves and a flared cypress base, a cast shadow under the
  canopy; no damage anywhere. Canopy = lit leaf clusters over one darker back row, with hanging moss.
- **Gator (painted work machine):** gator_r5 `sleep`, recolor only: the two back shells are red painted panels
  (`F83800` / `A81000`) with a brass rivet each, the snore stack is brass (`F8B800` / `AC7C00`, cap `FCE0A8`), the
  hull's dark green moves to `005800`. Shapes untouched.
- **Raft:** the bayou_r1 sinking log with two rope lashings painted on (a proposal; the asset itself is unchanged).
- **Backdrop:** black, as the stage has today; the far forest is `004058`, the mist `008888`. The other pair of
  screens may have chosen another backdrop; these two colors are the first thing to align.
- Surfaces a body stands on (deck, bank) have their black outline as the top row, on the 16 px tile grid
  (bank 160 / 144, mud 176, high walkway 104).

## Exceptions (for the owner to decide)

All new pixels are NES master-palette colors on the NES pixel grid (2x2 game px); nothing is rotated.

1. **Colors outside the THEME.md table** (all NES): `004058` far forest, `008888` mist, `E45C10` copper tube (and
   in the bayou_r1 log), `007800` decorative cable green (trees_r2 rule), `B8F8B8` cable shine (vine_r4) and the
   gator's pale armor, `F8F8F8` (vine_r4 plug).
2. **Background color limit not held:** 96 (edge) and 106 (stilts) of 224 cells of 16x16 NES px hold more than
   3 colors + backdrop (worst 12 / 14), and each screen uses far more than 4 background palettes. The screens are
   paintings that mix tile art and sprites; the wood ramp (4 tones) + black next to brass, paint or foliage is what
   gives the fittings their detail and depth. A tile pass would have to split these into tiles and sprites.
3. **Pieces with more than one 3-color palette:** bark door open (13 colors), sign (11), vine tops (11),
   birdhouse (10), trellis (10), sap tap (9), stump (8). Reason as above; the vine top follows vine_r4's own allowed
   exception.
4. **Reused sprites keep their non-NES colors** (not changed here): Mega Man, MockingByte and its nest, CanonHopper.
5. **Stage tiles:** the trunks and banks are new paintings in the THEME wood and moss colors, not the current
   Anokolisa tiles (which keep their browns until 078f).
