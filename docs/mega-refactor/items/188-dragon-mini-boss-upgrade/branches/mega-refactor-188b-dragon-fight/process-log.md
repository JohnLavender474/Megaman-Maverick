# Process log: mega-refactor-188b-dragon-fight

## Status

- State: active
- Goal: MechaDragon legs art in the game; the fight stays as on `master` (owner, 2026-11-30). Atlas, credits, atlas test.
- Done: atlas and art wiring in `MechaDragon.kt`; the ground fight (built first) reverted to `master` on 2026-11-30; branch folder created inside this branch (stacked on `mega-refactor-188a-dragon-moves-art`, which holds the art); `ITEMS.md` row and the item `ITEM.md` branch list (and its `188b` split line) are changed on `master` at the merge.
- Next: owner play test (checks 1 to 3 of `SCOPE.md`: legs on every pose, fight as before) and the review of PR #37 (with #36).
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

- Art round 4 (art agent: Claude Fable 5.2): rigid legs. Owner request: the legs are "too wormy" in look and motion;
  the owner chose one fixed rigid leg pose per strip, with only a 1 to 2 px bob.
  - All 14 strips of `assets/sprites/frames/MechaDragon/MechaDragon/` have new hind legs: blue hip joint, flat-sided
    thigh plate with a light panel, blue knee hinge, straight shin strut, ankle cuff, paw. Sizes, cells, anchors and
    the foot rows that the code reads (`FROZEN_FOOT_ROW` 133, `DEFEATED_FOOT_ROW` 135, ground row 127) are unchanged.
    No code change.
  - Legs that hold still: `fly`, `charging`, `fire1`, `fire2`, `init`, `frozen` (one pose; in the wing cycle the whole
    leg is 0, 1, 1 px lower), `defeated` (one pose in all 4 cells), `stand` (both cells), `breath_windup`,
    `breath_sweep`, `breath_end` (one braced pose in all 11 cells), `chomp` cells 1, 2, 4, `land` cells 1, 4.
  - Legs that move on purpose: `land` cells 2 and 3 (the squat of the stomp; takeoff is the reverse), `chomp` cell 3
    (the body is 2 px lower in the lunge), `turning` (side, three-quarter and front views of the same leg). In these
    cells the feet stay planted and the thigh and shin keep their lengths.
  - Atlas: `MechaDragon` repacked with the TexturePacker CLI 7.9.0 from `MechaDragon.tps` (`Basic`). The first atlas
    was written by a script, so the layout changed (902x1852, was 1934x998). Check by script: 15 regions, the same
    names and sizes, each region equal to its frame file, `MechaDragonFlame` unchanged.
  - README credits: no change (the entry already names the hind legs and the model).
  - Not run: Gradle, the game. CI is the check. Details: `docs/NOTES.md`, "Art round 4".
  - Found, not changed: `assets/sprites/frames/Bosses1/MechaDragon/` holds 7 strips again (the merge of `master`
    with the `188a` squash brought them back). No code and no atlas uses them; they are copies of the old art.

- Art round 5 (art agent: Claude Fable 5.2): the old leg shape, held still. Owner feedback on round 4 (`9db0ca67c`):
  "Now his legs look like chicken drumsticks. The shape of the older legs was better."
  - The round-4 leg design is gone. Every leg is again a drawing of the art before `9db0ca67c`, copied without a
    change of shape:
    - Air reference: old `fly` cell 1 (wings up, foot row 133). It is in every cell of `fly`, `charging`, `fire1`,
      `fire2`, in `init` and `frozen`, and in `turning` cells 1 and 5 (3 px lower, with the body). In the wing cycle
      the whole leg is 0, 1, 1 px lower.
    - `defeated`: the limp legs of old `defeated` cell 1 in all 4 cells.
    - Ground reference: old `stand` cell 1. It is in both `stand` cells, `land` cells 1 and 4 and `chomp` cells 1, 2
      and 4.
    - The breath strips are the old art again, pixel for pixel (their braced legs were already equal in all 11 cells).
  - Motion kept on purpose, with the old drawings of these cells: `land` cells 2 and 3 (squat), `chomp` cell 3
    (lunge), `turning` cells 2 to 4 (three-quarter and front views, the old cells unchanged). `land` and `chomp` keep
    the planted feet of round 4 (the feet of `stand` in every cell).
  - Unchanged from before round 4: sizes, cells, anchors, `FROZEN_FOOT_ROW` 133, `DEFEATED_FOOT_ROW` 135, ground row
    127. No code change. Atlas repacked with the TexturePacker CLI from `MechaDragon.tps` (`Basic`), same check as
    round 4.
  - Not run: Gradle, the game. Previews: `temp/dragon-legs/previews/round5/`. Details: `docs/NOTES.md`, "Art round 5".

