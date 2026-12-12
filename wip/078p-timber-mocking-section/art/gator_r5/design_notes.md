# Gator, round 5: "Dredge Gator", cleaner and more CanonHopper

Files: `gator_concept_sheet.png` (4x, labeled; all frames, the eye states at 8x, rounds 4 and 5, CanonHopper, Mega Man,
MockingByte at one scale; 1x/2x line-ups), `lineup_1x_2x.png`, `strips/1x` and `strips/2x` (one column, rows = frames),
`gifs/` (4x, one palette per GIF, spec timings; `crawl.gif`, `all_land.gif` = the land act in order, `*_with_*` = with
the overhead sprite), `scripts/` (`parts.py` ASCII parts, `build.py` frames, `sheet.py` deliverables, `check.py`,
`zoom.py` review sheets, `lib.py`, `eye_boxes.json` written by `sheet.py`), `study/` (CanonHopper at 8x, the passes).
Rebuild: `python3 scripts/sheet.py && python3 scripts/check.py`. Kept from round 4: the identity (long snout, steel
bucket jaw, snore stack, saw fins -> saw wheel with a rim), the 3/4 view, four sprawling legs, the 6-frame diagonal walk
with the head-to-tail wave (same table as `../gator_r4/design_notes.md`, section 3), every animation of the spec, the
overhead Zzz/alert/stars, frozen, 48x32 frames, the ground line and the registration.

## 1. What changed, by the notes

