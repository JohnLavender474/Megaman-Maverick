# Theme proof of concept: the village + the sawmill yard (draft, `temp/` only)

Painted from `THEME.md` (draft 1, 2026-12-12) for #512 / branch 078p. Two mockup screens, a style tile sheet and two
short loops. Nothing in the repo changed; no tiles, maps or code were touched. The other pair of screens (bayou edge,
mud and stilts) is in `../edge_stilts/`.

## Files

| file | what |
|---|---|
| `village.png` / `village_4x.png` | screen 1, the village: 256x224 NES px at 2x (512x448) and 4x |
| `mill.png` / `mill_4x.png` | screen 2, the sawmill and the felling yard at sunset |
| `style_tiles_4x.png` (+ `style_tiles_1x.png`, no labels) | every new piece alone, for cutting tiles later |
| `mill_anim.gif`, `village_anim.gif` | 8-frame loops at 2x, one shared palette each: wheel, saw, water, lantern flicker, panel lamps |
| `check_output.txt` | output of `scripts/check.py` (ALL OK) |
| `passes/` | the critique renders of each pass (`village_p1..p6`, `mill_p1..p6`, zooms) |
| `scripts/` | `px.py` (palette, canvas), `kit.py` (every piece as a function), `village.py`, `mill.py`, `sheet.py`, `gifs.py`, `check.py` |

Rebuild: `cd scripts && python3 village.py && python3 mill.py && python3 sheet.py && python3 gifs.py && python3 check.py`.

## How the one rule is applied ("tech is built WITH wood, not under it")

- **Bark door** (replaces the peeled bark of `trees_r2`): a carved door cut from the tree's own bark (the bark grooves
  run on over it), two brass hinges, a ring pull, a carved leaf. Open, the leaf swings left on its hinges (its sawn
  edge shows the thickness of the wood) and a small blue painted panel sits in a framed recess: three lamps in a row,
  a brass gauge, two switches, a row of rivets. No metal skin anywhere.
- **Cable tray, elbow, clasp** (replace the loose wraps): the two decorative cords of `trees_r2` (dark green
  `007800`/`005800`, dark blue `0000BC`/`004058`, no shine, never twisted) lie between two wooden rails, held by a
  carved clasp with a brass pin every 16 px; a carved block with a brass boss turns each corner. The creeper is one
  strand that crosses the cords once per tile, with sliver leaves at the rails: woven in, not stuck on.
- **Trellis**: a diamond lattice of thin strips on carved bracket arms (deliberately not ladder rungs, so it never
  reads as climbable), the two cords trained up behind it, full creeper leaves on the lattice.
- **Climbable vine**: `vine_r4` middle pieces and plug, unchanged. Its top is new: a mount plate under the limb, a
  wooden pulley block with a brass axle, and a carved collar with a brass ring from which the twist starts. The bright
  cords (`00A800`, `0058F8`) appear only here, so the climbable-vs-decorative rule holds.
