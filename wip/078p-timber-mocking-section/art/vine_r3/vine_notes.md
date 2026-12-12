# Bayou wire vine (vine_r3): notes for the programmer

Round 3 of the Timber Woman vine. The stem is now the wire itself: a twisted pair of insulated cords with vine leaves
on it, hanging from an electrical plug. Still a draft in `temp/`; not packed into an atlas. Rounds 1 and 2 stay in
`../vine_r1/` and `../vine_r2/` for comparison.

## What changed from round 2 (owner's notes)

- **No salmon spots.** All round-2 accent details are gone (sleeve, braid, cable tie, plug leaf, twist tie, frayed end).
- **Twisted cable.** The stem is one cable of two cords in a regular helix: a green cord and a teal cord, each with a
  shine pixel pair per turn and a shadow side. One turn is 8 rows, a segment is 2 turns, and the twist runs on
  through every seam. The pieces vary the cable, not its decoration: `m1` plain with a creeper curl, `m2` one turn
  undone (the cords part into an eye), `m3` a loose loop of thin teal wire, `m4` an S-wave, `m5` the cable wound
  around itself (a coil of three wraps), `bot` the cords untwist into two stripped ends.
- **Plug.** `top` is a two-prong plug pushed up into the branch or ceiling: copper prongs (3 px show), a grey body,
  a ribbed strain relief, and the cable starts from it. Two extra variants for walls: `top_wall_l` and `top_wall_r`
  are a right-angle plug with the prongs in the wall at the left or right edge of the tile.
- **Copper only as metal:** the plug prongs and the two stripped ends of `bot`, in copper `E45C10` with a pale
  highlight `FCE0A8`. The spark is now white and pale (`F8F8F8`, `FCE0A8`) at the longer stripped end.
- Unchanged: the segment system, the 16x16 frame, all states, frame counts, times, the breeze rule, the state rules.

## Files

- `1x/<piece>/<state>.png`: horizontal strips, every frame 16x16 NES px, drawn on 1 tile (32 game px), 1 art px =
  1 NES px. Pieces: `top`, `top_wall_l`, `top_wall_r` (anchors), `m1`..`m5` (middles), `bot` (tail, also `spark`).
- `1x/vine_10_segments.png`, `vine_10_segments_4x.png`: top, m1, m3, m2, m5, m4, m2, m1, m3, bot.
- `vine_contact_sheet_4x.png` (rounds 1 and 2 and the old SMB vine beside it; the wall plugs at the right of the
  columns), `vine_preview_4x.gif` (50 fps, one shared palette).
- `scripts/`: `pieces.py` (the hand-set shapes), `vine.py` (builds all frames; `python3 vine.py` exports `1x/`),
  `sheet.py`, `preview.py`, `check.py`, `xcmp.py` (cord color comparison), `zoom.py`, `big.py` (critique views).
  `passes/` holds the renders of the 7 critique passes.

## Colors and the exceptions to the NES rules

11 colors, all from the NES palette, in 4 legal sprite palettes of 3:

| palette | colors | used for |
|---|---|---|
| vine | `000000` `005800` `00A800` | outline, leaves, the green cord |
| cord | `004058` `008888` `B8F8B8` | the teal cord; `B8F8B8` is the insulation shine of both cords |
| plug | `7C7C7C` `BCBCBC` `F8F8F8` | plug body and strain relief; `F8F8F8` also in the spark |
| copper | `000000` `E45C10` `FCE0A8` | prongs, stripped ends; `FCE0A8` also in the spark |

The owner allowed exceptions to the hard NES rules for this vine ("more colors if need be"). Every exception, with
its reason (`check.py` holds the same limits and reports against them):

1. **Middles `m1`-`m5`: an 8x8 cell mixes 2 palettes (up to 6 colors; rule: 1 palette, 3 colors).** The twist needs
   two cord colors side by side in a 5 px cable, each with its own shadow, plus the shine, and the leaves sit on the
   cable. With one palette per cell the cords cannot differ and the twist does not read. On NES hardware it is two
   overlaid sprites.
2. **Tops `top`, `top_wall_l`, `top_wall_r`: a cell mixes up to 3 palettes (up to 9 colors).** The grey plug body,
   its copper prongs and the green and teal cable with leaves meet inside 16x16 px; the plug must read at once and
   the prongs must read as metal (copper plus highlight).
3. **`bot`: a cell mixes up to 4 palettes (up to 7 colors).** The two cords, a leaf, the copper ends and the white
   spark meet in the lower cells. Without the spark frames it is 3 palettes.
4. **The entity uses 4 sprite palettes (rule: 2).** Follows from 1 to 3; the middles alone use 2.

No other rule is broken: every px is a whole NES px, there is no rotation and no half-transparent px.

