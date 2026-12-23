# 079b: notes

Ticket: #540 (sub-issue of #119). Blocked by #507 (078o, PR #521), which changes `Met.kt` and `JumpPlanner.kt`.
Implementation starts after it merges; merge `master` into this branch first.

## Owner decisions (2026-12-16)

- Both the helmeted and the helmetless `Met` wall-jump (the first scope said helmetless only).
- No fixed cap on kicks. The logic must know when one more kick is one too many, or when chained kicks are worse
  than another option.
- At each cling the `Met` plans again, a few kicks ahead, and kicks only when that reaches a better spot than
  dropping and walking.
- `MAX_JUMP_DURATION` (2 s) starts again at each kick.
- No kicks in `BLOWN_AWAY` (the sandstorm): a later, separate change.
- The work is a branch of item 079, not a new item.

## Brief decisions (2026-12-16)

- The helmeted `Met` is exposed during the cling and the kick, as during its jump.
- Wall-face ground gravity: assume 078o fixes it with a feet fixture narrower than the body. Check it after 078o
  merges: at a0d8232c5 the 078o feet fixture is still the full body width. If the bug remains, raise it with the
  owner before the cling code relies on it.
- Art: the cling frames (helmeted and helmetless, plain and Snow) are drawn in this branch, at implementation start.

## Design (from the brief)

- One new state, `WALL_CLING`. The kick is the entry into `JUMPING` again (kick velocity, new 2 s cap).
- `JumpPlanner`: at each wall contact, two branches: slide on (as today) or cling and kick, up to N kicks ahead.
  One fixed kick velocity per wall.
- The `Met` keeps the goal of its current jump; at each cling it plans a kick toward that goal, measured from the
  take-off spot. No plan: it slides off.
- Two SIDE fixtures; the side senses map to world sides for DOWN and RIGHT gravity.
- Play checks: new rooms in `RefactorTest079`: `wall_climb`, `shaft`, `no_kick`, and the existing rooms as control.

## Implementation start (2026-12-22)

078o merged as `3ce20336b`; `master` is in this branch. The feet fixture is now 0.5 tile wide, so it does not reach a
wall face beside the body: the wall-face gravity note is closed unless a test shows otherwise.

Owner said to go with all recommendations and continue until the play checks and the revised draft PR are ready.
Refinements of the design:

- A kick arc is ballistic, always away from the wall. So one flat wall alone cannot be climbed: a climb needs a second
  wall, and a single kick can reach a ledge behind the `Met`. The room `wall_climb` becomes `wall_kick` (one kick onto
  a high ledge behind).
- No fixed look-ahead of N kicks: a chain taller than N would never start. The planner follows the chain while each
  kick gains height and the target is still above, within a simulated-time bound.
- Direct arcs are planned first, and a jump that still reaches its goal without a kick does not cling.

## After the review (2026-12-22)

- A jump up to the player plans kicks only when the ground toward the target is a wall or a pit. While the `Met` can
  walk on, it plans direct jumps only, so `platform_jump` plays as before.
- So the `Met` of `storm_pump_house` stays below its 1-tile ladder hole, as before the branch (owner accepted the
  recommendation through "go with recs on all"; open to change after the play test).
- Kick chains work in shafts up to 6 tiles wide with the kick speed 8 (5 with the first speed, 6, but slowly).

## After the second review (2026-12-23)

- A kick is planned again in each frame that slides down a wall face, not once per contact.
- No cling whose slide ends on a one-way platform or a slope.
- Gap jumps, and kicks from a step jump, need a target past the front of the `Met` (more than half a tile ahead).
  A `Met` beside the player at a ledge edge stops there; a `Met` in the same pit as the player does not kick out of it.
  Direct step jumps are unchanged.

## Climb to a player on a wall (2026-12-23)

Stated by the owner:

