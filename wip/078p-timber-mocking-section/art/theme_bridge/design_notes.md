# theme_bridge: the tech pieces as an expansion of Ansimuz's set (round 3)

Drafts in `temp/` for THEME.md draft 2 (#512, branch 078p); nothing in the repo changed, no TMX edit. Made by Claude
Fable 5.2 (an AI model by Anthropic), directed by the developer. Answers the owner's note: "I also like the original
tileset too by Ansimuz ... 'bridge the gap' by integrating the new tiles into the older one".

**Credits.** The expansion builds on the work of [Ansimuz](https://ansimuz.itch.io)
([Mega Bot](https://ansimuz.itch.io/mega-bot), the "pipe forest" tiles and background) and of
[Anokolisa](https://anokolisa.itch.io) (swamp and cave tiles). Many expansion tiles contain their pixels unchanged
(rail, log ends, grass cap, rope, blocks). When it goes into the game, the README lines would be:

```markdown
- Timber Woman
  - Original by [Ansimuz](https://ansimuz.itch.io) ([Mega Bot](https://ansimuz.itch.io/mega-bot)) and [Anokolisa](https://anokolisa.itch.io) ([Forest Tiles](https://anokolisa.itch.io/legacy-classic-vlii-swamp), [Cave Tiles](https://anokolisa.itch.io/legacy-classic-vlii-cave))
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
```

## Read this first (finding)

The live map places **no tile** of Ansimuz's `pipe_forest.png`. His art in the stage is the forest background
(`ForestBKG_v2`) and the palette; the foreground is Anokolisa's tiles (recolored to his colors) and Tileset1 planks.
See `ansimuz_study.md`. So "Ansimuz stays the base" here means: his background and palette stay as they are, his
unused yellow tiles come into the stage unchanged (frames, rock, coils, blocks), and every new piece is drawn in
their language.

## Files

| File | What |
|---|---|
| `ansimuz_study.md`, `study/` | The study of the original art |
| `pipe_forest_expansion.png` + `.tsx` | The expansion tileset: 32 px tiles, 7 columns, palette PNG (as `pipe_forest.png`), 63 tiles; each tile has a `piece` and a `kind` (new / transition) property. `pipe_forest_expansion_1x.png` and `pieces_1x/` are the same at 1 px = 1 NES px |
| `expansion_sheet_4x.png` | Labeled: each original (left) next to the piece grown from it (right), then both tilesets |
| `1_edge`, `2_stilts`, `3_village`, `4_mill` (`.png` = 2x, 512x448; `_4x.png`; `_anim.gif`) | The four screens of round 2, rebuilt from the stage's tiles + the expansion |
| `room13_before.png`, `room13_after.png`, `room13_before_after.png`, `room13_window_before_after_4x.png` | The live room13, and the same with expansion pieces placed by `scripts/render_room_bridge.py --bridge` |
| `check_output.txt` | Output of `scripts/check.py` (ALL OK) |
| `scripts/` | `px.py` (palette, loaders of the original tiles, a window of the live map), `kit.py` (all pieces), `tileset.py`, `screens.py`, `gifs.py`, `render_room_bridge.py` (copy of `render_room.py`), `check.py` |
| `passes/` | `p1`..`p8`: screens, `*_cmp_*` (a live room window left, the mockup right, same scale), sheets, room13 |

Rebuild: `cd scripts && python3 tileset.py && python3 screens.py && python3 gifs.py && python3 render_room_bridge.py <tmx> room13 ../room13_after.png --bridge && python3 check.py`.

## What I kept

- **All original tiles, unchanged and in use**: his background, his frame posts, rail, rock, coil columns, big and
  small blocks; Anokolisa's ground, trunks, canopy, log ends, rope; Tileset1 planks. Screens 1 and 3 are windows of
  the live rooms 1 and 13 with pieces added; nothing of the live art was repainted.
- **The ideas of round 2**: girder walkways with wood decks, stilt piers, nest pods, tree collars with a light
  strip, the trunk access panel, cable trays, the flume, the conveyor, the saw, gauges and screens, the crane, the
  vine bracket. Light strips, screens, belt and saw still animate (GIFs).
- **vine_r4** (middles and plug, pixels unchanged), **gator_r5**, **mother_r2** (bird and great nest): placed as
  they are.

## What I changed (round 2 -> bridge)

| Round 2 | Bridge |
|---|---|
| Grey steel `7C7C7C` / `BCBCBC` / `FCFCFC`, black outline | His yellow metal `8A8A00` / `EBD320` / `FFF392`, black only as the gap between parts |
| Blue and red paint | No paint. Red only where he has red: the saw guard and the belt use his coil reds |
| Cyan lights | His crystal greens `306141` / `49A269` / `71E392`, in a black slot: strips, screens, gauge, flume water |
| New wood drawings (deck planks, wall panels, trunks, soil, canopy) | The stage's wood: Anokolisa log ends as the deck, the bark browns for posts and pipes, Tileset1 planks as walls. Trunks, ground and canopy are the live tiles |
| Steel girder deck | **Log deck on his rail**: Anokolisa's log-end row on Ansimuz's top rail (both crops, unchanged). The rail's black gap can hold a light |
| Steel stilt pier | **A log post in his metal**: clamp (his clamp, widened), cap, post in bark tones, his trunk strap as a metal band, boot |
| Collar with sensor pod | **His trunk strap, built in metal**: band with a light strip; a variant with a pipe port. No pod |
| Cable tray (steel channel) | **His background pipes, in front**: the same double pipe in two bark tones, with his joint tick; a flange where it meets metal |
| Steel nest pod, blue brow, antenna | **His machine block with an open bay**: light on the brow, wood-chip tray, a perch of his pipe. It hangs on a pipe or on a pipe arm |
| Access panel, bezel and keys | His block face on the bark: screen, two slots |
| Steel flume | His rail lip and ribs, a bark-wood lining, crystal-green water |
| Grey conveyor | Red belt, rollers shaped as the log ends (in metal), his short coil as legs |
| Saw r 19, red guard on a blue hanger | 64x64: red guard, grey blade, a head in his block language |
| Yellow lattice crane, blue cab | Lattice of two thin rails; **his big block is the cab**, Anokolisa's rope is the cable |
| Press, robot arm, laser, turbine, beacon, sensor post, stump planter, far tower | **Dropped** (fewer, larger, repeated pieces). A press can be built later from his block on two coils with no new art |
| Sunset in NES reds | Sunset in his reds and yellows (`A23000` > `E35100` > `FF7930` > `EBD320` > `FFF392`), black land |

**Transition tiles** (kind `transition` in the .tsx): `deck_pier` (his clamp joins deck and pier), `pier_cap`,
`boot_in_grass` (the boot seated in Anokolisa's grass cap, the fringe laps over it), `grass_on_rail` (grass over his
rail: ground meets his frame), `collar` / `collar_port_l` / `collar_port_r` (tree meets metal and pipe),
`pipe_flange` (pipe meets metal: pod, girder end), `plank_cap_l` / `_r` (a Tileset1 plank wall ends in his post
edge). The deck itself is the transition between Anokolisa's platforms and his frame: it sits on his posts as their top.

## Palette

20 colors drawn by the expansion, all already on screen in the stage: black; metal `8A8A00` `EBD320` `FFF392`; reds
`A23000` `E35100` `FF7930`; wood `794100` `C37100` `C8913E`; lights `306141` `49A269` `71E392`; grass (inside the
two grass transitions) `1F2000` `515200` `A6A725` `D9DA9D`; cave greys `3C3C3C` `A0A0A0` `FEFFFF` (saw blade, vine
sheave, the rope's strands).

## The screens

1. **Bayou edge**: live room1 (tiles 2 to 17). Added: one collar with a port, a pipe arm, one nest pod with a
   sleeping MockingByte (the game's `sleep` frame, bird rows), the first log deck on a stilt over the pit.
2. **Mud and stilts**: his background, Anokolisa bank, trunks and canopy; bayou_r1 mud. A log deck on two piers; tree
   A with collar and panel; tree B's collar port feeds a pipe that turns down and becomes the vine; gator asleep.
3. **Village**: live room13 (tiles 3 to 18). The right half of the floor is his frame with rock and a coil, topped by
   the deck; the flume on piers; collar, panel, pod on a pipe arm; the Mother on her great nest on a deck; a control
   block (his small block + two screens + gauge); LumberJoe.
4. **Sawmill at sunset**: his frame, rock and coils as the floor with the deck on top; the plant has Tileset1 plank
   walls capped by his post edge, the flume on the roof, the saw over the conveyor in a dark bay; the crane with his
   block as the cab; a log pile; his pipes and ferns in the yard.

`room13_after`: 5 collars (one with a port and a pipe into the plateau), 2 access panels, the 8 twig nests replaced
by pods hanging on pipes (the 3 sleeping birds sit in them), one log deck on a stilt as a step below the plateau.

## Passes (each next to the live rooms at the same scale: one artist? his set still the base? techy, wood central?)

| Pass | Finding | Change |
|---|---|---|
| p1 | Pieces already read as his set. Saw too small and malformed; pod arm did not touch the pod; mud a bright brown field; the canopy slice had ropes | (next) |
| p2 | Saw now 64x64, dark mud, arms joined. The mill bay showed the forest through it; the sheet was cut; the grass-on-rail tile was a checker; scratches on the blade | Dark bay, explicit tileset layout, plain grass-on-rail, clean blade |
| p3 | First room13 swap: pods floated in the leaves, a deck crossed a trunk base, one pipe ended in nothing. Next to the boss room the mill yard was empty and the two log tiles read as steps | Pods hang on a pipe, the deck became a step on a stilt, log pile from Anokolisa's log end |
| p4 | Next to room1 / room5 the deck on piers reads as a sibling of the rope-hung log platforms. LumberJoe hid a pier | Joe moved; sprite switch for the check |
| p5 | Check: GIF color tables, the flume had 10 colors, room13 grid test needed to skip the script's sprites | One palette per GIF, flume 9 colors, test fixed |
| p6 | 4x review: a background trunk in the yard was cut flat, the crane log was not slung, trunk tops in screen 2 were flat | His pipes and ferns in the yard, slings, Anokolisa's fading trunk tops |
| p7 | All four screens again: nothing reads as a second artist; the brightest foreign parts are the kept sprites | none |
| p8 | Final build and side by sides (`p8_cmp_*`, `p8_sheet`). Open points below | none |

Answers at p8. **One artist?** Yes for tiles: same palette, flat 3 tones, black gaps, his rail / slot / rivet in
every piece. **His set still the base?** Yes: background and palette untouched, his frame tiles carry the floors,
his blocks are the cab and the vent, and 8 expansion tiles contain his pixels. **Techy Mega Man, wood central?**
Machines, lights and screens stay; every structure carries wood (log deck, log post, plank walls, wood-lined
flume, logs on the belt). It is less "Capcom steel" than round 2 and closer to his yellow machine look; that is the
trade of the bridge.

## Check and exceptions

`check.py`: the tileset and the four screens are on the 2 px grid; `room13_after` is on it outside the live sprites
of the render script; every color the expansion draws is a color of the stage; the GIFs have one palette each; only
90-degree turns (`pipe_v`, `mast`). Exceptions for the owner:

1. **Not the NES master palette.** 19 of the 20 colors are Ansimuz's / Anokolisa's (close to NES colors, not equal).
   This is the brief ("in Ansimuz's palette") and matches the live stage; it breaks the palette rule of `art.md`.
2. **Color count per 16x16 cell not held**: 31 / 29 / 68 / 96 cells of the four screens hold more than 3 colors +
   black (worst 10); the live windows have 18 to 32 (worst 6). Metal (3) + wood (3) + a light meet in one tile, as
   his own frame + rock tiles do (6). More than 4 background palettes per screen.
3. **Cave greys in new art**: the saw blade and the vine sheave use Anokolisa's cave greys, the only colors not from
   the forest rooms.
4. **Kept art keeps its own NES colors**: vine_r4 (blue / green), gator_r5 (green), mother_r2 and her great nest,
   and the game sprites (Mega Man, MockingByte, LumberJoe, CanonHopper). The vine and the gator are the most
   saturated things on screen; they sit as gameplay objects, not as part of the tiles.
5. **bayou_r1 recolored in the mockups only**: mud `503000` / `AC7C00` / `F8D878` -> `000000` / `794100` / `C37100`,
   lily pad `00A800` / `F8D878` -> `8A8A00` / `EBD320`. The bayou_r1 files are untouched.
6. **Sunset screen**: the backdrop is sky bands in his reds, not black.
7. **Tileset format**: palette PNG and 32 px tiles as his, but with a transparent index (collar, panel, pipes and
   pods lie over other tiles; his file is opaque). Loose lumber (sawn log, log pile, plank stack) and the animation
   frames are in `kit.py`, not in the tileset.
8. **Pods are larger and brighter than the twig nests** (32x32 against about 24x12); room13 shows 8 of them.
9. **Mockups ignore gameplay**: the stilt step in room13 and the pieces in the screens have no blocks; positions are
   for the look only.
10. **`Tileset1` has no per-stage credit in the README** (the plank tiles used by this stage); the source should be
    confirmed before a credit line names it.
