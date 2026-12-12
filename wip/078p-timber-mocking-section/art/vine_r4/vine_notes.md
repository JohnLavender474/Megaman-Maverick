# Bayou wire vine (vine_r4): notes for the programmer

Round 4 of the Timber Woman vine. The stem is a twisted pair of insulated cords (green and blue) with vine leaves.
At the top the pair comes apart into a tangle of cords that grip the wood; at the bottom it ends in a dangling
plug. Still a draft in `temp/`; not packed into an atlas. Round 3 stays in `../vine_r3/` for comparison.

## What changed from round 3 (owner's notes)

- **Blue cord.** The second cord is blue: shadow `0000BC`, body `0058F8`; both cords keep the shine `B8F8B8`.
  Compared on black, the dark forest, the mud wall and the trunk (`passes/pass2_xcmp.png`): `0000FC` as body loses
  the shadow on black, `3CBCFC` is too bright (wire first, vine second), `0078F8` is nearly the same as the choice.
  It stays one line: `VINE_B=<shadow>,<body>,<shine>` in `scripts/vine.py`.
- **The tangle is at the top.** `top` hangs under a branch: at row 9 the pair parts, and two cords and two strands
  fan out, cross once and reach the underside of the branch at x 1-2, 5-6, 9-10, 13-14; one frayed strand with a
  bare copper tip hangs loose at the right. `top_grip` (new, optional) is an overlay for the branch tile above it:
  the four cords go on around the branch, the inner two cross (a lashing). `top_wall_l` and `top_wall_r` are the
  same idea turned sideways: four cords fan out like fingers to the wall edge (rows 0-1, 4-5, 7-8, 11-12), one
  frayed strand hangs at the open side. The branch and the walls are not part of the vine art; the sheet and the GIF
  draw a stand-in branch (`scripts/ctx.py`) because the stage has no branch art yet.
- **The plug is at the bottom.** `bot` is 5 rows of cable, a ribbed strain relief, a grey body and two copper
  prongs that point down (pale highlight on the left px of each prong). The spark is at the prongs.
- Unchanged: `m1`-`m5`, the twist, the segment system, the 16x16 frame, all states, frame counts, times, the breeze
  rule and the state rules.

## Files

- `1x/<piece>/<state>.png`: horizontal strips, every frame 16x16 NES px, drawn on 1 tile (32 game px), 1 art px =
  1 NES px. Pieces: `top`, `top_wall_l`, `top_wall_r` (anchors), `top_grip` (overlay for the branch tile),
  `m1`..`m5` (middles), `bot` (the plug; also `spark`).
- `1x/vine_10_segments.png`, `vine_10_segments_4x.png`: top, m1, m3, m2, m5, m4, m2, m1, m3, bot (vine art only).
- `vine_contact_sheet_4x.png` (on black, mud wall and trunk under the stand-in branch; round 3 and the old SMB vine
  beside it; the wall tops at the right), `vine_preview_4x.gif` (50 fps, one shared palette).
- `scripts/`: `pieces.py` (the hand-set shapes), `vine.py` (builds all frames; `python3 vine.py` exports `1x/`),
  `ctx.py` (stand-in branch, wall and trunk for context), `sheet.py`, `preview.py`, `check.py`, and the critique
  views `tops.py`, `zoom.py`, `big.py`, `xcmp.py`, `dump.py`. `passes/` holds the renders of the 7 critique passes.

## Colors and the exceptions to the NES rules

11 colors, all from the NES palette, in 4 legal sprite palettes of 3:

| palette | colors | used for |
|---|---|---|
| vine | `000000` `005800` `00A800` | outline, leaves, the green cord |
| cord | `0000BC` `0058F8` `B8F8B8` | the blue cord; `B8F8B8` is the insulation shine of both cords |
| plug | `7C7C7C` `BCBCBC` `F8F8F8` | plug body and strain relief (`bot` only); `F8F8F8` also in the spark |
| copper | `000000` `E45C10` `FCE0A8` | prongs, the bare tips of the frayed strands; `FCE0A8` also in the spark |

The owner allowed exceptions to the hard NES rules for this vine ("more colors if need be"). Every exception, with
its reason (`check.py` holds the same limits and reports against them):

1. **Middles `m1`-`m5`: an 8x8 cell mixes 2 palettes (up to 6 colors; rule: 1 palette, 3 colors).** The twist needs
   two cord colors side by side in a 5 px cable, each with its own shadow, plus the shine, and the leaves sit on the
   cable. With one palette per cell the cords cannot differ and the twist does not read. On NES hardware it is two
   overlaid sprites. (Unchanged from round 3.)
2. **Tops `top`, `top_wall_l`, `top_wall_r`: a cell mixes up to 3 palettes (up to 7 colors); `top_grip`: 2 palettes
   (6 colors).** The fan is made of the same green and blue cords as the stem, so every cell of it holds both; the
   third palette is the copper tip of the frayed strand (1 px), which shows that the strand is a wire.
