# Process log: mega-refactor-185c-games-layout

## Status

- State: active
- Goal: layout `engine`, `core`, `games/mega-man-maverick`, `games/mega-man-x-lost-memories`; title seams; fully playable Lost Memories mock game; Maverick unchanged
- Done: plan steps 1 to 7 (code, docs, review before the play test)
- Next: owner play test (`temp/play/play-1.sh` to `play-11.sh`) and Diffity review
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

## 2026-11-24 (step 5, second wave: edge cuts)

- 4 edges cut in one code commit, with all module tests green before the move:
  `ITitleEntityRules.addBossDamage` (the boss table keeps the 4 damagers of X; `MaverickTitle` adds the other 13
  with the same values), `IGameTitle.presetBackgrounds` (`MaverickPresetBackgrounds`), the Explosion and
  Decoration `EntityFactories` factories registered by `MaverickTitle.registerEntityFactories` (shared call sites
  use `MegaEntityFactory.fetch(X::class)`; `MegaContactRulesTest` mocks `MegaEntityFactory`), and 4 Maverick bosses
  from `FightPlans` to `MaverickTitle.stageBossFightMusic` (null music, as before).
- Rescan: 43 more main files freed, moved with `git mv` in a commit with no content change. No test used them.
- Smoke coverage: 141 (core) + 318 (Maverick) + 10 (LM) = 469 entity classes, as before.
- Full check (`engine:test core:test core:smokeTest maverick-core:test maverick-core:smokeTest lost-memories-core:test
  lost-memories-core:smokeTest maverick-desktop:jar lost-memories-desktop:jar detektMain core:verifyRandomRule`):
  green. Tests: engine 782, core 2092, maverick-core 1005, lost-memories-core 1; smoke cases 163, 320, 12.
- Edges left and the recommendation: `docs/NOTES.md`, "Maverick content left in core".

## 2026-11-24 (main thread, waves)

- Waves: 1 (A1 levels and screens; B mock entities), 2 (C mock maps; A2 spawn names, fight music, audio keys, test
  roots; D title menu, level picker, level list), 3 (E layout move: 404 renames), 4 (E2 cut 4 edges, 43 more files;
  docs agent). Main thread: `canAlwaysExit` level hook (LM pause exit), import fix in 2 mock classes, README fixes.
- Review before the play test: 1 Sonnet agent. No blocking code finding. Fixed: check 9 room (`room4` has no spawn,
  now `room6`), check 11 wording (pause exit goes to the save screen, as on `master`), rooms for checks 2, 4, 10,
  a commented-out line in `MaverickTitle`, the `MockBouncePad` impulse 20 to 25 tiles/s (the bounce reached about
  4.8 tiles, the shaft ledges need about 6). Not changed: Kotlin lists in `LaunchOptionsResolver.parseNameOption`,
  the same pattern as the rest of that file (`parseEnumOption`, `nearestName`).
- Automated checks (full contract list): pass. Tests: `engine` 785, `core` 2255, `maverick-core` 1325,
  `lost-memories-core` 13 (test and smoke XML totals). After the 2 review edits: `maverick-core` and
  `lost-memories-core` compile.
- A2 left a wait loop (`until` with a full-command `pgrep` and `sleep`) that matched its own shell and ran for about
  1h47m after its report; stopped by PID. Owner request: a hook that blocks such loops, global and in the project
  (direct change on `master`).
- Play scripts: `temp/play/play-1.sh` to `play-11.sh`.
