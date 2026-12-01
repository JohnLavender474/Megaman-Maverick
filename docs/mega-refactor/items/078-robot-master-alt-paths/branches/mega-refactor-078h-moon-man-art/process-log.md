# Process log: mega-refactor-078h-moon-man-art

## Status

- State: active (PR open, waiting for the owner's review and play test)
- Ticket: #236
- Goal: Moon Man art make-over: a new lunar rock set in the existing tile slots and a layered parallax space background; since 2026-11-30 also the `MoonHead` mini-boss art and fight rework (owner).
- Done: tileset, scattered rock in `MoonMan_16x14_v5.tmx`, 5 background layers packed and wired (`Space` replaced in `Backgrounds6`; `MoonNebula`, `MoonSky`, `MoonComets`, `MoonRidge` in the new atlas `Backgrounds14`), README credits.
- Next: owner review on the PR; play test of the stage; check the ridge layer in the tall shafts; repack `Backgrounds14` with TexturePacker on a laptop (optional).
- Blocked: Gradle checks could not run in the cloud session (see the entry of 2026-11-25); the CI of the PR is the automated check.

## Entries

## 2026-11-25

- Branch cut from `master` (`a5e61cd`) in `.worktrees/mega-refactor-078h-moon-man-art/`. It started as `art-moon-man-redraw` and was renamed to the `078h` convention the same day, once tied to item `078`.
- One Fable 5.2 art agent (owner asked for Fable by name) did the first pass. Result: `check.py` passes (2 px grid, NES palette, 3 colors + backdrop per area, at most 4 palettes on a screen); only `assets/tiled_maps/png/MoonManTiles.png` changed in git. Nothing wired in code yet.
- Docs: item `078` `ITEM.md` gained the Moon Man art entry; `SCOPE.md`, `NOTES.md` and `TODO.md` written for this branch. No `BRIEF.src.html` yet (the owner has not approved a scope).
- Owner, 2026-11-25: the original tileset is by SamuelX4; the original background is by Capcom, with no credit needed because the new background is original. `NOTES.md` and `SCOPE.md` updated.
- Owner (from the phone, Claude on the web): recommendations accepted. Tileset with the gap rows of tiles 10-12 filled; the rock tiles scattered in the map by `temp/moon-man-redraw/scatter_map.py` (seed 78, 3496 tiles, unflipped only; block objects unchanged); ridge layer kept for the play test.
- Packing: TexturePacker is not installed in the cloud session. `Space` is a same-size image, so it replaces the old region in place in `Backgrounds6.png` (no region moved; the 11 other regions are byte-equal) and in `frames/Backgrounds6/Space.png`. The 4 new layers are in a new atlas `Backgrounds14` (`frames/Backgrounds14/`, `texture_packer/Backgrounds14.tps`, `TextureAsset.BACKGROUNDS_14`); its page and `.txt` were made by a script (512x758, regions at 2 px spacing, no rotation), not by TexturePacker.
- Wiring: new `Background` subclasses `MoonNebula`, `MoonSky`, `MoonComets`, `MoonRidge` (rows and columns sized to the parallax travel of the map, not 100x100), registered in `BackgroundLayerBuilder`; 4 marker objects next to `Space` in the `backgrounds` layer. `Space` parallax 0.1 -> 0.02 and twinkle 0.25 s -> 0.5 s.
- Checks: `check.py` passes on the final art. Not run: `./gradlew` (the proxy blocks `services.gradle.org`, so the wrapper cannot download Gradle), so no compile, no tests, no smoke test, no game launch. The new classes are copies of the pattern of `DesertCanyon`, `SunriseHills` and `Space`.

## 2026-11-29

- Merged `origin/master` into the branch (one conflict in the status block of this file, kept both lines). CI is the automated check.
- Review before the play test: one Sonnet agent. No bug. Findings: `--room room3` has no player spawn (the level start throws), so the checks use `room2` and walk up into `room3`; KDoc lines in the 4 new `Moon*` classes (`docs/CODE_STYLE.md`: no comments) removed; their imports sorted. Open for the owner: the `Space` parallax (0.1 -> 0.02) and twinkle (0.25 s -> 0.5 s) change is named in the PR, but it is not art pixels.

## 2026-11-30

- Rounds 5-7 with the owner (decisions in `docs/NOTES.md`): `MoonHead` traced again from the original sheet; tumbling `Asteroid` variants that form in the mouth; defeat break into 8 `FallingPiece`s with an explosion burst; fight rework (attack choice by position, spread, slam with stun and falling asteroids from 6 `FallSpawn` map objects, phase 2 at 15 HP with the `blood_moon` palette). Art by 3 fresh Claude Fable 5.2 agents. The attack tells were built and then removed on the owner's request.
- Side work, merged or filed on `master`: `fix/stepped-ratio` (#398, the shared `Float.stepped`); `CODE_STYLE.md` rules (session state, shared helpers, boolean names, `OwnedArray` for kept lists); tickets #399 (shared `hardMode`) and #400 (one fixed `CullablesComponent` for `FallingPiece`).
- Owner play tests passed (rounds 5-7 and the slam, hit circle, piece speed and defeat fixes).
- Final pass (`gameplay.md`): `MoonHeadTest` (41 cases, with `MoonHeadRig`) and new `FallingPieceTest` cases cover every `TEST-DEBT.md` rule; 27 mutation checks in 5 runs, each failed a case. The volley count was written as 3/5; the code fires 2/4 as before round 5; the owner kept 2/4.
- Automated checks: `engine:test core:test core:smokeTest detektMain core:verifyRandomRule` passed (4396 tests, 0 failures); `lwjgl3:jar` builds; PR CI green on `74c1a71e1`.
- Art check: the cloud-session `temp/moon-man-redraw/check.py` is not on this laptop. `temp/078h-final-pass/check_art.py` checks the same rules on the tileset and the 5 layers (NES palette, 2 px grid on the tileset, 3 colors + transparency per 8x8 area): 0 fails. The per-screen palette count was not checked again. Tileset: same size; the transparency mask differs only in tiles 10-12 (gap rows filled, owner 2026-11-25) and 55 (excepted).
- README: the Moon Head credit gets the Claude Fable 5.2 line.
- `SCOPE.md`: scope, contract and intended changes extended with the fight rework.
- Review before merge (one Opus agent, read-only, range `4315fd34b..HEAD`): 2 bugs, 2 style, 2 nits.
  - Bug: the slam asteroids outlived the defeat. Owner chose "removed only": the head keeps them and destroys them at its defeat; they stay ownerless. Accepted edge case (a reused pooled asteroid) has a `TODO` and a `TODO.md` line.
  - Bug: a drop to 15 HP during `AWAKEN` restarted the sweep. Phase 2 now starts outside the `AWAKEN` and `CRUMBLE` strips.
  - Style: companion arrays walked by index; blank lines removed in `onSpawn`. Nit: a clear error for a bad `fall_spawn_*` value. Nit not done: every `FallingPiece` adds a listener (no effect; #400 removes it).
  - New tests for both bugs; one mutation run (both fixes removed) failed exactly those 2 cases.
- Checks after the fixes: `engine:test core:test core:smokeTest detektMain core:verifyRandomRule lwjgl3:jar` passed (4398 tests, 0 failures).
- Play rechecks of the 2 review fixes: replaced by their unit tests and the mutation run (owner accepted the recommendation, 2026-11-30; new rule in `docs/ways-of-working/gameplay.md` on `master`). Open before merge: the owner's report on the whole stage and the hard-mode fight.
- Moon jitter (owner report): a read-only scan found 1-screen-px steps of the slow layers (`Nearest` filter), not a lerp problem. `MoonSky` 0.05 -> 0.1 and `MoonNebula` 0.04 -> 0.08; the owner's play test passed.
- Owner: the play test of the whole stage passed; Moon Man's in-game palette matches the live level-select mugshot (scan; no revert).
- Merged `origin/master` (077i) into the branch. Conflicts resolved: `README.md` (kept both the Moon Head and the Reactor Monkey credits), `Projectiles1.png`/`.txt` (repacked with TexturePacker from the merged frames; every region of both sides exists and equals its frame file). Checks after the merge: `engine:test core:test core:smokeTest detektMain core:verifyRandomRule lwjgl3:jar` passed (4494 tests, 0 failures).
