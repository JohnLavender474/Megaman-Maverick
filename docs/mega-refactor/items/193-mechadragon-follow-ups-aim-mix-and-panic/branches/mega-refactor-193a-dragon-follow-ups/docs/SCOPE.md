# Scope: mega-refactor-193a-dragon-follow-ups

What this branch changes and why, and its contract. This is Claude's record. The owner approves the brief, not this
file. If the scope changes later, update this file and the brief, and ask the owner again.

- Status: approved
- Approved: 2026-12-01 (D1 high lane only, D2 new strip `charge_fire`)

## Goal

The `MechaDragon` mini-boss fight gets a volley aim mix, a charge with a tell, and a panic attack: a charge that spits
fireballs one at a time. The fireball art snaps to the nearest NES colors, and `Bosses1` is repacked without the old
`MechaDragon/...` regions.

Changed 2026-12-01 (owner, after the art preview round): the strict NES palette pass is dropped (`NOTES.md`,
"Decisions"). Items 5, 6 and 7 and the art check below follow the new rule.

## Item

`193` (#426), the only branch. From `ITEM.md`:

- Fight: the volley aim mix (item `077` style), a high-lane charge with a tell, and a panic phase. `188b` built and
  reverted them with the ground half; its `NOTES.md` and history hold that work.
- Art: a strict NES palette pass on the `MechaDragon` art (open question of `188a`).
- Atlas: repack `Bosses1` so that it drops the old, unused `MechaDragon/...` regions.

Owner decisions (2026-12-01, `ITEM.md`): merge directly into `master`; the panic attack is a charge with fire, "one
[fireball] at a time during this attack instead of a volley"; a strict NES pass by a Fable art agent with a preview
round first; the play checks use the live `INFERNO_MAN` room (gap of `O4-R2` accepted).

## Current state

`master` at `1abceccdd`, 2026-12-01.

- `MechaDragon.kt` (799 lines): states `INIT`, `HOVER_IN_PLACE`, `FLY_TO_TARGET`, `CHARGE_TO_OTHER_SIDE`,
  `TURNING_AROUND` on `EnumStateMachineBuilder` (`MechaDragon.kt:633`). After each hover that does not charge, the
  charge chance rises by 35 (`:657`); `shouldChargeToOtherSide()` rolls it (`:712`).
- Volley (`spitFireballs`, `:725`): 1, 2 or 3 `SpitFireball`s by health (> 50%, > 25%, else), all aimed at the
  player's current center, clamped to ±75° around the facing side; ball 2 and 3 at ±11.25° (`SUBSEQUENT_FIRE_ANGLE_DIFF`).
  `SpitFireball` snaps its flight to 11.25° steps (`SpitFireball.kt:98`).
- Charge (`:423`): `BEGIN` flies to the target's y; `CONTINUE` waits 1 to 2 s (`beginChargeDelay`, longer at low
  health) with zero velocity, then flies at 8 tiles/s to a random charge target of the other side; `END` waits 0.1 s.
  The wait has no tell: the animation is `charging` for the whole state (`:610`).
- Map (`InfernoMan_16x14_v3.tmx`): 2 charge lanes per side, `ChargeTarget1` (Tiled y 1344, the upper lane) and
  `ChargeTarget2` (y 1408, 2 tiles lower; raised by 3 tiles in `188b` so the feet clear the floor).