3. **`bot`: a cell mixes up to 3 palettes (up to 9 colors).** The two cords with a leaf run into the grey strain
   relief inside the upper cells; the lower cells hold the grey body, the copper prongs and the spark. The plug must
   read at once, so it keeps its own grey and the prongs their copper with a highlight.
4. **The entity uses 4 sprite palettes (rule: 2).** Follows from 1 to 3; the middles alone use 2.

No other rule is broken: every px is a whole NES px, there is no rotation and no half-transparent px.

## Segments

- A vine of N tiles = a top + (N - 2) middles + `bot`. Any middle joins any middle in any state and frame: row 0 is
  the same in every frame of `m1`-`m5` and `bot`, row 15 the same in every frame of the tops and `m1`-`m5`, and the
  twist continues from row 15 into row 0 (checked in every order, state and frame).
- Pick middles so that no two neighbours are equal, for example by a hash of the tile position, or cycle
  m1, m3, m2, m5, m4.
- Do not flip a segment horizontally: the twist has a direction and the cable sits on x 5-9 (not centered).
- `top`: place it so that its top edge touches the underside of the branch or ledge; the cords end on row 0.
- `top_grip` (optional): draw it on the tile above `top`, over the branch art, when the branch is 1 tile thick
  (16 NES px) and nothing else covers that tile. Its row 15 continues the four cords of `top` (checked); its cords
  end on row 0 (they pass over the branch). It never moves: every frame of every state is the same picture, so one
  frame of `top_grip/idle.png` is enough. Without it the cords end at the underside of the branch.
- `top_wall_l`: the left edge of the tile touches the wall; `top_wall_r`: the right edge. Both are drawn, not
  flipped (in `top_wall_r` the cords change roles: the blue cord takes the short way).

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
- **The tops:** the fan (rows 0-9) holds the wood and stays still in every state; only the frayed strand (2 poses),
  the cable below the fan and the leaves move.
- **The plug:** it is rigid and moves as one block by whole px: 1 px to the right in idle frames 2 and 3 (the end
  of the gust), 1 px then 2 px when brushed (on the 2 px frame the prongs trail 1 px more, a small tilt), 1 px
  each way when rustled. The cable above it (rows 1-4) bends to follow. No rotation is used.
- **Rustled:** each frame, a segment whose tile overlaps the player's body bounds grown by 8 NES px (16 game px) up
  and down is `rustled` while the player is climbing this vine. Advance the loop only while he moves; while he holds
  still, show frame 1. When the overlap ends (or he lets go), play `settle` once, then `idle`. In `rustled` the cable
  is pulled straight and the eye of `m2` narrows.
- **Spark (optional flourish, art only):** the frames are idle frame 0 of `bot` with spark pixels between and
  beside the prongs, so play it only while the tail segment shows idle frame 0 and at least 0.225 s of that frame
  remain (`t < 1.275` in the formula above). Trigger it at random and rarely, for example a 1 in 4 chance per idle
  loop. Any other state cancels it. It has no sound, damage or light unless the owner asks for one.
- Priority: `rustled` > `brushed` > `settle` > `spark` > `idle`.
- Draw the vine behind the player, as the ladder is now.

## Preview GIF: what is real and what is not

Real numbers: `CLIMB_VEL` 5 tiles/s, `climb` 2 x 0.125 s, `climb_still` (the real `Climb.png` and `StillClimb.png`
frames), body 1 x 1.5 tiles, the Bullet sprite at 10 tiles/s (`CanonHopper.BULLET_SPEED`), the room13 render as
backdrop. Choreographed in `preview.py`: he enters and leaves through the bottom of the view (no jump or grab), the
camera is fixed, the spark fires at set times (1.0, 3.4, 7.5, 9.7 s), the second shot passes at the plug's height
to kick it, and the vine states are this proposal, not game code. The branch is a stand-in drawn by `ctx.py` in the
trunk's colors (those are the colors of the old render, not checked against the NES palette); both vines hang from
it with `top_grip`. The long vine runs out of the view at the bottom; the short one shows the plug. The wall tops
are shown on the contact sheet only.

## Open points

- The stage needs branch art (or another surface) for `top`; `top_grip` assumes a branch 1 tile thick.
- The wall tops end at the wall edge; they have no overlay on the wall tile (a `top_grip` for walls is possible).
- Mega Man and the second cord are both blue. He covers the cable while he climbs, so it did not hurt the read in
  the preview; if it does in play, `0000BC`/`0058F8` can move toward a darker body with the `VINE_B` line.
- The growing reveal of `GrowingVine` (segments appear one by one) has no own frames; show segments in `idle`.
- No credit line yet (needed when the art goes into the game): made by Claude Fable 5.2, directed by the developer.
