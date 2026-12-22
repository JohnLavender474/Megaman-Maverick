# Mother MockingByte, round 2: design notes (Claude Fable 5.2)

Owner's round-1 notes: the bird needs refinement, the tail looked like the wings, the poop should dissipate like a
fluid. This round is a full redesign, not a patch of round 1. Nothing from round 1's pixels is kept.

## Files

- `mother_r2_sheet.png` (4x, labelled; `mother_r2_sheet_1x.png` unlabelled), next to round 1's `../mother_r1/mother_concept_sheet.png`.
- `1x/*.png` horizontal strips, `2x/*.png` copies, `manifest.json` (frames, frame size, seconds per frame, loop, note).
- `gifs/`: `poop_life_cycle.gif`, `screech.gif`, `feather_throw.gif`, `flight.gif`, `landing.gif` (4x, one palette each).
- Scripts: `px.py` (pixel engine), `bird.py` (parts), `poses.py` (all poses + the cell legalizer), `fx.py` (effects),
  `build.py` (export + sheet), `gifs.py` (previews; its docstring lists the motion approximations), `check.py`.
  Run order: `python3 build.py && python3 gifs.py && python3 check.py`. `passes/` holds the review renders.

## Design decisions

1. **Smaller, and built on the sprite-cell grid.** Frame 64x64 (4x4 tiles) as the spec says; round 1 was 96x72.
   Wingspan 64 px (4 tiles), body about 36 px wide, perched height exactly 32 px (2 tiles), so the crest stays
   under the ceiling above the great nest. She is about 2x a MockingByte in each direction.
2. **Family look, kept:** the round grey hood, the black face disc with the yellow crescent eye, the white belly,
   striped grey wings beside the body and the head in profile, as on the MockingByte. **Mother-only parts:** a
   visor band across the hood (the eye sits in a black slot: the "visor brow"), a swept-back crest, a long hooked
   steel beak, elbowed wings with bolted joints, flank vents (they steam in `pant`).
3. **The tail is a steel rudder fan, not feathers.** Three straight square-ended blades on a bolted hub, dark grey
   with a yellow band and a black tip. It differs from the wings in colour (dark + yellow against light grey +
   white), shape (straight blades against rounded overlapping feathers), angle (it hangs down behind the body in
   flight) and rhythm (it never flaps: it is a state signal). Tail language: down = flying, cocked up = perched or
   resting, level and stiff = `poop_tell` / `screech`, dropped straight = `poop_drop`, streaming up = `drop`.
4. **Two palettes, split by material.** A (body): black, BCBCBC, FCFCFC. B (accent): black, 7C7C7C, F8B800.
   B is only the eye, the talons and the tail, and each of those lives in sprite cells the body does not enter.
   Cost: no dark grey on the hood or the wings (the MockingByte has it), so she is a brighter "silver" bird, and the
   beak is light steel (palette A), not dark grey. I chose this over a dark beak because a palette-B beak forced the
   near wing to break up wherever it passed the beak.
5. **Wings:** feathers hang from the forearm only; the upper arm is a bare strut. That is the robot read, and it
   keeps the wing out of the tail's cells. The white bar across the feathers is the mockingbird's wing patch.
6. **Flash frames** (`fan_tell` 2, `land_tell` 2) are a palette swap to white with the black lines kept.
7. **Poop = goo, drawn from hand-placed blobs** that merge and pull apart (metaball shapes on the NES grid), so every
   stage has round, necking, dripping forms and no squares. White body, light grey wet underside, black swirls and
   a black contact line. See the table for the stages.
8. **Feathers:** a dart silhouette (bare quill, blunt vane base with a notch, long taper to the point, white shaft),
   pointed end first. Drawn by hand for E and SE; S is E turned 90 degrees; the other five are flips. Round 1's
   symmetric lens is gone. Two frames: full vane and edge-on (flutter).
9. **Great nest:** the family's weave in NES browns (881400, E45C10) with two rope lashings (AC7C00, F8D878) on
   whole cell columns, a ragged twig rim, and a separate 64x8 front lip drawn over her.

## Animations and timings

Mother (64x64, faces left, bottom-centre on the body; frame bottom = floor / `nest_point` + lip):

