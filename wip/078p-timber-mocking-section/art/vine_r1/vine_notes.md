# Bayou creeper vine (vine_r1): notes for the programmer

Replaces the SMB3 `GrowingVine/vine` art for Timber Woman's stage only (the SMB3 region is untouched). Draft in
`temp/`; not packed into an atlas yet.

## Files

- `1x/<piece>/<state>.png`: horizontal strips, every frame 16x16 NES px, drawn on 1 tile (32 game px), 1 art px =
  1 NES px. Pieces: `top` (anchor), `m1`..`m5` (middles), `bot` (tail).
- `1x/vine_10_segments.png`, `vine_10_segments_4x.png`: top, m1, m3, m2, m5, m4, m2, m1, m3, bot.
- `vine_contact_sheet_4x.png`, `vine_preview_4x.gif` (50 fps, one shared palette).
- `scripts/`: `pieces.py` (the hand-set shapes), `vine.py` (builds all frames; `python3 vine.py` exports `1x/`),
  `sheet.py`, `preview.py`, `check.py` (NES colors, 8x8 color limit, palettes, seams in every order and state: OK).
- Palette: one sprite palette, `000000` outline, `005800`, `00A800`. A second palette is not used.

## Segments

- A vine of N tiles = `top` + (N - 2) middles + `bot`. Any middle joins any middle in any state: rows 0 and 15 are
  the same in all 133 frames (not for the top row of `top` and the bottom row of `bot`).
- Pick middles so that no two neighbours are equal, for example by a hash of the tile position, or cycle
  m1, m3, m2, m5, m4.
- Do not flip a segment horizontally: the lit stem is on the left and the seam is not symmetric.
- `top` has its grip in rows 0-4: place it so that its top edge touches the branch or ledge it hangs from.

## States (per segment) and frame times in seconds

| state | frames | times | loop | use |
|---|---|---|---|---|
| `idle` | 4 | 1.5, 0.2, 0.2, 0.3 (2.2 total) | yes | untouched |
| `brushed_r` | 4 | 0.05, 0.075, 0.075, 0.1 | no, then `idle` | something passes moving right (hit from the left) |
| `brushed_l` | 4 | same | no, then `idle` | something passes moving left; drawn, not a flip |
| `rustled` | 4 | 0.0625 each (0.25 total = Mega Man's 2-frame `climb` cycle) | yes | the player holds this segment |
| `settle` | 3 | 0.075, 0.075, 0.1 | no, then `idle` | the player left the segment |

- **Breeze:** take the idle frame from one shared clock, not from a timer per segment:
  `t = (stageTime - 0.15 * indexFromTop) mod 2.2`. The gust then runs down the vine at 0.15 s per segment, and a
  segment that returns from another state falls back in step. For several vines, add an offset per vine.
- **Brushed:** when the body of an enemy or projectile begins to overlap a segment's tile and the segment is in
  `idle` or `settle`, play `brushed_r` when its velocity x >= 0, else `brushed_l`, once. A vertical mover can use
  either. Ignore it while the segment is `rustled`. Only that segment moves; its neighbours stay.
- **Rustled:** each frame, a segment whose tile overlaps the player's body bounds grown by 8 NES px (16 game px) up
  and down is `rustled` while the player is climbing this vine. Mega Man is as wide as the vine, so the grown reach
  is what makes the rustle show above his hands and below his feet. Advance the loop only while he moves; while he
  holds still, show frame 1. When the overlap ends (or he lets go), play `settle` once, then `idle`.
- Priority: `rustled` > `brushed` > `settle` > `idle`.
- Draw the vine behind the player, as the ladder is now.

## Preview GIF: what is real and what is not

Real numbers: `CLIMB_VEL` 5 tiles/s, `climb` 2 x 0.125 s, `climb_still`, body 1 x 1.5 tiles, the Bullet sprite at
10 tiles/s (`CanonHopper.BULLET_SPEED`), the room13 render as backdrop. Choreographed in `preview.py`: he enters and
leaves through the bottom of the view (no jump or grab), the camera is fixed, and the vine states are this proposal,
not game code. The shorter vine shows `top` and `bot`; the long one runs out of the view.

## Open points

- The growing reveal of `GrowingVine` (segments appear one by one) has no own frames; show segments in `idle`.
- No credit line yet (needed when the art goes into the game): made by Claude Fable 5.2, directed by the developer.
