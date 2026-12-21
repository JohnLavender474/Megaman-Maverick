# Theme proof of concept, round 2: a high-tech lumber facility in the bayou

Drafts in `temp/` for `THEME.md` draft 2 (#512, branch 078p); nothing in the repo changed. Made by Claude Fable 5.2
(an AI model by Anthropic), directed by the developer. Answers the owner's note on round 1 ("cheap ...
dime-a-dozen fantasy platformer ... need more of a techy futuristic look").

## Files

| File | What |
|---|---|
| `style_study.md`, `style_study_sheet_4x.png`, `study/` | Step 1: the reference study |
| `style_tiles_4x.png` (labeled), `style_tiles_1x.png`, `pieces_1x/` | Step 2: the building blocks; 1 px = 1 NES px |
| `1_edge`, `2_stilts`, `3_village`, `4_mill` (`.png` = 2x, 512x448; `_4x.png`; `_anim.gif`) | Step 3: the four screens in tour order; GIFs of 8 frames with one exact shared palette each (light strips blink, belts run, saw and turbine turn, water flows, screens update) |
| `check_output.txt` | Output of `scripts/check.py` (ALL OK) |
| `scripts/` | `px.py` (palette, helpers), `kit.py` (all pieces), `screens.py`, `sheet.py`, `gifs.py`, `study.py`, `check.py` |
| `passes/` | `p1`..`p7` of the screens and the sheet, `p3_cmp_*` and `p8_cmp_*` (side by side with Wood Man and Reactor Man) |

Rebuild: `cd scripts && python3 study.py && python3 sheet.py && python3 screens.py && python3 gifs.py && python3 check.py`.

## The pieces (all in `kit.py`)

- **Structure tiles (16 px, repeat)**: girder walkway (wood deck on a slotted steel girder, red-marked end shoes),
  thin bridge deck + open truss, stilt pier (round column, flange joint each 16 px, blue boot), gusset bracket,
  wood-panel wall in a steel frame, light-strip rail, frame post and beam, plinth plate, vent, gauge, three screens.
- **Tree fittings**: collar (steel band 2 px proud of the trunk, cyan strip, cast shadow) with a sensor pod; trunk
  access panel (bolted bezel, screen, three keys, vent); cable tray (steel channel, the two dark decorative cables
  inside, a strap every 16 px) and junction box; nest pod (steel capsule, blue brow with strip light, open bay with a
  wood-chip tray, perch bar, antenna) on a flanged arm; planter pod on a hooped stump; sensor post; trail beacon.
- **Vine top** (`13_vine_bracket`, 16x16, replaces vine_r4 `top`): a steel clamp on the limb, a sheave with a brass
  hub in a blue fork, then vine_r4's own twisted pair on its column (x 4..10), so `m1`..`m5` and `bot` join unchanged.
- **Woodworking machines**: flume (steel channel, wood inlay between bolted ribs, water), conveyor (belt, rollers,
  end drums), big saw (blade r 19 under a red guard on a blue hanger), hydraulic press, robot arm (links at right
  angles, drawn, never rotated), laser trimmer, turbine (replaces the water wheel), crane (yellow lattice mast and
  boom, blue cab, hook block), lumber rack, plank bundle, log, raft (bayou_r1 log with steel bands).
- **Nature**: trunk tile (cylinder shading, bark furrows with a lit lip), canopy from 8x6 leaf clumps (lit, plain,
  shaded rows; dark fringe; moss), clod soil, grass cap, fern, tall grass, cypress knees.
- **Far layer** (`004058` / `008888` on black): cypress trunks, a far walkway, the Mother's nesting tower (lattice
  mast, ring platforms, the dish with a nest rim).
- **Gator**: gator_r5 `sleep`, recolor only: back shells in yellow machine paint (`FCE0A8` / `F8B800` / `AC7C00`),
  brass stack, hull dark green `005800`. Shapes untouched.

## The screens