| Strip | Frames | s/frame | Notes |
|---|---|---|---|
| `mother_fly` | 4 | 0.08 loop | wings up, mid, down, mid |
| `mother_perch_idle` | 2 | 0.3 loop | blink + tail bob; bottom 6 rows are behind the lip |
| `mother_screech_tell` | 2 | 0.15 loop | beak tilts up, chest swells |
| `mother_screech` | 2 | 0.08 loop | beak wide, eye ring, wings out, tail stiff |
| `mother_fan_tell` | 2 | 0.1 loop | wings high, frame 2 flash |
| `mother_fan_throw` | 1 | 0.3 | wings slammed down |
| `mother_poop_tell` | 2 | 0.1 loop | eye squeezed, body narrow, tail stiff and level |
| `mother_poop_drop` | 1 | 0.3 | happy eye, tail dropped |
| `mother_gust` | 3 | 0.06 loop | spread, mid, down (frame 1 held for GUST_TELL) |
| `mother_land_tell` | 2 | 0.1 loop | talons out, frame 2 flash |
| `mother_drop` | 1 | - | wings folded, talons down, tail streaming up |
| `mother_land` | 1 | 0.15 | squash: head 8 px lower, wings thrown out |
| `mother_pant` | 2 | 0.2 loop | sitting, beak open, tired eye, vent steam |
| `mother_takeoff` | 2 | 0.1 | crouch with wings high, push up |
| `mother_defeat_fall` | 2 | 0.1 loop | X eye, ruffled crest, missing feathers, sparks |
| `mother_routed` | 2 | 0.1 loop | dazed spiral eye, lopsided flap |

Poop life cycle (all on the poop palette):

| Strip | Frames | Size | s/frame | What it shows |
|---|---|---|---|---|
| `poop_glob` | 4 | 16x16 | 0-1 once at 0.05, then 2-3 loop at 0.1 | round blob leaves her, stretches into a teardrop with a trailing drop, wobbles as it falls |
| `poop_glob_burst` | 3 | 16x16 | 0.05 | hits a player or a perch (extra, not in the spec) |
| `poop_impact` | 4 | 48x24 | 0.05 | mound, crown splash with flung droplets, wave runs outward, rims settle (extra: between glob and puddle) |
| `poop_puddle_full` | 4 | 48x12 | 0.16 loop | wet edge travels as a wave, ends creep in and out, a glint slides, bubbles swell and pop (spec asked 2 frames; 4 reads as liquid) |
| `poop_puddle_splashed` | 4 | 48x12 | 0.16 loop | after jump 1: crater in the middle, two humps, loose side drops |
| `poop_puddle_thin` | 4 | 48x12 | 0.16 loop | after jump 2: three thin patches with gaps |
| `poop_jump_stretch` | 5 | 24x16 | 0.06 | goo climbs the boots, two strands stretch and neck, snap, drops fly, stubs sink |
| `poop_splatter` | 6 | 48x24 | 0.04 (= 0.24 s) | heaves, bursts into lobes, drops fly and thin out, last drops sink into the floor |
| `poop_sweep` | 4 | 48x12 | 0.1 (= 0.4 s) | piles up downwind and smears into streaks; drawn moving right, flip for left. With this the 0.05 s blink of the spec is not needed |
| `poop_pieces` | 5 | 8x8 | - | droplets for the shatter physics |

Other: `feather_<dir>` 8 dirs x 2 (0.1 loop), `feather_puff` 3 (0.06), `screech_rings` 4 (0.08; right-middle of the
frame on the beak tip, flip with facing), `gust_streaks` 2 (0.06 loop; flip for the left side), `great_nest` 64x24,
`great_nest_lip` 64x8.

## Notes for the code

- Suggested body (2 x 1.75 tiles = 32x28 px): the frame's x 16-48, y 28-56 in flight (head + torso). The frame's
  bottom 8 rows hold only talons and tail, so "bottom-centre on the body" would leave the head outside the body:
  place the sprite 8 px (0.25 tile) below the body bottom in flight, or accept it.
- Perched: put the frame bottom 6 px below the nest rim (`nest_point`), then draw `great_nest_lip` on the rim.
- `fly` frame 1 reaches 46 px above the frame bottom; at the nest that is under the ceiling only after she
  switches to `perch_idle`. Switch to the perch pose on arrival, not later.
- The spec lists `MotherFeather` as 3 directions; all 8 are exported so no flip code is needed (or use e/se/s).

## Check result (`check.py`)

0 violations: NES colours only; at most 3 colours per 8x8 cell; mother = 2 palettes, nest = 2 palettes, every other
entity 1; frame sizes and counts match the spec list; eye band on one cell row in every frame; grounded poses
touch the frame bottom; puddles sit on the floor line; perch frames are 32 px tall.

Exceptions and open points:
- **Legalizer:** 120 pixels over 18 frames (1 to 15 per frame) were recoloured by `poses.legalize` so a cell stays on
  one palette (a wing or steam pixel in a tail cell turns dark grey, or a tail pixel in a wing cell turns light).
  The output is legal; the cost is a few off-material pixels where the right wing meets the tail.
- `gust_streaks` has no black outline (wind lines), `screech_rings` uses its own palette (black, white, yellow).
- Extra frames beyond the spec list: puddle loops have 4 frames (spec 2), splatter 6 (spec 4), jump splash 5
  (spec 3), plus `poop_impact`, `poop_sweep`, `poop_glob_burst`, and glob 4 (spec 2). The durations match the spec.
- Weakest part, in my own review: the `down` / `fan_throw` wings read as arms with a feather hand more than as a
  wing surface. The up and mid wings are better.
- Mega Man and the MockingByte on the sheet and in the GIFs are the game's own frames (not NES-palette checked).
