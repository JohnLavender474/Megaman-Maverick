# Gator, round 6 effects

Seven strips, each drawn as its own sprite at `Mud.SURFACE_DECOR_PRIORITY` (23), so nothing turns black. Round 6 is unchanged.
Rebuild: `python3 scripts/sheet.py && python3 scripts/check.py`. Sheet: `gator_r6_effects_sheet.png`. Sizes are art px
(1 art px = 2 game px, 16 art px = 1 tile).

| Strip | Frame | Frames, durations (s) | Starts | Anchor | Moves |
|---|---|---|---|---|---|
| `bite_burst` | 32x32 | 4: 0.05, 0.05, 0.1, 0.1 | `bite` frame 3 | (24, 16) of the effect on the snout tip, (1, 19) of the gator frame | no |
| `bite_surge` | 32x32 | 4: 0.075 each | with `bite_burst`, body top at most 1 tile deep | mud surface, center 4 px ahead of the gator frame, snapped | no |
| `dive_splash` | 64x32 | 6: 0.1 each | `dive` frame 2 | mud surface, center on the body center, snapped | no |
| `dive_gust` | 80x32 | 4: 0.1 each | `dive` frame 2 | bottom = 1 px under the mud top, center on the body center | no |
| `swim_bulge` | 40x16 | 4: 0.1 each, loop | SWIM and the bite lunge | mud surface, left edge 4 px ahead of the gator frame | with the gator's x |
| `swim_wake` | 32x16 | 4: 0.15 each | at each new tile in LURK, SWIM and the lunge, once at the rise | mud surface, center 5 px behind the tail tip, snapped | no, stays behind |
| `swim_streaks` | 40x24 | 4: 0.1 each, loop | SWIM and the bite lunge | left edge on the tail tip (x 47), top at row 10 of the gator frame | with the gator's x and y |

- **Mud surface** = the frame bottom is 5 art px (10 game px) under the mud top, as `MudSplash`. **Snapped** = the left edge is on a
  whole tile, as `MudSplash`.
- **Layout.** `bite_burst`, `dive_gust`, `swim_bulge`, `swim_streaks`: one column; flip with the gator. `swim_wake`: columns = frames,
  rows 1-4 = `Mud.waveFrame`, no facing. `bite_surge`, `dive_splash`: the same, rows 1-4 face left, rows 5-8 face right. Do not flip
  them: a mirrored wave does not fit the surface.
- Anchors are for a gator that faces left; mirror them for right.
- Clip the surface strips at solid blocks, as `Splash.clipMudSplash` does. `swim_bulge` and `dive_gust` can also pass a bank.

## Design calls

- **Wind = white lines with no mud color, moved mud = the `MudSplash` lumps and the pale and dark wave line.** In the mud the burst has a
  dark inner edge, so it reads as pressure.
- **The burst reaches 1.4 tiles ahead of the snout**, more than the 1-tile jaw damager. It has no damage.
- **The dive has two beats:** the nose splashes in front, then the tail slaps down behind and pushes the air out to both sides.
- **The swim trail has three parts:** a hump over the head (where he is), ripples on the surface (where he was), streaks and bubbles in the
  mud. Each streak moves back 5 px a frame, so at 3 tiles/s it nearly stays in place in the world.
- **At a deep swim** the hump and the ripples stay on the surface, so the player can still see where he is. Only `bite_surge` is left out.
- **Open r6 questions:** nothing here covers the eye, changes `submerge` or depends on the stack. An eye glow sprite can use priority 22 or 23.

## Known weak points

- `swim_bulge` moves between tiles, so its ends can miss the live wave line by up to 3 px.
- In the 8 tiles/s lunge the streaks move with him more than they should.
- `dive_splash` covers the base of the raised tail for 0.1 s.
- Reviewed as stills, not in motion.
