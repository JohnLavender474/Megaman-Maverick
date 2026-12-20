# Rodent Claws wall climb — numeric spec (16 frames + cling idle)

Machine-readable: `climb_spec.json` (every joint of every frame, segment lengths and angles, grips,
checks, per-frame travel). Generator: `design.py`. Diagnostic previews (flat blocks, NOT final art):
`spec_preview_sheet.png` (8×, joint dots; yellow ticks = locked contacts), `spec_preview_loop.gif` (4×,
in place, scrolling wall, lock ticks), `onion.png`. Rules for drawing each piece: `LIMB_GRAMMAR.md`.

## 1. Frame, placement, orientation

* 48×48 frame, pixel indices (col,row), y down. 1 sprite px = 2 world px at PPM 32. 16 px = 1 unit.
* The engine sizes the sprite to 3 units and anchors it bottom-centre on the 1×1.5-unit body, so the
  **body box is cols 16–31, rows 24–47** (verified: `MEGAMAN_SPRITE_SIZE=3`, `MEGAMAN_BODY_WIDTH/HEIGHT=1/1.5`,
  `setPosition(body.getPositionPoint(BOTTOM_CENTER))` for direction UP, X translation 0 for UP).
* **The spec is drawn FACING LEFT, with the wall on the LEFT.** Wall pixels are cols 0–15; col 16 is the first body column.
  Claws may sink into cols 13–15 (the wallslide claws already go 4 px past the body).
