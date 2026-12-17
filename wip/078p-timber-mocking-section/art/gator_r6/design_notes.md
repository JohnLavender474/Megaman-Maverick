# Gator, round 6: the mud states

New: `dive` (4 frames), `swim` (6), `bite` (4), `submerge` (2, redrawn), `leap` (3, redrawn), and five `<key>_glow` overlays. All other strips have the same pixels as round 5; `strips/` is the
full set. Rebuild: `python3 scripts/sheet.py && python3 scripts/check.py`. New code: `scripts/mud.py` (poses, the mud
renderer) and `scripts/mud_parts.py` (ASCII limbs and jaws). Sheets: `gator_r6_contact_sheet.png`, and
`gator_r6_submerge_glow_sheet.png` for the new `submerge` and the glow.
`gifs/<key>_color.gif`, `gifs/<key>_mud.gif`, `gifs/act_*` (whole sequences, with the glow), `study/` (passes).
Not rebuilt any more: `*_eye_glow.gif` (the old mockup, now the same as `act_hunt_mud` and `swim_mud`) and `act_leap_mud_r5_pose.gif`.

| Key | Durations (s) | Loop | Frames |
|---|---|---|---|
| `submerge` | 0.25 x 2 | no | eye red, stack half way in, limbs open; stack in, nose up, back arched, hind limbs under the hips, tail hooked down |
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
- **The snore stack slides into the shell** in `dive` 1 and is down in `swim`, `bite` and `leap`; the same in `submerge` 1 and 2. It made a chimney on the silhouette.
- **Eye:** red in all five strips (they are attack states), so `dive` and `swim` join the angry list.
- **Leap:** a breach: steep body, limbs hanging clear of the belly, tail last out, nose-down re-entry. 3 frames, not 2.
- **Submerge is the wind-up of the leap:** frame 2 is a coiled spring that opens into `leap` 1. Still 2 frames, as in the spec.
- **The bubbles** come from the nostril and from the stack as it goes in. They are in the frame, over the mud top for as long as it shows.

## Eye glow

| Overlay | Frames, durations | Needed because |
|---|---|---|
| `submerge_glow` | 2, as `submerge` | the eye goes under late in frame 1; without it the angry telegraph is lost in frame 2 |
| `dive_glow`, `swim_glow`, `bite_glow` | 4, 6, 4, as their strips | owner decision |
| `leap_glow` | 3, as `leap` | the eye goes under again in frame 3. Frames 1 and 2 keep their eye over the mud at the spec's depths; they are there so that the index always matches |

- 48x32 frames, one per gator frame, with only the 13 red and white lens pixels. Same index, position, size and flip as the gator sprite.
- `lurk`, `lurk_sleep` and the land strips need none: the eye is over the mud. Not covered: the red hub of a `spin` that rolls into the mud.

## For the code

- **Glow priority 22:** over the silhouettes (21), under the effects (23), so a splash covers the eye. The wave outline is also 22.
- **Cut the glow at the silhouette line** (6 game px under the mud top, as `MudSilhouettes` does). Uncut, the lens also shows over the
  wave while the eye crosses the surface. The GIFs show it cut.
- `submerge` does not sink inside the frame: the code lowers the body by 0.625 tiles (top 0.375 over to 0.25 under the surface).
- `dive` does not sink inside the frame: the code lowers the body by 0.875 tiles. `dive` backwards is the rise to `lurk`.
- The frame bottom stays the body bottom. `submerge`, `dive`, `swim` and `bite` float: their lowest pixel is not always row 31.
- In `bite` 2 the snout is up to 8 px above the body top, so at the 0.5-tile depth its tip reaches the surface line.

## Known weak points

- The `submerge` bubbles go down with the body, 5 px in each frame. A separate strip on the mud surface would fix it.
- A fin tip still shows 1 px over the waves at the end of `submerge`.
- `effects/` was not rebuilt: its leap GIF still shows the round 5 `submerge`, and its GIFs have no glow. `effects/scripts/check.py` fails
  until the new r6 files are committed (it compares them with git).
- Exceptions E1 (more than 3 colors per cell, worst 8) and E2 (9 colors) of round 5 stay.
- `swim` 3 and 4 (the glide) differ least: 80 px of silhouette.
- Reviewed as stills and film strips, not in motion.