Cord color: teal was chosen over grey, blue, red, yellow and a second green (`passes/pass2_xcmp.png`,
`passes/pass2b_xcmp.png`): it stays dark and belongs to the bayou, and the twist still shows on the dark forest, the
mud wall and the trunk. Blue (`0000BC` `0058F8`) gives the strongest "wire" read if the owner wants more; it is one
line: `VINE_B=0000BC,0058F8,B8F8B8 python3 vine.py`.

## Segments

- A vine of N tiles = a top + (N - 2) middles + `bot`. Any middle joins any middle in any state and frame: row 0 is
  the same in every frame of `m1`-`m5` and `bot`, row 15 the same in every frame of the tops and `m1`-`m5`, and the
  twist continues from row 15 into row 0 (175 frames, checked in every order).
- Pick middles so that no two neighbours are equal, for example by a hash of the tile position, or cycle
  m1, m3, m2, m5, m4.
- Do not flip a segment horizontally: the twist has a direction and the cable sits on x 5-9 (not centered).
- `top`: the prongs are rows 0-2; place it so that its top edge touches the underside of the branch or ledge.
- `top_wall_l`: the prongs are x 0-1 (rows 2-3 and 6-7); the left edge of the tile touches the wall.
  `top_wall_r`: the prongs are x 13-15; the right edge of the tile touches the wall. Both are drawn, not flipped.

## States (per segment) and frame times in seconds

| state | frames | times | loop | use |
|---|---|---|---|---|
| `idle` | 4 | 1.5, 0.2, 0.2, 0.3 (2.2 total) | yes | untouched |
| `brushed_r` | 4 | 0.05, 0.075, 0.075, 0.1 | no, then `idle` | something passes moving right (hit from the left) |
| `brushed_l` | 4 | same | no, then `idle` | something passes moving left; drawn, not a flip |
| `rustled` | 4 | 0.0625 each (0.25 total = Mega Man's 2-frame `climb` cycle) | yes | the player holds this segment |
| `settle` | 3 | 0.075, 0.075, 0.1 | no, then `idle` | the player left the segment |
| `spark` (`bot` only) | 4 | 0.05, 0.05, 0.05, 0.075 | no, then `idle` | optional, random |

- **Breeze:** take the idle frame from one shared clock, not from a timer per segment:
  `t = (stageTime - 0.15 * indexFromTop) mod 2.2`. The gust then runs down the vine at 0.15 s per segment, and a
  segment that returns from another state falls back in step. For several vines, add an offset per vine.
- **Brushed:** when the body of an enemy or projectile begins to overlap a segment's tile and the segment is in
  `idle` or `settle`, play `brushed_r` when its velocity x >= 0, else `brushed_l`, once. A vertical mover can use
  either. Ignore it while the segment is `rustled`. Only that segment moves; its neighbours stay. The plug itself
  stays still in every state (it is in the wood); only the cable and the leaves below it move.
- **Rustled:** each frame, a segment whose tile overlaps the player's body bounds grown by 8 NES px (16 game px) up
  and down is `rustled` while the player is climbing this vine. Advance the loop only while he moves; while he holds
  still, show frame 1. When the overlap ends (or he lets go), play `settle` once, then `idle`. In `rustled` the cable
  is pulled straight and the eye of `m2` narrows.
- **Spark (optional flourish, art only):** the frames are idle frame 0 of `bot` with spark pixels below the longer
  stripped end, so play it only while the tail segment shows idle frame 0 and at least 0.225 s of that frame remain
  (`t < 1.275` in the formula above). Trigger it at random and rarely, for example a 1 in 4 chance per idle loop.
  Any other state cancels it. It has no sound, damage or light unless the owner asks for one.
- Priority: `rustled` > `brushed` > `settle` > `spark` > `idle`.
- Draw the vine behind the player, as the ladder is now.

## Preview GIF: what is real and what is not

Real numbers: `CLIMB_VEL` 5 tiles/s, `climb` 2 x 0.125 s, `climb_still`, body 1 x 1.5 tiles, the Bullet sprite at
10 tiles/s (`CanonHopper.BULLET_SPEED`), the room13 render as backdrop. Choreographed in `preview.py`: he enters and
leaves through the bottom of the view (no jump or grab), the camera is fixed, the spark fires at set times
(1.0, 3.4, 7.5, 9.7 s) and the vine states are this proposal, not game code. The backdrop has no branch at the
plugs: the long vine is plugged in at the top edge of the view, the short one under a leaf clump. The wall plugs are
shown on the contact sheet only.

## Open points

- The growing reveal of `GrowingVine` (segments appear one by one) has no own frames; show segments in `idle`.
- The plug is clean grey so that it reads at once. If it is too bright in the stage, the next step is a darker body
  (`7C7C7C` body, `BCBCBC` shine); a one-line change (`VINE_P`).
- No credit line yet (needed when the art goes into the game): made by Claude Fable 5.2, directed by the developer.