- Art round 6 (art agent: Claude Fable 5.2): fixed hip joints, the leg sways in segments. Owner feedback on round 5
  (`a81b7c120`): the look is good, but the whole leg bobs, also where it joins the torso; keep the joints still and
  let each part of the leg move a little, in a natural way.
  - Changed: `fly`, `charging`, `fire1`, `fire2`. The whole-leg bob is gone. Every pixel of both legs above art row
    100 (hip joint and upper thigh) is the same in every cell. Below it the round-5 leg (old `fly` cell 1) sways
    forward and back once in the 6 cells, in rigid parts: the lower thigh and knee move 1 px, the shin and foot
    follow 1 cell later (up to 2 px), the claw tips of the near foot 1 more cell later. The far leg runs 1 cell
    behind the near leg. Cell 1 is the reference pose, so the loop closes with steps of 1 px.
  - Not changed: `init`, `frozen` (equal to the legs of `fly` cell 1, which has no offset), `turning` (cells 1 and 5
    are single poses of the reference leg; no bob there), `defeated`, the ground strips, the breath strips.
  - The lowest opaque row is 133 in every cell of the 4 strips. Sizes, cells, anchors and the rows of the code are
    unchanged. No code change. Atlas repacked with the TexturePacker CLI (`Basic`), same check as before.
  - Not run: Gradle, the game. Previews: `temp/dragon-legs/previews/round6/`. Details: `docs/NOTES.md`, "Art round 6".

- Art round 7 (art agent: Claude Fable 5.2): 2 rigid parts per leg. Owner feedback on round 6 (`e0e24fd91`): "In the
  right direction, but the legs now look too 'wavy' like water." Cause: 3 bands of rows per leg moved one after the
  other, so a wave ran down the leg.
  - Changed: `fly`, `charging`, `fire1`, `fire2`. Each leg has 2 parts now: the thigh with the hip (fixed in every
    cell) and the whole lower leg (the row where the shin leaves the thigh, the shin, the cuff, the paw and the
    claws) as one block. The block has 2 positions: rest, and 1 px back (to the left). No 2 px step, and no part
    moves inside the block.
  - Per `fly` cell 1 to 6: near block 0, 1, 1, 1, 0, 0; far block 0, 0, 1, 1, 1, 0 (1 = 1 px back). Each leg changes
    position 2 times per loop, and the far leg follows the near leg by 1 cell.
  - The seam is at the thigh's lower edge (near leg: art row 109, far leg: row 108). The block moves back, under the
    wider thigh row above it, so the outline stays closed in both positions.
  - Not changed: all other strips (`init` and `frozen` equal the rest pose). Lowest opaque row 133 in every cell.
    Sizes, cells, anchors and the rows of the code are unchanged. No code change. Atlas repacked with the
    TexturePacker CLI (`Basic`), same check as before.
  - Not run: Gradle, the game. Previews: `temp/dragon-legs/previews/round7/`. Details: `docs/NOTES.md`, "Art round 7".

- Play-test round (owner): 2 attacks removed (agent: Claude Opus 5.5). Owner words: "The lava drops don't appear to
  come from anything other than from thin air" and "The dragon cranes his neck so low, it's like his neck got
  stretched out ... Let's just get rid of the first 2 listed attacks for now."
  - Lava drips: the stomp keeps its sound and screen shake and spawns no `LavaDrop` and no `SmokePuff`. The drip
    fields, timer, update, cleanup and the ceiling y are gone.
  - Chin chomp: the `CHOMP` state, its transitions, `MechaDragonMove.CHOMP`, the chomp tell rows in
    `MechaDragonTuning`, `CHOMP_HEAD_BOXES` and `CHOMP_MOUTH` in `MechaDragonArt`, the `MagmaExplosion` burst and the
    pocket check are gone. After a breath: a second breath on 30% (at most 2 per ground cycle), else takeoff.
  - Art: `chomp.png` and its `MechaDragon/chomp` atlas region stay; the code no longer loads the region.
    `MechaDragonAtlasTest` keeps the strip (4 cells), because its "nothing else" check compares the atlas with the
    strip list.
  - Tests: the chomp cases of `MechaDragonDirectorTest`, `MechaDragonTuningTest` and `MechaDragonArtTest` removed.
    `./gradlew core:test core:smokeTest`: pass (core 3259 tests, smoke 484, 0 failures).
  - Owner's third note (flame breath sweep) recorded in `docs/TODO.md`, not done. `SCOPE.md`, `NOTES.md`, the
    package README and the PR #37 body updated.

