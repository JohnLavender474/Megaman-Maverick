# Gator, round 6: the mud states

New: `dive` (4 frames), `swim` (6), `bite` (4), `leap` (3, redrawn). All other strips have the same pixels as round 5; `strips/` is the
full set. Rebuild: `python3 scripts/sheet.py && python3 scripts/check.py`. New code: `scripts/mud.py` (poses, the mud
renderer) and `scripts/mud_parts.py` (ASCII limbs and jaws). Contact sheet: `gator_r6_contact_sheet.png`.
`gifs/<key>_color.gif`, `gifs/<key>_mud.gif`, `gifs/act_*` (whole sequences), `*_eye_glow` (mockup), `study/` (passes).

| Key | Durations (s) | Loop | Frames |
|---|---|---|---|
| `dive` | 0.1 x 4 | no | lurk pose, eye red, stack going down; nose down, tail up; tail whips over; levels out |
| `swim` | 0.1 x 6 | yes | kick on 1-3, glide, recover |
| `bite` | 0.05, 0.15, 0.15, 0.25 | no | rear, full stretch (= the 0.2 s lunge); slam shut, coast (= the 0.4 s recover) |
| `leap` | picked by vy | no | rising, vy > 2.5; top, -2.5..2.5; falling, vy < -2.5 (tiles/s) |

## Design calls

- **Only alpha is seen in the mud**, so each gap that must read (mouth, fangs, claws, belly to leg) is transparent. Red lining
  fills only the back of the mouth.
- **Swim stroke:** the hind limbs lead the front ones by a beat. Strokes half a cycle apart bunched into one blob. Far limbs
  move with the near ones, 2 px ahead, so the silhouette shows two legs.
- **Slim body, longer tail** (about 16 px, round 5: 13) with a wave that grows to the tip.
- **The snore stack slides into the shell** in `dive` 1 and is down in `swim`, `bite` and `leap`. It made a chimney on the silhouette.
- **Eye:** red in all four strips (they are attack states), so `dive` and `swim` join the angry list.
- **Leap:** a breach: steep body, limbs hanging clear of the belly, tail last out, nose-down re-entry. 3 frames, not 2.

## For the code

- `dive` does not sink inside the frame: the code lowers the body by 0.875 tiles. `dive` backwards is the rise to `lurk`.
- The frame bottom stays the body bottom. `dive`, `swim` and `bite` float: their lowest pixel is not always row 31.
- In `bite` 2 the snout is up to 8 px above the body top, so at the 0.5-tile depth its tip reaches the surface line.
- An eye glow needs a second sprite of the lens with a priority above the silhouettes (21): `Mud.isShadedHere` shades playground
  sprites only under priority 20.

## Known weak points

- Round 5 `submerge` sinks inside the frame and is cut at row 31. In the mud its silhouette has a flat bottom, and the sink adds to the
  body's own sink. Not changed here.
- The stack is up in `submerge` and down in `leap` 1.
- Exceptions E1 (more than 3 colors per cell, worst 8) and E2 (9 colors) of round 5 stay.
- `swim` 3 and 4 (the glide) differ least: 80 px of silhouette.
- Reviewed as stills and film strips, not in motion.
