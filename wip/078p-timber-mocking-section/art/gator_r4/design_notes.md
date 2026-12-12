# Gator, round 4: "Dredge Gator" in 3/4 view, on four legs

Files: `gator_concept_sheet.png` (4x, labeled; rounds 3 and 4, CanonHopper, Mega Man, MockingByte at one scale; 1x/2x
line-ups), `lineup_1x_2x.png`, `strips/1x` and `strips/2x` (one column, rows = frames), `gifs/` (4x, one palette per
GIF, spec timings; `all_land.gif` = the land act in order), `scripts/` (`parts.py` ASCII parts, `build.py` frames,
`sheet.py` deliverables, `check.py` checks, `lib.py`), `study/` (CanonHopper at 8x, the pass sheets).
Rebuild: `python3 scripts/sheet.py && python3 scripts/check.py`. The identity of round 3 is kept (long green snout,
steel dredge-bucket jaw, red visor lens states, snore stack, saw fins -> saw wheel, brass gauge, belly hatch); see
`../gator_r3/design_notes.md` for the design story and the first CanonHopper study.

## 1. What changed, by the owner's notes

| Note | Round 3 | Round 4 |
|---|---|---|
| "only 2 legs" | 2 legs | **4 legs in every pose.** Near pair in front in light green; far pair behind the body, 6 px toward the head and 2 px higher (feet on row 29), in dark green / teal / grey, partly hidden by the jaw and the belly. |
| "stubby, like chicken bones" | thin white piston + boot, 7 px | Thick armored limbs, 12 px tall, 4-5 px wide: a shoulder/hip dome on the lower flank, an upper limb that runs **out** to the elbow/knee (front elbows point back, hind knees point forward, both with a steel pivot bolt), an armored lower limb, a steel cuff, three flat steel claws 8-9 px wide. |
| "movement more reptilian" | 4 frames, 2 legs alternate, 1 px bob | 6-frame diagonal walk with a wave running down the body (section 3). |
| "too flat" | pure side view, 2 tones + black | 3/4 view from a little above the near side, 4 greens + deep shadow, 3 steels + dark (section 2). |

## 2. CanonHopper's methods, and where the gator uses them

Studied again at 8x (`study/canonhopper_8x.png`).

