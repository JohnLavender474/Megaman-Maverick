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

## Open for the brief at implementation start

- The helmeted `Met` during a cling and a kick: does the helmet shield it, and which pose does it show?
- The art list: cling (and maybe kick) frames for the helmeted and the helmetless `Met`, plain and Snow.
- The planner's look-ahead depth and its cost per plan.
- The wall-face ground gravity bug from 078o (1.5 instead of 37.5 while the feet touch a wall face): the owner has
  not decided yet.

## Related

- #379: a desperate `Met` at a pit shows `NoHelmetRun` for 1 frame (open).
