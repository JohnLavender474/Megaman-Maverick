# Notes of draft rounds 1 to 4

The art of these rounds is removed from the branch (owner, 2026-11-29). The frame tables, timings and code hooks of the strips that round 5 did not change are here.

---

## From `drafts/enraged/notes.md`

## Reactor Monkey: enraged-phase drafts (round 1)

Made by Claude Fable 5.2, an AI model by Anthropic, directed by the developer. Built from the current `stand`/`throw`
frames (same pixels for body, legs, tail; new arms, face, mouth). All cells 160 x 160, vertical strips, facing LEFT, feet on
the bottom row. Rebuild: `python3 work/build.py && python3 work/sheet.py`.

| Strip | Cells | s/cell | Loop | Frames |
|---|---|---|---|---|
| `chest_beat` | 8 | 0: 0.1, 1: 0.1, 2: 0.3, 3-6: 0.07, 7: 0.12 | one-shot; loop 3-6 (about 4 times) | 0 `stand` 1 with red visor eyes; 1 rises to a crouch, head now red; 2 upright, both fists high, roar; 3 left fist hits chest (white impact marks); 4 both fists out; 5 right fist hits; 6 = 4; 7 crouch again, then `mad_stand` |
| `mad_stand` | 2 | 0.08 | loop | red head, slanted red eyes, bared grille teeth, body 2 px lower; cell 1 = upper body 1 px left (tremble) |
| `mad_throw` | 3 | 0.1 | one-shot | `throw` with the mad face (in cell 1 only the small head top shows, as in `throw`) |
| `steam` | 5, 32 x 32 | 0.09 | one-shot | puff grows, rises, breaks up, fades to grey bits |
| `steam_jet` | 3, 16 x 16 | 0.06 | one-shot | short jet, long jet, puff |
| `mad_stand_damaged`, `mad_throw_damaged` | 2, 3 | as above | | brief's map plus F83800 and A81000 -> FCFCFC |
| `ball_mad/0..3.png` (optional) | as `ReactorMonkeyBall` | same | same | red orb (005800 -> A81000, 787878 -> F83800); flash trefoil F8B800, FCA044, FCFCFC |

### What the code must do

- Enrage: play `chest_beat` once (cells 0-2, loop 3-6, then 7), shake the screen on cells 3 and 5, then use `mad_stand` /
  `mad_throw` in place of `stand` / `throw`.
- Steam: the art draws the LEFT ear's steam; flip it horizontally for the right ear.
  - `steam`: origin = cell px (16, 31) (bottom center), about 8 px outward and 8 px up from the ear point (see the demo GIF).
  - `steam_jet`: origin = cell px (15, 15) (bottom right corner) on the ear point; it shoots up-left.
