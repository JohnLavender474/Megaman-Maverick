# Process log: mega-refactor-185c-games-layout

## Status

- State: active
- Goal: layout `engine`, `core`, `games/mega-man-maverick`, `games/mega-man-x-lost-memories`; title seams; fully playable Lost Memories mock game; Maverick unchanged
- Done:
- Next: planning (SCOPE.md, PLAN.md)
- Blocked: none

## Entries

Add one dated entry for each work session. Put the newest entry at the bottom.

## 2026-11-24

- Branch started. The owner asked to "go to town" with `/fan-out-agents` and `/go-with-recs`. No HTML brief (as `185a`): the owner accepted the recommendations; the decisions are in `docs/NOTES.md`.

## 2026-11-24 (step 5, layout move)

- Scan of the movable set: `temp/185c/movable.py` (imports, same-package names, TMX names of the shared maps). The
  4 hubs that kept most Maverick content in core were cut with title hooks first, in their own commit, with
  `core:test` green before the move: `IGameTitle.registerEntityFactories`, `ITitleEntityRules.addPlayerDamage`
  (through `MegaServices.titleEntityRules`), `IGameTitle.finalBossFightMusic` with a nullable
  `stageBossFightMusic`, and no default title in `MegamanMaverickGameParams`.
- `git mv` of 344 main files, 54 tests and `lwjgl3/` (a commit with no content change), then the build files.
- New Gradle projects `maverick-core` (`games/mega-man-maverick/core`) and `maverick-desktop`
  (`games/mega-man-maverick/desktop`). The Maverick tests see the `internal` members of `core` through
  `-Xfriend-paths`; main code of `maverick-core` needed 2 classes made public (`AnimationDef` fields,
  `BigAssMaverickRobotOrb.hidden` and `pop()`).
- Smoke coverage: entity classes before 459 (core) + 10 (LM); after 170 (core) + 289 (Maverick) + 10 (LM).
- What stays in core and why: `docs/NOTES.md`, "Maverick content left in core".