| Note | Round 4 | Round 5 |
|---|---|---|
| "The back leg ... looks too much like the front leg flipped" | hind = front mirrored, same size and parts | **Own anatomy.** Hind leg: 14 px tall (front 12), a big pale **thigh armor plate** (10 x 7) with a **brass pivot** at the hip, the **knee points forward**, a **steel piston shin** angles back to the ankle, a **long pale foot** (11 px) with two long claws lies forward under it. Front leg: a small shoulder dome, the **elbow points back** (steel bolt), a slim green forearm, a short hand (9 px) with three toes. Different size, material and silhouette in every pose. |
| "toes seem too flat when lifted" | the planted foot, moved up 1-2 px | Three new lifted drawings per leg: toe-off (claws down, tips on the ground), swing (elbow/knee high, the hand hangs, **claws curl down**), reach in the air (claws out in front). Each claw is 2-3 px: white root (the highlight), grey tip. Planted feet: toes split by seams, white claw tips in front. Also in `leap`, `dizzy`. The shoulder/hip no longer moves when a foot lifts (limbs are top-anchored). |
| "eyes ... more like CanonHopper's; no red ... except angry" | 3 x 2 red lens in a steel turret, always red | Section 2. |
| noise | 13 colors, banded shading, 7 small teeth, gauge, rail, bolts, grey far teeth | Flat shading as CanonHopper: each form has one pale block, one mid green, one shadow. 5 big teeth, 2 shells with one seam, 2 fins, 1 stack, 1 brass pivot. Cut: gauge, belly rail, shell bolts, far teeth, brass shade, deep red. |
| greens / contrast | 4 greens + teal, close in value | **3 greens** with big steps: B8F8B8 (lit top planes and all limb armor), 00A800 (side planes), 006800 (undersides, far side). The pale limbs stand out from the mid-green flank. 58D854 (CanonHopper's green) was tried as the mid tone (`study/pass2.png`, lower row): pale and mid merged, so 00A800 stays. |
| contact shadow | none | A black line on the ground row under the whole animal, 2 px thick under the belly; under the wheel too. Not in the air/mud frames (E7). |
| dizzy head | hand-drawn, unclear | The open-jaws head turned over: the skull lies on its eye turret with the snout tip tipped to the ground, upper teeth up, the steel jaw hangs open above (it flaps between the 2 frames), red mouth, tongue out on the ground, the spiral eye low. |
| far hind leg | hidden behind the near legs | Splays back: its knee, piston and foot show under the tail base (flat dark green, grey claws). The far thigh stays hidden behind the body. |

Far-side parts are now flat dark shapes (one green, one grey), so they read as "behind" and add no detail.

## 2. The eye (after CanonHopper's, `study/canonhopper_8x.png`)

CanonHopper's eye is a tall oval lens: black rim, pale fill, a tall black pupil, a darker shade at the corners; no
red. The gator's eye is that, 6 x 7 px, standing on the skull (3 px above the head line): black rim, white lens, a
2 x 3 black pupil, a pale green shade on the right and the bottom. The far eye is a dark bump behind it.

| State (frames) | Eye | Red? |
|---|---|---|
| `crawl`, `startle` 3, `recover` 2, `lurk`, `climb_out`, `frozen` (ice colors) | open lens, white, tall pupil | no |
| `sleep`, `lurk_sleep` | lid shut: pale green dome, a black lid line | no |
| `startle` 1 | pops: one size bigger (7 x 8), all white, a 1 px pupil | no |
| `startle` 2, `recover` 1 (head-shake) | squeezed shut: ">" | no |
| `dizzy` | white lens with a black spiral, turned 180 degrees in frame 2 | no |
| **`open_jaws` 1, `snap`, `curl` 1, `submerge`, `leap`** | **red lens**, a black brow wedge slanting down to the snout, a slit pupil, a white glint | **yes** |
| **`open_jaws` 2** (the telegraph flash) | **red lens with a white-hot core**, brow wedge | **yes** |
| **`curl` 2-4, `spin`** | the wheel's hub **lens is red** (steel ring, pupil, glint) | **yes** |

Angry states = `open_jaws`, `snap`, `curl`, `spin`, `leap`, and `submerge` (my addition: it is the leap's telegraph, the
only warning the player gets in mud; say so if it should stay white). Red elsewhere is only the mouth lining and tongue
(`sleep` 2, `startle` 1, `recover` 2, `dizzy`, and the open mouths of the angry frames). `check.py` proves both.

## 3. Exceptions to `docs/ways-of-working/art.md` and to the spec (for the owner to decide)

All colors are NES master-palette colors, pixels are single NES pixels, nothing is rotated.

- **E1. More than 3 colors in an 8x8 cell:** 374 of 609 non-empty cells, worst cell 8 (round 4: 450 of 605, worst 11).
  CanonHopper: 8 of 10 cells, worst 7.
- **E2. 9 colors in all** (2 palettes allow 6; round 4: 13; CanonHopper: 9): 000000 B8F8B8 00A800 006800 FCFCFC BCBCBC
  7C7C7C F83800 F8B800.
- **E3. Frozen frame: black + 3 ice colors per cell** (the repo's frozen palette).
- **E4. `crawl` has 6 frames, the spec says 4** (`AnimationDef(6, 1, 0.1f)`).
- **E5. Length 47 px** in the crawl (spec: about 40-44); the frame stays 48x32.
- **E6. Far feet stand on row 29**, near feet on row 31 (the 3/4 view). Every frame is bottom-aligned on row 31.
- **E7. A contact shadow is drawn in the sprite** (black, row 31, plus row 30 under the belly): NES sprites usually
  have none, and it travels with the sprite. It is in the ground frames only; left out of `startle` 1-2 (the hop),
  `lurk`, `lurk_sleep`, `submerge`, `leap`, `climb_out`. If the wheel's wall-bounce hop or the last 0.07 s of the startle
  hop shows it in the air, the fix is a frame flag or dropping it from those frames.

## 4. Known weak points (honest list)

- Reviewed as stills in sequence, not as GIFs in motion.
- The hind lower leg (piston + foot) has 6 rows; it is clear at 4x, small at 1x. The thigh plate carries the read.
- Lifted claws are straight 2-3 px combs; the "curl" is the hanging hand, not a curved claw.
- The far hind leg splays back further than a strict projection would put it, so that it shows.
- Body mid green is darker than CanonHopper's (a choice for contrast, see the table).
- `startle` 2 and `recover` 1 share the ">" eye; tilted bodies and hinged jaws are still whole-pixel column shears.
- The wheel is rasterized, so single pixels are rough at 8x.

## 5. Passes (each beside CanonHopper at the same scale; `study/`)

1. `pass1.png`: new parts, 3 greens, lens eye, shadow. Cleaner; teeth vanish into the jaw, legs merge with the flank.
2. `pass2.png`: pale limbs, teeth over a black gap; mid green 00A800 vs 58D854. 00A800 kept.
3. `pass3.png` (8x): far thigh makes a hump over the tail; lifted claws read as a fork.
4. `pass4.png` (all frames): far thigh hidden; mouth interior noisy, dizzy head unclear.
5. `pass5.png` (8x): far teeth cut; dizzy head planned as the overturned open-jaws head.
6. `pass6.png`: new dizzy head reads; offset claw tips make a checkerboard at 1x.
7. `pass7.png`: straight front claws; wheel, leap, climb, lurk, startle reviewed; pop eye works.
8. `pass8.png` (crawl, 8x): the hind shin and foot are lost in the shadow.
9. `pass9.png`: thicker piston shin, long pale hind foot, pale toes.
10. Concept sheet: shut eye reads as a plain dome.
11. `pass11.png`: lid line; sleep, lurk_sleep, recover, frozen reviewed.
12. `pass12.png`: `leap` 1 on the ground row, wider wheel shadow; check script: all hard checks pass.