- Play-test round (owner): the breath fires the volley's fireballs (agent: Claude Opus 5.5). Correction from the
  owner: the third note was a change request, not a TODO ("would be better to shoot more instances of the same
  flames he usually shoots"). The `docs/TODO.md` line of the last entry is removed.
  - The breath sweep, hold and return sweep spit a `SpitFireball` (the air volley's projectile) along the current
    sweep angle. New tuning fields `breathShotGap` (0.24 s normal, 0.18 s hard, panic keeps it) and
    `breathShotSpeed` (10 tiles/s): 15 degrees of sweep between 2 shots in every row. Reasons in `docs/NOTES.md`.
  - Removed: `MechaDragonFlame` and `MechaDragonFlameTest`, its `PlayerDamageNegotiator` entry, its
    `entity-tags.txt` line. `MechaDragonAtlasTest` names the still packed region `MechaDragonFlame` by a string. The
    frame `assets/sprites/frames/MechaDragon/MechaDragonFlame.png` and the atlas region stay (another agent works on
    the atlas now; the coordinator decides their removal).
  - Tests: `MechaDragonTuningTest` has 3 new cases (gap and speed, 15 degrees per shot, panic keeps them). Gradle
    was not run locally (the owner play-tests this worktree); CI on the push is the check.

- Art round 8 (art agent: Claude Fable 5.2): ground feet in the size of the air feet. Owner feedback after a play
  test (round 7 legs kept): "When he lands on the ground, the size of his feet and claws don't match the size when
  he's in the air."
  - Measured (art px, outline included): air paw 14 wide x 12 high, 3 claws of 3 wide x 5 long with a pointed tip,
    cuff 11 x 7. Ground paw before: about 25 wide x 15 high, 3 claws of 9, 6 and 6 wide x 6 high.
  - Changed: `stand`, `land`, `chomp`, `breath_windup`, `breath_sweep`, `breath_end`. Each ground foot is now the air
    cuff and the air paw (the same pixels), planted: the claw tips are cut flat on the floor, so the paw is 14 x 11
    and each claw 3 wide x 4 long. The cuffs stay at their places (the planted positions), and the lowest opaque row
    stays 127. Only pixels in rows 111 and below changed.
  - Checked, no change: `turning` (cells 1, 5 the air leg; the old three-quarter and front paws are 14 wide x 12
    high), `defeated` (limp paws of the same size), `init`, `frozen`, and the 4 air strips of round 7.
  - No code change. Atlas repacked with the TexturePacker CLI (`Basic`), same check as before.
  - Not run: Gradle, the game. Previews: `temp/dragon-legs/previews/round8/`. Details: `docs/NOTES.md`, "Art round 8".

- Owner decision: legs art only, the fight as on `master` (agent: Claude Opus 5.5). Owner: "get rid of the 'land on
  the ground' state too. The fight goes the same way as it did before this branch; only diff is now he has legs."
  - Method: `git diff master...HEAD` for each non-doc file. `MechaDragon.kt`, `Constants.kt`,
    `PlayerDamageNegotiator.kt`, `spawn-allocation-baseline.txt` and `InfernoMan_16x14_v3.tmx` restored from the
    merge base (equal to `master` for these files). Then the art wiring only: `TextureAsset.MECHA_DRAGON`, `fire1`
    as `AnimationDef(2, 5)`, the sprite 8x9 tiles with its bottom 5 tiles under the body center.
  - Removed: the `mechadragon/` package and its 3 specs; `MechaDragonAtlasTest` moved to the `bosses` test package.
  - Kept: the art, the atlas, `TextureAsset.MECHA_DRAGON`, the README credits, `MechaDragonAtlasTest`. No bug fix
    of `master` behavior was found to keep.
  - Unused art kept (no repack): listed in `docs/NOTES.md` "Decisions".
  - `ITEM.md` still names the new states and attacks as `188b` work; it is a `master` file (rule: a branch edits only
    its folder), so it changes on `master`.
  - No local Gradle (the owner play-tests this worktree); CI on the push is the check.

- 2026-12-01, play test round (agent: Claude Opus 5.5; art agent: Claude Fable 5.2; scan and test agents: Claude
  Opus 5.5). Owner play test: feet sink into the floor and the lava, the legs do not hurt the player. Decisions and
  details: `docs/NOTES.md`, "Feet above the floor, hit boxes on the art, fireball at set angles".
  - TMX: the lowest charge row up 3 tiles, the lowest hover row up 0.5 tile.
  - `MechaDragon`: new hit parts (legs, crest, tail base, turn box, wing on wing-up frames); BODY and SHIELD copies
    follow their part; volley spread 11.25°.
  - `SpitFireball`: 5 new drawings in the `MechaDragon` atlas; flight snapped to 11.25°; 90° turns and flips only.
  - Tests: `MechaDragonFixturesTest`, `MechaDragonSpitTest`, `SpitFireballDirectionTest` added;
    `MechaDragonAtlasTest` updated. `core:test` and `core:smokeTest` pass locally.
  - Owner play test of the round: passed. Then the owner accepted the open recommendations: unused art deleted,
    `MechaDragon` and `Projectiles2` repacked (checked by script), README credit lines trimmed. `Bosses1` not repacked
    (its frames folder drifted; see NOTES).
  - Open: the original artist of the old fireball strip, for its credit line (asked the owner). The `art.md` rule
    "an AI credit line ends at 'directed by the developer'" is a `master` doc; its commit on `master` waits for the
    owner (patch: `temp/188b-dragon-fireball/art-md.patch` in the main checkout).
