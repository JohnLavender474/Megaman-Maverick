# Plan: mega-refactor-193a-dragon-follow-ups

How to do the work in `SCOPE.md`. Art goes to Fable art agents (`docs/ways-of-working/art.md`: a fresh agent per
round); the main session keeps the code, the packing and the checks. Steps 4 and 5 do not need the new art and can
run while the owner looks at the art preview.

## Steps

### 1. Art preview round

- Changes: none in `assets/`. A Fable 5.2 art agent recolors `fly` cell 1 and the `SpitFireball` drawing `000` to the
  strict rule (NES master colors, at most 2 sprite palettes of 3 colors for the dragon, 3 colors per 8x8 area; the
  fireball in NES colors), with 2 to 3 palette options, in `temp/193a-art/preview/` (worktree).
- Check: the art check script (`temp/193a-art/check.py`: NES colors, colors per 8x8 area, palettes, alpha, sizes)
  passes on each option. The owner picks one option (question with the absolute image paths).
- Done: yes, 2026-12-01. The owner rejected all 3 options and dropped the strict rule: nearest NES colors only
  (`NOTES.md`, "Decisions"). `check.py` checks the strict rules only with `--strict`.

### 2. Full art pass

Changed 2026-12-01 after step 1: no palette change for the dragon strips.

- Changes: a fresh Fable agent snaps the 5 fireball drawings to the nearest NES colors (map in `NOTES.md`), and draws `charge_fire.png` (the `charging` wing beat, mouth open, same cell size and cell
  count as `charging`; the body and the legs stay where `charging` has them). It writes the mouth point of the new
  strip (art px) in the art notes.
- Check: `check.py` on every changed file; shapes unchanged (alpha masks equal to the old files, except
  `charge_fire`); a preview sheet and GIF in `temp/193a-art/` for the owner.
- Done: yes, 2026-12-01. `check.py` PASS on all 6 files; the fireball masks equal the old files. `charge_fire` =
  the `charging` cells with the open-mouth head of `fire1` cell 8 and a small mouth flame (A, B, C, A, B, C); 174 to
  178 px per cell differ from `charging`, all in the jaw box (94, 56)-(113, 73). Mouth point (108, 66) art px in
  every cell = (2.75, -0.125) tiles from the body center. Notes: `temp/193a-art/full/NOTES.md` (worktree).

### 3. Atlases

- Changes: repack `MechaDragon.tps` and `Bosses1.tps` with TexturePacker (`Basic`). `Bosses1` drops the 8
  `MechaDragon/...` regions. `MechaDragonAtlasTest` covers `charge_fire`.
- Check: a script compares each region with its frame (visible pixels); every region of the other bosses keeps its
  name and pixels; `core:test` (the `--tests` filter finds no Kotest tests: `core/src/test/CLAUDE.md`).
- Done: repack yes, 2026-12-01. `Bosses1` now fits on 1 page (`Bosses1-1.png` removed by TexturePacker): 91 of 91
  regions equal, the 8 `MechaDragon/...` regions gone. `MechaDragon`: 8 equal, 5 fireball regions changed,
  `charge_fire` new; every region equals its frame. Script: `temp/193a-atlas/compare.py` (worktree).

### 4. Aim mix, charge tell, high lane

- Changes: `MechaDragon.kt`: `spitFireballs` aims ball 1 `CURRENT`, ball 2 `LEAD` (1 s), ball 3 `NEAR` through
  `OrbAim.point` (arena = the `min`/`max` rectangle), the ±75° clamp stays; the charge `CONTINUE` wait plays the fast
  `charging` beat, drifts back at 0.5 tile/s and roars once; the charge target is the greatest-y target of the other
  side. A `TODO` at the `OrbAim` use for item `158`.
- Check: compile (`core:compileKotlin`); read against the `188b` version (`9d0b6d3e9`).
- Done: yes, 2026-12-01 (`core:compileKotlin` passes). The charge `BEGIN` flight plays `fly` (`NOTES.md`).

### 5. Panic and the fire charge

- Changes: `MechaDragon.kt`: `panic` set once when health ≤ 25% after `INIT` (roar); in panic the charge wait × 0.8
  and the `CONTINUE` flight spits one `SpitFireball` per gap (0.35 s, 0.25 s hard) from the `charge_fire` mouth,
  aimed `CURRENT` and clamped to the facing side; frozen pauses the gap; reset on spawn. Animation `charge_fire`
  while the fire charge flies.
- Check: compile; `core:smokeTest` finds `charge_fire`.
- Done: code yes, 2026-12-01 (compiles); the mouth point and `core:smokeTest` wait for `charge_fire` (step 2).

### 6. Spec for the tests

- Changes: `docs/TEST-DEBT.md`: one line per fight rule (aim per ball, panic once, fire gap, no fire outside panic,
  frozen pause, high lane). The tests come when the owner calls the moveset final (`docs/ways-of-working/gameplay.md`).
- Check: read back.
- Done: yes, 2026-12-01 (11 rules).

### 7. Review before the play test

- Changes: play scripts in `temp/play/`; process log.
- Check: the full automated checks of the contract; one Sonnet review agent (diff, contract, "do not launch the
  game"); then mark the PR ready.
- Done: yes, 2026-12-01. All automated checks pass; one Sonnet review: no bug, all 3 play checks OK (process log).

### 8. Tests for the final moveset

- Changes: fight tests in `core/src/test/.../entities/bosses/` from `TEST-DEBT.md`, with batched mutation checks.
- Check: `core:test`; each new test fails on a broken copy of its rule.
- Done: no