- The `Met` may climb by wall kicks to hit a player who is on a wall, also with no ledge there.
- It is a kamikaze in this: no check of its fall after the hit or the miss, also when it ends in its own death. Jumps
  and chains toward a ledge stay as careful as before. An arc that touches death before the player is no plan.

Owner accepted the recommendation:

- The wall kick goes 8 tiles/s away from the wall (was 6) and 14 up, for all kicks.
- After a hit or a miss, the `Met` falls, shields as usual, and climbs again while the player stays on the wall.
- With no possible climb (for example a shaft 7 or more tiles wide), the `Met` behaves as before.
- No pathfinding here: a later ticket.

How it works:

- A ledge plan comes first. The touch plan needs a player who has held a wall for 0.3 s in total, with less than 1 s
  between walls and no ground or ladder since, with the feet at or above the top of the `Met`, and at most 6 tiles to
  the side.
- Simulated in shafts 1 to 9 tiles wide: climbs up to 6 wide. From 7 wide, only a direct jump (about 4 tiles up).
- A `Met` cannot climb in from a ledge above a pit when the wall over the opening starts too high for its second cling
  (simulated: pit 5 wide, opening 5 high).
- 2026-12-23, owner: a `Met` skips its shot in the pop-up (same pop-up, no bullet, no sound) when the player is more than 4 tiles above or below the shot line (gap from the line to the nearest edge of his body, along the up axis of the `Met`); `SHOT_MAX_GAP = 4` is above the 3.5-tile peak of a full normal jump.
- 2026-12-23, owner: in `wall_kick`, the `Met` spawns with no helmet (new `Met` prop `helmet=false`, default true). The shooter and the helmet mover are gone from the room: the shot and its explosion could destroy the `Met`.

## Test rooms reworked (2026-12-23)

After the play test of `wall_kick` the owner asked for three rooms in `RefactorTest079.tmx`:

- `wall_kick` is one screen (16x14). The tall shaft is gone: the ledge is 11 wide, the ladder and the 3-wide pocket
  are at its right end, and the right room wall is the wall for the kick. The helmet-less `Met` clings, kicks onto the
  ledge, runs past the player, turns at the left wall and comes back, so it never leaves the view.
- `tall_shaft_helmet` is new: one screen, an open area 7 wide at the left with a `Met` that has its helmet, a hanging
  wall (2 wide, 2-high passage under it) and the tall shaft (5 wide, 13 high) at the right. The player spawns on the
  floor of the shaft against the right wall.
- `tall_shaft_no_helmet` is an exact copy with `helmet=false` on its `Met`. The two rooms compare how a `Met` with and
  without its helmet pursues a player on the walls of the shaft.
- The ceiling stays at the top edge of the view: in the simulation no `Met` was culled in either shaft room.
- Both new rooms are at the end of the map (tiles 630 and 648), the map is 664 wide; the freed part of `wall_kick`
  is solid art, as the space between rooms.

Simulation findings (not changed here): at the lowest performance step (`VERY_LOW`) the helmet-less `Met` of
`wall_kick` stands still at the ledge edge (x 12, the seam of the ledge and the `LadderTop`) when it runs left onto the
ledge: it shows `DESPERATE_RUN` with speed -10 tiles/s and does not move. At the other steps it crosses the seam. Also
at `VERY_LOW`, a `Met` in a shaft once got 0.3 tile into the ceiling.

- 2026-12-23, fixed: the `Met` that stood still at the ledge edge of `wall_kick`. `Met.holdOnGround()` (from 078o) pushed
  a running `Met` into flat floor as fast as it ran, so at a block seam the collision pushed it out sideways, as at a
  wall. It could not run left over any flush seam with a solid block, at every performance step. Now it pushes at the run
  speed only on a `GroundSlope`. `holdSpeedIntoGround()` (`Goomba`, `GreenKoopa`, `RedKoopa` and others) has the same
  rule and the same fault: not changed here.

## Related

- #379: a desperate `Met` at a pit shows `NoHelmetRun` for 1 frame (open).
