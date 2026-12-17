# Gator transitions

In-between frames that join the round 6 strips, which stay unchanged. 14 strips, 32 frames, 48x32, art faces left.
Sheet: `gator_r6_transitions_sheet.png`. GIFs: `gifs/act_land_full.gif` (and `_before`), `gifs/join_*.gif`.
Rebuild: `python3 scripts/build_all.py && python3 scripts/check.py`. The GIFs are simulations with the speeds of `Gator.kt`, not game captures.

## Audit

| Change | Verdict | Strip or reason |
|---|---|---|
| SPIN/CURL -> DIZZY (wall, timer, charged shot, stop) | needs | `dizzy_in` |
| DIZZY -> CRAWL | needs | `dizzy_out` |
| SPIN turn-around | needs | `spin_turn` |
| SPIN brake to a stop at the screen edge | needs | `spin_stop` |
| Facing flip in CRAWL, and at the end of STARTLE and RECOVER | needs | `turn`: a 47 px body mirrored in one frame |
| SPIN -> LURK in the mud | needs | `uncurl_mud` |
| Freeze and thaw in DIZZY, SLEEP and the mud states | needs | `frozen_dizzy`, `frozen_sleep`, `frozen_lurk`: today each state pops to the ice crawl pose and back |
| CLIMB_OUT -> CRAWL, LEAP -> CRAWL | nice | `land` |
| LURK -> CLIMB_OUT | nice | `climb_start` |
| CRAWL (or SNAP, RECOVER, OPEN_JAWS, CLIMB_OUT) -> LURK | nice | `mud_in` |
| Facing flip in LURK | nice | `lurk_turn` |
| SPIN wall bounce | nice | `spin_bump` |
| LEAP -> LURK | nice, no new art | play `dive` 4, then 1, 0.06 s each |
| Facing flip in SWIM | nice, not drawn | a black silhouette that flips only when it passes the player |
| CRAWL held at the screen edge (wall or drop) | nice, not drawn | the walk cycle runs on the spot; hold one `crawl` frame in code |
| STARTLE -> LURK | nice, not drawn | 3 px, mostly under the mud |
| Frozen in the air (LEAP, CLIMB_OUT) | nice, not drawn | rare |
| CRAWL or RECOVER -> CURL | fine | `curl` 1 is the crouch |
| CURL -> SPIN | fine | `curl` 4 is a wheel step between `spin` 4 and 1 |
| CRAWL -> OPEN_JAWS -> SNAP -> RECOVER -> CRAWL | fine | same stance and feet |
| STARTLE -> CRAWL | fine | `startle` 3 is the crawl stance |
| SLEEP / LURK_SLEEP -> STARTLE | fine | the pop is the joke |
| SLEEP -> LURK_SLEEP | fine | both lie flat, eyes shut |
| LURK -> SUBMERGE -> LEAP, LURK -> DIVE -> SWIM -> BITE -> LURK | fine | joined in round 6; the rise is `dive` backwards |
| Thaw in CRAWL, OPEN_JAWS, SNAP, RECOVER | fine | same stance as `frozen` |
| Freeze in CURL or SPIN | not reachable by a shot | the shield blocks the freezing hit |

## Wiring

No strip adds time to a state. All are non-looping.

| Strip | Durations (s) | Starts | Plays over |
|---|---|---|---|
| `dizzy_in` | 0.06 x 3 | DIZZY start | first 0.18 s of DIZZY |
| `dizzy_out` | 0.06 x 4 | 0.24 s before DIZZY ends | last 0.24 s of DIZZY |
| `spin_turn` | 0.12, 0.14, 0.14, 0.10 | `spinTurning` becomes true | first 0.5 s of the 0.67 s reversal, then `spin` |
| `spin_stop` | 0.10, 0.10, 0.13 | `spinStopping` becomes true | the 0.33 s brake; hold the last frame |
| `spin_bump` | 0.05 x 2 | wall bounce | SPIN |
| `turn` | 0.06 x 2 | `facing` changes in or into CRAWL | CRAWL, already walking the new way |
| `lurk_turn` | 0.06 x 2 | `facing` changes in LURK | LURK |
| `uncurl_mud` | 0.06 x 3 | SPIN -> LURK | first 0.18 s of LURK |
| `climb_start` | 0.06 x 2 | CLIMB_OUT start | the rise of the hop, then `climb_out` |
| `land` | 0.06 x 2 | CLIMB_OUT or LEAP -> CRAWL | first 0.12 s of CRAWL |
| `mud_in` | 0.06, 0.07 | land state or CLIMB_OUT -> LURK | first 0.13 s of LURK |
| `frozen_dizzy`, `frozen_sleep`, `frozen_lurk` | 1 frame | frozen in DIZZY / SLEEP / any mud state | the freeze |

- One "transition" animation is enough: order in `currentAnimation()` is frozen, transition, `isRising()`, state. A state change drops a running transition.
- It must come before `isRising()`: after a spin in the mud the body top is 8 game px low, so `isRising()` is true for a moment and shows `dive`.
- `dizzy_out`: call `FacingUtils.setFacingOf` as frame 2 starts (0.18 s before the end), so that the roll hides the flip. Keep the call at the end too; if the player crossed in between, `turn` plays.
- `dizzy_out`: hide the stars from frame 3.
- `spin_turn` faces the new way, as the code flips at the brake start: its dust is on the right, the side it still slides to. `spin_stop` faces the way it rolls: its dust is on the left.
- When `land` or `mud_in` and `turn` both apply, `land` or `mud_in` wins.

## Design calls

- The wheel shows its state in the hub: red in SPIN, a swirl in `dizzy_in`, the calm eye in `uncurl_mud`. The eye rule holds. In the three spin strips the hub equals `spin` pixel for pixel.
- The skid is a lean: whole pixel rows step toward the slide, no turned pixels. The hub does not lean.
- `dizzy_in` shows the hatch from frame 2 (0.06 s), so the weak spot reads almost as soon as it counts.
- `dizzy_out` rights the head first, then the body rolls with the hatch to the viewer.
- The stack is under him in DIZZY, is 2 rows high in `dizzy_out` 3 and pops out with a puff in 4. In `uncurl_mud` 3 it is half out.
- `turn` 1 is head on, so it is the same for both ways. The stack moves x 30, 24, 18 through the flip.

## Weak points

- Hard mode DIZZY is 0.6 s: `dizzy_in` 0.18, belly-up loop 0.18, `dizzy_out` 0.24 (`gifs/join_dizzy_hard_mode.gif`).
- The bonus belly damage runs to the end of DIZZY, so the last 0.12 s count while he is already on his belly.
- A spin that ends at a wall, by timer or by a charged shot still stops dead in code; `dizzy_in` covers it without a slide.
- LEAP -> CRAWL: the stack is in during `leap` and fully out in `land` 1.
- Exceptions E1 (more than 3 colors in a cell, worst 8) and E2 (9 colors) of round 6 apply here too.
- Reviewed as stills and film strips, not in motion.
