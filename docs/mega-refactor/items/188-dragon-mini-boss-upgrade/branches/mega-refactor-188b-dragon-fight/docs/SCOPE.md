# Scope: mega-refactor-188b-dragon-fight

What this branch changes and why, and its contract. This is Claude's record. If the scope changes later, update this
file.

- Status: approved, then narrowed by the owner after the play test (2026-11-30): legs art only, the fight as on
  `master`. The first scope (ground states, new attacks, panic) was built and then reverted; the record is in
  `NOTES.md` "Decisions" and in `process-log.md`.
- Approved: 2026-11-26; narrowed: 2026-11-30

## Goal

Put the `188a` legs art into the game. The `MechaDragon` fight stays as on `master` (moves, timings, states, odds,
projectiles, damage, health thresholds, the gate and defeat flow). The player sees legs on every pose, and nothing
else changes.

Owner, 2026-11-30: "get rid of the 'land on the ground' state too. The fight goes the same way as it did before this
branch; only diff is now he has legs."

## Item

`188` Dragon mini-boss upgrade (legs and new attacks), branch `188b`. The `ITEM.md` split says "`188b` (code): the
new states and attacks in `MechaDragon.kt` and its fight plan, with the new frames wired in." The owner moved the new
states and attacks out of this branch; `ITEM.md` is changed on `master`, not on the branch.

## Current state (`master`)

- `MechaDragon.kt`: states `INIT`, `HOVER_IN_PLACE`, `FLY_TO_TARGET`, `CHARGE_TO_OTHER_SIDE`, `TURNING_AROUND`.
  8x8-tile sprite centered on the body; `fire1` cut as `AnimationDef(4, 4)`; regions from `Bosses1`.
- The `188a` airborne strips are 128x144 art px per cell (2 game px per art px: 8x9 tiles); `fire1` is 5x2 cells.
  The top edge of the art is at the same place as the old 8x8 art over the body center (art row 64 is the body
  center).

## In scope

- New atlas `MechaDragon` (`TextureAsset.MECHA_DRAGON`, `sprite_sheets/MechaDragon.txt/.png`,
  `texture_packer/MechaDragon.tps`), frames in `assets/sprites/frames/MechaDragon/`. The `Bosses1.tps` entries of the
  moved files are removed; the packed `Bosses1` atlas keeps its old, unused `MechaDragon/...` regions until a repack.
- `MechaDragon.kt` equal to `master` except the art wiring: the regions from `TextureAsset.MECHA_DRAGON`, `fire1` cut
  as `AnimationDef(2, 5)`, the sprite 8x9 tiles with its bottom 5 tiles under the body center (the top edge as
  before).
- `MechaDragonAtlasTest`: every frame strip against its atlas region.
- README credits: the Inferno Dragon entry with the original and the update.

## Out of scope

- Any fight change: the ground states, the stomp, the breath, the chomp, the drips, the aim mix, the high-lane charge
  and tell, panic, the hard rows, damage entries, map points.
- Removing or repacking the art that is now unused (listed in `NOTES.md`).
- Hit boxes: the drawn body does not move, so the `master` fixtures stay. The dangling legs have no fixture.

## New API and its first caller

| API | First caller |
|---|---|
| `TextureAsset.MECHA_DRAGON` | `MechaDragon.init` |

## Affected areas and risks

- The sprite placement changes from centered 8x8 to 8x9 with the bottom 5 tiles under the center. Risk: the body
  drawn a few pixels off its fixtures.
- The code was not compiled locally (the owner play-tests this worktree); CI is the compile.

## Overlap with other branches

`188a` (parent of this branch, art only). No other active branch touches `MechaDragon` (checked 2026-11-26).

## Objective check

| Rule | Effect | Note |
|------|--------|------|
| `O1-R5` Code only with a production caller | no effect | One new enum entry, with its caller. |
| `O5-R1` No per-frame allocation | no effect | The sprite placement allocates nothing. |
| `O6-R1` CI passes | waiting | CI of the PR is the check. |
| `O6-R2` Named checks | helps | `MechaDragonAtlasTest`. |

## Open questions

- None.

# Contract

## Automated checks

- [ ] `./gradlew engine:test` passes.
- [ ] `./gradlew core:test` passes, with `MechaDragonAtlasTest`.
- [ ] `./gradlew core:smokeTest` passes (`MechaDragon` finds every region in the real atlas).
- [ ] `./gradlew lwjgl3:jar` builds; `detektMain core:verifyRandomRule` pass.
- [ ] No game launch.

## Manual playthrough

From the worktree. `room8` is the room above the dragon room (it holds player spawn `4`); drop through the floor hole.

1. `./run-mega-man-maverick-alpha.sh --level INFERNO_MAN --room room8 --heartTanks all --healthTanks all`: the
   dragon has legs in every pose (fly in, hover, volley, turn, charge), and they look right. The fight is the same
   as before: hover and volleys, charges to the other side, the gate opens on defeat.
2. `./run-mega-man-maverick-alpha.sh --level INFERNO_MAN --room room8 --heartTanks all --healthTanks all --difficulty hard`:
   the hard fight as before (faster volleys), with legs.
3. `./run-mega-man-maverick-alpha.sh --level INFERNO_MAN --room room8 --heartTanks all --healthTanks all --weapons FRIGID_SHOT --debugShapes`:
   control: freeze the dragon with Frigid Shot: the frozen pose has legs and lines up with the hit boxes
   (`--debugShapes`), then it goes on as before. The defeat pose has legs and fades out as before.

## Behaviors to check

- The mini-boss flow: no bar, no world freeze, no boss music, the exit gate opens on defeat (`FightTest` covers the
  plan).

## Intended changes

- Legs on every pose; the sprite is 8x9 tiles (top edge as before).
- `fire1` plays its 10 cells (5x2); it shows for the same 1 s fire time as before.
