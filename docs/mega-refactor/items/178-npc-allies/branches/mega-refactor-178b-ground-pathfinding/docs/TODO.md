# TODO: mega-refactor-178b-ground-pathfinding

## Tasks

Loose tasks that are not steps in `PLAN.md`.

## Backlog candidates

Ideas found during this branch that are out of scope. When the branch merges, make each one a
new item on `master` (a row in `ITEMS.md` and a folder in `items/`).

- One ground graph per level, built for Megaman's move profile. A bot character with other values needs one graph per
  profile.
- Blocks with `spawn_room` or `cull_room` are always in the ground graph, also when their room is not current (fold
  into `178k`).
- With an unreachable goal, A* visits every reachable node on each search interval. Look at the `--diagnostics`
  entry `GroundPathStrategy` after the play test.
- The path brain and the ground graph assume gravity `UP` (feet point, rows). Other gravity directions need their own
  reading.

## Bug candidates

Bugs found during this branch. File each one in the bug tracker (see `CLAUDE.md`).
