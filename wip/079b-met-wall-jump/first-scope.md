# Met wall-jumping: first scope (read-only, 2026-12-16)

Source: a read-only scoping agent in the 078o session. The code line numbers refer to branch
`mega-refactor-078o-desert-storm-route` at `f4d0f1482`.

## Owner request

"It might be really cool to introduce wall-jumping for `Met.kt`, i.e. it kicks itself off the wall like certain Robot
Masters already do."

## Recommendation

- Make it its own item, with a narrow first scope:
  - only the helmetless Met (DESPERATE_RUN, FETCH_HELMET);
  - only during a JUMPING arc that meets a wall face;
  - the Met clings to the wall for about 0.15 s, then kicks away;
  - at most 2 kicks, then it must land.
- Leave BLOWN_AWAY and the helmeted Met out.
- Do not put it in 078o: that ticket (#507) is in review, and a gameplay change needs a new ticket
  (`docs/ways-of-working/git.md:92-95`). Start it after 078o merges, so it does not collide with the pit-jump fix in
  Met.kt and JumpPlanner.kt (`f4d0f1482`).

## Design options

- **A wall too tall for STEP_JUMPS** (`Met.kt` `runOrJumpAhead`, the `GroundAhead.WALL` branch). Recommended: today
  the Met gives up there.
- **The player is high above:** `tryJumpUpTo` misses, but a kick arc reaches. This comes free once planning knows
  kicks.
- **Pit escape:** the pit-jump fix (`f4d0f1482`) lets arcs slide up wall faces. Coordinate with it.
- **A wall kick in the storm:** BLOWN_AWAY has its own gravity and lift rules. Defer it.

## Implementation sketch

- **States:** add WALL_CLING and WALL_KICK, entered from JUMPING. Add their transitions to TRANSITIONS, or
  `requestState` throws. BLOWN_AWAY must also be reachable from WALL_CLING.
- **Wall detection** (the CODE_STYLE "Design" rule): the Met has only a FEET fixture. Add two SIDE fixtures, as the
  bosses do (e.g. `DesertMan.kt:609-618`), and read `SIDE_TOUCHING_BLOCK_LEFT/RIGHT`.
- **Side mapping trap:** fixtures rotate with `direction.rotation` (`Fixture.kt:62`; DOWN is 180°), but `GravityFrame`
  mirrors DOWN and RIGHT. So in DOWN and RIGHT, the "left" sense is the Met's world right, and the code must swap it.
  The kick itself is direction-safe:
  ```kotlin
  val away = -wallSide.value
  GravityFrame.velocityToWorld(direction, away * KICK_X * ppm, KICK_Y * ppm, body.physics.velocity)
  facing = if (away > 0) Facing.RIGHT else Facing.LEFT
  ```
- **Slide on the face:** the Met turns friction off (`applyFrictionX/Y = false`; `Met.kt:1173-1174`), so the bosses'
  `defaultFrictionOnSelf.y` approach does nothing here. Cap the fall speed in `preProcess` instead, as BLOWN_AWAY
  does.
- **Planning:** extend `JumpPlanner.flies`. Where a step hits a blocking solid, the arc may (if allowed) wait the
  cling time, flip X, apply the kick and continue with `kicksLeft - 1`. `lands()` and `goal()` stay as they are.
- **Reuse:** four bosses repeat the same 3-line impulse (InfernoMan.kt:576, DesertMan.kt:965, TimberWoman.kt:569,
  PreciousWoman.kt:886), but only for upright gravity. No second caller needs all four directions, so do not add a
  shared helper yet (CODE_STYLE "Code only with a production caller").

## Edge cases

- **Moving blocks:** `BlockSideRule` carries a body along with a block that it touches, unless a `STICK_TO_BLOCK`
  receiver says no. Return false except in WALL_CLING. The planner skips bodies that are not STATIC
  (`GroundProbe.kt:145`).
- **Ice walls:** `SideIceRule` changes `frictionOnSelf.y`, which does nothing while friction is off. Check
  `SIDE_TOUCHING_ICE_*` and refuse to cling, or slide off.
- **One-way walls and slopes:** the side rule ignores `NO_SIDE_TOUCHIE` and slopes.
- **Death or spikes on the face:** check `touchesDeath` at the cling point.
- **Ceilings and overhangs:** a kick arc that hits a solid fails.
- **Storm:** a full push during WALL_CLING sends the Met to BLOWN_AWAY. Shelter seeking runs only on the ground.
- **Charged hit mid-kick:** `onChargedHit` does nothing to a helmetless Met.
- **Infinite loops:** the kick cap and the 2 s JUMPING cap prevent them.
- **Gravity flip mid-cling:** fall back to JUMPING.
- **Low FPS:** the planner steps at `fixedStep`, while the cling timer counts frame delta, so the cling can end one
  physics step late.
- **`holdOnGround` / HoldSpeedIntoGround:** skipped in the air. FEET already touches wall faces (see the comment at
  `rising()`). WALL_CLING must not be read as a landing.
- **Wall-face ground gravity (open bug, from the pit-jump fix agent):** while the feet touch a wall face, the Met
  gets ground gravity (1.5 instead of 37.5). It rises higher than planned and slides down slowly. The 078o session
  recommended a fix; the owner has not decided yet.
- **Player standing on top:** no rule today; check it in a play test.
- **Culling:** off-screen culling runs only in BLOWN_AWAY.
- **Existing tests:** MetJumpTest, MetMovementTest, MetGravityTest, MetBlownAwayTest and JumpPlannerTest can break
  once the SIDE fixtures exist. `MetRig.kt` needs side contact rules.

## Cost

- Met.kt: about +150 lines. JumpPlanner: about +60 lines. Tests: about 300 lines (kick velocity in 4 directions, a
  2-kick chain in a shaft, the kick cap, ice refusal, no carry by a moving block while running, planner arcs).
- **Art:** the Met atlas (`assets/sprites/frames/Enemies1/Met/`) has no cling or kick frame. Needed: a 1-frame
  `NoHelmetWallCling` and maybe a 2-frame kick, for the plain and the Snow Met.
- **Risk:** the new SIDE fixtures change contacts in every Met state.

## Open questions for the owner (with the recommendation)

1. Helmetless only? Recommended: yes.
2. Kicks before it must land? Recommended: 2.
3. Kicks in BLOWN_AWAY? Recommended: later, as a separate change.
4. Which item and branch? Recommended: a new item, started after 078o merges.