1. **Bayou edge**: mostly nature. First tech: trail beacon, sensor post, one collar with a sensor pod, one nest pod
   with a sleeping MockingByte (the real `sleep` frame, bird rows only; the pod's tray replaces the twig nest), the
   steel-framed plank bridge on one pier, the stump with a planter pod.
2. **Mud and stilts**: girder walkway on piers with gussets, a cantilever walkway on tree B, the cable tray from the
   collar up the trunk and under the limb to the vine bracket, the vine over the raft, tree A with the access panel,
   CanonHopper skating (bayou_r1 `skate`), lily pads, the painted gator asleep on the bank.
3. **Facility village**: facility floor, two nest pods, cable tray under the canopy, the flume with a log, a
   conveyor with a log and a LumberJoe (`throw`), a wall block with screen and gauge, a hovering MockingByte, the
   Mother's tower far behind.
4. **Sawmill plant at sunset**: the plant (wood-panel storey with screens, roof flume into the turbine, open bay), a
   conveyor through the saw, the laser trimmer, the press, the robot arm stacking the rack, the crane with a log.

Kept from round 1: nests on trees, the door-in-the-trunk idea (now a bolted access panel), cable trays, the flume,
the wheel (now a turbine), the sunset yard, the painted gator, the vine joint on vine_r4's column.
Dropped: shingle roofs, cottage window, flower box, birdhouses, carved brackets, lanterns, rope lashings.

## Passes (critique as an NES art lead, next to Wood Man and Reactor Man)

| Pass | Finding | Change |
|---|---|---|
| p1 | Pieces read as Mega Man machines; trunks flat; soil a noisy zigzag; saw too small; far treeline looked like a city | (next passes) |
| p2 | Trunks became a pinstripe wall; tower hidden behind flume and canopy | New canopy rows (lit / plain / shaded), canopy shadow on trunks, grass and ferns, big hanging saw, round far crowns |
| p3 | Screen 3 cluttered, tower unreadable | Flume lowered, pods moved, tower in the clear zone |
| p4 | Trunks read as brick; thin braces looked weak; soil too busy | Bark furrows with a lit lip, gusset plates, clod soil |
| p5 | Pool too shallow for the bridge; stump unreadable; pod perch floated | Deeper pool with pier, knees and reeds; stump redrawn; perch struts |
| p6 | Saw teeth vanished on black; no laser | Lit teeth, laser trimmer on the bay beam |
| p7 | Decks sat flat on piers | Cast shadows under decks |
| p8 | Final side-by-side: reads as one stage; no rustic shapes left. Still open: see below | none |

Open points for the owner: the screens are denser in small objects than an official NES stage (more separate
outlined objects per screen); trunks and lumber share the wood hues by the THEME palette; the bank soil and grass
are the least "Mega Man" parts and could move toward Wood Man's wavy ground.

## Check and exceptions

`check.py`: all four screens are on the 2 px grid at 2x; all new pixels are NES master-palette colors (verified by
rendering each screen without the reused game sprites); nothing is rotated except the cable tray pattern by 90
degrees. Exceptions for the owner to decide:

1. **Background color limit not held**: 77 (edge), 86 (stilts), 109 (village), 137 (mill) of 224 cells of 16x16 NES
   px hold more than 3 colors plus the backdrop (worst 13, 16, 13, 12), and each screen uses more than 4 background
   palettes. Reason: steel (3) + wood (3) + paint or light meet inside one tile, and sprites are painted in; this is
   what gives the fittings their depth. A tileset pass would split machines into background tiles and sprites.
2. **Pieces over one 3-color palette**: most machine pieces (see the color counts in `check_output.txt`, up to 14
   for the tree sample and 12 for the press).
3. **Colors outside the THEME.md table** (all NES): `004058` / `008888` far layer and mist, `A4E4FC` lamp glint,
   `007800` decorative cable (trees_r2 rule), `E45C10` / `881400` sunset and far treeline, `F8D878` sky, and the
   colors inside the reused vine_r4, bayou_r1 and gator_r5 art.
4. **Reused sprites keep their non-NES colors**: Mega Man (`Megaman_v3`), MockingByte, LumberJoe, CanonHopper.
5. **Sunset screen**: the backdrop is the sky bands, not black, so its far layer uses reds and browns.
6. **Not the current stage tiles**: trunks, banks and canopy are new paintings in the THEME colors, not the
   Anokolisa tiles.
