# Process log: mega-refactor-188b-dragon-fight

## Status

- State: active
- Goal: MechaDragon fight code: legs, standing sweeping flame breath, stomp landing and takeoff, chin chomp, aimed volley, high-lane charge, panic return sweep; atlas and credits for the 188a art; tests.
- Done: implementation (atlas, map points, `MechaDragon` moves, `MechaDragonFlame`, damage entries, tests, credits); branch folder created inside this branch (stacked on `mega-refactor-188a-dragon-moves-art`, which holds the art); `ITEMS.md` row and the item `ITEM.md` branch list are added on `master` at the merge.
- Next: owner play test (checks 1 to 3, `temp/play/`) and the review of PR #37 (with #36).
- Blocked: no.

## Entries

Add one dated entry for each work session. Put the newest entry at the bottom.

## 2026-11-26

- Started from `mega-refactor-188a-dragon-moves-art` (PR #36) because the code needs its frames. Deviation from the process: the branch folder is created on this branch, not on `master`, because `master` is not pushed from this cloud session. 
- Implementation (agent): `SCOPE.md`, `PLAN.md`, `NOTES.md` written; all `PLAN.md` steps done. New atlas `MechaDragon`
  by script (`temp/dragon-code/make_atlas.py`, checked by `check_atlas.py`: 15 regions, pixel-equal, deterministic);
  frames moved to `frames/MechaDragon/`; `Bosses1.tps` entries removed. Map points 943/944 in
  `InfernoMan_16x14_v3.tmx`. Code: `mechadragon/` package (art, director, tuning, README), `MechaDragonFlame`,
  `MechaDragon` rewritten (land, breath, chomp, takeoff, aim mix, high lane, charge tell, panic, hard rows).
  `spawn-allocation-baseline.txt`: `MechaDragon.kt` removed (0 allocations in `onSpawn` now). Tests:
  `MechaDragonDirectorTest`, `MechaDragonArtTest`, `MechaDragonTuningTest`, `MechaDragonAtlasTest`,
  `MechaDragonFlameTest`. README credits updated.
- Gradle: one try of `./gradlew --daemon core:compileKotlin`; the wrapper download from `services.gradle.org` got a
  403 from the proxy. Not retried (git.md). Nothing compiled or ran here; CI is the check. No mutation checks run.

## 2026-11-30

- Laptop session. Worktree created; CI of the head commit `2cbbf6510` passed (`engine:test`, `core:test`,
  `core:smokeTest`, `lwjgl3:jar`, `detektMain`, `verifyRandomRule`).
- Review before the play test: one Sonnet agent, no game launch. No blocker; all 3 manual checks valid (`room8` holds
  spawn `4`; land targets 943/944 and their props resolve). Findings and actions:
  - Lava drips stayed live through the defeat fade: fixed (`destroyDrips()` on defeat).
  - Per-frame string for the sweep key (`O5-R1`): fixed (`SWEEP_KEYS`).
  - A freeze restarted the interrupted strip at cell 0 while the phase timer and head box went on: fixed (on the
    key change from `frozen`, the phase-timed strips seek to `phaseTimer.time`).
  - Local `sum()` duplicated the stdlib `sum()`: removed.
  - Check 1 text: balls 2 and 3 come only below 50% and 25% health; the first charge comes in the 2nd air cycle or
    later. Contract text updated. Check 3 adds `--debugShapes` and a freeze-during-move step.
  - Not changed: positional `false` in `requestToPlaySound` (same as old code); the double reverse of the takeoff
    durations (correct, and a change would move the timing); hard-mode `fire1` cut short (0.75 s against 1.0 s of
    cells) and 2 visual notes (hover target 3 legs below the ledge top, tail over the right gate) go to the play test.
- `./gradlew core:test core:smokeTest detektMain` pass after the fixes.

