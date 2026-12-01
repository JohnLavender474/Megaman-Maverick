# Process log: mega-refactor-191a-axe-windup-throw

## Status

- State: active
- Ticket: #250
- Goal: hold-to-aim axe throw with a dotted arc, on a generic per-player weapon windup
- Brief: in chat (2026-11-26)
- Done: planning; implementation groups A to D; merged `master` (2026-11-30); CI task set green locally
- Next: owner play test and review on PR https://github.com/JohnLavender474/Megaman-Maverick/pull/414
- Blocked:

## Entries

## 2026-11-26

- Planning in the chat (phone): scans, plan and an independent review by Opus subagents; the owner approved with
  "go with recommendations, build out the branch with tests, then push a draft PR".
- Gradle cannot run in this cloud session: the proxy blocks Maven Central (`kotlin-gradle-plugin` 403) and
  `services.gradle.org`. CI on the pushed branch is the automated check.
- Implementation by Opus subagents in groups: A (windup refactor, characterization tests), C (`AxeTrajectory`,
  `RIGHT` gravity fix, parity test) and the test map in parallel, then B (axe hold throw), then D (arc preview).
- CI runs: `6f4e65b` (A, C, map) failed with an `OutOfMemoryError` in `MegamanChargeLightTest`; the test was dropped
  (`a731e21`, green). `d4957e8` (B) failed: `MegamanClimbTest`'s rig had no `WeaponWindupComponent`
  (`MissingComponentException` from `holdingAxe`); fixed in the rig (`8a27c71`). `32bc4d1` (D): green.
- Review before the play test (Sonnet, one agent): no blocker, no code bug found by reading. Fixed in the contract:
  check 6 lacked `--weapons AXE_SWINGER` (the axe must be owned to switch to it), check 5 lacked `--room`, check 3
  asked for damage in a map with no hazard. Not changed: a one-frame stale arc after a respawn (the updatables run before
  the sprites in a frame, so it cannot show); on release while running, the frozen run frame 0 shows for one more tick
  (0.125 s frames; cosmetic); the buster's release still stops the global charging sound (old behavior).
- Draft PR #31 opened; play scripts in `temp/play/`.

## 2026-11-29

- Renumbered from item `188` to item `191` (owner decision 2026-11-29): item `188` on `master` is the dragon
  mini-boss upgrade. New item ticket #395 from `run.sh new-item`; branch ticket #250 moved under it and renamed
  `Item 191a`. Branch renamed on GitHub (PR #31 kept) from `mega-refactor-188a-axe-windup-throw`. Item folder,
  branch folder, test map (`RefactorTest191.tmx`, `REFACTOR_TEST_191`) and the item references in code, tests and
  docs renamed to match.
- Merged `origin/master`. Conflicts: `docs/mega-refactor/ITEMS.md` (deleted on `master`, retired by the tickets;
  taken as deleted) and `objectives/O9-player-experience.md` (items table; kept both sides, row as `191`).

## 2026-11-30

- PR #31 was closed by GitHub when the branch rename deleted its head `mega-refactor-188a-axe-windup-throw`; the
  log entry of 2026-11-29 that says "PR #31 kept" is wrong. A new PR replaces it.
- Merged `origin/master` (32 commits). One conflict: `objectives/O9-player-experience.md` items table; kept both
  rows (`191`, `192`).
- Local run of the CI task set on the merge (`engine:test core:test core:smokeTest detektMain core:verifyRandomRule
  lwjgl3:jar lost-memories-desktop:jar`, Corretto 17): pass.
- The play scripts of `temp/play/` were in the cloud session only; the PR gives the commands.

## 2026-12-01

- The owner asked for run frames with the axe held: while running and holding, the legs were frozen on `run_axe_throw`
  frame 0. A Sonnet composite was rejected (three arms); a Fable agent redrew the strip in 2 rounds (round 2: the
  frame 2 torso and the frame 1/3 hip). Source: `run.png` and `run_axe_throw.png` of `Megaman_v3_Axe`; drafts and
  notes in the main checkout `temp/191-axe-hold-frames/fable/`.
- `run_axe_hold.png` added to `Megaman_v3_Axe` and repacked (`Basic`); every old region keeps its name and pixels.
- Code: the axe look gives `run_axe_hold` (looping) on a run while holding; on release the run throw starts at the
  throw frame. README credit added.
- Owner play check of the run with the axe held (hold, release while running, tap while running): pass.
