# Notes: mega-refactor-183d-gravity-turn-flash

## Decisions

- 2026-11-24 (owner, option A, replaces brief D1 and D2): each trigger keeps its own whirl spawn and chooses its
  skin (the `lab` switches of Wily 3 keep `lab`). The whirl spawns at each live player with a delay equal to the
  hold before the turn, so it shows from full white. `GravityChange` zones get a whirl spawn too. Rejected: a
  `whirlSkin` on `WorldGravity` (owner: an animation detail does not belong on physics state).
- 2026-11-24 (Claude): the turn window lives in the engine `CameraRotation` (holds before and after), so the 35
  readers of `rotating` and the `END_GAME_CAM_ROTATION` callback freeze for the whole sequence with no change; the
  flash only reads the window.

## Overlap with other branches

- 2026-11-24: no overlap. `178b` changes `engine/.../pathfinding/`; `078f`, `060k` are docs or art; the `fix/`
  worktrees touch `MegamanMaverickGame.kt` (`fix/auto-perf-freeze`, not the rotation callback) and `MagmaMeteor.kt`
  (`fix/projectiles-ignore-death`, not touched here).
