# Jump math for layout2

Units: tiles, tiles/s, tiles/s². 1 tile = 32 px = `ConstVals.PPM` (`Constants.kt:15`). Paths under
`core/src/main/kotlin/com/megaman/maverick/game/` (branch worktree 078p). Grid coordinates: row 0 = room top, a
surface "Lr" = the top edge of row r (so L10 is 1 tile above L11).

## 1. The real numbers

| What | Value | Source |
|---|---|---|
| Body | 1 x 1.5 | `entities/megaman/components/BodyComponent.kt:10-11` (`MEGAMAN_BODY_WIDTH/HEIGHT`) |
| Feet fixture width | body width - 0.1 = 0.9 | `players/PlayerBody.kt` pre-process (`feetGravityWidth`) |
| Jump start speed | 25, SET (not added) | `MegamanValues.JUMP_VEL` (`constants/MegamanValues.kt:37`), `players/PlayerJump.kt:82-97` |
| Gravity while JUMPING (A held, vy > 0) | -30 | `MegamanValues.JUMP_GRAVITY` (:44), chosen at `PlayerBody.kt:268-278` |
| Gravity otherwise in air | -75 | `MegamanValues.FALL_GRAVITY` (:45) |
| Y drag every step | v *= exp(-4 dt) | `ConstVals.STANDARD_RESISTANCE_Y = 4` (`Constants.kt:17`), applied in `engine/.../world/body/Body.kt:150-155`; the jump's first step uses 1 (`PlayerJump.kt:76`) |
| Release of A | vy set to 0 (`endKeepsFall = false`) | `PlayerJump.kt:106-115`, `entities/megaman/behaviors/JumpBehavior.kt:37` |
| Speed clamp | x 16, y 40 | `MegamanValues.CLAMP_X/CLAMP_Y` (:15-16), `PlayerBody.kt:291` |
| Run | +40/s while abs(vx) < 6, X drag exp(-6 dt) -> about 6 | `RUN_MAX_SPEED 6`, `RUN_IMPULSE 40` (:27-28), `entities/movement/Run.kt:30-50`, `STANDARD_RESISTANCE_X 6` (`Constants.kt:16`) |
| Step | 1/150 s | `state/Performance.kt` (`MEDIUM`) |
| Air dash | 10 for 0.1-0.25 s (bonus only, never needed) | `MegamanValues.AIR_DASH_VEL`, `AIR_DASH_MAX_TIME` (:51,54) |
| Spring/lily pad bounce | vy SET 25, UP held x2 = 50 -> clamp 40; the player is not JUMPING after it, so gravity -75 | `entities/special/SpringBouncer.kt:55, 183-215`; `specs/bayou_terrain.md` section 3 |
| Mud (spec) | X drag 20, Y drag 12, gravity -18.75, wade 1.8, swim 2.0; jump peak above the surface by feet depth: -1.0 -> 0.98, -0.75 -> 1.49, -0.5 -> 2.12, 0 -> 3.40 | `specs/bayou_terrain.md` section 1 (Mud table) |
| Sinking log (spec) | 3 x 0.5, top = surface + 0.25 at rest; bob 0.3 s, sink 0.5/s to 1 tile below rest (top 0.75 under), rise 1/s | `specs/bayou_terrain.md` section 2 |
| Lily pad (spec) | 2 x 0.5 on the surface; bounce contact at surface + 0.5; feet landing from above only | `specs/bayou_terrain.md` section 3 |
| CanonHopper | hop 5 x 8, gravity -22.5: 1.42 high, 3.56 long; on mud then skates 1.67 more | `entities/enemies/CanonHopper.kt:59-65`; `specs/bayou_terrain.md` section 4 |
| Gator wheel | 1.25 tall; wall-bounce hop +4 (0.36 high) | `specs/gator.md` sections 2-3 |

## 2. Simulated arcs (1/150 s steps, the order of `Body.process`: drag, gravity, clamp, move)

Full jump, A held, running at 6 (feet height reached; horizontal travel of the body center while the feet are still
at or above that height):

