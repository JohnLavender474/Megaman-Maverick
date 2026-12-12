# Gator, round 3: "Dredge Gator" design notes

Files: `gator_concept_sheet.png` (4x, labeled, rounds 1-3 and references at one scale, 1x/2x line-ups),
`lineup_1x_2x.png`, `strips/1x` and `strips/2x` (one column, rows = frames), `gifs/` (4x, one palette per GIF, spec
timings; `all_land.gif` plays the land act in order), `scripts/` (`parts.py` ASCII parts, `build.py` frames,
`sheet.py` deliverables, `check.py` checks, `lib.py`), `study/` (reference zooms and the pass sheets).
Rebuild: `python3 scripts/sheet.py && python3 scripts/check.py`.

## 1. The benchmark: what gives CanonHopper its detail and "vision"

Studied at 12x (`study/canonhopper_12x.png`): `stand`, `hop`, `frozen`, 32x32.

- **It is a machine with parts that do things**, not an animal with a skin: a dome eye in a rim, a cannon barrel
  with ring bands and a muzzle, a hip joint with a brass bolt, spring legs that stretch in `hop`, white boots, a red
  status LED on the head. Every part is 5-8 px, large enough to read at 1x.
- **Shades per material:** green armor = mid green + a pale green highlight block + black for shadow and seams
  (2 tones + black). Steel (barrel, boots, joints) = white + one light grey on the underside + black (2 tones + black).
- **Highlights** are flat blocks of 2-6 px on the upper left of each form (light from the top left), never dithered.
  The dome eye is almost all pale green with a mid green rim: the highlight *is* the shape.
- **Accents:** 4 px of yellow (hip bolt), 2 px of red (LED), 1 px bright yellow. Tiny, but they are what the eye finds.
- **Line work:** a full 1 px black outline, and black inner lines that separate panels (barrel bands, the eye slit,
  the leg seam). No colored outlines, no anti-aliasing. Black also serves as the darkest shade.
- **Eye:** a tall black slit in a pale dome: a lens, not an eyeball. It gives a face and a direction.
- **Proportions:** head and gun are over half of the sprite; legs are short. Top-heavy, readable, a character.
- **Numbers** (`scripts/check.py`): 9 colors, 7 of them off the NES palette, 8 of its 10 non-empty 8x8 cells hold
  more than 3 colors (worst cell 7). Its frozen frame: black + 3 ice colors.

Other robot animals of the repo (`study/refs_a_8x.png`, `study/refs_b_7x.png`):

| Sprite | What it adds to the rule book |
|---|---|
| `DrillTankXT` (48x32) | The most detailed: 3 greys + white + orange. Stacked functional parts (drill, cab with eyes, tread with wheels, exhaust pipes). The pipes and tread tell what it is built for. |
| `Sealion` (48x60) | 3 colors only (orange, white, black), yet rich: white highlight streaks follow the form, a round joint bolt on the body, propeller tail. Detail comes from panel lines and bolts, not from colors. |
| `RatRobot` / `Ratton` | Big simple cartoon eyes carry the character; a bolt at each joint; an antenna for silhouette. |
| `RollingBot` (48x48) | The ball form keeps the same lighting in every roll frame (highlight top, shadow band), so it reads as one object turning, not a turned picture. |
| `GapingFish` / `Tropish` | Animal read from one bold silhouette feature (the mouth, the fin), machine read from a propeller and rivets. |

From Mega Man 2-6 robot animals in general (style only, nothing copied): the animal is recognized by silhouette, the
robot by joints, bolts, lenses and a tool where the animal has a body part; highlights are flat; steel is white/grey.

## 2. The gator's design story

**A feral swamp dredger of the logging camp.** It was built to clear the bayou channel: the lower jaw is a steel
dredge bucket with square teeth, the back carries saw fins for cutting sunken logs, an exhaust stack with a rain cap
sits between its two armor shells, a brass pressure gauge on its flank, a ribbed bellows neck, piston legs in white
clawed boots. Nobody switched it off, so it naps in the mud and bites whatever wakes it.

What each part does in the animations:

