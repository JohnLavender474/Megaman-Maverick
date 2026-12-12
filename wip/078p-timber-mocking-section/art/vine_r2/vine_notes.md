# Bayou wire vine (vine_r2): notes for the programmer

Round 2 of the Timber Woman vine: the round-1 creeper, now "slightly" made of wires. Still a draft in `temp/`; not
packed into an atlas. Round 1 stays in `../vine_r1/` for comparison.

## What changed from round 1

- The dark stem is now an insulated cable (flat dark rubber, no lit pixels). The lit stem, the leaves, the moss and
  the loose loop are still vine.
- Each piece has one small wire detail in the new accent color `F87858` (copper / sleeve):
  `top` a ribbed ceramic insulator that the cable hangs from; `m1` a sleeve band; `m2` a worn spot with braided bare
  copper; `m3` a cable tie with its tail; `m4` a plug as a "leaf" (dark body, two prongs); `m5` the two ends of a
  twist tie on the knot; `bot` a frayed cable end with fanned strands.
- New: `1x/bot/spark.png`, an optional spark at the frayed end (see below). Art only, no gameplay effect.
- Unchanged: the segment system, the frame size, all states, frame counts, times, the breeze rule and the state rules.

## Files

- `1x/<piece>/<state>.png`: horizontal strips, every frame 16x16 NES px, drawn on 1 tile (32 game px), 1 art px =
  1 NES px. Pieces: `top` (anchor), `m1`..`m5` (middles), `bot` (tail).
- `1x/vine_10_segments.png`, `vine_10_segments_4x.png`: top, m1, m3, m2, m5, m4, m2, m1, m3, bot.
- `vine_contact_sheet_4x.png` (with round 1 and the old SMB vine beside it), `vine_preview_4x.gif` (50 fps, one
  shared palette).
- `scripts/`: `pieces.py` (the hand-set shapes), `vine.py` (builds all frames; `python3 vine.py` exports `1x/`),
  `sheet.py`, `preview.py`, `check.py` (NES colors, 8x8 color limit, 2 palettes, seams in every order and state: OK),
  `xcmp.py` (accent color comparison), `zoom.py`, `big.py` (critique views). `passes/` holds the critique renders.
- Palettes: two sprite palettes. Vine: `000000`, `005800`, `00A800`. Wire: `000000`, `005800`, `F87858`.
  Each 8x8 cell uses one of them. Salmon was chosen over orange `FCA044` and yellow `F8B800` because those two
  vanish on the mud wall, the trunk and the yellow leaf clumps of the stage (`passes/pass2_xcmp.png`).

## Segments

- A vine of N tiles = `top` + (N - 2) middles + `bot`. Any middle joins any middle in any state: rows 0 and 15 are
  the same in all 137 frames (not for the top row of `top` and the bottom row of `bot`).
- Pick middles so that no two neighbours are equal, for example by a hash of the tile position, or cycle
  m1, m3, m2, m5, m4.
- Do not flip a segment horizontally: the lit stem is on the left, the cable on the right, and the seam is not
  symmetric.
- `top` has its grip and the insulator in rows 0-4: place it so that its top edge touches the branch or ledge it
  hangs from.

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
  either. Ignore it while the segment is `rustled`. Only that segment moves; its neighbours stay.
- **Rustled:** each frame, a segment whose tile overlaps the player's body bounds grown by 8 NES px (16 game px) up
  and down is `rustled` while the player is climbing this vine. Advance the loop only while he moves; while he holds
  still, show frame 1. When the overlap ends (or he lets go), play `settle` once, then `idle`.
- **Spark (optional flourish, art only):** the frames are idle frame 0 of `bot` with spark pixels at the frayed end,
  so play it only while the tail segment shows idle frame 0 and at least 0.225 s of that frame remain
  (`t < 1.275` in the formula above). Trigger it at random and rarely, for example a 1 in 4 chance per idle loop.
  Any other state cancels it. It has no sound, damage or light unless the owner asks for one.
- Priority: `rustled` > `brushed` > `settle` > `spark` > `idle`.
- Draw the vine behind the player, as the ladder is now.

## How the two palettes hold in motion

A cell holds lit green or the accent, not both. `vine.py` keeps the more common of the two in each 8x8 cell of each
frame and turns the other into dark green (`m3` always keeps the accent in its top right cell). The effect is a few
pixels for one frame: the frayed strands of `bot` lose up to half their pixels for 0.075 s at the far swing of a
brush (some leave the frame on the right), and the plug of `m4` loses a prong pixel at the frame edge.

## Preview GIF: what is real and what is not

Real numbers: `CLIMB_VEL` 5 tiles/s, `climb` 2 x 0.125 s, `climb_still`, body 1 x 1.5 tiles, the Bullet sprite at
10 tiles/s (`CanonHopper.BULLET_SPEED`), the room13 render as backdrop. Choreographed in `preview.py`: he enters and
leaves through the bottom of the view (no jump or grab), the camera is fixed, the spark fires at set times
(1.0, 3.4, 7.5, 9.7 s) and the vine states are this proposal, not game code. The shorter vine shows `top` and `bot`
(and the spark); the long one runs out of the view.

## Open points

- The growing reveal of `GrowingVine` (segments appear one by one) has no own frames; show segments in `idle`.
- The wire details are small on purpose ("slightly"). If the owner wants more wire, the next step is a second cable
  color, which needs the vine palette to give up a green.
- No credit line yet (needed when the art goes into the game): made by Claude Fable 5.2, directed by the developer.