- **Birdhouse junction box**: red painted shingle roof, round door (a MockingByte's eyes inside), perch, brass
  terminal strip, cyan link lamp; its cords leave at the bottom into a tray that runs to the tree's bark door. The
  nest and the wiring are one object.
- **The Mother's nesting station**: a built birdhouse tower in the far layer (2 cool colors + black): a great house
  on a railed deck, small houses on carved arms, a ladder mast; two warm eyes in the dark door.
- **Plank flume**: two flat boards with staggered butt joints and nails, pegged ribs, water along the top, an 8 px
  chute tile, a T trestle with knee braces. A log rides it.
- **Rope and wood**: pulley block, twisted rope, steel hook, a tied plank bundle; the derrick crane in the yard (mast,
  boom, stay rope, a blue painted winch with a brass crank and a red knob).
- **Mill**: plank siding on a fresh timber frame, blue painted shingle roof, cupola with a saw-blade weathervane,
  lamp-lit window with a flower box, hanging `MILL` sign; the flume leaves the loft through a carved collar and pours
  on the 16-paddle water wheel (brass hub) over a plank-kerbed race. In the bay: the big steel blade behind a wooden
  guard (hoop + three slats + brass cap), a steel-railed carriage with a log, a red painted apron numbered `01`.
- **Painted machine cabinet**: wood-paneled casing with a carved cornice, a red plate with a brass gauge, a blue
  plate with lever and lamps, rivets in rows.
- **Yard**: lumber stack (board ends with grain arcs, stickers between layers, a foreshortened top and a shaded
  side), sawhorse with a plank, a clean stump with a sapling, a stump planter and a window box with flowers, lantern
  on a carved post.
- **Trees**: healthy and tended: round trunks lit from the upper left (3 bands, groove pairs), root flare, leafy
  canopy clumps. The "3D" feel comes from one light direction (upper left) on every piece, the sawn-edge color
  `FCE0A8` on every top edge, and the visible thickness of doors, stacks and boxes.

## Palette

Exactly `THEME.md`: wood `503000 AC7C00 FCA044 FCE0A8`, foliage `005800 00A800 58D854`, brass `AC7C00 F8B800 FCE0A8`,
red `A81000 F83800`, blue `0000BC 0058F8 3CBCFC`, steel `7C7C7C BCBCBC FCFCFC`, mud/sawdust/rope `F8D878`, outline
`000000`. Added for roles the guide does not list (all NES):

- decorative cords: `007800`, `004058` (the `trees_r2` rule);
- village far layer (the nesting station, a far trunk): `004058` + `008888` on the black backdrop;
- sunset: sky bands `E45C10`, `F87858`, `F8D878`, sun and low clouds `FCE0A8`, far tree line `881400`, near crowns
  `503000`. `FCA044` is left out of the sky on purpose: it is the light wood color, and the crane and flume must
  stand clear of it.

Lights: the bark-door panel (3 lamps), the birdhouse link lamp, the lantern, the mill window, the cabinet lamps and
gauge needle. Nothing else glows.

## Exceptions to the NES rules (for the owner to accept or refuse)

1. **Attribute cells.** The mockups are painted as free screens, not cut to tiles: 122 of 224 (village) and 105 of
   224 (mill) 16x16 cells hold more than 3 colors + backdrop. Each piece alone stays near one ramp (wood, or wood +
   brass); the cells break where a piece meets another ramp. When this becomes tiles, the small colored parts would be
   sprites/decor entities over the tiles: panel lamps and gauge, brass tags, birdhouse roof and lamp, lantern, the
   creeper leaves on trays, the saw blade, the water of the flume. That is the same exception `trees_r2` took for its
   lights.
2. **More than 4 background palettes per screen.** Village: wood, foliage, far teal, plus brass / red / blue / steel /
   water accents. Mill: wood, sky, blue roof + water, red-brown tree line, plus red, brass, steel, greens.
3. **Black outline + 3 ramp colors + the cut-face color** on the wood pieces (4 colors + black): the pale sawn edge
   `FCE0A8` is what gives the carpentry its 3D read.
4. **Real game sprites are used unchanged** (Mega Man `Megaman_v2`, LumberJoe, MockingByte) and carry their own
   non-NES colors (`0070EC`, `FCD8A8`, `DA0707`, ...). `vine_r4` is unchanged and all NES.
5. **Round objects are drawn per angle** by script (wheel, blade): each frame is its own stepped pixel drawing, no
   bitmap is rotated. The wheel loop is 4 frames (a quarter of a paddle pitch each) on the sheet; the GIF steps the
   8 spokes in 8 frames.
6. The labels on `style_tiles_4x.png` are review text in a system font, not art.

## Critique passes (short)

- Village p1: flume read as a brass pipe; far trunks too loud; trestle X-braces fought the trellis. p2: flume
  rebuilt as two flat boards, T trestle, leafy canopy with crescents, bigger birdhouse, trellis moved. p3: trellis
  read as a ladder -> diamond lattice; earth read as masonry -> soil; a far trunk hid the vine's blue cord -> removed.
  p4-p6: door leaf widened (sawn edge), second birdhouse wired to the door, tag moved, creeper on every tray.
- Mill p1: wheel had 8 sparse paddles; stack read as crates; "MILL" read "HILL"; bay wall read as a cage. p2: 16
  paddles + double rim, flat boards on stickers, 5 px M, window box, crane re-laid. p3: boom turned left so the log
  hangs in front of the sun and stays on screen. p4-p5: guard given a real hoop and slats, blade shading, stray axle
  line removed, stack moved on screen, tag on the mast. p6: the roof's top course lit, its eave courses shaded.

## Open points

- The stage's existing tiles keep their browns until 078f; these pieces use the `THEME.md` wood ramp, which is
  lighter and more orange than today's trunks.
- The flume is drawn behind the trees; a level designer may want it as a platform (its top is at one height for
  32 px tiles, with the chute as the only step).
- The sap tap and the stilt walkways are in the other pair of screens.