| Part | Awake | Asleep / gag |
|---|---|---|
| Long green hull snout + nostril vent bump | the gator read at 1x (round 1's silhouette) | a nostril bubble grows and shrinks |
| Steel visor turret, red lens | lens open; **slit** when angry (startle 3, snap, curl, leap 2, submerge); **yellow-white flash** on the snap telegraph | shutter down; pops to a wide white eye on the startle; spiral when dizzy |
| Dredge-bucket jaw, square steel teeth, hinge bolt | half open, then wide with red lining (deep red at the throat) | sags open on the in-breath |
| Exhaust stack + rain cap | silhouette, tallest point | the cap flips and puffs a **snore** on each breath; blows off a big puff on the startle |
| Two armor shells + saw fins | become the 4 shells and 4 hooked saw teeth of the wheel | rise 1 px on the in-breath |
| Red lens in the wheel hub | the eye keeps glaring out of the spinning saw | - |
| Brass belly hatch | hidden under the chassis rail | exposed belly-up when dizzy (the weak spot), legs in the air, tongue out |

Steel only where it means something: jaw, teeth, visor, hinge, stack, fins, pistons/boots, chassis rail, tail tip.
Everything else is green hull with a pale highlight on the upper left of each plate and a dark green underside.

Size: the crawling gator is 44 px long (x 2..45) and 18 px tall incl. the stack (round 1 was 44 px long, round 2 was 39).
Frame 48x32, feet on row 31, body origin fixed (`build.py`: `HX, BX, TX`). The wheel is 22 px + saw teeth, centered on x 24.

## 3. Colors

| Key | NES color | Use |
|---|---|---|
| K | 000000 | outline, seams, darkest shade |
| G / L / D | 00A800 / B8F8B8 / 006800 | hull green, highlight, underside shade |
| W / S / N | FCFCFC / BCBCBC / 7C7C7C | steel light, mid, dark |
| R / M | F83800 / A81000 | lens, mouth lining, LED rivet / throat |
| Y | F8B800 | brass gauge, belly hatch, lens flash, sparks, alert, stars |

Frozen: the repo's ice colors 000000 0078F8 3CBCFC FCFCFC (as `CanonHopper/frozen.png`).

## 4. Exceptions to `docs/ways-of-working/art.md` (for the owner to decide)

All colors are from the NES master palette, pixels are single NES pixels, nothing is rotated. The exceptions:

- **E1. More than 3 colors in an 8x8 cell.** 351 of 516 non-empty cells; worst cell 8 colors (the head: hull, steel
  and lens meet there). Reason: CanonHopper-level detail needs 2 tones per material side by side (green + highlight
  next to steel + grey next to a red lens). CanonHopper itself: 8 of 10 cells, worst 7.
- **E2. More than 2 sprite palettes.** 10 colors in all (2 palettes allow 6). Reason: the same as E1; three
  materials (hull, steel, lens/brass) with 2-3 tones each. CanonHopper has 9 colors.
- **E3. Frozen frame: black + 3 ice colors per cell** (one over the rule). Reason: it is the repo's frozen palette.
- **E4. Length 44 px, not about 40.** Reason: the long snout is the gator read; round 1 was the same length. The
  body box of the spec (2 tiles = 32 px) covers the torso and most of the head; the snout tip and tail overhang.

If the owner prefers the strict rule, the cheapest cut is: drop N and M (8 colors), then L or D. A strict 2-palette
version would be close to round 2's level of detail.

## 5. Notes per animation, and known weak points

- `spin` (4) and `curl` 4: rasterized per turn step from the wheel's geometry in `build.py: wheel()` (22.5 degrees
  per step, 4-fold symmetric so the loop closes), light fixed at the top left in every step. No frame is a turn or a
  mirror of another (checked). The saw teeth are computed, not hand-placed: single pixels of a tooth may look rough
  at 8x; they read as a buzz saw at 1x-2x.
- `curl` 2-3: a squashed ball with the snout and tail tip still out, then only the snout tip. No stair-stepping,
  but frame 2 reads a little like a turtle for its 0.125 s.
- `leap` 1, `leap` 2, `climb_out`: the torso and tail are column-sheared by whole pixels (2:1 and 3:1 or 4:1 slopes,
  pixels stay square, outline repaired), the head and legs are drawn upright on top. Smoother than round 2's
  per-segment steps; the shell seams stay vertical, which a hand-drawn tilt would not.
- `dizzy`: drawn belly-up for this pose (own head with the jaw on top, own torso with the hatch, own legs): not a
  flipped head. The spiral eye alternates two swirl shapes.
- `submerge`: the lurk pose sunk 3 and 7 px, cut by the frame bottom (the body bottom), with bubbles.
- `frozen`: `crawl` 2 in the ice colors.
- At 2x the body is busier than round 1's bold shapes. That is the price of the detail the owner asked for; the
  snout, visor and stack still give the silhouette.
- The GIFs were built from the checked strips; I reviewed the frames as stills (sheets), not the GIFs in motion.

## 6. Passes (each compared with CanonHopper at the same scale)

1. `study/pass1.png`: first crawl pose. Gator read yes; too long for the frame, muddy, stack reads as a spike.
2. `pass2.png`: shorter, lens with a slit. Slit made "two eyes"; forms too small and dark next to CanonHopper.
3. `pass3.png`: bigger parts (turret, 2 shells, boots). Body stood too high for a belly crawl; hinge messy.
4. `pass4.png`: lowered, cleaner hinge, chassis rail. Direction fixed.
5. `pass5_all.png`, `pass5_zoom.png`: all animations. Wheel hub too big and white (a gear), curl 2 a black hole,
   leap/climb disconnected, dizzy unclear.
6. `pass6_zoom.png`: wheel as green shells + saw teeth + lens core, leap/climb re-registered, dizzy legs, half-open head.
7. `pass7_all.png`, `pass7_zoom.png`: curl 2 redone as a squashed ball.
8. Concept sheet with rounds 1-2: the steel collar under the stack read as a pole that cut head from body.
9. `pass9_zoom.png`: stack moved between the shells, collar replaced by a green bellows neck.
10. `pass10_zoom.png`: torso 2 px shorter (46 -> 44 px), check script.
11. `pass11_zoom.png`: dizzy spiral eye redrawn; lens glint in the wheel; shear outline repair.
12. Final sheet review; `check.py`: all hard checks pass, E1-E3 reported.

(`study/passes/p1.py`-`p4.py` are the throwaway scripts of passes 1-4; they are kept for the record only.)