| CanonHopper | Gator round 4 |
|---|---|
| Slight 3/4 view: both ears, the dome's rim, the top of the barrel show. | Top planes show: snout top, back shells, tail top (light green B with pale L streaks). Far-side parts peek over the near ones: far nostril bump, far visor turret (grey/teal) behind the near one, far legs, the far rows of teeth inside the open mouth (grey), the far limbs of the dizzy pose rising from the far belly edge. |
| Light from the top left, pale blocks on the upper left of each form, dark on the lower right. | Same light in every frame, incl. each spin step. Green: L B8F8B8 / B 58D854 / G 00A800 / D 006800 / T 004058 (deep shadow). Steel: W / S / N / T. Brass: Y / O. |
| A shadow side and a dark band under the body. | Underside row in D, chassis rail in N/T, and the far legs under the belly in D/T form the dark band. No shadow blob on the ground: the sprite stands on many backgrounds. |
| Overlap shows depth (gun over body, body over legs). | Draw order = depth: far legs, tail, torso, head (jaw and hinge over the neck), near legs over the flank and belly. |
| Black outline, black inner seams. | Black outer outline; inner seams in dark green D on the lit top planes, black on the shadow side (the owner's selective-outline request). |
| Parts 5-8 px, a brass bolt, a red LED. | Shoulder domes 6 px, pivot bolts 2x2, gauge 3x2 brass in a black ring, red lens 3x2 with a white glint. |

Saw wheel: the near face is the round-3 wheel with the 4 greens; its thickness (tread and far face) shows as a 3 px
rim pushed up and to the right, dark (D/T, grey for the teeth), so it reads as a thick disc, not a flat coin.

## 3. The walk cycle (`crawl`, 6 frames x 0.1 s)

Limb poses are hand-drawn whole limbs (`parts.py`: `F_REACH/MID/PUSH/LIFT`, `H_...`). Per limb, 6 phases:
reach (planted) - mid - push - lift off (push pose, 1 px up) - swing (elbow/knee high, foot 2 px up) - reach (1 px up).

| Frame | Pair A: near front + far hind | Pair B: far front + near hind | Head | Shoulders | Tail base / mid / tip |
|---|---|---|---|---|---|
| 1 | reach (planted) | lift off | 0 | -1 | 0 / +1 / +2 |
| 2 | mid | swing | +1 | 0 | -1 / 0 / +2 |
| 3 | push | reach in the air | +1 | 0 | -1 / -1 / 0 |
| 4 | lift off | reach (planted) | 0 | +1 | 0 / -1 / -2 |
| 5 | swing | mid | -1 | 0 | +1 / 0 / -2 |
| 6 | reach in the air | push | -1 | 0 | +1 / +1 / 0 |

(Offsets in px, + = down = toward the viewer in this view.) The head leads the wave, the shoulders follow a quarter
cycle later, the hips/tail base half a cycle, the tail tip trails by 5/6 of a cycle with twice the swing. The body
stays on one origin (x fixed); only whole segments move, at their seams, so no detail is cut. The belly rail is 5 px
above the ground line (3 px above the far feet): a croc "high walk" on sprawled limbs, not a dog's stand.

Other poses on four legs: `sleep`/`curl 1` limbs folded flat (`F_FLAT`, `H_FLAT`), `startle 1` all four straight,
`open_jaws`/`snap`/`recover` planted in mixed reach/mid/push poses, `lurk`/`leap 2` tucked back along the flank
(`TUCK`), `leap 1` trailing (`LIFT`), `climb_out` front pair up on the ledge and hind pair planted, `dizzy` four limbs in the air.

## 4. Exceptions to `docs/ways-of-working/art.md` and to the spec (for the owner to decide)

All colors are NES master-palette colors, pixels are single NES pixels, nothing is rotated.

- **E1. More than 3 colors in an 8x8 cell:** 450 of 605 non-empty cells, worst cell 11 (the head/shoulder meeting
  point). Reason: 4 greens + 3 steels side by side is what gives the 3D read. CanonHopper: 8 of 10 cells, worst 7.
- **E2. 13 colors in all** (2 palettes allow 6): 000000 B8F8B8 58D854 00A800 006800 004058 FCFCFC BCBCBC 7C7C7C
  F83800 A81000 F8B800 AC7C00. Round 3 had 10; new are 58D854 (top planes), 004058 (deep shadow / far side), AC7C00
  (brass shade). CanonHopper has 9. Cheapest cuts if wanted: AC7C00 and A81000 (11 colors).
- **E3. Frozen frame: black + 3 ice colors per cell** (the repo's frozen palette).
- **E4. `crawl` has 6 frames, the spec says 4** (`AnimationDef(6, 1, 0.1f)`): the diagonal walk needs 3 planted + 3
  airborne phases per pair. A 4-frame version is possible (drop "lift off" and "reach in the air"); it steps harder.
- **E5. Length 47 px** in the crawl (x 1..47), the spec says about 40-44; the frame stays 48x32. The 4 legs did not
  need a bigger frame; the tail did need the last columns. No margin is left at the tail side.
- **E6. Far feet stand on row 29, not on the ground line** (row 31 = near feet): that is the 3/4 view. Every frame
  is still bottom-aligned on row 31.

## 5. Known weak points (honest list)

- I reviewed the frames as stills in sequence, not the GIFs in motion.
- In the walk a lifted limb moves as a whole by 1-2 px, shoulder dome included.
- The far hind leg is mostly hidden behind the near legs; the far front leg shows best (under the jaw).
- `dizzy`: the upside-down head is the least clear drawing; the four limbs and the brass hatch carry the read.
- The wheel's rim is computed, so single pixels look rough at 8x; `curl` 2-3 still pass through a turtle-like shape.
- Tilted bodies (`leap`, `climb_out`) and the hinged jaws are whole-pixel column shears: seams and teeth stay vertical.
- At 1x-2x the sprite is busy and very green next to CanonHopper, which has more white and pale areas.
- The gauge sits high on the rear shell so the limbs do not cover it; the knee covers it in two crawl frames.

## 6. Passes (each one viewed next to CanonHopper at the same scale: "as 3D and as at home in Mega Man? 4 real legs? reptilian walk?")

1. `study/pass1.png`: 3/4 body + limbs drawn by code (IK). Top planes work; the legs are an unreadable jumble.
2. `pass2.png`: body raised, bigger computed limbs. Upper limbs read; forearms and feet merge into a white mass.
3. `pass3.png`: thin grey pistons, brass elbows. Chicken bones again; rejected.
4. `pass4.png`: thick green computed limbs. Thick enough, but lumpy, and one green mass with the body.
5. `pass5.png`: **hand-drawn limb poses**, 6-frame walk. Four real legs; stands too high, tail a stub.
6. `pass6_a/b/c.png`: all animations, body lowered. Open mouth a red block, tail thin, dizzy unclear, snap clipped, frozen too white.
7. `pass7_a.png`: thicker tail, mouth, snap, frozen map, dizzy limbs. Dizzy still a jumble, leap 2 limbs detached.
8. Concept sheet + `pass8_zoom.png`: mouth lining floats, wheel rim does not read, dizzy.
9. `pass9_zoom.png`: dizzy redrawn (far limbs from the far belly edge), mouth wedge with far teeth, dark wheel rim.
10. `pass10_crawl.png`: walk in sequence; belly too high for a "low crawl".
11. `pass11_a.png`: body 1 px lower, `leap 2` bottom-aligned, check script: all hard checks pass.
