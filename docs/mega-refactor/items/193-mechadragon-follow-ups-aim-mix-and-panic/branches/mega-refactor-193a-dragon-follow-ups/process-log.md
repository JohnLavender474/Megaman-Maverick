# Process log: mega-refactor-193a-dragon-follow-ups

## Status

- State: active
- Ticket: #429
- Goal: MechaDragon volley aim mix, high-lane charge with a tell, a panic attack (charge with fire), the fireball
  snapped to the nearest NES colors, and a `Bosses1` repack.
- Brief: https://claude.ai/artifact/6KkE2T9PkcrFkjcC7jNzRL
- Done: planning (approved 2026-12-01); `PLAN.md` steps 1 to 6 (art, atlases, fight code, test spec).
- Next: `PLAN.md` step 7 (review before the play test).
- Blocked:

## Entries

Add one dated entry for each work session. Put the newest entry at the bottom.

## 2026-12-01

- Branch start on `master` (ticket #429, sub-issue of #426; item ticket set to `status:active`). Worktree
  `.worktrees/mega-refactor-193a-dragon-follow-ups/` from `master`.
- Scan facts for the scope: the `Bosses1` frames folder now matches the packed atlas (91 of 91 regions equal in their
  visible pixels, script `temp/193-scan/compare_bosses1.py` in the main checkout); only the 8 old `MechaDragon/...`
  regions have no frame. TexturePacker is installed (`/usr/bin/TexturePacker`). The dragon strips use only NES master
  colors; `fly` has 333 of 872 8x8 areas with more than 3 colors; the 5 `SpitFireball` drawings use 4 colors that are
  not NES colors (`temp/193-scan/palette.py`).
- Planning: `SCOPE.md`, brief (link above), questions D1 and D2 answered; `PLAN.md` written. Draft PR opened.
- Implementation session. Steps 4 and 5 in `MechaDragon.kt` (aim mix, charge tell, high lane, panic fire charge);
  `core:compileKotlin` passes. Step 1: a Fable art agent made 3 strict-palette options; the owner rejected all 3 and
  dropped the strict rule (nearest NES colors only; `NOTES.md`, "Decisions"); SCOPE, PLAN and the brief updated
  (brief republished, version 3). Step 2: a fresh Fable agent snapped the fireball and drew `charge_fire`. Step 3:
  both atlases repacked, region check passes. `check.py` now checks the strict rules only with `--strict`.
- The `ITEM.md` decision on the strict pass is out of date; copy the new decision from `NOTES.md` at the merge (the
  branch does not edit `ITEM.md`).
- `MechaDragonSpitTest` (on `master`) checked the old ±11.25° spread and failed in 6 cases; rewritten for the aim mix
  (count per health, aim limits, ball 2 = ball 1 at a still player, ball 2 leads a running player). Mutation check:
  ball 2 as `CURRENT` fails exactly the 2 lead cases. `core:test`, `core:smokeTest`, `detektMain` and
  `core:verifyRandomRule` pass. Step 6: `docs/TEST-DEBT.md` (11 rules).
