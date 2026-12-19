# 204a: Rodent Claws wall climb (work in progress)

Ticket: Item 204 (#551), branch `mega-refactor-204a-rodent-claws-wall-climb`.

This folder holds the design data that the code work of 204a builds on. The frames themselves are in
`assets/sprites/frames/Megaman_v3_Rat/`. Delete this folder in the branch that finishes the task.

## Frames added (in `assets/sprites/frames/Megaman_v3_Rat/`)

| Strip | Frames | Use |
|---|---|---|
| `wallclimb.png` | 16 (48x48, top to bottom = frames 01..16) | Climb cycle. Up: 01→16. Down: 16→01, head stays up. |
| `wallclimb_still_a.png` | 2: pose A, blink | Cling idle when the climb stopped on pose A (frame 01). 1.5 s open, 0.15 s blink. |
| `wallclimb_still_b.png` | 2: pose B, blink | Cling idle when the climb stopped on pose B (frame 09). Same timing. |

The atlas `assets/sprites/sprite_sheets/Megaman_v3_RAT.png` is **not repacked yet** (TexturePacker is not installed
in the cloud session). Repack `assets/sprites/texture_packer/Megaman_v3_Rat.tps` with `Basic` on the laptop and
check that the old regions keep their names and pixels (`docs/ways-of-working/assets.md`).

## Timing and speed

- The body rises exactly 1 sprite px per frame, 16 px (1 unit) per cycle.
- Frame duration = 1 / (16 × climb speed in units/s). Recommended: 1.5625 units/s → **0.04 s per frame**, 0.64 s per
  cycle.
- Keep the duration tied to the speed. If the speed changes and the duration does not, the gripping hands and feet
  slide on the wall.
- The gripping hands and feet are pixel-locked in world space at that ratio (checked by the art scripts).

## Placement and facing

- The frames are drawn like the existing `wallslide` frame: wall on the **left**, wall face at frame column 16
  (body box columns 16–31, rows 24–47, bottom-centre anchored). The figure faces the wall.
- The whole figure sits 1 px higher in the frame than the spec's numbers, so the bigger boots fit above row 47.
  This is a constant 1 px; absorb it in the art if it shows, not in code (`art.md`, "Fix art in the art").
- `frames_mirrored/` has the same frames with the wall on the right, in case the climb's facing logic needs them.
  The existing wall slide sets the facing away from the wall and draws `wallslide` unflipped.
- `getSpriteYTranslation()` moves the sprite 4 px down when Mega Man is in the air and not wall sliding. The climb
  needs the same exemption as the wall slide, or the figure draws 4 px low.

## Spec

`CLIMB_SPEC.md` and `climb_spec.json` are the motion spec the frames follow: joint table, grip table, timing, knee
cap, layering. The final art changed some numbers after the spec, so trust the frames where they differ:

- shoulders 1 px further back (elbows re-solved; gloves unchanged);
- boots 7 px long with a 4 px shaft, the sheet's diagonal toe claws;
- the head turns between the run's three heads (3/4 on 01–02 and 14–16, turned away on 06–10, profile between);
- a gripping heel rises 1 px (toe locked); a swinging foot stays level.

## Open

- Palette: the far arm and far leg use 3 colours that are not in the sheet: (116,54,4), (112,108,116) and
  (188,188,188). Only (188,188,188) is in the NES palette (`art.md`).
- Not drawn yet: slash frames while climbing, the top and the bottom of a wall.
- Credits in the root `README.md` before the merge (`art.md`): the frames build on the Megaman_v3 Rodent Claws sheet
  and were made by Claude Fable 5.2, directed by the developer; the climb rhythm was inspired by Ryu Hayabusa's wall
  climb in Ninja Gaiden (NES).

`previews/` has the climb loop, the loop with no wall, the wall climb and the 4x sheet.