* **Export:** all existing sheet frames face RIGHT, and the engine flips the region when `facing == LEFT`
  (`setFlip(facing == Facing.LEFT, false)`). If the climb code sets facing=LEFT on a left wall (facing the wall),
  store each frame **mirrored** (x' = 47 − x; the wall face is then the right edge, col 31/32). If the code
  keeps facing=RIGHT, store as drawn. Open question for the author/coder, see §9.
* Silhouette: rows 20–47 (helmet top 21, or 20 on surge frames; lowest heel/sole row 47). Rear-most joint
  col 26. Back line = chest outline col 29, helmet back col 30. Nothing goes behind col 30: no rear sticking out.

## 2. Fixed body parts (per frame, plus torso dy)

| part | box / point (dy = 0) | notes |
|---|---|---|
| head | x19–30, y21–33 (12×13 incl. outline) | mirrored `run` frame-2 head (as v8). Face/front edge col 19, 3 px off the wall |
| chest | x22–29, y32–37 (grey, outline incl.) | |
| shorts / pelvis | x22–29, y37 → `pelvis_bottom_row` (41/42) | bottom edge follows the LOWER hip; thighs grow out of it (grammar rule 8) |
| near shoulder (relaxed) | (25,34) | reaching shoulder: (24,33), protracted and hiked 1 px |
| far shoulder (relaxed) | (26,34) | far roots sit 1 px deeper (back) so the far limbs show beside the near ones |
| near hip / far hip | (25,40) / (26,40) | raised leg's hip −1, extended leg's hip +1 (2 px of pelvis tilt) |
| torso dy | `[0,0,0,−1,−1,−1,0,0]` per half cycle | 1 px "pull surge": head + chest + shoulders rise 1 px on frames 04–06 and 12–14 (the run's passing-frame bob, adapted). Hips do not surge, so the torso stretches by 1 px |

## 3. Gait numbers

* **Rise:** exactly **1 px per frame**, 16 px (= 1 unit) per 16-frame cycle, 8 px per half cycle.
  Uniform rise means uniform frame duration, so locks hold exactly at a constant climb speed.
* **Hands** (glove centre, body frame): col 18, rows **28 (high) → 36 (low)**. A gripping hand is world-locked:
  it moves DOWN 1 px per frame in the sprite. Near hand grips 01→09, far hand grips 09→01. Both are on the
  wall on Pose frames 01 and 09 (four contacts).
  The swinging hand travels 36→28 in 8 frames, eased, body-frame steps (up) 0,1,2,1,1,2,1,0. It lifts off
  the wall by 1–2 px (col 19–20) at mid-swing.
* **Feet** (toe pixel, body frame): col 17, rows **40 (high) → 46 (low)**. Each foot grips for **6** frames
  (near: 01→07, far: 09→15) and swings for 10 frames, lifting 1–2 px off the wall.
  Why 6 and not 8: Mega Man's leg reaches only about 7 px hip→ankle (measured). 8 px of foot travel would
  force the knee above the belly, which was the v8 "swivel" look. 6 px keeps the knee at most 2 px above its
  hip (measured max: 2) and matches the approved short-stride wireframe's travel/leg ratio (0.86).
  Both feet are briefly off the wall on frames 08 and 16. The claws of both hands hold then.
* **Foot angle** (toe-up, heel down; the boot pivots on the locked toe pixel): 27° at a fresh high
  grip → 0° (flat) at release. While swinging it goes back from 0° to 27°.
* **Knee cap:** knee row ≥ hip row − 2 in every frame (belly height). **Elbows** stay on/below the
  shoulder–glove line (they hang down and back). **Knees** bend toward the wall.
* **Bone lengths:** solved per frame by integer search. Worst errors vs canonical: upper arm +0.47, forearm
  −1.0 (far, frame 13), thigh −0.5, shin +0.62, foot +0.12. All within the ±1 px tolerance.
* **Travel per frame (body frame):** every joint moves 0–2 px per frame (glove and toe at most 2 px vertically).
  Seen against the wall: a gripping hand/foot moves 0 px, a swinging hand ≤ 3.2 px, a swinging foot ≤ 2 px,
  and shoulders and hips 1–2 px. Compare the run: knees and ankles 4 px and claws up to 14 px per 0.125 s frame.
* **Locks:** verified over two cycles, 9 grip episodes, 0 broken (`checks.locks`). Grip table (body rows; the
  world row is constant because the body rises 1 px per frame):

| contact | frames | col | body rows |
|---|---|---|---|
| near hand | 01→09 | 18 | 28,29,30,31,32,33,34,35,36 |
| far hand | 09→16→01 | 18 | 28 … 36 |
| near foot | 01→07 | 17 | 40,41,42,43,44,45,46 |
| far foot | 09→15 | 17 | 40 … 46 |

## 4. Timing

* frame duration = 1 px / speed = 1 / (16 × v) s, with v in units/s.
* **Recommended v = 1.5625 units/s → 0.04 s per frame, 0.64 s per cycle** (an exact GIF duration).
  Alternatives: 1.25 u/s → 0.05 s; 2.0 u/s → 0.03125 s.
* Keep the duration uniform. If the code's speed changes, change the duration with it, or the hands will
  skate. Stopping mid-cycle = hold the current frame (every contact stays locked).
* **Climb down** = the same 16 frames in reverse order (16→01) with the same durations, body descending
  1 px per frame. Reversing time keeps every lock exact. The head stays up, and the limbs then "reach down"
  in the same near-then-far rhythm.

## 5. Cling idle

* Idle A = frame 01 (Pose A), idle B = frame 09 (Pose B). Hold whichever Pose the climb stopped nearest
  to, or simply hold the current frame if the code can't snap.
* Blink: copy the `stand` timing (`AnimationDef(2,1,[1.5,0.15])`): 1.5 s open, 0.15 s closed. Closed eye
  = the stand2 eye edit (17 px: the white eye turns into skin plus a black lid line), applied to the mirrored head.
  Deliver `climb_cling_A`, `climb_cling_A_blink`, `climb_cling_B`, `climb_cling_B_blink` (4 frames; A and B
  differ only below the neck).

## 6. Per-frame spec

Angles are those of the solved joints (0 = away from the wall, 180 = toward the wall, + = up). **G** = this
contact is world-locked on this frame. `lift n` = the swinging glove is n px off the wall. `f n°` = foot
toe-up angle. Template choice: use the LIMB_GRAMMAR template whose slope is nearest the listed angle
(snapped values are in climb_spec.json `segments.*.snapped`; the mean deviation is 1.8°, max 7°).

| # | torso dy | NEAR shoulder→elbow→glove (grip) | UA/FA ang | NEAR hip→knee→ankle→toe (grip) | thigh/shin/foot ang | FAR shoulder→elbow→glove | FAR hip→knee→ankle→toe | face |
|---|---|---|---|---|---|---|---|---|
| 01 | 0 | (24, 33)→(20, 32)→(18, 28) **G** | 166/117 | (25, 39)→(22, 38)→(21, 41)→(17, 40) f27° **G** | 162/-108/166 | (26, 34)→(22, 35)→(18, 36) **G** | (26, 41)→(23, 41)→(22, 44)→(18, 45) f3° | yes |
| 02 | 0 | (24, 33)→(20, 32)→(18, 29) **G** | 166/124 | (25, 39)→(22, 38)→(21, 42)→(17, 41) f22° **G** | 162/-104/166 | (26, 34)→(23, 36)→(19, 36) lift1 | (26, 41)→(23, 41)→(23, 44)→(19, 45) f6° | yes |
| 03 | 0 | (24, 33)→(20, 33)→(18, 30) **G** | 180/124 | (25, 40)→(22, 38)→(21, 42)→(17, 42) f18° **G** | 146/-104/180 | (26, 34)→(23, 36)→(19, 35) lift1 | (26, 40)→(23, 41)→(23, 44)→(19, 44) f9° | yes |
| 04 | -1 | (24, 32)→(20, 34)→(18, 31) **G** | -153/124 | (25, 40)→(22, 39)→(21, 43)→(17, 43) f13° **G** | 162/-104/180 | (26, 33)→(23, 36)→(20, 33) lift2 | (26, 40)→(23, 40)→(23, 43)→(19, 43) f13° | yes |
| 05 | -1 | (24, 32)→(21, 35)→(18, 32) **G** | -135/135 | (25, 40)→(22, 40)→(21, 44)→(17, 44) f9° **G** | 180/-104/180 | (25, 32)→(23, 35)→(20, 32) lift2 | (26, 40)→(23, 39)→(23, 42)→(19, 42) f17° | yes |
| 06 | -1 | (25, 33)→(21, 35)→(18, 33) **G** | -153/146 | (25, 41)→(22, 40)→(21, 44)→(17, 45) f4° **G** | 162/-104/-166 | (25, 32)→(22, 35)→(20, 31) lift2 | (26, 39)→(23, 38)→(23, 41)→(19, 41) f21° |  |
| 07 | 0 | (25, 34)→(21, 35)→(18, 34) **G** | -166/162 | (25, 41)→(22, 41)→(21, 45)→(17, 46) f0° **G** | 180/-104/-166 | (25, 33)→(21, 33)→(19, 29) lift1 | (26, 39)→(23, 38)→(22, 42)→(18, 41) f24° |  |
| 08 | 0 | (25, 34)→(22, 36)→(18, 35) **G** | -146/166 | (25, 41)→(22, 41)→(22, 45)→(18, 46) f1° | 180/-90/-166 | (25, 33)→(21, 32)→(19, 28) lift1 | (26, 39)→(23, 38)→(22, 41)→(18, 40) f26° |  |
| 09 | 0 | (25, 34)→(22, 36)→(18, 36) **G** | -146/180 | (25, 41)→(22, 41)→(22, 44)→(18, 45) f3° | 180/-90/-166 | (25, 33)→(21, 31)→(18, 28) **G** | (26, 39)→(23, 38)→(21, 41)→(17, 40) f27° **G** |  |
| 10 | 0 | (25, 34)→(23, 37)→(19, 36) lift1 | -124/166 | (25, 41)→(22, 41)→(23, 44)→(19, 45) f6° | 180/-72/-166 | (25, 33)→(21, 31)→(18, 29) **G** | (26, 39)→(23, 39)→(21, 42)→(17, 41) f22° **G** |  |
| 11 | 0 | (25, 34)→(23, 37)→(19, 35) lift1 | -124/153 | (25, 40)→(22, 41)→(23, 44)→(19, 44) f9° | -162/-72/180 | (25, 33)→(21, 32)→(18, 30) **G** | (26, 40)→(23, 39)→(21, 42)→(17, 42) f18° **G** |  |
| 12 | -1 | (25, 33)→(23, 36)→(20, 33) lift2 | -124/135 | (25, 40)→(22, 40)→(23, 43)→(19, 43) f13° | 180/-72/180 | (25, 32)→(21, 32)→(18, 31) **G** | (26, 40)→(23, 40)→(21, 43)→(17, 43) f13° **G** |  |
| 13 | -1 | (24, 32)→(22, 36)→(20, 32) lift2 | -117/117 | (25, 40)→(22, 39)→(23, 42)→(19, 42) f17° | 162/-72/180 | (25, 32)→(21, 32)→(18, 32) **G** | (26, 40)→(23, 41)→(21, 44)→(17, 44) f9° **G** | yes |
| 14 | -1 | (24, 32)→(21, 35)→(20, 31) lift2 | -135/104 | (25, 39)→(22, 38)→(23, 41)→(19, 41) f21° | 162/-72/180 | (26, 33)→(22, 33)→(18, 33) **G** | (26, 41)→(23, 41)→(21, 44)→(17, 45) f4° **G** | yes |
| 15 | 0 | (24, 33)→(20, 33)→(19, 29) lift1 | 180/104 | (25, 39)→(22, 38)→(22, 42)→(18, 41) f24° | 162/-90/166 | (26, 34)→(22, 34)→(18, 34) **G** | (26, 41)→(23, 42)→(21, 45)→(17, 46) f0° **G** | yes |
| 16 | 0 | (24, 33)→(20, 32)→(19, 28) lift1 | 166/104 | (25, 39)→(22, 38)→(22, 41)→(18, 40) f26° | 162/-90/166 | (26, 34)→(22, 35)→(18, 35) **G** | (26, 41)→(23, 42)→(22, 45)→(18, 46) f1° | yes |

Per-frame notes:

- **01**: near arm drawn OVER the face/jaw (continuous shoulder-elbow-glove); near hand PLANTS; near foot PLANTS; far hand RELEASES (last locked frame)
- **02**: near arm drawn OVER the face/jaw (continuous shoulder-elbow-glove)
- **03**: near arm drawn OVER the face/jaw (continuous shoulder-elbow-glove)
- **04**: near arm drawn OVER the face/jaw (continuous shoulder-elbow-glove); knees pass: far knee hidden behind near thigh/knee (only darker sliver may show)
- **05**: near arm drawn OVER the face/jaw (continuous shoulder-elbow-glove); far glove behind the head: hidden except what shows past the face edge; knees pass: far knee hidden behind near thigh/knee (only darker sliver may show); gloves pass: near glove complete on top, far glove shows only its wall claws
- **06**: far glove behind the head: hidden except what shows past the face edge; knees pass: far knee hidden behind near thigh/knee (only darker sliver may show)
- **07**: near foot RELEASES (last locked frame)
- **08**: -
- **09**: near hand RELEASES (last locked frame); far hand PLANTS; far foot PLANTS
- **10**: knees pass: far knee hidden behind near thigh/knee (only darker sliver may show)
- **11**: knees pass: far knee hidden behind near thigh/knee (only darker sliver may show)
- **12**: knees pass: far knee hidden behind near thigh/knee (only darker sliver may show)
- **13**: near arm drawn OVER the face/jaw (continuous shoulder-elbow-glove); knees pass: far knee hidden behind near thigh/knee (only darker sliver may show); gloves pass: near glove complete on top, far glove shows only its wall claws
- **14**: near arm drawn OVER the face/jaw (continuous shoulder-elbow-glove)
- **15**: near arm drawn OVER the face/jaw (continuous shoulder-elbow-glove); far foot RELEASES (last locked frame)
- **16**: near arm drawn OVER the face/jaw (continuous shoulder-elbow-glove)

Layer order on every frame (back → front): far leg, far arm, chest + shorts, head, near leg, near arm.

## 7. Readability rules for the artist

1. **Near arm over the face** on frames 01–05 and 13–16: draw it on top of the face, one continuous
   outlined shape from shoulder to glove. The glove must never look detached.
2. **Far limbs** in `G/n/w`. When the far glove is behind the head (frames 05–06), show only what
   sticks out past the face edge (col ≤ 18) plus its claws in the wall. Do not draw it on top.
3. **Crossings.** Knees pass within 1–2 px on frames 04–06 and 10–13. The near thigh/knee covers the far
   one completely; at most a darker sliver of the far boot shows below. Gloves pass on 05 and 13: near glove
   on top, far glove reduced to its wall claws. Never merge two limbs into one outline.
4. **No swivel:** each leg change comes with its hip moving (pelvis tilt ±1) and the shorts' bottom edge
   following. Thighs always emerge from the shorts. The knee never rises above hip − 2.
5. **Back stays vertical:** the chest and shorts' back outline stays on col 29 every frame. Do not push the
   body off the wall to make room. Overlap is handled by layering.
6. Keep the 1 px surge on 04–06 and 12–14 small. It is the only torso motion besides the shoulder and hip responses.

## 8. Suggested iteration plan for the pixel artist

1. **Blocks**: reproduce `spec_preview_sheet.png` exactly at 1× (joints at the listed pixels) and verify the
   locks in a scrolling test.
2. **Generic pixels**: replace each block with the grammar's segment templates (one outline ring per limb,
   rounded outer corners, grey→brown colour changes), with no claws yet. Check every frame at 1× and 3×.
3. **Mega Man pass**: paste the mirrored run2 head, add knuckles, claws, the shade px, the boot flare and the
   shorts' edge. Apply the far palette.
4. **Polish**: animate the 1× strip and the GIF against a wall. Fix only pixels that pop; do not move joints
   by more than ±1 px from the table.

## 9. Open questions / risks

* **Facing and flip**: does the climb set facing=LEFT on a left wall? If yes, every frame must be stored
  mirrored (§1).
* **Y offset**: `getSpriteYTranslation()` shifts the sprite down 0.25 unit (4 sprite px) whenever Mega Man is
  not over ground and not WALL_SLIDING. A new climb behaviour must be exempted (like WALL_SLIDING), or the
  whole figure lands 4 px lower than this spec and the toes drop below the body box.
* **Palette**: the 3 far colours need new palette entries in `Megaman_v3_RAT.png` (§1 of LIMB_GRAMMAR).
* **Stride**: hands travel 8 px and feet 6 px per half cycle, so the climb gains 16 px per cycle. A longer
  stride is not possible at Mega Man's leg length without the knee rising above the belly. A shorter one
  (6 px for hands too) would need a 12-frame cycle to stay lock-exact at uniform timing.
* **Hands near the face**: the head is 12 px wide and the face is only 3 px off the wall, so on most frames
  one glove overlaps the face edge. This is inherent to Mega Man's proportions. The layering rules above are
  the fix; pushing the body away from the wall would bring back the "rear out" look.
* Source joints are hand-read (±1 px). The far elbow jumps 2 px on 06→07 and the near elbow on 14→15
  (fast swing); the artist may smooth them by 1 px without breaking a lock.