| Target height (relative to takeoff) | +3 | +2.5 | +2 | +1.5 | +1 | +0.5 | 0 | -0.5 | -1 | -2 | -3 | -4 | -5 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Max travel | 2.92 | 3.28 | 3.56 | 3.80 | 4.04 | 4.24 | 4.48 | 4.68 | 4.84 | 5.24 | 5.60 | 5.92 | 6.28 |

Peak 3.50 at 0.37 s (the terrain spec's own sim: 3.40; I use 3.4 as the safe value). A tap of 0.10 s gives 1.9;
0.20 s gives 3.0.

Lily pad bounce at 6 (from the contact height, surface + 0.5):

| Target height | +2 | +1.5 | +1 | +0.5 | 0 | -0.5 | -1 | -2 |
|---|---|---|---|---|---|---|---|---|
| Plain (peak 2.25) | 1.76 | 2.16 | 2.48 | 2.72 | 2.96 | 3.20 | 3.40 | 3.80 |
| UP held (peak 4.62, clamp 40) | +4: 2.52 | +3.5: 2.84 | +3: 3.12 | +2: 3.60 | +1: 4.00 | 0: 4.40 | | |

Walking off a ledge at 6: 1 tile down in 0.18 s (1.1 tiles sideways), 3 down in 0.35 s (2.1), 5 down in 0.45 s.

**Rule used for a gap.** g = empty tiles between the two edges. The body center can stand at the edge (feet 0.9
wide), and the landing needs the feet to overlap the target, so the minimum travel is g - 0.45. I call a jump
**safe** when the table travel is at least g + 0.5 (a full tile of slack) and **ok** when it is at least g.
From a pad the takeoff point is the pad center (the bounce can start anywhere on the 2-tile pad, so this is the
middle case) and the minimum travel to the next target edge is (distance to that edge) - 0.45.

## 3. Mud rules (from the spec table, kept everywhere)

- Every mud pool is **flush**: the surface is level with the bank top (spec rule: at most 1 tile above).
- 1-deep mud: feet at -1.0, jump peak 0.98 above the surface. A flush bank needs 0 -> margin 0.98. Every 2-deep
  pool has a 1-deep step at each exit, and the floor rises 1 tile per step (2-deep floor -> step: +1 from feet -2,
  done by swimming strokes, 0.6 s to the surface by the spec).
- No pool is a trap: from any mud tile there is a forward exit within the pool. The pool in S6 has no left exit
  (the cliff), so a player who falls in wades or swims right (12 tiles at 1.8-2.0, about 6 s): a time and danger cost
  under a byte, not a death. No mud pool has a death floor.

## 4. Every gap and ledge on the route (room14, 136 x 14)

| # | Where (cols) | From -> to | g | Δh | Travel | Result |
|---|---|---|---|---|---|---|
| 1 | S1 7-10 | L12 bank -> L12 bank over the trench | 4 | 0 | 4.48 | ok (wading it is the lesson; the jump is optional) |
| 2 | S1 13 | L12 -> L11 step | 0 | +1 | peak 3.4 | safe |
| 3 | S1 15-22 | 8-wide wade (no jump possible: 8 > 4.48); exit to L11 bank | 0 | +1 from feet -1 | 0.98 above surface | safe |
| 4 | S2 25 -> log A (27-29) | L11 -> log top +0.25 | 1 | +0.25 | 4.3 | safe |
| 5 | S2 log A -> log B (32-34) | log at rest | 2 | 0 | 4.48 | safe; from a SUNK log (feet -0.75, wade 1.8) it fails by design: you dawdled |
| 6 | S2 log B -> bank 38 | | 3 | -0.25 | 4.55 | safe |
| 7 | S3 bank 40 -> pad 1 (43-44) | L11 -> contact +0.5 | 2 | +0.5 | 4.24 | safe |
| 8 | S3 pad -> pad (centers 44, 47, 50, 53) | contact -> contact | center 3, edge 2 | 0 | 2.96 (min 1.55, max 4.45) | ok at any run speed above about 3.1; overshoot is impossible |
| 9 | S3 pad 4 (53) -> bank 55 | contact -> L11 | 2 to edge | -0.5 | 3.20 (min 1.55) | safe |
| 10 | S3 secret: pad 2 (46-47) -> platform row 7 (46-48) | contact (surface 11 +0.5) -> y 7 | 0 | +3.5 | UP: peak 4.62 | ok with UP; plain bounce peak 2.25 cannot; from the banks: +4 at 5-6 tiles, impossible |
| 11 | S4 56 -> 57 | L11 -> L10 | 0 | +1 | | safe |
| 12 | S4 lane 59-68 (10 wide, 1 deep) | wade only (10 > 4.48), exits flush | | | 0.98 | safe |
| 13 | S4 69 -> step 70-73 | L10 -> L8 | 0 | +2 | peak 3.4 | safe |
| 14 | S5 step -> pit floor | L8 -> L10 | drop | -2 | | safe |
| 15 | S5 gator wheel (1.25 tall) | jump over it on flat floor | | | peak 3.4 | safe (3.4 > 1.25 + slack; wheel speed 8 > run 6, so jump, do not run) |
| 16 | S5 the step as refuge | wheel hop +4 = 0.36 high | | | | the 2-high step face stops the wheel; standing on it is safe |
| 17 | S5 vine 83 | climb L10 -> L5 (5 high, a jump cannot: 5 > 3.4) | | | | the vine is the only way up |
| 18 | S6 cliff 90 -> log 93-95 | L5 -> 9.75 | 2 | -4.75 | 6.0+ | safe; head at the jump peak is y 0.1, inside the room |
| 19 | S6 log 1 -> pad 98-99 | log top -> contact | 2 | +0.25 | 4.3 | safe |
| 20 | S6 pad center 99 -> log 2 (101-103) | contact -> top | 2 to edge | -0.25 | 3.08 (min 1.55) | safe |
| 21 | S6 log 2 -> bank 105 | | 1 | -0.25 | 4.5 | safe |
| 22 | S6 log 2 -> vine 104 (up branch) | jump + UP | 0 | | | safe (vine bottom y 9, feet start y 9.75) |
| 23 | S6/S7 canopy path end 113 -> bank 115 or stump 116 | y 3 -> L10 / L8 | 1-2 | -5 / -7 | 6.28+ | safe |
| 24 | S7 bank 107 -> log 110-112 | | 2 | +0.25 | 4.3 | safe |
| 25 | S7 log -> bank 115 | | 2 | -0.25 | 4.55 | safe |
| 26 | S7 115 -> stump 116 | L10 -> L8 | 0 | +2 | peak 3.4 | safe |
| 27 | S7 stump 116 -> island, island -> stump 126 | ±2 | 0 | | | safe |
| 28 | S7 stump 126 -> pad 128-129 | L8 -> contact 9.5 | 1 | -1.5 | 5.0 | safe |
| 29 | S7 pad center 129 -> bank 131 | contact -> L10 | 2 to edge | -0.5 | 3.20 (min 1.55) | safe |
| 30 | S7 stump 126 -> bank 131 (skip the pad) | L8 -> L10 | 4 | -2 | 5.24 | safe |
| 31 | S7 131 -> 132 -> 133 | stairs down | | -1, -1 | | safe |

mother_room: perches 3 above the floor (spec): peak 3.4 from clean floor = ok (0.4 slack, vertical jump under a
one-way perch); from poop (`POOP_JUMP_SCALAR` 0.7 -> v 17.5, my sim: peak 2.11) the perch is out of reach, as the
spec wants. room15: flat.

## 5. What the sim (GIF kit) should confirm

- Row 8 (pads 3 apart) at a run speed under 3: does a slow player fall in? (Then the lesson is "hold forward".)
- CanonHopper bullets over a waist-deep player in S4 (bullet at about surface + 0.75, the player's head at
  surface + 0.5): a near miss on paper.
- The 0.98-tile mud jump onto flush banks with the real `MudSurface` 0.25-tile block on the surface (spec): the feet
  must clear the bank edge, not the skater surface.