- `OrbAim` (`entities/bosses/bigassmaverickrobot/OrbAim.kt`): `LEAD`, `CURRENT`, `NEAR`, `WIDE`, with 4 callers. Item
  `158` (#198) plans to move it to a shared helper.
- `188b` reverted code (commit `9d0b6d3e9`, PR #37 head): aim mix `CURRENT`, `LEAD`, `NEAR` per ball with lead 1 s;
  high lane = the charge target with the greatest y; tell = the fast `charging` wing beat, a drift back at 0.5 tile/s
  and the roar; panic at ≤ 25% health once, after `INIT`: the roar, tells × 0.8. Reason for the high lane (`188a`
  ideation): "the low charge lane may be undodgeable"; that was before the low lane moved up.
- Art: `frames/MechaDragon/MechaDragon/` (8 strips, 128x144 per cell) and `frames/MechaDragon/SpitFireball/` (5
  drawings), atlas `MechaDragon` (`TextureAsset.MECHA_DRAGON`). The strips use only NES master colors (9 or 10
  each); in `fly`, 333 of 872 8x8 areas hold more than 3 colors, so the art breaks the 2-sprite-palette rule
  (`docs/ways-of-working/art.md`). The fireball drawings use 4 colors that are not NES colors (`B21030`, `E35100`,
  `FFA200`, `FFF392`). Scripts: `temp/193-scan/palette.py` (main checkout).
- `Bosses1`: 99 regions on 2 pages. The 91 regions of the other bosses equal their frames in `frames/Bosses1/` (the
  drift that `188b` saw is gone); the 8 `MechaDragon/...` regions have no frame and no reader. Script:
  `temp/193-scan/compare_bosses1.py` (main checkout). TexturePacker is installed.
- Credits: `README.md` "Inferno Dragon and its fireball" names Ansimuz and Claude Fable 5.2; it already fits the
  recolor.

## In scope

1. **Volley aim mix.** Ball 1 `CURRENT`, ball 2 `LEAD` (1 s), ball 3 `NEAR`, through `OrbAim` as is; the ±75° clamp
   stays. With 1 ball (health > 50%) the volley is as on `master`.
2. **Charge tell.** During the `CONTINUE` wait: the fast `charging` wing beat, a drift back at 0.5 tile/s, the roar
   once. The wait times stay.
3. **Charge lane** (owner, D1, 2026-12-01): high lane only: the charge target with the greatest y on the other side
   (`ChargeTarget1`). The `ChargeTarget2` objects stay in the map, unused.
4. **Panic** (health ≤ 25%, entered once, after `INIT`): the roar as the signal; from then each charge is a **fire
   charge**: while it flies across, the dragon spits one `SpitFireball` at a time, aimed at the player (`CURRENT`,
   clamped to the side it faces), on a fixed gap (first value 0.35 s, 0.25 s hard; set at the play test). Charge
   tells × 0.8. The volley and the hover do not change in panic (the volley is already 3 balls).
5. **Fire charge art** (owner, D2, 2026-12-01): a new strip `charge_fire` (the charging wing beat with the mouth open), drawn by the art
   agent in the dragon's existing colors. The fireball spawns at the mouth of this strip.
6. **Nearest NES colors** (owner, 2026-12-01, replaces the strict pass): each color snaps to its nearest NES master
   color; no limit on colors per area or palettes. The 8 dragon strips already meet it and do not change. The 5
   fireball drawings snap their 4 colors (map in `NOTES.md`). Shapes and pixel places stay.
7. **Atlases:** repack `MechaDragon` (the snapped fireball and `charge_fire`) and `Bosses1` (drops the 8 old
   regions) with TexturePacker `Basic`; a script checks that every unchanged region keeps its name and pixels.
8. **Tests:** the fight rules (aim per ball, panic entry once, fire charge spits one ball per gap and none outside
   panic, the lane choice) and `MechaDragonAtlasTest` for the new strip.

## Out of scope

- The ground half of the fight (land, breath, stomp, takeoff), and the unused ground strips and flame puff in the
  `MechaDragon` atlas (removed: no; they stay as `188b` left them).
- Item `158` (a shared lead-aim helper): `MechaDragon` becomes a 5th caller of `OrbAim` as is.
- Hard rows for the charge wait (as on `master`, the same in both modes).
- A test-map room (owner, 2026-12-01).

## New API and its first caller

| API | First caller |
|---|---|
| `MechaDragon` private state: `panic`, the fire-charge timer | `MechaDragon` update |

No new public type, no new `ConstKeys`, no new `TextureAsset`.

## Affected areas and risks

- `MechaDragon.kt` (charge, volley, update); `MechaDragon` and `Bosses1` atlases and frames; tests in
  `core/src/test/.../entities/bosses/`.
- Fire charge fairness: one ball every 0.35 s at 8 tiles/s gives about 5 to 6 balls per crossing. Tuned at the
  play test.
- `077k` (#427, active) recolors the Reactor Monkey frames, which are in `Bosses1`. Both branches repack
  `Bosses1`, so the second to merge must take `master` and repack again (the frames folder is the source; the atlas
  files are generated).
- `charge_fire` must match the style of the other strips; the owner sees a compare sheet and a GIF first.

## Overlap with other branches

- `077k` (#427): `Bosses1` atlas (see risks). No other active branch touches `MechaDragon`, `SpitFireball` or the
  `MechaDragon` atlas (checked 2026-12-01).

## Objective check

| Rule | Effect | Note |
|------|--------|------|
| `O1-R3` No new fragile order | no effect | Panic is a flag checked in the update. |
| `O1-R4` Typed state | no effect | Private fields, no property keys. |
| `O1-R5` Code only with a production caller | no effect | No new public API. |
| `O2-R2` Seeded random | no effect | `OrbAim.NEAR` and the target picks use `services.random`. |
| `O2-R5` No logic assumes one player | waiting | `targetPlayer` as today (item `112`). |
| `O2-R7` Gameplay not from rendering | no effect | The spit point and timing come from the state timer, not the drawn frame. |
| `O5-R1` No per-frame allocation | no effect | Pooled vectors (`GameObjectPools`) as in `spitFireballs`. |
| `O6-R1` CI passes | waiting | PR CI. |
| `O6-R2` Named checks | helps | Fight rule tests. |
| `O4-R1` Mechanics from Tiled | no effect | Map points as today. |
| `O4-R2` Test room | conflict, accepted | Owner, 2026-12-01: live room; gap row in `O4` at the merge. |
| `O4-R3` Patterns as states | waiting | The fire charge is a sub-step of `CHARGE_TO_OTHER_SIDE` (after `015`). |

## Open questions

- None.

# Contract

## Automated checks

- [ ] `./gradlew engine:test` passes.
- [ ] `./gradlew core:test` passes, with the new fight tests and `MechaDragonAtlasTest`.
- [ ] `./gradlew core:smokeTest` passes.
- [ ] `./gradlew lwjgl3:jar` builds; `detektMain core:verifyRandomRule` pass.
- [ ] Atlas check script: every unchanged region of `MechaDragon` and `Bosses1` keeps its name and pixels; the 8 old
  `MechaDragon/...` regions are gone from `Bosses1`.
- [ ] Art check script (`temp/193a-art/check.py`, default mode): NES colors only; alpha 0 or 255; sizes and alpha
  masks as before (fireball).
- [ ] The review before the play test finds that every manual check compiles, launches and runs as written. No game
  launch.

## Manual playthrough

From the worktree. `room8` is the room above the dragon room (it holds player spawn `4`); drop through the floor hole.

1. `./run-mega-man-maverick-alpha.sh --level INFERNO_MAN --room room8 --heartTanks all --healthTanks all`: the
   fireball colors and the `charge_fire` pose; the charge tell (wing beat, drift back, roar); the volley at 2 and 3 balls has one ball on
   you, one ahead of you, one near you; at ≤ 25% the roar, then each charge spits fireballs one at a time.
2. Same command with `--difficulty hard`: the fire charge spits faster.
3. Same command with `--weapons FRIGID_SHOT --debugShapes`: freeze the dragon during a fire charge: it stops
   spitting, and goes on after the thaw.

## Behaviors to check

- The mini-boss flow: no bar, no world freeze, no boss music, the exit gate opens on defeat.

## Intended changes

- The volley aim mix, the charge tell, the high charge lane only, the panic fire charge.
- The fireball colors (nearest NES colors); the new `charge_fire` pose. The charge flight to the lane height plays
  `fly` (was `charging`).
- `Bosses1` loses the 8 unused `MechaDragon/...` regions.