- Ear points (art px from the cell's top-left, art facing left; left ear, right ear):
  - `mad_stand` 0: (45, 89), (66, 89). Cell 1: (44, 89), (65, 89).
  - `mad_throw` 0: (65, 81), (86, 81). Cell 1: (88, 63), (101, 63). Cell 2: (42, 98), (63, 98).
- `demo_mad_stand_with_steam.gif` shows one possible timing (jet, then puff, every 0.8 s).

### Check (`python3 check.py`)

- Palette: every color of every file is in the NES list (non-NES = none). The current ball flash frames use F86A00 and
  F80000, which are not NES colors; `ball_mad` replaces them.
- Colors: body = 000000, 503000, 940084, D800CC (as today); effects = A81000, F83800, FCFCFC.
- Per-8x8 rule (3 colors plus transparent): NOT met, and the current art does not meet it either: `stand` has 75 of
  220 blocks over 3 colors (max 5), `throw` 159 of 435. New: `mad_stand` 78 of 214 (max 6), `mad_throw` 162 of 435,
  `chest_beat` 325 of 814. `steam` and `steam_jet` meet it (3 colors). A strict fix means a redraw of the body.

### Deviations and open points for the owner

- The whole head is red (not only the visor slit), because it reads at a glance. A visor-only version is a small change.
- The transitions `stand` -> crouch -> upright pop between poses (as `stand` -> `throw` does today); there is no in-between.
- "Head thrown back" is drawn as a head that lifts 3 px with a wide open mouth, not as a tilted head.
- `mad_stand` has 2 cells; the stance is 2 px lower than `stand`.

---

## From `drafts/intro-death/notes.md`

## Reactor Monkey: intro and death drafts (round 1)

Made by Claude Fable 5.2, an AI model by Anthropic, directed by the developer. Inspired by the current
`stand`/`throw` frames (original artist: not known to me, ask the owner). Rebuild: `python3 work/build.py`.
All strips: 160 x 160 cells, vertical, facing left, feet on the bottom row, no `_damaged` copies.

| Strip | Cells | Seconds per cell | Play | What each cell shows |
|---|---|---|---|---|
| `intro_drop` | 1 | held while he falls | hold | Arms up in a V, legs spread, tail streaming up, mouth open. |
| `intro_land` | 3 | 0.06, 0.08, 0.12 | one-shot | 1 deep impact crouch, tail whipped up. 2 rebound. 3 the `stand` pose, 3 px lower. |
| `intro_roar` | 6 (brief: 5) | 0.12, 0.08, 0.3, 0.3, 0.12, 0.12 | one-shot | 1 rises. 2 full height, mouth open, visor flashes white. 3 and 4 roar (arms and tail shake, mouth 1 px wider in 3). 5 comes down. 6 `stand` pose 2 px taller, then `stand` frame 1. |
| `dying` | 4 | 0.08 each | loop | Leans back and near fist jerks up; sags; lurches forward and far fist lifts; sags. Visor: cracked, lime flicker, dim, lime. Sparks and green seam glow change each cell. |
| `collapse` | 6 | 0.1 x4, 0.12 x2 | one-shot | 1 sags forward. 2 elbows buckle. 3 chest low, rump up, visor dim. 4 chest and head hit the floor, visor dark. 5 rump drops. 6 small settle, tail falls. |
| `dead` | 1 | held | hold | Heap, face down, one arm stretched ahead, tail flat, visor dark. |

GIFs: `intro.gif` (drop, land, roar, then `stand`), `death.gif` (dying x4, collapse, dead), plus one per strip.

### What the code must do

- Intro: show `intro_drop` while he moves down from above the room; on landing play `intro_land` with the screen
  shake and dust at the feet; then `intro_roar` (roar sound at cell 2; an extra shake on cells 3 and 4 is optional);
  then `stand`. In `intro_drop` the feet end 1 px above the bottom row (he is in the air).
- Death: loop `dying` under the explosions, then `collapse` once, then hold `dead` while the alpha fades. If the
  fade must stay as short as today, play only `dying` and skip `collapse`/`dead` (owner decides).
- `dead` and the last collapse cells are wider than `stand` (x 5 to 151 of the cell) but stay inside 160 px.

### Deviations and limits

- `intro_roar` has 6 cells, not 5 (two roar cells so the hold can shake).
- The current art has no reactor on the body, so the flash is on the visor only.
- `intro_land` 3, `intro_roar` 6, all `dying` cells and `collapse` 1 are edits of the real `stand` pixels (rows
  removed or repeated, whole-pixel leans, parts moved). The other cells are new drawings from spheres and
  capsules in the same colours; they are plainer than the old art (less brown rim detail). No rotated pixels.
- Effects palette: `FCFCFC`, `B8F818`, `00A800`.

### check.py result

Size, NES palette, 2 palettes (body `000000 503000 940084 D800CC`, effects), no semi-transparent px: all ok.
Strict rule "3 colours per 8x8" fails as in the current art, because the body palette of the brief has outline
plus 3 colours: new strips 25 to 39 % of areas over 3 colours; current `stand` 35 %, `throw` 31 to 41 %.

```
collapse.png     cells=6 NES=ok two-palettes=ok semi-alpha=0 8x8 over (body 3 + outline, fx 3)=0 | strict >3 colours in 8x8: 151/488 | bottom row used=True
dead.png         cells=1 NES=ok two-palettes=ok semi-alpha=0 8x8 over (body 3 + outline, fx 3)=0 | strict >3 colours in 8x8: 16/62 | bottom row used=True
dying.png        cells=4 NES=ok two-palettes=ok semi-alpha=0 8x8 over (body 3 + outline, fx 3)=0 | strict >3 colours in 8x8: 175/446 | bottom row used=True
intro_drop.png   cells=1 NES=ok two-palettes=ok semi-alpha=0 8x8 over (body 3 + outline, fx 3)=0 | strict >3 colours in 8x8: 34/131 | bottom row used=False
intro_land.png   cells=3 NES=ok two-palettes=ok semi-alpha=0 8x8 over (body 3 + outline, fx 3)=0 | strict >3 colours in 8x8: 91/295 | bottom row used=True
intro_roar.png   cells=6 NES=ok two-palettes=ok semi-alpha=0 8x8 over (body 3 + outline, fx 3)=0 | strict >3 colours in 8x8: 196/679 | bottom row used=True
RESULT: ok
```

---

## From `drafts/round-2/notes.md`

## Reactor Monkey drafts, round 2

Made by Claude Fable 5.2, an AI model by Anthropic, directed by the developer. Built on the current `stand` and `throw`
frames (original artist: not known to me, ask the owner). Rebuild: `python3 work/finalize.py`. Audit of round 1: `audit.md`.

**Fix for the owner's feedback:** every frame is now cut from the original pixels: head (dome, visor, tusks, jaw), the 2
ringed shoulder pads, torso plate or ribbed back, belt and loincloth, arms, legs, tail. Parts only move, lose or repeat
rows, or lean by whole pixels. Hand-drawn: the mouths, the eyes, the forearm of a chest hit, the effects. In upright
poses both pads sit at head height on the torso, as in `throw` 1, and the arms hang from under them.

All cells 160 x 160, vertical strips, facing left, feet on the bottom row.

| Strip | Cells | Seconds per cell | Play | Cells show |
|---|---|---|---|---|
| `intro_drop` | 1 | held | hold | `throw` 1 body, arms up in a V, legs spread, mouth open |
| `intro_land` | 3 | 0.06, 0.08, 0.12 | one-shot | deep crouch with tail up; rebound; `stand` 3 px low |
| `intro_roar` | 6 | 0.12, 0.08, 0.3, 0.3, 0.12, 0.12 | one-shot | rises; upright, mouth open, visor flash; 2 roar cells (head up, arms and tail shake); down; `stand` 2 px tall |
| `dying` | 4 | 0.08 | loop | lean back, near fist up; sag; lurch, far fist up; sag. Visor cracked, lime, dim, lime; sparks, green seams |
| `collapse` | 6 | 0.1, 0.1, 0.1, 0.08, 0.1, 0.14 | one-shot | sag; elbows buckle; chest drops, far arm slides out; chest and head hit the floor; small bounce; settle, tail flat |
| `dead` | 1 | held | hold | = `collapse` 6 |
| `chest_beat` | 8 | 0.1, 0.1, 0.3, 4 x 0.07, 0.12 | one-shot, loop cells 4 to 7 about 4 times | `stand` with red eyes; rises, red head; arms high, roar; left fist on chest; arms high; right fist on chest; arms high; down |
| `mad_stand` | 2 | 0.08 | loop | `stand` 2 px low, red head, slanted eyes, bared teeth; cell 2 trembles 1 px |
| `mad_throw` | 3 | 0.1 | one-shot | `throw` with the red head |
| `ball_hit`, `mad_ball_hit` | 5 | 0.06, 0.14 x 4 | one-shot (cells 3 and 4 can loop while dazed) | hit: squashed, visor flash; knocked back upright, head back, arms flung up, X eyes; dazed lean back; lean forward, eyes dim; sag, then `stand` |
| `*_damaged` | | | | of `mad_stand`, `mad_throw`, `ball_hit`, `mad_ball_hit`: brief's map, plus red and dark red to white |

Unchanged from round 1 (copied): `steam`, `steam_jet`, `ball_mad/`. GIFs: one per strip, plus `intro.gif` and `death.gif`.

### What the code must do

- Intro: hold `intro_drop` while he falls, `intro_land` on landing (shake, dust), `intro_roar` (sound at cell 2), then `stand`.
- Death: loop `dying` under the explosions, `collapse` once, hold `dead` during the fade.
- Enrage: `chest_beat` once (shake on cells 4 and 6), then `mad_stand` and `mad_throw` replace `stand` and `throw`.
- Ball knocked back: remove the ball on contact, play `ball_hit` (or `mad_ball_hit` when enraged), then the stand strip.
  Cell 1 is on all fours; if the hit lands during `throw`, start at cell 2.
- Steam ear points (art px, left ear, right ear): `mad_stand` 1: (45, 89), (66, 89); cell 2: 1 px left.
  `mad_throw`: as in round 1 (the poses did not move).
- `collapse` 3 to 6 and `dead` use x 5 to 141 of the cell: wider to the front than `stand`.

### Deviations and open points

- `intro_drop` has its feet on the bottom row (round 1: 1 px above).
- `collapse` has no "rump up" cell: the hips of the original cannot rise that far without a redraw.
- The chest-hit forearm is the only new limb drawing (2 cells). The flat arm of `collapse` and the flat tail of `dead`
  are the original parts turned 90 degrees.
- Stars of `ball_hit` are white and lime; of `mad_ball_hit` white and red.
- No `_damaged` copy of `chest_beat`: say if he can take damage during it.

### check.py result

Cell size, NES palette, allowed colours (body `000000 503000 940084 D800CC`; effects `FCFCFC F83800 A81000 B8F818 00A800`;
the ball inside `mad_throw`), no semi-transparent px, feet on the bottom row: all ok (`work/check-result.txt`).
Strict "3 colours per 8x8": not met, as in the current art (`stand` 75 of 220 areas, `throw` 159 of 435); new strips 33 to 44 %.

---

## From `drafts/round-3/notes.md`

## Reactor Monkey drafts, round 3

Made by Claude Fable 5.2, an AI model by Anthropic, directed by the developer. Built on the current `stand` and `throw`
frames (original artist: not known to me, ask the owner). Rebuild: `python3 work/finalize.py`. Round 2 audit: `../round-2/audit.md`.
Compare: `before-after.png` (round 2 above round 3, changed cells only), `contact-sheet.png`.

### What changed since round 2

1. **Raised arms** (`intro_drop`; `chest_beat` 3 to 7 and its `_damaged`; `ball_hit` 2, `mad_ball_hit` 2 and their `_damaged`):
   one arm design. The forearm and elbow are the original pixels of `throw` 1; the fist is the knuckle block of `stand`
   on the wrist, brown knuckles up. The hook and the loose brown block were leftovers of the hands that the ball hid; they are gone.
   Both pads stay on the torso and each elbow sits on its pad.
2. **Chest hit** (`chest_beat` 4 and 6): the round 2 capsule forearm is gone. The `stand` forearm lies level across the
   chest, its elbow end under the pad, with the same fist.
3. **`collapse` has 7 cells** (was 6): new cell 3, rump up. The hind shins repeat rows (15 px taller), the front is down
   on the far forearm, the head is low. Cell 2 now buckles at the knees. In cells 3 and 4 the back plate is a new drawing.
4. **Floor arm** (`collapse` 3 to 7, `dead`): level forearm with a flat underside on the floor, fist resting on its knuckles.
5. **Tail** (`collapse` 6, 7 and `dead`): drawn by pixel, 3 px of magenta in a 1 px outline as in the original: an arc
   that falls (cell 6), then a low wave on the floor with the curl at the tip (cell 7, `dead`).
6. **`chest_beat_damaged`** added.

Checked and left as in round 2: `intro_land`, `intro_roar`, `dying`, `mad_stand`, `mad_throw`, the arms-down cells of
`ball_hit` and `mad_ball_hit` (their arms are whole `stand` arms). Copied: `steam`, `steam_jet`, `ball_mad/`.

### Frame table (cells 160 x 160, vertical strips, facing left, feet on the bottom row)

| Strip | Cells | Seconds per cell | Play | Cells show |
|---|---|---|---|---|
| `intro_drop` | 1 | held | hold | upright, both fists up, legs spread, mouth open |
| `intro_land` | 3 | 0.06, 0.08, 0.12 | one-shot | deep crouch; rebound; `stand` 3 px low |
| `intro_roar` | 6 | 0.12, 0.08, 0.3, 0.3, 0.12, 0.12 | one-shot | rises; mouth open, visor flash; 2 roar cells; down; `stand` 2 px tall |
| `dying` | 4 | 0.08 | loop | lean back; sag; lurch; sag. Cracked visor, sparks, green seams |
| `collapse` | 7 | 0.1, 0.1, 0.12, 0.08, 0.08, 0.1, 0.14 | one-shot | sag; knees buckle; rump up, head low; topples forward; hits the floor; small bounce, tail falls; settle, tail flat |
| `dead` | 1 | held | hold | = `collapse` 7 |
| `chest_beat` | 8 | 0.1, 0.1, 0.3, 4 x 0.07, 0.12 | one-shot, loop cells 4 to 7 about 4 times | `stand`, red eyes; rises, red head; fists high, roar; left fist on chest; fists high; right fist on chest; fists high; down |
| `mad_stand` | 2 | 0.08 | loop | red head, bared teeth; cell 2 trembles 1 px |
| `mad_throw` | 3 | 0.1 | one-shot | `throw` with the red head |
| `ball_hit`, `mad_ball_hit` | 5 | 0.06, 0.14 x 4 | one-shot (cells 3, 4 can loop while dazed) | squashed, visor flash; knocked back, fists flung up, X eyes; dazed lean back; lean forward; sag |
| `*_damaged` | | | | of `chest_beat`, `mad_stand`, `mad_throw`, `ball_hit`, `mad_ball_hit`: brief's map, plus red and dark red to white |

GIFs: one per strip, plus `intro.gif` and `death.gif` (whole sequences).

### What the code must do

- Intro: hold `intro_drop` in the fall, `intro_land` on landing (shake, dust), `intro_roar` (sound at cell 2), then `stand`.
- Death: loop `dying` under the explosions, `collapse` once (thud at cell 5), hold `dead` during the fade.
- Enrage: `chest_beat` once (shake on cells 4 and 6), then `mad_stand` and `mad_throw` replace `stand` and `throw`.
- Ball knocked back: remove the ball on contact, play `ball_hit` (or `mad_ball_hit`), then the stand strip. If the hit lands in `throw`, start at cell 2.
- Steam ear points (art px): `mad_stand` 1: (45, 89) and (66, 89); cell 2: 1 px left. `mad_throw`: as in round 1.
- `collapse` 3 to 7 and `dead` are wider than `stand`: x 8 to 158 of the cell (the flat tail reaches 158).

### Open points

- The rump of `collapse` 3 and 4 is a plain striped plate, the roughest new drawing.
- The raised fist is the `stand` knuckle block as it is (no fingers drawn).
- `intro_drop` and `ball_hit` 2 lean their forearms by whole pixels (1 px per 5 or 6 rows); `chest_beat` arms are straight.

### check.py result

Cell size, NES palette, allowed colours, no semi-transparent px, feet on the bottom row: all ok for all 16 strips
(`work/check-result.txt`). Strict "3 colours per 8x8" is not met, as in the current art and in round 2 (new strips 34 to 43 %).

---

## From `drafts/round-4/notes.md`

## Reactor Monkey drafts, round 4: the green mohawk

Made by Claude Fable 5.2, an AI model by Anthropic, directed by the developer. Built on round 3 and on the current
`stand` and `throw` frames (original artist: not known to me, ask the owner).
Rebuild: `python3 work/detect.py && python3 work/mohawk.py && python3 work/finalize.py`.
Compare: `before-after.png` (round 3 above round 4), `contact-sheet.png`.

### What changed since round 3

Only the mohawk. Every other pixel of the monkey is the round 3 pixel (head, visor, grille, red face, pads, torso, belt,
loincloth). Frame names, counts and timings are the same; see `../round-3/notes.md` for the frame table and the code hooks.

- **Added to every strip with the head:** `intro_drop`, `intro_land`, `intro_roar`, `dying`, `collapse`, `dead`,
  `chest_beat`, `mad_stand`, `mad_throw`, `ball_hit`, `mad_ball_hit`, and the 5 `_damaged` copies.
- **Extra drafts, not in the order:** `stand`, `throw`, `stand_damaged` (1 cell, as today), `throw_damaged`: the current
  game frames with the same mohawk. Without them he has a mohawk only in the new animations.
- Copied as they are: `steam`, `steam_jet`, `ball_mad/`. `demo_mad_stand_with_steam.gif` is not copied (it would show no mohawk).

### Spike layout

- 3 chunky spikes on the crest of the dome, in a row from the brow (left) to the back (right): a short front spike, a tall
  middle spike, a medium back spike. The tips sweep back 1 to 2 px. The base is 13 px wide, on the top of the 19 px dome.
- Each spike column goes down to the dome outline, so the base follows the curve of the dome. Nothing is drawn below the
  dome top: the visor, eye slit and grille are untouched.
- Size: 12 px tall in the calm poses, 15 px in the mad poses (the front spike splays forward, the back spike back).
- Colors: `B8F818` lit, `00A800` shade on the right side of each spike (light from the upper left), `000000` outline.
  `006800` is the shade of a dim (flickering) spike in `dying`, `collapse` and `dead`. The ball's `005800` is not used.
- Edges step at most 1 px per row, except the bent tips of the drooped spikes.

### Per-pose behavior

| Strip | Mohawk |
|---|---|
| `stand`, `throw` 3 | calm, 12 px; `throw` 3 leans back 2 px |
| `throw` 1, `mad_throw` 1 | pressed flat under the held ball (6 px), drawn in front of the ball's bottom edge |
| `throw` 2, `mad_throw` 2 | head is tucked behind the ball: 2 small spikes show at the left of the ball |
| `intro_drop` | mad size, streams up in the fall |
| `intro_land` | squashed (6 px); 2 px taller on the rebound; calm |
| `intro_roar` | calm; rises; mad size on the 2 roar cells, 1 px wobble; down; calm |
| `chest_beat` | calm; rises; mad size and leaning back 3 px with the fists high, shaking forward on each chest hit; mad |
| `mad_stand`, `mad_throw` 3 | mad size, the tips tremble 1 px between the 2 cells |
| `ball_hit`, `mad_ball_hit` | squashed; whipped forward 4 px as the head snaps back; flops back with the back spike bent over; flops forward; middle spike bent over, front spike hooked |
| `dying` | one or two spikes bent over in each cell, and one spike dim (`00A800` / `006800`) in cells 2, 3, 4, a different one each time |
| `collapse` | droops; trails up and back as the head drops; whips forward; squashed on the floor hit; bounce; flat |
| `dead` | 3 px flat teeth lying back, front half dim |
| `*_damaged` | round 3 map, and every green becomes `FCFCFC`; the outline stays black |

### Notes

- Nothing is cut off: the highest mohawk pixel is 52 px or more below the cell top (`chest_beat` 3, 5, 7). No frame was shifted.
- Sparks of `ball_hit`, `mad_ball_hit` and `dying` that the mohawk would touch moved up by a few px (about 40 px in all).
- `throw` 1 and `mad_throw` 1: about 50 px of the ball's bottom edge are now mohawk and outline. The ball in these cells is
  part of the monkey frame, so the code needs no change.
- `ball_hit_damaged`: 7 lime spark pixels of round 3 are white now ("all greens turn white").
- Code hooks: none. If the owner takes the mohawk, `stand`, `stand_damaged`, `throw` and `throw_damaged` in
  `assets/sprites/frames/Bosses1/ReactorMonkey/` must be replaced by the drafts here too.

### check.py result

Cell size, NES palette, allowed colours, no semi-transparent px, feet on the bottom row: all ok for all 20 strips
(`work/check-result.txt`). No green is left in any `_damaged` strip. Strict "3 colours per 8x8" is not met, as in the
current art and in round 3 (35 to 45 % of the areas of the coloured strips).
