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
- Kick chains work in shafts up to 4 tiles wide.

## After the second review (2026-12-23)

- A kick is planned again in each frame that slides down a wall face, not once per contact.
- No cling whose slide ends on a one-way platform or a slope.
- Gap jumps, and kicks from a step jump, need a target past the front of the `Met` (more than half a tile ahead).
  A `Met` beside the player at a ledge edge stops there; a `Met` in the same pit as the player does not kick out of it.
  Direct step jumps are unchanged.

## Related

- #379: a desperate `Met` at a pit shows `NoHelmetRun` for 1 frame (open).
